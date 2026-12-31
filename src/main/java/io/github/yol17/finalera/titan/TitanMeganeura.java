package io.github.yol17.finalera.titan;

import io.github.yol17.finalera.item.HookItem;
import io.github.yol17.finalera.item.SetArmorItem;
import io.github.yol17.finalera.registry.ModArmor;
import io.github.yol17.finalera.registry.ModEffects;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.registry.ModSounds;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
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
 * La del árbol de los rayos: los maneja, y cuando la tocan se carga y vuela más rápido. Posada descansa poco y se defiende. Después, el que se tiene que
 * cargar es el jugador: con la quitina puesta aguanta el rayo de una punta, y si ella lo embiste así, cae. Al final hay que clavarle el gancho y dejarse
 * llevar hasta su lomo. De la tempestad no se escapa: hay que meterse en un hueco del tronco.
 */
public class TitanMeganeura extends Titan {
    /** El orden se guarda en los mundos: sumar siempre al final. */
    public enum Act { SLEEP, ROAR, RISE, CIRCLE, AIM, DASH, APPROACH, REST, GUST, SHOCK, FALL, STUNNED, CARRY, RIDDEN, BUCK, LEAVE, DISCHARGE, CHASER, SWERVE, SHED, SUMMON, TEMPEST }

    /** Dónde va cada pedazo, para adelante y para arriba, en bloques. */
    private static final double[][] BODY = {{2.4, 1.7}, {0.9, 1.6}, {-0.8, 1.8}, {-2.6, 1.8}, {-4.9, 1.8}};
    private static final int LIFTED = 60;
    private static final DustParticleOptions LIGHT = new DustParticleOptions(new Vector3f(0.55F, 0.85F, 1.0F), 4.0F);
    private static final int GRIP_WARNING = 15;
    private static final int GRIP = 16;
    private static final int FALLING = 26;

    /** Lo que muestra además de lo que hace: los ticks que dura el aviso de la pasada, o que abrió las patas para agarrar. */
    private static final EntityDataAccessor<Integer> SIGN = SynchedEntityData.defineId(TitanMeganeura.class, EntityDataSerializers.INT);
    private static final int GRABBING = -1;
    /** Da vueltas con las venas encendidas: todavía no se deja clavar el gancho. */
    private static final int WARY = -2;
    /** Lo que tarda en poder pasarse de las patas al lomo. */
    private static final int SEIZED = 24;
    private static final int SHOCKED = 14;

    private Player prey;
    private int seen = 1;
    /** Cuántas cosas hizo en esta fase, y cuándo fue la última tempestad. */
    private int turn;
    private int lastTempest;
    private Act last = Act.CIRCLE;
    /** Pasadas que van pegadas a la que está haciendo. */
    private int combo;
    /** Golpes recibidos en esta rama, y cuántas veces ya cambió. */
    private int taken;
    private int hops;
    private int bucks;
    /** En la última fase: los ataques que le faltan antes de cansarse, y cuántas veces se le subieron. */
    private int owed;
    private int rides;
    private int steady;
    /** Ticks que le quedan cargada, y hasta la próxima punta encendida. */
    private int fury;
    private int calm = 60;
    /** Los rayos que persiguen: dónde van a caer, y cuánto falta. No se guardan. */
    private final List<Spark> sparks = new ArrayList<>();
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

    private static final class Spark {
        private final Vec3 spot;
        private int fuse = 13;

        private Spark(Vec3 spot) {
            this.spot = spot;
        }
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

    public void act(Act act, int span) {
        setState(act.ordinal(), span);
        entityData.set(SIGN, 0);
    }

    /** Está cargada: vuela más rápido y pega más fuerte. */
    public boolean isFurious() {
        return fury > 0;
    }

    private double wings() {
        return (fury > 0 ? 1.35 : 1.0) / Math.sqrt(hurry());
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
            case REST, GUST, STUNNED, CARRY, RIDDEN, BUCK, SHED -> true;
            default -> false;
        };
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
        lastTempest = 0;
        combo = 0;
        owed = 0;
        rides = 0;
        fury = 0;
        calm = 60;
        sparks.clear();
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
        lastTempest = 0;
        combo = 0;
        owed = phase >= 3 ? 2 : 0;
        rides = 0;
        calm = 30;
        act(Act.RISE);
    }

    /** Se queda quieta en el aire donde está. Para las fotos. */
    public void hover() {
        post = position();
        speed = Vec3.ZERO;
        warned = -400;
        owed = 0;
        tip = null;
        act(Act.AIM);
    }

    /** Todo el árbol se enciende. Para las fotos y las pruebas. */
    public void summon() {
        act(Act.SUMMON, TitanConfig.SKY_TEMPEST_WARNING.get());
    }

