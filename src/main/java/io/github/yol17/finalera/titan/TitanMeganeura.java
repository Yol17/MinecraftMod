package io.github.yol17.finalera.titan;

import io.github.yol17.finalera.item.HookItem;
import io.github.yol17.finalera.registry.ModItems;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * La del árbol de los rayos. Volando no se la alcanza: primero hay que esperar a que se pose; después, hacer que el rayo la agarre al lado de una
 * punta; y al final se lleva al jugador por el aire, y hay que pasarse a su lomo con el gancho y aguantar los corcoveos.
 */
public class TitanMeganeura extends Titan {
    /** El orden se guarda en los mundos: sumar siempre al final. */
    public enum Act { SLEEP, ROAR, RISE, CIRCLE, AIM, DASH, APPROACH, REST, GUST, SHOCK, FALL, STUNNED, CARRY, RIDDEN, BUCK, LEAVE }

    /** Dónde va cada pedazo, para adelante y para arriba, en bloques. */
    private static final double[][] BODY = {{2.4, 1.7}, {0.9, 1.6}, {-0.8, 1.8}, {-2.6, 1.8}, {-4.9, 1.8}};
    private static final int LIFTED = 90;
    private static final int GRIP_WARNING = 22;
    private static final int GRIP = 16;
    private static final int FALLING = 26;

    /** Lo que muestra además de lo que hace: los ticks que dura el aviso de la pasada, o que abrió las patas para agarrar. */
    private static final EntityDataAccessor<Integer> SIGN = SynchedEntityData.defineId(TitanMeganeura.class, EntityDataSerializers.INT);
    private static final int GRABBING = -1;
    private static final int SHOCKED = 14;

    private Player prey;
    private int seen = 1;
    /** En qué paso de la ronda va: dos pasadas y un descanso. */
    private int turn;
    private double angle;
    private Vec3 speed = Vec3.ZERO;
    /** Desde dónde se tira, hacia dónde, y desde dónde cae. */
    private Vec3 post = Vec3.ZERO;
    private Vec3 aim = Vec3.ZERO;
    private Vec3 from = Vec3.ZERO;
    private BlockPos tip;
    /** Ticks hasta el rayo; negativo si no hay ninguno por caer. */
    private int fuse = -1;
    private int warned;
    private float restHealth;
    private int struggle;
    private boolean letGo = true;
    private boolean touched;
    // Solo para el dibujo
    private float bank;
    private float bankBefore;
    private float pitch;
    private float pitchBefore;
    private int signTicks;

    public TitanMeganeura(EntityType<? extends TitanMeganeura> type, Level level) {
        super(type, level, 0.3);
    }

    // --- quién es ---

    @Override
    public TitanKind kind() {
        return TitanKind.MEGANEURA;
    }

    @Override
    protected int allCrusts() {
        return 0;
    }

    @Override
    protected double baseHealth() {
        return TitanConfig.SKY_HEALTH.get();
    }

    @Override
    public int phase() {
        float left = getHealth() / getMaxHealth();
        return left > 0.667F ? 1 : left > 0.334F ? 2 : 3;
    }

    @Override
    protected List<ItemStack> rewards() {
        return List.of(new ItemStack(ModItems.MEGANEURA_WING.get(), 4));
    }

    public Act act() {
        return Act.values()[Mth.clamp(state(), 0, Act.values().length - 1)];
    }

    public void act(Act act) {
        setState(act.ordinal());
        entityData.set(SIGN, 0);
    }

    @Override
    public boolean isAsleep() {
        return act() == Act.SLEEP;
    }

    @Override
    public boolean isBuried() {
        return false;
    }

    @Override
    protected boolean isAdrift() {
        return !isDeadOrDying();
    }

    /** El árbol es altísimo. */
    @Override
    protected double tall() {
        return 120.0;
    }

    @Override
    protected boolean isExposed(TitanPart part) {
        return switch (act()) {
            case REST, GUST, STUNNED, CARRY, RIDDEN, BUCK -> true;
            default -> false;
        };
    }

    @Override
    protected String bounceHint() {
        return seen == 1 ? "message.finalera.titan_sky_wait" : seen == 2 ? "message.finalera.titan_sky_lure" : "message.finalera.titan_sky_hook";
    }

    @Override
    protected void provoke() {
        act(Act.ROAR);
    }

    @Override
    protected void restore() {
        free(false);
        act(Act.SLEEP);
        prey = null;
        seen = 1;
        turn = 0;
        fuse = -1;
        tip = null;
        speed = Vec3.ZERO;
        setDeltaMovement(Vec3.ZERO);
        setPos(home().getX() + 0.5, home().getY(), home().getZ() + 0.5);
    }

    @Override
    protected void retreat() {
        free(true);
        fuse = -1;
        act(Act.LEAVE);
    }