    public void light(BlockPos where) {
        tip = where;
        fuse = TitanConfig.SKY_STORM.get();
        begin(TitanMove.BOLT, List.of());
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

    @Override
    public void force(TitanMove move) {
        prey = nearest(fighters());
        combo = 0;
        switch (move) {
            case PASS -> {
                begin(move, prey);
                pounce(0);
            }
            case FLAP -> {
                begin(move, prey);
                act(Act.GUST, TitanConfig.SKY_FLAP_WARNING.get());
            }
            case DISCHARGE -> {
                begin(move, prey);
                act(Act.DISCHARGE, TitanConfig.SKY_DISCHARGE_WARNING.get());
            }
            case BOLT -> {
                light(nearestTip());
                act(Act.CIRCLE);
            }
            case CHASER -> {
                begin(move, prey);
                act(Act.CHASER, 84);
            }
            case CARRY -> {
                letGo = false;
                struggle = 0;
                prey.startRiding(this, true);
                begin(move, prey);
                act(Act.CARRY);
            }
            case BUCK -> {
                letGo = true;
                prey.startRiding(this, true);
                begin(move, prey);
                act(Act.BUCK);
            }
            case TEMPEST -> summon();
            default -> throw new IllegalArgumentException(move + " no es de este titán");
        }
    }

    /** La punta encendida, o nulo. */
    public BlockPos litTip() {
        return fuse >= 0 ? tip : null;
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
        // Al que está cargado lo busca: le atrae la electricidad.
        Player live = fighters.stream().filter(player -> player.hasEffect(ModEffects.CHARGED)).findFirst().orElse(null);
        if (live != null) {
            prey = live;
        }
        if (fury > 0) {
            fury--;
            sparkle(ParticleTypes.ELECTRIC_SPARK, position().add(0.0, 2.0, 0.0), 4, 2.5, 0.1);
        }
        storm(fighters);
        chase(fighters);
        if (phase() > seen && act() != Act.CARRY) {
            seen = phase();
            turn = 0;
            lastTempest = 0;
            combo = 0;
            // Entra a la última fase atacando: primero viene a buscarlo.
            owed = seen == 3 ? 2 : 0;
            rides = 0;
            calm = 50;
            free(true);
            sound(ModSounds.titan("titan_meganeura.scream"), 5.0F, 1.0F);
            sound(ModSounds.titan("titan_meganeura.bolt"), 6.0F, 0.9F);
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
            case STUNNED -> stunned(fighters);
            case CARRY -> carry();
            case RIDDEN -> ridden();
            case BUCK -> buck();
            case LEAVE -> leave();
            case DISCHARGE -> discharge(fighters);
            case CHASER -> pursue();
            case SWERVE -> swerve();
            case SHED -> shed();
            case SUMMON -> gather(fighters);
            case TEMPEST -> tempest(fighters);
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
            sound(ModSounds.titan("titan_meganeura.roar"), 5.0F, 1.0F);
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

    /** Da vueltas alrededor del árbol, a la altura del jugador, y elige qué hacer. */
    private void circle() {
        boolean tired = seen == 3 && owed <= 0;
        entityData.set(SIGN, seen == 3 && !tired ? WARY : 0);
        orbit(27.0, TitanConfig.SKY_SPEED.get() * wings() * (tired ? 0.8 : 1.0), prey == null ? 24.0 : prey.getY() - home().getY() + 6.0);
        steady++;
        if (tired && stateTicks % 12 == 1) {
            sound(ModSounds.titan("titan_meganeura.flap"), 4.0F, 0.8F);
        }
        if (prey == null) {
            return;
        }
        if (prey.hasEffect(ModEffects.CHARGED) && stateTicks > 6) {
            pounce(0);
            return;
        }
        if (seen == 3 && !tired) {
            if (stateTicks > 12) {
                owed--;
                choose();
            }
            return;
        }
        // Cansada vuela derecho un rato, y ahí se le puede clavar el gancho; después pega un volantazo.
        if (seen == 3 && stateTicks > 48 + (getId() + turn * 7) % 14) {
            act(Act.SWERVE, 10);
            return;
        }
        if (seen < 3 && stateTicks >= hurried(TitanConfig.SKY_CIRCLE.get())) {
            choose();
        }
    }

    private void choose() {
        turn++;
        // En la última fase no falta: la primera cosa después de haberse cansado una vez, y después cada tanto.
        if (seen == 3 && (lastTempest == 0 ? turn >= 3 : turn - lastTempest >= 5) || seen == 2 && (turn - lastTempest >= 6 && random.nextInt(2) == 0 || turn - lastTempest >= 8)) {
            lastTempest = turn;
            summon();
            return;
        }
        if (seen == 1) {
            // Una a tres pasadas, y a posarse.
            if (turn % 2 == 1) {
                pounce(random.nextInt(3));
                return;
            }
            taken = 0;
            hops = 0;
            settleOn(3.0, null);
            return;
        }
        // En la última, uno y uno, y siempre arranca viniendo a agarrarlo.
        last = seen == 3 ? last == Act.DASH ? Act.CHASER : Act.DASH : pick(last, Act.DASH, Act.CHASER);
        if (last == Act.CHASER) {
            begin(TitanMove.CHASER, prey);
            act(Act.CHASER, 84);
        } else {
            pounce(random.nextInt(seen == 2 ? 3 : 2));
        }
    }

    /** Va a tirarse, y después de esa, tantas más. */
    private void pounce(int more) {
        combo = more;
        warned = 0;
        post = post(prey);
        act(Act.AIM);
    }

    private void settleOn(double least, BlockPos not) {
        BlockPos perch = arena().points(TitanArena.PERCH).stream().filter(pos -> !pos.equals(not) && prey != null && Vec3.atBottomCenterOf(pos).distanceTo(prey.position()) >= least)
                .min(Comparator.comparingDouble(pos -> Vec3.atBottomCenterOf(pos).distanceToSqr(prey.position()))).orElse(null);
        if (perch == null) {
            act(Act.RISE);
            return;
        }
        post = Vec3.atBottomCenterOf(perch);
        act(Act.APPROACH);
    }

    /** Cambia de rumbo de golpe. Una soga clavada no lo aguanta. */
    private void swerve() {
        if (stateTicks == 1) {
            sound(ModSounds.titan("titan_meganeura.swerve_warn"), 4.0F, 1.0F);
        }
        if (stateTicks < span()) {
            orbit(27.0, TitanConfig.SKY_SPEED.get() * wings(), prey == null ? 24.0 : prey.getY() - home().getY() + 6.0);
            return;
        }
        if (stateTicks == span()) {
            steady = 0;
            sound(ModSounds.titan("titan_meganeura.swerve"), 5.0F, 1.0F);
            from = flat(speed).normalize().scale(-0.4).add(0.0, 0.7, 0.0).add(heading(getYRot() + 100.0F).scale(0.8));
        }
        speed = speed.lerp(from.scale(TitanConfig.SKY_SPEED.get() * 1.6), 0.35);
        go(speed);
        if (stateTicks >= span() + 14) {
            angle = Math.atan2(getZ() - home().getZ() - 0.5, getX() - home().getX() - 0.5);
            owed = 2;
            act(Act.CIRCLE);
        }
    }

    /** Si vuela derecho y cansada: la soga aguanta. Mientras ataca, se la sacude. */
    public boolean isSteady() {
        return owed <= 0 && (act() == Act.CIRCLE || act() == Act.SWERVE && stateTicks < span() || act() == Act.AIM && warned < 0);
    }

    /** Recupera el aire: para volver a subírsele hay que aguantarle otros dos ataques. */
    private void recover() {
        owed = 2;
        last = Act.CHASER;
        act(Act.CIRCLE);
    }

    /** Al que acaba de tirar lo va a buscar enseguida, antes de que se acomode. */
    private void hunt(Player thrown) {
        owed = 1;
        last = Act.DASH;
        prey = thrown;
        combo = 0;
        warned = 0;
        post = position();
        act(Act.AIM);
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
            fly(post, 1.0 * wings(), 0.18);
            return;
        }
        fly(post, 0.15, 0.3);
        look(prey.position());
        int total = stateTicks == warned + 1 && stateTicks < 3 ? hurried(TitanConfig.SKY_WARNING.get()) * 2 / 3 : hurried(TitanConfig.SKY_WARNING.get());
        if (warned == 0) {
            entityData.set(SIGN, total);
            sound(ModSounds.titan("titan_meganeura.dive_warn"), 5.0F, Mth.clamp(26.0F / total, 0.9F, 1.6F));
            begin(TitanMove.PASS, prey);
        }
        total = Math.max(1, entityData.get(SIGN));
        warned++;
        if (warned >= total) {
            Vec3 way = prey.position().subtract(position());
            aim = prey.position().add(0.0, seen == 3 ? -0.4 : 0.6, 0.0);
            speed = way.normalize().scale(TitanConfig.SKY_DASH.get() * wings());
            touched = false;
            sound(ModSounds.titan("titan_meganeura.dive"), 5.0F, 0.95F + random.nextFloat() * 0.1F);
            act(Act.DASH);
        }
    }

    /** La pasada: el viento empuja a todos los que estén cerca del camino, salvo a los que tengan algo adelante. */
    private void dash(List<Player> fighters) {
        double pace = TitanConfig.SKY_DASH.get() * wings();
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
            if (player.hasEffect(ModEffects.CHARGED)) {
                // Lo que él aguantó, ella no.
                player.removeEffect(ModEffects.CHARGED);
                finish(TitanMove.PASS);
                combo = 0;
                fury = 0;
                sound(ModSounds.titan("titan_meganeura.discharge"), 5.0F, 1.0F);
                sound(ModSounds.titan("titan_meganeura.scream"), 5.0F, 1.0F);
                discover();
                act(Act.SHOCK);
                return;
            }
            if (seen == 3 && player.startRiding(this, true)) {
                letGo = false;
                struggle = 0;
                landed(TitanMove.PASS, player);
                finish(TitanMove.PASS);
                begin(TitanMove.CARRY, player);
                player.hurt(damageSources().mobAttack(this), (float) (TitanConfig.SKY_DAMAGE.get() * 0.5));
                sound(ModSounds.titan("titan_meganeura.snatch"), 4.0F, 1.0F);
                sound(ModSounds.titan("titan_meganeura.scream"), 5.0F, 1.1F);
                act(Act.CARRY);
                return;
            }
            strike(TitanMove.PASS, player, TitanConfig.SKY_DAMAGE.get() * (fury > 0 ? 1.25 : 1.0), flat(speed).normalize().scale(0.8).add(0.0, 0.35, 0.0));
        }
        if (passed && position().distanceTo(aim) > (combo > 0 ? 15.0 : 20.0) || stateTicks > 90) {
            finish(TitanMove.PASS);
            angle = Math.atan2(getZ() - home().getZ() - 0.5, getX() - home().getX() - 0.5);
            if (combo > 0 && prey != null) {
                // Pega la vuelta y se tira otra vez, casi sin avisar.
                combo--;
                warned = 0;
                post = sees(position().add(0.0, 2.0, 0.0), prey.getEyePosition()) ? position() : post(prey);
                act(Act.AIM);
            } else {
                act(Act.CIRCLE);
            }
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

    private void approach() {
        // Llega por arriba, para no atravesar el tronco.
        Vec3 over = post.add(flat(post.subtract(middle())).normalize().scale(4.0)).add(0.0, 7.0, 0.0);
        double left = position().distanceTo(post);
        fly(stateTicks < 160 && flat(post.subtract(position())).length() > 6.0 ? over : post, left < 6.0 ? 0.5 : 0.95, 0.18);
        if (left < 0.6 || stateTicks > 260) {
            setPos(post);
            speed = Vec3.ZERO;
            face(across());
            restHealth = getHealth();
            sound(ModSounds.titan("titan_meganeura.perch"), 3.0F, 1.0F);
            warned = 0;
            taken = 0;
            act(Act.REST);
        }
    }

    /** Posada mira de costado al tronco: así las alas no lo atraviesan tanto. */
    private float across() {
        return yawTo(middle()) + 90.0F;
    }

    /** Descansa poco. Al que se arrima lo saca volando o le da una descarga, y a los tres golpes cambia de rama. */
    private void rest(List<Player> fighters) {
        boolean close = fighters.stream().anyMatch(player -> player.distanceTo(this) < 8.0);
        if (taken >= 3) {
            hop();
        } else if (warned + stateTicks >= TitanConfig.SKY_REST.get()) {
            sound(ModSounds.titan("titan_meganeura.flap"), 4.0F, 0.95F + random.nextFloat() * 0.1F);
            act(Act.RISE);
        } else if (close && warned == 0 && stateTicks > 30) {
            warned = stateTicks;
            List<Player> near = fighters.stream().filter(player -> player.distanceTo(this) < 9.0).toList();
            if (random.nextBoolean()) {
                begin(TitanMove.FLAP, near);
                act(Act.GUST, TitanConfig.SKY_FLAP_WARNING.get());
            } else {
                begin(TitanMove.DISCHARGE, near);
                act(Act.DISCHARGE, TitanConfig.SKY_DISCHARGE_WARNING.get());
            }
        }
    }

    private void hop() {
        warned = 0;
        taken = 0;
        sound(ModSounds.titan("titan_meganeura.flap"), 4.0F, 0.95F + random.nextFloat() * 0.1F);
        if (hops++ < 2 && prey != null) {
            settleOn(6.0, BlockPos.containing(post));
        } else {
            act(Act.RISE);
        }
    }

    /** Levanta las alas bien alto y las baja de golpe: el que está cerca sale volando. */
    private void gust(List<Player> fighters) {
        int warning = span();
        if (stateTicks == 1) {
            sound(ModSounds.titan("titan_meganeura.gust_warn"), 4.0F, Mth.clamp(18.0F / warning, 0.9F, 1.6F));
        }
        if (stateTicks == warning) {
            sound(ModSounds.titan("titan_meganeura.gust"), 4.0F, 1.0F);
            sparkle(ParticleTypes.SWEEP_ATTACK, position().add(0.0, 1.5, 0.0), 12, 3.5, 0.0);
            for (Player player : fighters) {
                Vec3 way = flat(player.position().subtract(position()));
                if (way.length() < 7.0 && Math.abs(player.getY() - getY()) < 4.0 && !player.isShiftKeyDown()) {
                    strike(TitanMove.FLAP, player, TitanConfig.SKY_DAMAGE.get() * 0.7, (way.length() < 0.1 ? heading(getYRot()) : way.normalize()).scale(1.7).add(0.0, 0.7, 0.0));
                }
            }
        } else if (stateTicks > warning && stateTicks < warning + 8) {
            sparkle(ParticleTypes.CLOUD, position().add(0.0, 1.0, 0.0), 12, 1.0, 0.5);
            for (Player player : fighters) {
                Vec3 way = flat(player.position().subtract(position()));
                if (way.length() < 9.0 && Math.abs(player.getY() - getY()) < 5.0) {
                    blow(player, way.length() < 0.1 ? heading(getYRot()) : way.normalize(), TitanConfig.SKY_WIND.get() * 0.4);
                }
            }
        } else if (stateTicks > warning + 14) {
            finish(TitanMove.FLAP);
            hop();
        }
    }

    /** Se le eriza todo, chisporrotea y se descarga alrededor. No alcanza a los que se fueron. */
    private void discharge(List<Player> fighters) {
        int warning = span();
        double reach = TitanConfig.SKY_DISCHARGE_REACH.get();
        if (stateTicks == 1) {
            sound(ModSounds.titan("titan_meganeura.discharge_warn"), 4.0F, Mth.clamp(20.0F / warning, 0.9F, 1.6F));
        }
        if (stateTicks < warning) {
            sparkle(ParticleTypes.ELECTRIC_SPARK, position().add(0.0, 2.0, 0.0), 3 + stateTicks, 1.8, 0.05);
        } else if (stateTicks == warning) {
            shockAround(fighters, reach);
        } else if (stateTicks >= warning + 10) {
            finish(TitanMove.DISCHARGE);
            hop();
        }
    }

    private void shockAround(List<Player> fighters, double reach) {
        sound(ModSounds.titan("titan_meganeura.discharge"), 4.0F, 1.0F);
        for (int i = 0; i < 40; i++) {
            double way = i * Math.PI / 20.0;
            show(ParticleTypes.ELECTRIC_SPARK, position().add(Math.cos(way) * reach, 1.0, Math.sin(way) * reach), 2, 0.3, 0.2);
        }
        for (Player player : fighters) {
            Vec3 way = player.position().subtract(position());
            if (flat(way).length() < reach && Math.abs(way.y) < 5.0) {
                strike(TitanMove.DISCHARGE, player, TitanConfig.SKY_DAMAGE.get(), flat(way).normalize().scale(0.7).add(0.0, 0.4, 0.0));
            }
        }
    }

    // --- la tormenta ---

    private BlockPos nearestTip() {
        return arena().points(TitanArena.TIP).stream().min(Comparator.comparingDouble(pos -> prey.distanceToSqr(Vec3.atCenterOf(pos)))).orElse(null);
    }

    /** En la segunda fase, cada tanto se enciende la punta más cercana. Al que está ahí con la quitina completa, el rayo lo carga; a cualquier otro, lo mata. */
    private void storm(List<Player> fighters) {
        boolean busy = act() == Act.SUMMON || act() == Act.TEMPEST || act() == Act.SHOCK || act() == Act.FALL || act() == Act.STUNNED;
        if (seen == 2 && fuse < 0 && !busy && prey != null && !prey.hasEffect(ModEffects.CHARGED) && --calm <= 0) {
            tip = nearestTip();
            fuse = TitanConfig.SKY_STORM.get();
            begin(TitanMove.BOLT, List.of());
        }
        if (fuse < 0 || tip == null) {
            return;
        }
        Vec3 spot = Vec3.atBottomCenterOf(tip);
        double reach = TitanConfig.SKY_BOLT_REACH.get();
        int total = TitanConfig.SKY_STORM.get();
        if (fuse-- > 0) {
            float hurry = 1.0F - (float) fuse / total;
            glow(spot, hurry);
            double turn = fuse * 0.9;
            show(LIGHT, spot.add(Math.cos(turn) * reach, 0.2, Math.sin(turn) * reach), 1, 0.05, 0.0);
            if (fuse % Math.max(3, fuse / 5) == 0) {
                level().playSound(null, spot.x, spot.y, spot.z, ModSounds.titan("titan_meganeura.tip"), getSoundSource(), 4.0F, 0.75F + hurry * 0.85F);
            }
            // Los que están cerca se tienen que correr, o estar preparados.
            begin(TitanMove.BOLT, fighters.stream().filter(player -> player.position().distanceTo(spot) < reach + 1.5).toList());
            return;
        }
        fuse = -1;
        calm = 70;
        bolt(spot);
        level().playSound(null, spot.x, spot.y, spot.z, ModSounds.titan("titan_meganeura.bolt"), getSoundSource(), 5.0F, 1.0F);
        for (Player player : fighters) {
            if (player.position().distanceTo(spot) < reach) {
                if (SetArmorItem.wears(player, ModArmor.CHITIN)) {
                    player.addEffect(new MobEffectInstance(ModEffects.CHARGED, TitanConfig.SKY_CHARGED.get(), 0, false, false, false));
                    level().playSound(null, spot.x, spot.y, spot.z, ModSounds.titan("titan_meganeura.charged"), getSoundSource(), 3.0F, 1.0F);
                } else {
                    landed(TitanMove.BOLT, player);
                    player.hurt(damageSources().lightningBolt(), TitanConfig.SKY_BOLT.get().floatValue());
                }
            }
        }
        finish(TitanMove.BOLT);
        if (!busy && position().distanceTo(spot) < TitanConfig.SKY_LURE.get()) {
            // A ella el rayo no la lastima: la carga.
            fury = TitanConfig.SKY_FURY.get();
            sound(ModSounds.titan("titan_meganeura.charged"), 5.0F, 0.8F);
        }
        tip = null;
    }

    /** Una columna de luz, para verla desde cualquier plataforma. */
    private void glow(Vec3 spot, float hurry) {
        show(ParticleTypes.ELECTRIC_SPARK, spot.add(0.0, 0.5, 0.0), 4 + (int) (hurry * 16.0F), 0.6, 0.12);
        for (int i = 0; i < 5; i++) {
            show(LIGHT, spot.add(0.0, 0.5 + random.nextDouble() * (3.0 + hurry * 9.0), 0.0), 1, 0.12, 0.0);
        }
    }

    /** De mentira para el mundo: no prende fuego. Lo que lastima va aparte. */
    private void bolt(Vec3 spot) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level());
        bolt.moveTo(spot);
        bolt.setVisualOnly(true);
        level().addFreshEntity(bolt);
    }

    // --- los rayos que persiguen ---

    /** Vuela alto y rápido, y le tira chispazos a donde está parado: quieto no se puede quedar. */
    private void pursue() {
        orbit(20.0, TitanConfig.SKY_SPEED.get() * 1.3 * wings(), prey == null ? 30.0 : prey.getY() - home().getY() + 13.0);
        if (prey != null && stateTicks > 10 && stateTicks < span() - 14 && stateTicks % 9 == 0) {
            sparks.add(new Spark(prey.position()));
            sound(ModSounds.titan("titan_meganeura.chase"), 4.0F, 0.95F + random.nextFloat() * 0.1F);
        }
        if (stateTicks >= span()) {
            finish(TitanMove.CHASER);
            act(Act.CIRCLE);
        }
    }

    private void chase(List<Player> fighters) {
        for (Spark spark : List.copyOf(sparks)) {
            if (spark.fuse-- > 0) {
                double turn = spark.fuse * 0.8;
                for (int i = 0; i < 3; i++) {
                    show(ParticleTypes.ELECTRIC_SPARK, spark.spot.add(Math.cos(turn + i * 2.1) * 2.0, 0.2, Math.sin(turn + i * 2.1) * 2.0), 2, 0.1, 0.02);
                }
                continue;
            }
            sparks.remove(spark);
            for (int i = 0; i < 16; i++) {
                show(LIGHT, spark.spot.add(random.nextGaussian() * 0.2, i * 0.8, random.nextGaussian() * 0.2), 1, 0.1, 0.0);
            }
            show(ParticleTypes.ELECTRIC_SPARK, spark.spot.add(0.0, 0.3, 0.0), 30, 1.0, 0.4);
            level().playSound(null, spark.spot.x, spark.spot.y, spark.spot.z, ModSounds.titan("titan_meganeura.spark"), getSoundSource(), 3.0F, 0.95F + random.nextFloat() * 0.1F);
            for (Player player : fighters) {
                if (player.position().distanceTo(spark.spot) < 2.2) {
                    // Es de ella, no del cielo: la quitina no lo para.
                    strike(TitanMove.CHASER, player, TitanConfig.SKY_DAMAGE.get() * 0.8, new Vec3(0.0, 0.3, 0.0));
                }
            }
        }
    }

    // --- la tempestad: no se esquiva, hay que meterse en un hueco ---

    /** Sube arriba de todo y junta la tormenta: se encienden todas las puntas a la vez. */
    private void gather(List<Player> fighters) {
        if (stateTicks == 1) {
            begin(TitanMove.TEMPEST, fighters);
            // Se va a ochenta bloques de alto: desde ahí no se oiría, así que cada uno lo escucha al lado.
            for (Player player : fighters) {
                player.playNotifySound(ModSounds.titan("titan_meganeura.tempest_warn"), getSoundSource(), 1.0F, Mth.clamp(84.0F / span(), 0.8F, 1.4F));
            }
        }
        fly(middle().add(0.0, 80.0, 0.0), 1.1, 0.12);
        float k = (float) stateTicks / span();
        for (BlockPos pos : arena().points(TitanArena.TIP)) {
            if (tickCount % 2 == 0) {
                glow(Vec3.atBottomCenterOf(pos), k);
            }
        }
        if (stateTicks >= span()) {
            act(Act.TEMPEST, TitanConfig.SKY_TEMPEST.get());
        }
    }

    private void tempest(List<Player> fighters) {
        fly(middle().add(0.0, 80.0, 0.0), 0.5, 0.2);
        if (stateTicks % 14 == 1) {
            List<BlockPos> tips = arena().points(TitanArena.TIP);
            for (int i = 0; i < 2 && !tips.isEmpty(); i++) {
                bolt(Vec3.atBottomCenterOf(tips.get(random.nextInt(tips.size()))));
            }
            for (Player player : fighters) {
                if (isSheltered(player)) {
                    continue;
                }
                bolt(player.position());
                level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.titan("titan_meganeura.spark"), getSoundSource(), 3.0F, 0.95F + random.nextFloat() * 0.1F);
                player.invulnerableTime = 0;
                strike(TitanMove.TEMPEST, player, TitanConfig.SKY_DAMAGE.get() * 0.9, new Vec3(0.0, 0.2, 0.0));
            }
        }
        if (stateTicks >= span()) {
            finish(TitanMove.TEMPEST);
            fury = TitanConfig.SKY_FURY.get() / 2;
            act(Act.CIRCLE);
        }
    }