    @Override
    public void skipTo(int phase) {
        free(true);
        fuse = -1;
        setHealth(getMaxHealth() * (phase <= 1 ? 1.0F : phase == 2 ? 0.66F : 0.33F));
        seen = phase;
        turn = 0;
        act(Act.RISE);
    }

    /** Se queda quieta en el aire donde está. Para las fotos. */
    public void hover() {
        post = position();
        speed = Vec3.ZERO;
        warned = -400;
        tip = null;
        act(Act.AIM);
    }

    /** Avisa y se tira desde donde está. Para las fotos. */
    public void threaten() {
        hover();
        warned = 0;
    }

    /** Va a posarse ahí. Para las fotos. */
    public void land(Vec3 perch) {
        post = perch;
        act(Act.APPROACH);
    }

    // --- la pelea ---

    @Override
    protected void fight(List<Player> fighters) {
        setDeltaMovement(Vec3.ZERO);
        if (prey != null && !fighters.contains(prey)) {
            prey = null;
        }
        if (prey == null || act() == Act.CIRCLE && stateTicks == 1) {
            prey = fighters.isEmpty() ? null : fighters.get(random.nextInt(fighters.size()));
        }
        storm(fighters);
        if (phase() > seen && act() != Act.CARRY) {
            seen = phase();
            turn = 0;
            free(true);
            sound(SoundEvents.PHANTOM_DEATH, 5.0F, 0.5F);
            tell(fighters, seen == 2 ? "message.finalera.titan_sky_storm" : "message.finalera.titan_sky_grab");
            act(Act.RISE);
        }
        switch (act()) {
            case SLEEP -> sleep(fighters);
            case ROAR -> roar();
            case RISE -> rise();
            case CIRCLE -> circle();
            case AIM -> aim(fighters);
            case DASH -> dash(fighters);
            case APPROACH -> approach();
            case REST -> rest(fighters);
            case GUST -> gust(fighters);
            case SHOCK -> shocked();
            case FALL -> fall();
            case STUNNED -> stunned();
            case CARRY -> carry();
            case RIDDEN -> ridden();
            case BUCK -> buck();
            case LEAVE -> leave();
        }
    }

    private void sleep(List<Player> fighters) {
        double near = TitanConfig.WAKE_DISTANCE.get();
        if (fighters.stream().anyMatch(player -> distanceToSqr(player) < near * near)) {
            act(Act.ROAR);
        }
    }

    private void roar() {
        if (stateTicks == 8) {
            sound(SoundEvents.PHANTOM_AMBIENT, 5.0F, 0.4F);
            sound(SoundEvents.RAVAGER_ROAR, 3.0F, 1.3F);
        }
        if (stateTicks >= 48) {
            act(Act.RISE);
        }
    }

    /** Sube derecho, por el tajo del árbol si salió de adentro, y recién arriba se abre. */
    private void rise() {
        Vec3 out = flat(position().subtract(middle()));
        boolean inside = out.length() < 12.0;
        double top = home().getY() + (inside ? 24.0 : 14.0);
        if (getY() < top) {
            fly(new Vec3(getX(), top + 6.0, getZ()), 0.6, 0.1);
        }
        if (getY() >= top || stateTicks > 70) {
            angle = Math.atan2(getZ() - home().getZ(), getX() - home().getX());
            act(Act.CIRCLE);
        }
    }

    /** Da vueltas alrededor del árbol, a la altura del jugador. */
    private void circle() {
        orbit(27.0, TitanConfig.SKY_SPEED.get(), prey == null ? 24.0 : prey.getY() - home().getY() + 6.0);
        if (prey == null || stateTicks < TitanConfig.SKY_CIRCLE.get()) {
            return;
        }
        warned = 0;
        if (turn < 2) {
            turn++;
            post = post(prey);
            tip = seen == 2 ? nearestTip() : null;
            act(Act.AIM);
        } else {
            turn = 0;
            BlockPos perch = perch(prey.position(), 3.0);
            if (perch == null) {
                act(Act.CIRCLE);
                return;
            }
            post = Vec3.atBottomCenterOf(perch);
            act(Act.APPROACH);
        }
    }

    private void orbit(double radius, double pace, double high) {
        angle += pace / radius;
        Vec3 goal = middle().add(Math.cos(angle + 0.25) * radius, Mth.clamp(high, 12.0, 74.0), Math.sin(angle + 0.25) * radius);
        fly(goal, pace, 0.12);
    }

    /** Desde dónde tirarse: un lugar alto con el camino libre, lo más cerca posible. */
    private Vec3 post(Player target) {
        Vec3 best = null;
        for (int i = 0; i < 16; i++) {
            double way = i * Math.PI / 8.0;
            Vec3 spot = target.position().add(Math.cos(way) * 24.0, 7.0, Math.sin(way) * 24.0);
            if (sees(spot.add(0.0, 2.0, 0.0), target.getEyePosition()) && (best == null || spot.distanceToSqr(position()) < best.distanceToSqr(position()))) {
                best = spot;
            }
        }
        return best == null ? target.position().add(flat(position().subtract(target.position())).normalize().scale(24.0)).add(0.0, 7.0, 0.0) : best;
    }

    private boolean sees(Vec3 one, Vec3 other) {
        return level().clip(new ClipContext(one, other, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    /** Se planta en el aire, lo mira y avisa. Con tormenta, además, se enciende la punta más cercana al jugador. */
    private void aim(List<Player> fighters) {
        if (prey == null) {
            act(Act.CIRCLE);
            return;
        }
        if (warned == 0 && position().distanceTo(post) > 3.0 && stateTicks < 110) {
            fly(post, 0.9, 0.15);
            return;
        }
        fly(post, 0.15, 0.3);
        look(prey.position());
        int dive = Mth.ceil(position().distanceTo(prey.position()) / TitanConfig.SKY_DASH.get());
        int total = tip != null ? Math.max(20, TitanConfig.SKY_STORM.get() - dive) : TitanConfig.SKY_WARNING.get();
        if (warned == 0) {
            entityData.set(SIGN, total);
            sound(SoundEvents.PHANTOM_AMBIENT, 5.0F, 0.6F);
            if (tip != null) {
                fuse = TitanConfig.SKY_STORM.get();
                tell(fighters, "message.finalera.titan_sky_tip");
            }
        }
        warned++;
        if (warned % 2 == 0) {
            // La línea por donde va a pasar.
            Vec3 way = prey.position().add(0.0, 1.0, 0.0).subtract(position());
            for (double at = 0.15; at < 1.3; at += 0.09) {
                show(ParticleTypes.CLOUD, position().add(way.scale(at)).add(0.0, 1.0 - at, 0.0), 1, 0.15, 0.0);
            }
        }
        if (warned % 6 == 0) {
            sound(SoundEvents.PHANTOM_FLAP, 4.0F, 0.5F + warned * 0.01F);
        }
        if (warned >= total) {
            Vec3 way = prey.position().subtract(position());
            aim = prey.position().add(0.0, seen == 3 ? -0.4 : 0.6, 0.0);
            speed = way.normalize().scale(TitanConfig.SKY_DASH.get());
            touched = false;
            sound(SoundEvents.PHANTOM_SWOOP, 5.0F, 0.5F);
            act(Act.DASH);
        }
    }

    /** La pasada: el viento empuja a todos los que estén cerca del camino, salvo a los que tengan algo adelante. */
    private void dash(List<Player> fighters) {
        double pace = TitanConfig.SKY_DASH.get();
        boolean passed = aim.subtract(position()).dot(speed) <= 0.0;
        if (!passed && prey != null && position().distanceTo(aim) > 9.0) {
            // Corrige un poco, hasta que está encima.
            aim = aim.lerp(prey.position().add(0.0, seen == 3 ? -0.4 : 0.6, 0.0), 0.25);
        }
        if (!passed) {
            speed = aim.subtract(position()).normalize().scale(pace);
        } else {
            speed = new Vec3(speed.x, Math.min(0.5, speed.y + 0.05), speed.z);
        }
        go(speed);
        // Abre las patas justo antes de llegar; si le erra, sigue de largo.
        boolean near = position().distanceTo(aim) < pace * 7.0;
        entityData.set(SIGN, seen == 3 && near ? GRABBING : 0);
        sparkle(ParticleTypes.CLOUD, position().add(0.0, 1.5, 0.0), 4, 2.5, 0.02);
        for (Player player : fighters) {
            if (player.position().distanceTo(position()) < 7.0 && player.getVehicle() != this) {
                blow(player, flat(speed).normalize(), TitanConfig.SKY_WIND.get() * 0.3);
            }
        }
        for (LivingEntity victim : victims(new AABB(position(), position()).inflate(1.5, 1.4, 1.5).move(0.0, 1.4, 0.0))) {
            if (touched || !(victim instanceof Player player)) {
                continue;
            }
            touched = true;
            if (seen == 3 && player.startRiding(this, true)) {
                letGo = false;
                struggle = 0;
                player.hurt(damageSources().mobAttack(this), (float) (TitanConfig.SKY_DAMAGE.get() * 0.5));
                player.displayClientMessage(Component.translatable("message.finalera.titan_sky_carried"), true);
                sound(SoundEvents.PHANTOM_BITE, 4.0F, 0.6F);
                act(Act.CARRY);
                return;
            }
            strike(player, TitanConfig.SKY_DAMAGE.get(), flat(speed).normalize().scale(0.8).add(0.0, 0.35, 0.0));
        }
        if (passed && position().distanceTo(aim) > 20.0 || stateTicks > 90) {
            angle = Math.atan2(getZ() - home().getZ() - 0.5, getX() - home().getX() - 0.5);
            act(Act.CIRCLE);
        }
    }

    /** El viento. Agachado se aguanta casi todo; con algo macizo adelante, todo. */
    private void blow(Player player, Vec3 way, double strength) {
        if (!sees(player.getEyePosition(), player.getEyePosition().subtract(way.scale(3.0)))) {
            return;
        }
        double left = player.isShiftKeyDown() ? 0.15 : 1.0;
        player.setDeltaMovement(player.getDeltaMovement().add(way.x * strength * left, 0.06 * left, way.z * strength * left));
        player.hurtMarked = true;
    }

    // --- se posa ---

    /** El lugar para posarse más cerca de ahí, que quede a esa distancia o más. */
    private BlockPos perch(Vec3 near, double least) {
        return arena().points(TitanArena.PERCH).stream().filter(pos -> Vec3.atBottomCenterOf(pos).distanceTo(near) >= least)
                .min(Comparator.comparingDouble(pos -> Vec3.atBottomCenterOf(pos).distanceToSqr(near))).orElse(null);
    }

    private void approach() {
        // Llega por arriba, para no atravesar el tronco.
        Vec3 over = post.add(flat(post.subtract(middle())).normalize().scale(4.0)).add(0.0, 7.0, 0.0);
        double left = position().distanceTo(post);
        fly(stateTicks < 160 && flat(post.subtract(position())).length() > 6.0 ? over : post, left < 6.0 ? 0.35 : 0.7, 0.15);
        if (left < 0.6 || stateTicks > 260) {
            setPos(post);
            speed = Vec3.ZERO;
            face(across());
            restHealth = getHealth();
            sound(SoundEvents.WOOD_STEP, 3.0F, 0.5F);
            tell(fighters(), "message.finalera.titan_sky_rests");
            act(Act.REST);
        }
    }

    /** Posada mira de costado al tronco: así las alas no lo atraviesan tanto. */
    private float across() {
        return yawTo(middle()) + 90.0F;
    }

    private void rest(List<Player> fighters) {
        int total = TitanConfig.SKY_REST.get();
        double share = (restHealth - getHealth()) / getMaxHealth();
        // Con lo que aguanta de una sentada, o cansada de esperar, se va.
        if (warned + stateTicks >= total || share >= 0.17) {
            warned = 0;
            sound(SoundEvents.PHANTOM_FLAP, 4.0F, 0.5F);
            act(Act.RISE);
        } else if (stateTicks > 55 && fighters.stream().anyMatch(player -> player.distanceTo(this) < 8.0)) {
            warned += stateTicks;
            act(Act.GUST);
        }
    }

    /** Se sacude al que tiene cerca: levanta las alas, y un segundo después bate. */
    private void gust(List<Player> fighters) {
        int warning = TitanConfig.SKY_WARNING.get() - 6;
        if (stateTicks == 1) {
            sound(SoundEvents.PHANTOM_HURT, 3.0F, 0.5F);
            tell(fighters, "message.finalera.titan_sky_crouch");
        }
        if (stateTicks < warning) {
            for (int i = 0; i < 5; i++) {
                double way = random.nextDouble() * Math.PI * 2.0;
                sparkle(ParticleTypes.CLOUD, position().add(Math.cos(way) * 7.0, 0.5, Math.sin(way) * 7.0), 1, 0.1, 0.0);
            }
        } else if (stateTicks < warning + 8) {
            if (stateTicks == warning) {
                sound(SoundEvents.PHANTOM_SWOOP, 4.0F, 0.6F);
                sparkle(ParticleTypes.SWEEP_ATTACK, position().add(0.0, 1.5, 0.0), 12, 3.5, 0.0);
            }
            sparkle(ParticleTypes.CLOUD, position().add(0.0, 1.0, 0.0), 12, 1.0, 0.5);
            for (Player player : fighters) {
                Vec3 way = flat(player.position().subtract(position()));
                if (way.length() < 8.5 && Math.abs(player.getY() - getY()) < 5.0) {
                    blow(player, way.length() < 0.1 ? heading(getYRot()) : way.normalize(), TitanConfig.SKY_WIND.get() * 0.45);
                }
            }
        } else if (stateTicks > warning + 16) {
            warned += stateTicks;
            act(Act.REST);
        }
    }

    // --- la tormenta ---

    private BlockPos nearestTip() {
        return arena().points(TitanArena.TIP).stream().min(Comparator.comparingDouble(pos -> prey.distanceToSqr(Vec3.atCenterOf(pos)))).orElse(null);
    }

    /** La punta encendida, y el rayo cuando se acaba la cuenta. Si ella está al lado, le toca. */
    private void storm(List<Player> fighters) {
        if (fuse < 0 || tip == null) {
            return;
        }
        Vec3 spot = Vec3.atBottomCenterOf(tip);
        int total = TitanConfig.SKY_STORM.get();
        if (fuse-- > 0) {
            float hurry = 1.0F - (float) fuse / total;
            show(ParticleTypes.ELECTRIC_SPARK, spot.add(0.0, 0.5, 0.0), 4 + (int) (hurry * 16.0F), 0.6, 0.12);
            show(ParticleTypes.END_ROD, spot.add(0.0, 0.5, 0.0), 1 + (int) (hurry * 3.0F), 0.4, 0.03);
            // Una columna de luz, para verla desde cualquier plataforma.
            DustParticleOptions light = new DustParticleOptions(new Vector3f(0.55F, 0.85F, 1.0F), 4.0F);
            for (int i = 0; i < 5; i++) {
                show(light, spot.add(0.0, 0.5 + random.nextDouble() * (3.0 + hurry * 9.0), 0.0), 1, 0.12, 0.0);
            }
            // El círculo de lo que va a alcanzar.
            double turn = fuse * 0.9;
            show(light, spot.add(Math.cos(turn) * TitanConfig.SKY_BOLT_REACH.get(), 0.2, Math.sin(turn) * TitanConfig.SKY_BOLT_REACH.get()), 1, 0.05, 0.0);
            double way = fuse * 0.5;
            show(ParticleTypes.ELECTRIC_SPARK, spot.add(Math.cos(way) * TitanConfig.SKY_BOLT_REACH.get(), 0.1, Math.sin(way) * TitanConfig.SKY_BOLT_REACH.get()), 2, 0.1, 0.0);
            if (fuse % Math.max(3, fuse / 5) == 0) {
                level().playSound(null, spot.x, spot.y, spot.z, SoundEvents.AMETHYST_BLOCK_CHIME, getSoundSource(), 4.0F, 0.6F + hurry * 1.2F);
            }
            return;
        }
        fuse = -1;
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level());
        bolt.moveTo(spot);
        // De mentira para el mundo: no prende fuego. Lo que lastima va acá abajo.
        bolt.setVisualOnly(true);
        level().addFreshEntity(bolt);
        for (Player player : fighters) {
            if (player.position().distanceTo(spot) < TitanConfig.SKY_BOLT_REACH.get()) {
                player.hurt(damageSources().lightningBolt(), TitanConfig.SKY_BOLT.get().floatValue());
            }
        }
        boolean flying = act() == Act.AIM || act() == Act.DASH || act() == Act.CIRCLE;
        if (flying && position().add(0.0, 2.0, 0.0).distanceTo(spot) < TitanConfig.SKY_LURE.get()) {
            sound(SoundEvents.PHANTOM_DEATH, 5.0F, 0.7F);
            tell(fighters, "message.finalera.titan_sky_struck");
            act(Act.SHOCK);
        }
        tip = null;
    }

    private void shocked() {
        speed = Vec3.ZERO;
        sparkle(ParticleTypes.ELECTRIC_SPARK, position().add(0.0, 2.0, 0.0), 24, 2.5, 0.3);
        if (stateTicks >= SHOCKED) {
            from = position();
            // Se desploma en la plataforma más cercana que tenga abajo; si no hay, en el suelo.
            BlockPos under = arena().points(TitanArena.PERCH).stream().filter(pos -> pos.getY() < getY() - 1.0)
                    .min(Comparator.comparingDouble(pos -> Vec3.atBottomCenterOf(pos).distanceToSqr(position()))).orElse(null);
            post = under != null ? Vec3.atBottomCenterOf(under) : new Vec3(getX(), floor(), getZ());
            act(Act.FALL);
        }
    }

    private double floor() {
        return ground(getX(), getZ(), home().getY());
    }

    private void fall() {
        double t = Math.min(1.0, (double) stateTicks / FALLING);
        Vec3 way = from.lerp(post, t);
        setPos(way.x, from.y + (post.y - from.y) * t * t, way.z);
        face(getYRot() + 14.0F);
        sparkle(ParticleTypes.SMOKE, position().add(0.0, 2.0, 0.0), 6, 1.0, 0.02);
        if (t >= 1.0) {
            face(across());
            sound(SoundEvents.GENERIC_BIG_FALL, 4.0F, 0.5F);
            sparkle(ParticleTypes.CLOUD, position(), 30, 3.0, 0.05);
            restHealth = getHealth();
            act(Act.STUNNED);
        }
    }

    private void stunned() {
        if (stateTicks % 4 == 0) {
            sparkle(ParticleTypes.ELECTRIC_SPARK, position().add(0.0, 2.0, 0.0), 6, 1.6, 0.1);
        }
        if (stateTicks % 20 == 0) {
            // Se la tiene que poder encontrar de lejos.
            show(ParticleTypes.END_ROD, position().add(0.0, 4.0, 0.0), 12, 0.6, 0.08);
            sound(SoundEvents.PHANTOM_HURT, 3.0F, 0.5F);
        }
        if (stateTicks >= TitanConfig.SKY_STUN.get()) {
            act(Act.RISE);
        }
    }

    // --- por el aire ---

    /** Lo lleva para arriba, sobre un colchón de ramas, y lo suelta. */
    private void carry() {
        if (!(getFirstPassenger() instanceof Player victim) || !victim.isAlive()) {
            free(false);
            act(Act.CIRCLE);
            return;
        }
        BlockPos mat = arena().points(TitanArena.BRANCH).stream().min(Comparator.comparingDouble(pos -> flat(Vec3.atCenterOf(pos).subtract(position())).lengthSqr())).orElse(home());
        fly(Vec3.atBottomCenterOf(mat).add(0.0, 32.0, 0.0), 0.75, 0.1);
        if (stateTicks > 6 && HookItem.isGripping(victim)) {
            mount(victim);
            return;
        }
        if (stateTicks >= LIFTED && flat(Vec3.atCenterOf(mat).subtract(position())).length() < 2.5 || stateTicks > 200 || struggle >= 3) {
            free(false);
            sound(SoundEvents.PHANTOM_FLAP, 4.0F, 0.7F);
            speed = heading(getYRot()).scale(0.5);
            angle = Math.atan2(getZ() - home().getZ() - 0.5, getX() - home().getX() - 0.5);
            act(Act.CIRCLE);
        }
    }

    /** Si en este momento se le puede clavar el gancho. */
    public boolean canBeHooked() {
        return isAlive() && phase() == 3 && getPassengers().isEmpty() && (act() == Act.CIRCLE || act() == Act.AIM || act() == Act.DASH);
    }

    /** Alguien se le sube al lomo. */
    public void mount(Player player) {
        if (player.getVehicle() != this && !player.startRiding(this, true)) {
            return;
        }
        letGo = true;
        player.resetFallDistance();
        player.displayClientMessage(Component.translatable("message.finalera.titan_sky_mounted"), true);
        sound(SoundEvents.PHANTOM_HURT, 4.0F, 0.6F);
        angle = Math.atan2(getZ() - home().getZ() - 0.5, getX() - home().getX() - 0.5);
        act(Act.RIDDEN);
    }

    private void ridden() {
        if (getPassengers().isEmpty()) {
            act(Act.CIRCLE);
            return;
        }
        // Por afuera de las ramas, para no llevarse puesto al jinete.
        orbit(35.0, TitanConfig.SKY_SPEED.get() * 0.9, 40.0);
        if (stateTicks >= TitanConfig.SKY_CALM.get()) {
            sound(SoundEvents.PHANTOM_DEATH, 4.0F, 0.8F);
            passengers("message.finalera.titan_sky_grip");
            act(Act.BUCK);
        }
    }

    /** Corcovea: el que no está agarrado del gancho sale volando. */
    private void buck() {
        if (getPassengers().isEmpty()) {
            act(Act.CIRCLE);
            return;
        }
        orbit(35.0, TitanConfig.SKY_SPEED.get() * 0.6, 40.0);
        if (stateTicks < GRIP_WARNING) {
            show(ParticleTypes.ANGRY_VILLAGER, position().add(0.0, 4.5, 0.0), 1, 0.8, 0.0);
            return;
        }
        if (stateTicks % 5 == 0) {
            sound(SoundEvents.PHANTOM_FLAP, 4.0F, 0.9F);
        }
        for (Entity rider : List.copyOf(getPassengers())) {
            if (!(rider instanceof LivingEntity living) || !HookItem.isGripping(living)) {
                rider.stopRiding();
                Vec3 out = middle().subtract(position()).multiply(1.0, 0.0, 1.0).normalize();
                rider.setDeltaMovement(out.scale(0.7).add(0.0, 0.7, 0.0));
                rider.hurtMarked = true;
                if (rider instanceof Player player) {
                    player.displayClientMessage(Component.translatable("message.finalera.titan_sky_thrown"), true);
                }
            }
        }
        if (stateTicks >= GRIP_WARNING + GRIP) {
            passengers("message.finalera.titan_sky_hit");
            act(Act.RIDDEN);
        }
    }

    private void passengers(String key) {
        for (Entity rider : getPassengers()) {
            if (rider instanceof Player player) {
                player.displayClientMessage(Component.translatable(key), true);
            }
        }
    }

    private void leave() {
        Vec3 over = middle().add(0.0, 30.0, 0.0);
        boolean above = flat(middle().subtract(position())).length() < 2.0;
        fly(above ? middle() : over, 0.8, 0.15);
        if (above && getY() < home().getY() + 1.0 || stateTicks > 300) {
            reset();
        }
    }

    @Override
    public void free(boolean gently) {
        letGo = true;
        for (Entity rider : List.copyOf(getPassengers())) {
            rider.stopRiding();
            rider.resetFallDistance();
            if (gently && rider instanceof LivingEntity living) {
                living.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 160, 0, false, false));
            }
        }
    }