    /** Adentro de un hueco: con techo de madera cerca, y paredes en tres de los cuatro lados. */
    public boolean isSheltered(Player player) {
        BlockPos pos = BlockPos.containing(player.position().add(0.0, 0.3, 0.0));
        boolean roof = false;
        for (int up = 1; up <= 4; up++) {
            roof |= level().getBlockState(pos.above(up)).blocksMotion();
        }
        int walls = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            for (int far = 1; far <= 3; far++) {
                if (level().getBlockState(pos.relative(side, far).above()).blocksMotion()) {
                    walls++;
                    break;
                }
            }
        }
        return roof && walls >= 3;
    }

    // --- cae ---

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
            sound(ModSounds.titan("titan_meganeura.crash"), 4.0F, 1.0F);
            sparkle(ParticleTypes.CLOUD, position(), 30, 3.0, 0.05);
            restHealth = getHealth();
            act(Act.STUNNED);
        }
    }

    private void stunned(List<Player> fighters) {
        if (stateTicks % 4 == 0) {
            sparkle(ParticleTypes.ELECTRIC_SPARK, position().add(0.0, 2.0, 0.0), 6, 1.6, 0.1);
        }
        if (stateTicks % 16 == 0) {
            // Se la tiene que poder encontrar de lejos.
            show(ParticleTypes.END_ROD, position().add(0.0, 4.0, 0.0), 12, 0.6, 0.08);
            sound(ModSounds.titan("titan_meganeura.stunned"), 3.0F, 0.95F + random.nextFloat() * 0.1F);
        }
        if (stateTicks >= TitanConfig.SKY_STUN.get()) {
            // Al que se quedó, un chispazo antes de irse.
            List<Player> near = fighters.stream().filter(player -> player.distanceTo(this) < 7.0).toList();
            if (near.isEmpty()) {
                act(Act.RISE);
            } else {
                hops = 9;
                begin(TitanMove.DISCHARGE, near);
                act(Act.DISCHARGE, 12);
            }
        }
    }

    // --- por el aire ---

    /** Lo lleva para arriba, sobre un colchón de ramas, y lo suelta. */
    private void carry() {
        if (!(getFirstPassenger() instanceof Player victim) || !victim.isAlive()) {
            free(false);
            drop(TitanMove.CARRY);
            act(Act.CIRCLE);
            return;
        }
        BlockPos mat = arena().points(TitanArena.BRANCH).stream().min(Comparator.comparingDouble(pos -> flat(Vec3.atCenterOf(pos).subtract(position())).lengthSqr())).orElse(home());
        fly(Vec3.atBottomCenterOf(mat).add(0.0, 32.0, 0.0), 0.75, 0.1);
        if (stateTicks > SEIZED && HookItem.isGripping(victim)) {
            finish(TitanMove.CARRY);
            mount(victim);
            return;
        }
        if (stateTicks >= LIFTED && flat(Vec3.atCenterOf(mat).subtract(position())).length() < 2.5 || stateTicks > 200 || struggle >= 3) {
            if (struggle < 3) {
                // Lo soltó desde bien arriba: lo que venga es por esto.
                landed(TitanMove.CARRY, victim);
            }
            finish(TitanMove.CARRY);
            free(false);
            sound(ModSounds.titan("titan_meganeura.flap"), 4.0F, 0.95F + random.nextFloat() * 0.1F);
            speed = heading(getYRot()).scale(0.5);
            angle = Math.atan2(getZ() - home().getZ() - 0.5, getX() - home().getX() - 0.5);
            act(Act.CIRCLE);
        }
    }

    /** Si en este momento se le puede clavar el gancho. */
    public boolean canBeHooked() {
        return isAlive() && phase() == 3 && getPassengers().isEmpty() && (act() == Act.CIRCLE || act() == Act.AIM || act() == Act.DASH || act() == Act.CHASER || act() == Act.SWERVE);
    }

    /** Alguien se le sube al lomo. */
    public void mount(Player player) {
        if (player.getVehicle() != this && !player.startRiding(this, true)) {
            return;
        }
        letGo = true;
        player.resetFallDistance();
        // Cada vez que se le suben, menos paciencia: se saltea lo que ya no le funcionó.
        bucks = rides++ == 0 ? 1 : 2;
        combo = 0;
        drop(TitanMove.PASS);
        finish(TitanMove.CHASER);
        discover();
        sound(ModSounds.titan("titan_meganeura.hurt"), 4.0F, 0.9F);
        angle = Math.atan2(getZ() - home().getZ() - 0.5, getX() - home().getX() - 0.5);
        act(Act.RIDDEN);
    }

    /** Cuánto se sacude el que va arriba, de 0 a 1: el corcoveo se siente en la vista antes de que llegue. */
    public float shaking(float partialTick) {
        float time = stateTime(partialTick);
        return switch (act()) {
            case BUCK -> time < GRIP_WARNING ? 0.1F + 0.3F * time / GRIP_WARNING : 1.0F;
            case SHED -> 0.3F * Mth.clamp(time / span(), 0.0F, 1.0F);
            default -> 0.0F;
        };
    }

    private void ridden() {
        if (getPassengers().isEmpty()) {
            recover();
            return;
        }
        // Por afuera de las ramas, para no llevarse puesto al jinete.
        orbit(35.0, TitanConfig.SKY_SPEED.get(), 40.0);
        if (stateTicks >= Math.max(14, hurried(TitanConfig.SKY_CALM.get()) - 6 * Math.min(3, rides)) + (bucks * 5 + tickCount / 50) % 9) {
            List<Player> riders = riders();
            if (bucks >= 3) {
                // Ya probó todo: se descarga entera. Hay que tirarse.
                begin(TitanMove.DISCHARGE, riders);
                act(Act.SHED, TitanConfig.SKY_DISCHARGE_WARNING.get() + 6);
            } else {
                sound(ModSounds.titan("titan_meganeura.buck_warn"), 6.0F, 1.0F);
                begin(TitanMove.BUCK, riders);
                bucks++;
                act(Act.BUCK);
            }
        }
    }

    private List<Player> riders() {
        return getPassengers().stream().filter(Player.class::isInstance).map(Player.class::cast).toList();
    }

    /** Corcovea: el que no está agarrado del gancho sale volando. A veces, dos veces seguidas. */
    private void buck() {
        if (getPassengers().isEmpty()) {
            drop(TitanMove.BUCK);
            recover();
            return;
        }
        orbit(35.0, TitanConfig.SKY_SPEED.get() * 0.6, 40.0);
        if (stateTicks < GRIP_WARNING) {
            return;
        }
        if (stateTicks % 5 == 0) {
            sound(ModSounds.titan("titan_meganeura.flap"), 4.0F, 1.2F);
        }
        Player thrown = null;
        for (Player rider : riders()) {
            if (!HookItem.isGripping(rider)) {
                landed(TitanMove.BUCK, rider);
                throwOff(rider);
                thrown = rider;
            }
        }
        if (thrown != null && getPassengers().isEmpty()) {
            finish(TitanMove.BUCK);
            hunt(thrown);
            return;
        }
        if (stateTicks >= GRIP_WARNING + GRIP) {
            finish(TitanMove.BUCK);
            if (bucks == 2 && !getPassengers().isEmpty()) {
                bucks++;
                begin(TitanMove.BUCK, riders());
                sound(ModSounds.titan("titan_meganeura.buck_warn"), 6.0F, 1.1F);
                act(Act.BUCK);
            } else {
                act(Act.RIDDEN);
            }
        }
    }

    private void throwOff(Player rider) {
        rider.stopRiding();
        rider.setDeltaMovement(middle().subtract(position()).multiply(1.0, 0.0, 1.0).normalize().scale(0.7).add(0.0, 0.7, 0.0));
        rider.hurtMarked = true;
    }

    /** Se descarga con el jinete arriba. */
    private void shed() {
        orbit(35.0, TitanConfig.SKY_SPEED.get(), 40.0);
        if (stateTicks < span()) {
            sparkle(ParticleTypes.ELECTRIC_SPARK, position().add(0.0, 3.0, 0.0), 3 + stateTicks, 1.8, 0.05);
            if (stateTicks == 1) {
                sound(ModSounds.titan("titan_meganeura.discharge_warn"), 4.0F, Mth.clamp(20.0F / span(), 0.7F, 1.6F));
            }
            return;
        }
        for (Player rider : riders()) {
            strike(TitanMove.DISCHARGE, rider, TitanConfig.SKY_DAMAGE.get() * 1.2, Vec3.ZERO);
            throwOff(rider);
        }
        shockAround(List.of(), 5.0);
        finish(TitanMove.DISCHARGE);
        recover();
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
        } else if (act() == Act.REST || act() == Act.GUST) {
            taken++;
            if (seen == 1) {
                discover();
            }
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

    // --- el que lleva ---

    @Override
    protected void positionRider(Entity rider, MoveFunction move) {
        Vec3 way = heading(yBodyRot);
        Vec3 spot = act() == Act.CARRY ? position().add(way.scale(0.9)).add(0.0, -0.6, 0.0) : position().add(way.scale(0.1)).add(0.0, 3.3, 0.0);
        double spin = act() == Act.BUCK && level().isClientSide ? stateTicks - 2 * GRIP_WARNING - GRIP : 0.0;
        if (spin > 0.0) {
            // En la vuelta entera, el jinete gira con ella.
            double turned = Mth.clamp((spin / GRIP - 0.1) / 0.75, 0.0, 1.0);
            double roll = Math.PI * 2.0 * turned * turned * (3.0 - 2.0 * turned);
            spot = spot.add(new Vec3(way.z, 0.0, -way.x).scale(0.8 * Math.sin(roll))).add(0.0, 0.8 * (Math.cos(roll) - 1.0), 0.0);
        }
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
            case CIRCLE, DASH, CARRY, RIDDEN, APPROACH, RISE, LEAVE, AIM, CHASER, SWERVE, SHED, SUMMON -> true;
            default -> false;
        };
        float spin = Mth.wrapDegrees(yBodyRot - yBodyRotO);
        double rise = getY() - yo;
        // En el volantazo ya se vuelca la animación.
        bank += ((flying && act != Act.SWERVE ? Mth.clamp(spin * 0.12F, -0.7F, 0.7F) : 0.0F) - bank) * 0.2F;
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
            case GUST -> TitanClip.once("gust", TitanClip.hit(t, span(), 16.0), 3);
            case DISCHARGE -> t < span() ? TitanClip.once("charge_up", t * 20.0 / span(), 3) : TitanClip.once("discharge", t - span(), 0);
            // Lo mismo que posada: si el jinete ve las alas juntas, tiene que tirarse.
            case SHED -> TitanClip.once("charge_up", t * 20.0 / span(), 3);
            case SWERVE -> TitanClip.once("swerve", TitanClip.hit(t, span(), 10.0), 3);
            case CHASER -> TitanClip.loop("chase", 1.0, 5);
            case SUMMON -> TitanClip.once("summon", t * 84.0 / span(), 6);
            // Un sacudón por cada tanda de rayos.
            case TEMPEST -> TitanClip.beat("tempest", Math.floorMod(t - 1, 14) * 20.0 / 14.0, 3);
            case SHOCK -> TitanClip.once("shocked", t * 20.0 / SHOCKED, 0);
            case FALL -> TitanClip.loop("fall", 1.0, 3);
            case STUNNED -> TitanClip.loop("stunned", 1.0, 3);
            case BUCK -> {
                // Si corcovea dos veces seguidas, acá el reloj sigue de largo.
                int again = t - GRIP_WARNING - GRIP;
                int warned = again < 0 ? t : again;
                yield warned < GRIP_WARNING ? TitanClip.once("buck_warn", warned * 22.0 / GRIP_WARNING, 3) : again < 0 ? TitanClip.loop("buck", 1.0, 2) : TitanClip.once("buck_roll", (warned - GRIP_WARNING) * 20.0 / GRIP, 1);
            }
            case CIRCLE -> t < 10 && before() == Act.SHED.ordinal() ? TitanClip.once("discharge", t, 0) : TitanClip.loop("fly");
            default -> TitanClip.loop("fly");
        };
    }

    private static boolean isPerched(int state) {
        return state == Act.SLEEP.ordinal() || state == Act.ROAR.ordinal() || state == Act.REST.ordinal() || state == Act.GUST.ordinal() || state == Act.DISCHARGE.ordinal() || state == Act.STUNNED.ordinal();
    }

    /** El abdomen, mientras se le puede pegar. */
    @Override
    public float exposedGlow(float partialTick) {
        if (!isDeadOrDying() && (act() == Act.DISCHARGE || act() == Act.SHED) && stateTicks < span()) {
            // Titila cada vez más rápido.
            float full = stateTime(partialTick) / span();
            return Mth.sin(Mth.TWO_PI * full * (1.5F + 5.0F * full)) > 0.0F ? 0.5F + 0.5F * full : 0.05F;
        }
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
            case GUST -> Mth.clamp(time / span(), 0.0F, 1.0F) * (time < span() + 4 ? 1.0F : 0.0F);
            case DISCHARGE, SHED, SUMMON -> Mth.clamp(time / span(), 0.0F, 1.0F) * (0.6F + 0.4F * Mth.sin(time * 2.3F));
            case TEMPEST, CHASER -> 0.6F + 0.4F * Mth.sin(time * 3.1F);
            case BUCK -> Mth.clamp(time / GRIP_WARNING, 0.0F, 1.0F);
            case CIRCLE -> sign == WARY ? 0.65F + 0.35F * Mth.sin(time * 1.3F) : 0.0F;
            default -> 0.0F;
        };
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.titan("titan_meganeura.hurt");
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.titan("titan_meganeura.death");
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
        tag.putIntArray("Count", new int[] {lastTempest, combo, taken, hops, fury, calm, owed, rides});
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
        int[] counts = tag.getIntArray("Count");
        if (counts.length >= 6) {
            lastTempest = counts[0];
            combo = counts[1];
            taken = counts[2];
            hops = counts[3];
            fury = counts[4];
            calm = counts[5];
            owed = counts.length > 7 ? counts[6] : 0;
            rides = counts.length > 7 ? counts[7] : 0;
        }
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
        if (act() == Act.CARRY || act() == Act.RIDDEN || act() == Act.BUCK || act() == Act.DASH || act() == Act.SHED) {
            act(Act.CIRCLE);
        }
    }
}