    /** De las patas no se baja agachándose; del lomo, sí. */
    @Override
    public boolean holds(Entity victim) {
        return !letGo && isAlive() && !isRemoved() && act() == Act.CARRY && victim.isAlive() && !victim.isRemoved();
    }

    @Override
    protected void onHurtBy(Player player) {
        if (act() == Act.CARRY) {
            struggle++;
        }
    }

    /** El que la mata desde el lomo no se mata en la caída. */
    @Override
    public void die(DamageSource source) {
        free(true);
        super.die(source);
    }

    /** La grieta queda en el hueco del árbol, a mano de cualquiera. */
    @Override
    protected Vec3 riftSpot() {
        return middle();
    }

    // --- ayudas ---

    private Vec3 middle() {
        return Vec3.atBottomCenterOf(home());
    }

    private static Vec3 flat(Vec3 way) {
        return new Vec3(way.x, 0.0, way.z);
    }

    /** Vuela hacia ahí. "turn", de 0 a 1, es lo rápido que cambia de rumbo. */
    private void fly(Vec3 goal, double pace, double turn) {
        Vec3 way = goal.subtract(position());
        double far = way.length();
        Vec3 wanted = far < 0.01 ? Vec3.ZERO : way.scale(Math.min(pace, far * 0.5) / far);
        speed = speed.lerp(wanted, turn);
        go(speed);
    }

    private void go(Vec3 step) {
        setPos(position().add(step));
        if (flat(step).length() > 0.06) {
            float wanted = (float) (Mth.atan2(step.z, step.x) * Mth.RAD_TO_DEG) - 90.0F;
            face(Mth.approachDegrees(getYRot(), wanted, 9.0F));
        }
    }

    private void look(Vec3 spot) {
        turnTo(spot, 9.0F);
    }

    /** Partículas que se ven de lejos: las normales se cortan a los 32 bloques. */
    private void show(ParticleOptions kind, Vec3 spot, int count, double spread, double pace) {
        ServerLevel level = (ServerLevel) level();
        for (ServerPlayer player : level.players()) {
            level.sendParticles(player, kind, true, spot.x, spot.y, spot.z, count, spread, spread, spread, pace);
        }
    }

    private static void tell(List<Player> fighters, String key) {
        fighters.forEach(player -> player.displayClientMessage(Component.translatable(key), true));
    }

    // --- el que lleva ---

    @Override
    protected void positionRider(Entity rider, MoveFunction move) {
        Vec3 way = heading(yBodyRot);
        Vec3 spot = act() == Act.CARRY ? position().add(way.scale(0.9)).add(0.0, -0.6, 0.0) : position().add(way.scale(0.1)).add(0.0, 3.3, 0.0);
        move.accept(rider, spot.x, spot.y, spot.z);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity rider) {
        return rider.position();
    }

    @Override
    public boolean shouldRiderSit() {
        return act() != Act.CARRY;
    }

    // --- el cuerpo ---

    @Override
    protected TitanPart[] createParts() {
        TitanPart[] made = new TitanPart[BODY.length];
        for (int i = 0; i < made.length; i++) {
            made[i] = new TitanPart(this, i, 1.9F, 1.7F);
        }
        return made;
    }

    @Override
    protected void placeParts() {
        Vec3 way = heading(yBodyRot);
        for (int i = 0; i < parts.length; i++) {
            parts[i].place(position().add(way.scale(BODY[i][0])).add(0.0, BODY[i][1] - (act() == Act.STUNNED ? 0.9 : 0.0), 0.0));
        }
    }

    // --- dibujo ---

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            return;
        }
        signTicks++;
        bankBefore = bank;
        pitchBefore = pitch;
        Act act = isDeadOrDying() ? Act.SLEEP : act();
        boolean flying = switch (act) {
            case CIRCLE, DASH, CARRY, RIDDEN, APPROACH, RISE, LEAVE, AIM -> true;
            default -> false;
        };
        float spin = Mth.wrapDegrees(yBodyRot - yBodyRotO);
        double rise = getY() - yo;
        bank += ((flying ? Mth.clamp(spin * 0.12F, -0.7F, 0.7F) : 0.0F) - bank) * 0.2F;
        pitch += ((flying ? (float) Mth.clamp(rise * 0.9, -0.7, 0.6) : 0.0F) - pitch) * 0.2F;
    }

    public float bank(float partialTick) {
        return Mth.lerp(partialTick, bankBefore, bank);
    }

    public float pitch(float partialTick) {
        return Mth.lerp(partialTick, pitchBefore, pitch);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SIGN, 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SIGN.equals(key) && level().isClientSide) {
            signTicks = 0;
        }
    }

    @Override
    public TitanClip clip() {
        if (isDeadOrDying()) {
            return TitanClip.once("death", -1.0, 4);
        }
        int t = stateTicks;
        int sign = entityData.get(SIGN);
        return switch (act()) {
            case SLEEP -> TitanClip.loop("idle", 1.0, 8);
            case ROAR -> TitanClip.once("roar", t, 5);
            case RISE -> t < 12 && isPerched(before()) ? TitanClip.once("takeoff", t, 2) : TitanClip.loop("fly");
            case AIM -> sign > 0 ? TitanClip.once("dive_warn", signTicks * 32.0 / sign, 3) : TitanClip.loop("hover", 1.0, 5);
            case DASH -> sign == GRABBING ? TitanClip.once("snatch", Math.min(signTicks, 6), 2) : TitanClip.loop("dive", 1.0, 3);
            case CARRY -> t < 7 ? TitanClip.once("snatch", 7 + t, 1) : TitanClip.loop("carry", 1.0, 3);
            case REST -> t < 16 && before() == Act.APPROACH.ordinal() ? TitanClip.once("land", t, 2) : TitanClip.loop("rest", 1.0, 5);
            case GUST -> TitanClip.once("gust", TitanClip.hit(t, TitanConfig.SKY_WARNING.get() - 6.0, 16.0), 3);
            case SHOCK -> TitanClip.once("shocked", t * 20.0 / SHOCKED, 0);
            case FALL -> TitanClip.loop("fall", 1.0, 3);
            case STUNNED -> TitanClip.loop("stunned", 1.0, 3);
            case BUCK -> t < GRIP_WARNING ? TitanClip.once("buck_warn", t * 22.0 / GRIP_WARNING, 3) : TitanClip.loop("buck", 1.0, 2);
            default -> TitanClip.loop("fly");
        };
    }

    private static boolean isPerched(int state) {
        return state == Act.SLEEP.ordinal() || state == Act.ROAR.ordinal() || state == Act.REST.ordinal() || state == Act.GUST.ordinal() || state == Act.STUNNED.ordinal();
    }

    /** El abdomen, mientras se le puede pegar. */
    @Override
    public float exposedGlow(float partialTick) {
        return isDeadOrDying() || !isExposed(parts[4]) ? 0.0F : 0.65F + 0.35F * Mth.sin((tickCount + partialTick) * 0.4F);
    }

    /** Las venas de las alas: relampaguean con el rayo y se avivan antes de cada ataque. */
    @Override
    public float flash(float partialTick) {
        float time = stateTime(partialTick);
        int sign = entityData.get(SIGN);
        return isDeadOrDying() ? 0.0F : switch (act()) {
            case SHOCK -> Mth.sin(time * 5.0F) > -0.3F ? 1.0F : 0.15F;
            case STUNNED -> Mth.sin(time * 1.7F) * Mth.sin(time * 0.37F) > 0.55F ? 0.9F : 0.0F;
            case AIM -> sign > 0 ? Mth.clamp((signTicks + partialTick) / sign, 0.0F, 1.0F) : 0.0F;
            case GUST -> Mth.clamp(time / 20.0F, 0.0F, 1.0F) * (time < TitanConfig.SKY_WARNING.get() ? 1.0F : 0.0F);
            case BUCK -> Mth.clamp(time / GRIP_WARNING, 0.0F, 1.0F);
            default -> 0.0F;
        };
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PHANTOM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PHANTOM_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.5F;
    }

    @Override
    protected float getSoundVolume() {
        return 4.0F;
    }

    // --- guardado ---

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("PhaseSeen", seen);
        tag.putInt("Turn", turn);
        tag.putInt("Fuse", fuse);
        tag.putInt("Warned", warned);
        tag.putFloat("RestHealth", restHealth);
        tag.putDouble("Angle", angle);
        if (tip != null) {
            tag.put("Tip", NbtUtils.writeBlockPos(tip));
        }
        long[] spots = new long[9];
        int i = 0;
        for (Vec3 spot : List.of(post, aim, from)) {
            spots[i++] = Double.doubleToLongBits(spot.x);
            spots[i++] = Double.doubleToLongBits(spot.y);
            spots[i++] = Double.doubleToLongBits(spot.z);
        }
        tag.putLongArray("Spots", spots);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        seen = Math.max(1, tag.getInt("PhaseSeen"));
        turn = tag.getInt("Turn");
        fuse = tag.contains("Fuse") ? tag.getInt("Fuse") : -1;
        warned = tag.getInt("Warned");
        restHealth = tag.getFloat("RestHealth");
        angle = tag.getDouble("Angle");
        tip = NbtUtils.readBlockPos(tag, "Tip").orElse(null);
        long[] spots = tag.getLongArray("Spots");
        if (spots.length == 9) {
            List<Vec3> read = new ArrayList<>();
            for (int i = 0; i < 9; i += 3) {
                read.add(new Vec3(Double.longBitsToDouble(spots[i]), Double.longBitsToDouble(spots[i + 1]), Double.longBitsToDouble(spots[i + 2])));
            }
            post = read.get(0);
            aim = read.get(1);
            from = read.get(2);
        }
        // Al que llevaba no lo guarda: sigue dando vueltas.
        if (act() == Act.CARRY || act() == Act.RIDDEN || act() == Act.BUCK || act() == Act.DASH) {
            act(Act.CIRCLE);
        }
    }
}
