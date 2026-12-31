package io.github.yol17.finalera.titan;

import io.github.yol17.finalera.item.HookItem;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModFluids;
import io.github.yol17.finalera.registry.ModItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidType;

/**
 * El anfibio de la laguna de barro. Hundido no se lo lastima: hay que sacarlo. Primero sale por carne; después desconfía y agarra; al final no sale
 * más, y solo lo echa el gas que revienta en el barro.
 */
public class TitanPholiderpeton extends Titan {
    /** El orden se guarda en los mundos: sumar siempre al final. */
    public enum Act { SLEEP, ROAR, LURK, WARN, LUNGE, SINK, COME, SNIFF, EAT, CHASE, BITE, SWEEP, RETURN, DRAG, BLOWN, BEACHED, LEAVE }

    public static final String[] CRUST_BONES = {"f1", "body", "b1", "b2", "b3"};
    private static final double[] ALONG = {7.2, 4.6, 2.2, -0.2, -2.8, -5.8};
    /** De dónde nace la parte que se dobla. */
    private static final double HIPS = 2.7;
    private static final double MOUTH = 8.6;
    /** Hundido hasta los ojos. */
    private static final double DRAFT = 2.2;
    private static final int LUNGE_TICKS = 11;
    private static final double LUNGE_SPEED = 0.75;
    private static final int FLIGHT = 24;
    /** Lo que tarda en volver a esconderse, y cada cuánto lastima al que tiene agarrado. */
    private static final int SINKING = 30;
    private static final int HOLD = 30;
    /** En qué tick de su animación cierra la boca, y lo que le queda después. */
    private static final int SNAP = 14;
    private static final int SIDES = 64;

    private Player prey;
    private int seen = 1;
    /** Ticks hasta que vuelva a morder, y hasta que vuelva a tener hambre. */
    private int biteRest;
    private int fullness;
    private int ashore;
    private int struggle;
    private boolean letGo;
    private double flood;
    private Vec3 from = Vec3.ZERO;
    private Vec3 to = Vec3.ZERO;
    private ItemEntity meat;
    /** Hasta dónde llega el barro para cada lado: sin crecer y crecido. */
    private double[] shore;
    private double[] edge;
    private float roll;
    private float rollBefore;

    public TitanPholiderpeton(EntityType<? extends TitanPholiderpeton> type, Level level) {
        super(type, level, 0.0875);
    }

    // --- quién es ---

    @Override
    public TitanKind kind() {
        return TitanKind.PHOLIDERPETON;
    }

    @Override
    protected int allCrusts() {
        return CRUST_BONES.length;
    }

    /** Sus costras no protegen: se le caen a medida que pierde vida. */
    @Override
    protected int barCrusts() {
        return 0;
    }

    @Override
    protected double baseHealth() {
        return TitanConfig.MUD_HEALTH.get();
    }

    @Override
    public int phase() {
        float left = getHealth() / getMaxHealth();
        return left > 0.667F ? 1 : left > 0.334F ? 2 : 3;
    }

    @Override
    protected List<ItemStack> rewards() {
        return List.of(new ItemStack(ModItems.PHOLIDERPETON_HIDE.get(), 5));
    }

    public Act act() {
        return Act.values()[Mth.clamp(state(), 0, Act.values().length - 1)];
    }

    public void act(Act act) {
        setState(act.ordinal());
    }

    @Override
    public boolean isAsleep() {
        return act() == Act.SLEEP;
    }

    @Override
    public boolean isBuried() {
        return false;
    }

    /** Se mueve por su cuenta, nadando o reptando: la caja de choque no cuenta. */
    @Override
    protected boolean isAdrift() {
        return !isDeadOrDying();
    }

    @Override
    protected boolean isExposed(TitanPart part) {
        return switch (act()) {
            case EAT, CHASE, BITE, SWEEP, BEACHED -> true;
            case COME, RETURN -> !isMud(getX(), getZ());
            case DRAG -> part.index <= 1;
            default -> false;
        };
    }

    @Override
    protected String bounceHint() {
        return "message.finalera.titan_bounce_mud";
    }

    @Override
    protected void provoke() {
        act(Act.ROAR);
    }

    @Override
    protected void restore() {
        free(false);
        setCrustMask((1 << allCrusts()) - 1);
        act(Act.SLEEP);
        prey = null;
        meat = null;
        seen = 1;
        biteRest = 0;
        fullness = 0;
        flood = 0.0;
        shore = null;
        setDeltaMovement(Vec3.ZERO);
        setPos(home().getX() + 0.5, home().getY() - DRAFT, home().getZ() + 0.5);
    }

    @Override
    protected void retreat() {
        free(false);
        act(Act.LEAVE);
    }

    @Override
    public void skipTo(int phase) {
        free(false);
        setHealth(getMaxHealth() * (phase <= 1 ? 1.0F : phase == 2 ? 0.66F : 0.33F));
        seen = phase;
        fullness = 0;
        act(isMud(getX(), getZ()) ? Act.ROAR : Act.RETURN);
    }

    /** La laguna está crecida. */
    @Override
    public boolean floods() {
        return isAlive() && !isAsleep() && act() != Act.LEAVE && seen >= 2;
    }

    // --- la pelea ---

    @Override
    protected void fight(List<Player> fighters) {
        setDeltaMovement(Vec3.ZERO);
        measure();
        biteRest--;
        fullness--;
        setCrustMask((1 << Mth.ceil(allCrusts() * getHealth() / getMaxHealth())) - 1);
        if (prey != null && !fighters.contains(prey)) {
            prey = null;
        }
        if (prey == null || act() == Act.LURK && stateTicks % 60 == 0) {
            prey = nearest(fighters);
        }
        if (floods() && tickCount % 10 == 0) {
            rise();
        }
        // Al cambiar de fase deja todo y se mete en el barro.
        if (phase() > seen && act() != Act.BLOWN) {
            seen = phase();
            free(true);
            sound(SoundEvents.RAVAGER_ROAR, 3.0F, 0.45F);
            fullness = 60;
            act(Act.RETURN);
            tell(fighters, seen == 2 ? "message.finalera.titan_mud_rises" : "message.finalera.titan_mud_stays");
        }
        switch (act()) {
            case SLEEP -> sleep(fighters);
            case ROAR -> roar();
            case LURK -> lurk();
            case WARN -> warn();
            case LUNGE -> lunge();
            case SINK -> sink();
            case COME -> come();
            case SNIFF -> sniff(fighters);
            case EAT -> eat(fighters);
            case CHASE -> chase();
            case BITE -> bite();
            case SWEEP -> sweep();
            case RETURN -> goBack();
            case DRAG -> drag();
            case BLOWN -> fly();
            case BEACHED -> beached();
            case LEAVE -> leave();
        }
    }

    private void sleep(List<Player> fighters) {
        settle(0.1);
        double near = TitanConfig.WAKE_DISTANCE.get() + 6.0;
        if (fighters.stream().anyMatch(player -> distanceToSqr(player) < near * near)) {
            act(Act.ROAR);
        }
    }

    private void roar() {
        settle(0.12, stateTicks < 50 ? 0.4 : DRAFT);
        if (prey != null) {
            turnTo(prey.position(), 3.0F);
        }
        if (stateTicks == 18) {
            sound(SoundEvents.RAVAGER_ROAR, 3.0F, 0.45F);
            sound(SoundEvents.FROG_LONG_JUMP, 3.0F, 0.3F);
        }
        if (stateTicks >= 66) {
            act(Act.LURK);
        }
    }

    /** Acecha: sigue al jugador por adentro del barro, con los ojos afuera. */
    private void lurk() {
        settle(0.08);
        if (seen < 3 && fullness <= 0 && stateTicks % 10 == 0) {
            meat = smell();
            if (meat != null) {
                act(Act.COME);
                return;
            }
        }
        if (prey == null) {
            return;
        }
        Vec3 way = flat(prey.position().subtract(center()));
        double far = way.length();
        double reach = Math.max(0.0, Math.min(limit(prey.position()), far) - MOUTH - 1.5);
        Vec3 goal = far < 0.1 ? center() : center().add(way.scale(reach / far));
        float off = turnTo(prey.position(), 3.0F);
        slide(goal, TitanConfig.MUD_SWIM.get());
        double distance = flat(prey.position().subtract(position())).length();
        if (stateTicks > 20 && biteRest <= 0 && off < 8.0F && distance < MOUTH + LUNGE_TICKS * LUNGE_SPEED + 0.5) {
            act(Act.WARN);
        }
    }

    /** La carne más cercana que esté en tierra, no muy lejos del barro. */
    private ItemEntity smell() {
        return level().getEntitiesOfClass(ItemEntity.class, new AABB(home()).inflate(radius(), 8.0, radius()), item -> item.isAlive() && item.getItem().is(ItemTags.MEAT)
                && !isMud(item.getX(), item.getZ()) && flat(item.position().subtract(center())).length() < Math.min(radius(), limit(item.position()) + 13.0))
                .stream().min(java.util.Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    /** El barro burbujea por donde va a morder. */
    private void warn() {
        settle(0.08);
        int total = TitanConfig.MUD_WARNING.get();
        if (prey != null && stateTicks < total - 9) {
            turnTo(prey.position(), 3.0F);
        }
        if (stateTicks == 1) {
            sound(SoundEvents.FROG_AMBIENT, 3.0F, 0.3F);
            sound(SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, 3.0F, 0.5F);
        }
        Vec3 way = heading(getYRot());
        for (double far = MOUTH - 2.0; far < MOUTH + LUNGE_TICKS * LUNGE_SPEED + 1.0; far += 0.8) {
            Vec3 spot = position().add(way.scale(far)).add(random.nextGaussian() * 0.8, 0.0, random.nextGaussian() * 0.8);
            double top = isMud(spot.x, spot.z) ? home().getY() : ground(spot.x, spot.z, home().getY());
            sparkle(stateTicks % 2 == 0 ? ParticleTypes.BUBBLE_POP : ParticleTypes.SPLASH, new Vec3(spot.x, top + 0.1, spot.z), 2, 0.4, 0.02);
            if (stateTicks % 3 == 0) {
                sparkle(ParticleTypes.CRIT, new Vec3(spot.x, top + 0.15, spot.z), 1, 0.5, 0.0);
            }
        }
        if (stateTicks >= total) {
            sound(SoundEvents.RAVAGER_ATTACK, 3.0F, 0.6F);
            sound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 3.0F, 0.5F);
            act(Act.LUNGE);
        }
    }

    private void lunge() {
        settle(0.35, 0.6);
        Vec3 next = position().add(heading(getYRot()).scale(LUNGE_SPEED));
        if (isMud(next.x, next.z)) {
            setPos(next.x, getY(), next.z);
        }
        sparkle(ParticleTypes.SPLASH, mouth(), 12, 1.0, 0.1);
        for (LivingEntity victim : victims(new AABB(mouth(), mouth()).inflate(1.7, 1.6, 1.7))) {
            if (seen >= 2 && victim instanceof Player player && grab(player)) {
                return;
            }
            strike(victim, TitanConfig.MUD_DAMAGE.get(), heading(getYRot()).scale(1.0).add(0.0, 0.4, 0.0));
            biteRest = TitanConfig.MUD_REST.get();
            act(Act.SINK);
            return;
        }
        if (stateTicks >= LUNGE_TICKS) {
            biteRest = TitanConfig.MUD_REST.get();
            act(Act.SINK);
        }
    }

    private void sink() {
        settle(0.1);
        slide(position().subtract(heading(getYRot()).scale(4.0)), 0.12);
        if (stateTicks >= SINKING) {
            act(Act.LURK);
        }
    }

    // --- por la carne ---

    private void come() {
        if (meat == null || !meat.isAlive() || stateTicks > 400) {
            act(Act.RETURN);
            return;
        }
        turnTo(meat.position(), 3.0F);
        double far = flat(meat.position().subtract(position())).length();
        if (far > MOUTH - 0.4) {
            crawl(0.13);
        } else if (far < MOUTH - 2.5) {
            crawl(-0.1);
        } else {
            settle(0.15);
            if (seen == 1) {
                act(Act.EAT);
            } else {
                act(Act.SNIFF);
            }
        }
        settle(0.15);
    }

    /** Aprendió: si hay alguien al lado de la carne, es una trampa. */
    private void sniff(List<Player> fighters) {
        settle(0.15);
        if (stateTicks == 6 || stateTicks == 22) {
            sound(SoundEvents.SNIFFER_SNIFFING, 2.5F, 0.5F);
        }
        if (stateTicks < 40) {
            return;
        }
        double trap = TitanConfig.MUD_SUSPICION.get();
        if (meat != null && meat.isAlive() && fighters.stream().noneMatch(player -> flat(player.position().subtract(meat.position())).length() < trap)) {
            act(Act.EAT);
            return;
        }
        fullness = 100;
        tell(fighters, "message.finalera.titan_mud_learned");
        sound(SoundEvents.FROG_TONGUE, 2.5F, 0.4F);
        act(Act.RETURN);
    }

    /** Termina de salir: arrastra todo el cuerpo a la orilla. */
    private void haul() {
        if (isMud(getX(), getZ())) {
            Vec3 way = flat(position().subtract(center()));
            Vec3 next = position().add((way.length() < 0.5 ? heading(getYRot()) : way.normalize()).scale(0.17));
            setPos(next.x, getY(), next.z);
        }
    }

    private void eat(List<Player> fighters) {
        settle(0.15);
        haul();
        if (stateTicks == 1) {
            tell(fighters, "message.finalera.titan_mud_out");
        }
        if (stateTicks % 8 == 0) {
            sound(SoundEvents.GENERIC_EAT, 2.5F, 0.5F);
        }
        if (stateTicks >= 40) {
            if (meat != null && meat.isAlive()) {
                ItemStack left = meat.getItem().copy();
                left.shrink(1);
                meat.setItem(left);
                if (left.isEmpty()) {
                    meat.discard();
                }
            }
            meat = null;
            fullness = TitanConfig.MUD_FULL.get();
            ashore = TitanConfig.MUD_ASHORE.get();
            act(Act.CHASE);
        }
    }

    /** En tierra es lento y pesado: muerde adelante y barre con la cola. */
    private void chase() {
        settle(0.15);
        haul();
        if (--ashore <= 0 || prey == null) {
            act(Act.RETURN);
            return;
        }
        float off = turnTo(prey.position(), 1.6F);
        double far = flat(prey.position().subtract(position())).length();
        if (stateTicks > 16 && off < 24.0F && flat(prey.position().subtract(mouth())).length() < 2.8) {
            act(Act.BITE);
        } else if (stateTicks > 30 && off > 40.0F && far < 7.5) {
            act(Act.SWEEP);
        } else if (far > 5.0) {
            crawl(TitanConfig.MUD_CRAWL.get());
        }
    }

    private void bite() {
        settle(0.15);
        ashore--;
        if (stateTicks == 1) {
            sound(SoundEvents.FROG_AMBIENT, 2.5F, 0.4F);
        }
        if (stateTicks < 18) {
            sparkle(ParticleTypes.CRIT, mouth(), 2, 0.9, 0.05);
        } else if (stateTicks == 18) {
            sound(SoundEvents.RAVAGER_ATTACK, 2.5F, 0.7F);
            for (LivingEntity victim : victims(new AABB(mouth(), mouth()).inflate(1.9, 1.6, 1.9))) {
                strike(victim, TitanConfig.MUD_DAMAGE.get(), heading(getYRot()).scale(0.9).add(0.0, 0.35, 0.0));
            }
        } else if (stateTicks >= 40) {
            act(Act.CHASE);
        }
    }

    private void sweep() {
        settle(0.15);
        ashore--;
        if (stateTicks == 1) {
            sound(SoundEvents.RAVAGER_STEP, 2.5F, 0.4F);
        }
        if (stateTicks < 20) {
            // Barre todo menos lo que tiene justo adelante.
            for (int i = 0; i < 6; i++) {
                float yaw = getYRot() + 180.0F + random.nextInt(270) - 135;
                Vec3 spot = position().add(heading(yaw).scale(7.0));
                sparkle(ParticleTypes.CRIT, new Vec3(spot.x, getY() + 0.3, spot.z), 1, 0.2, 0.0);
            }
        } else if (stateTicks == 20) {
            sound(SoundEvents.PLAYER_ATTACK_SWEEP, 3.0F, 0.4F);
            for (LivingEntity victim : victims(getBoundingBox().inflate(7.0, 1.0, 7.0))) {
                Vec3 way = flat(victim.position().subtract(position()));
                if (way.length() < 7.5 && way.normalize().dot(heading(getYRot())) < 0.72) {
                    strike(victim, TitanConfig.MUD_DAMAGE.get(), way.normalize().scale(1.1).add(0.0, 0.4, 0.0));
                }
            }
        } else if (stateTicks >= 38) {
            act(Act.CHASE);
        }
    }

    private void goBack() {
        settle(0.15);
        turnTo(center(), 6.0F);
        Vec3 way = flat(center().subtract(position()));
        if (way.length() > 0.5) {
            Vec3 next = position().add(way.normalize().scale(0.22));
            setPos(next.x, getY(), next.z);
        }
        if (isMud(getX(), getZ()) && way.length() < 7.0) {
            biteRest = 40;
            act(Act.LURK);
        }
    }

    // --- lo agarra ---

    private boolean grab(Player player) {
        letGo = false;
        if (!player.startRiding(this, true)) {
            return false;
        }
        player.hurt(damageSources().mobAttack(this), (float) (TitanConfig.MUD_DAMAGE.get() * 0.5));
        struggle = 0;
        player.displayClientMessage(Component.translatable("message.finalera.titan_mud_grab"), true);
        act(Act.DRAG);
        return true;
    }

    private void drag() {
        Entity victim = getFirstPassenger();
        if (victim == null || !victim.isAlive()) {
            free(false);
            biteRest = TitanConfig.MUD_REST.get();
            act(Act.SINK);
            return;
        }
        if (stateTicks > 4) {
            // Para atrás, hacia lo hondo.
            slide(center().subtract(heading(getYRot()).scale(MOUTH * 0.6)), 0.25);
            settle(0.14, 20.0);
        }
        if (stateTicks % HOLD == 0) {
            victim.hurt(damageSources().mobAttack(this), TitanConfig.MUD_DRAG_DAMAGE.get().floatValue());
            sound(SoundEvents.FROG_EAT, 2.0F, 0.5F);
        }
        if (victim instanceof Player player && stateTicks > 5 && HookItem.isHooked(player) || struggle >= TitanConfig.MUD_STRUGGLE.get() || stateTicks > 130) {
            free(true);
            sound(SoundEvents.RAVAGER_STUNNED, 2.5F, 0.7F);
            biteRest = TitanConfig.MUD_REST.get() * 2;
            act(Act.SINK);
        }
    }

    /** Lo suelta. Con "push", además, lo empuja para arriba. */
    @Override
    public void free(boolean push) {
        letGo = true;
        for (Entity victim : List.copyOf(getPassengers())) {
            victim.stopRiding();
            if (push) {
                victim.setDeltaMovement(0.0, 0.9, 0.0);
                victim.hurtMarked = true;
                victim.setAirSupply(victim.getMaxAirSupply());
            }
        }
    }

    /** Agachándose no se suelta. */
    @Override
    public boolean holds(Entity victim) {
        return !letGo && isAlive() && !isRemoved() && act() == Act.DRAG && victim.isAlive() && !victim.isRemoved();
    }

    @Override
    protected void onHurtBy(Player player) {
        if (act() == Act.DRAG) {
            struggle++;
        }
    }

    // --- el gas ---

    @Override
    public void onGas(Vec3 spot) {
        if (isAsleep() || !isAlive() || act() == Act.LEAVE || act() == Act.BLOWN || act() == Act.BEACHED) {
            return;
        }
        double near = 99.0;
        for (TitanPart part : parts) {
            near = Math.min(near, flat(part.position().subtract(spot)).length());
        }
        if (near > TitanConfig.MUD_GAS_REACH.get()) {
            return;
        }
        if (seen == 1) {
            sound(SoundEvents.FROG_HURT, 2.5F, 0.4F);
            fighters().forEach(player -> player.displayClientMessage(Component.translatable("message.finalera.titan_mud_deep"), true));
            return;
        }
        free(true);
        from = position();
        Vec3 way = flat(position().subtract(center()));
        if (way.length() < 2.0) {
            way = prey == null ? heading(getYRot()) : flat(prey.position().subtract(center()));
        }
        way = way.length() < 0.1 ? new Vec3(1.0, 0.0, 0.0) : way.normalize();
        // Boca abajo del todo afuera: la cola incluida.
        double far = Math.min(radius() - 2.0, limit(center().add(way)) + 7.0);
        Vec3 land = isMud(getX(), getZ()) ? center().add(way.scale(far)) : position();
        to = new Vec3(land.x, ground(land.x, land.z, home().getY()), land.z);
        // Cae de costado a la orilla, así queda entero en tierra.
        face(yawTo(center()) + 90.0F);
        sound(SoundEvents.GENERIC_EXPLODE.value(), 2.5F, 0.5F);
        sound(SoundEvents.RAVAGER_HURT, 3.0F, 0.5F);
        sparkle(ParticleTypes.EXPLOSION, position().add(0.0, 2.0, 0.0), 6, 2.5, 0.0);
        sparkle(ParticleTypes.SPLASH, position().add(0.0, 2.5, 0.0), 200, 3.0, 0.4);
        act(Act.BLOWN);
    }

    private void fly() {
        double t = Math.min(1.0, (double) stateTicks / FLIGHT);
        Vec3 spot = from.lerp(to, t);
        setPos(spot.x, spot.y + Math.sin(t * Math.PI) * 5.0, spot.z);
        if (t >= 1.0) {
            sound(SoundEvents.GENERIC_BIG_FALL, 3.0F, 0.4F);
            sparkle(ParticleTypes.CAMPFIRE_COSY_SMOKE, position(), 20, 3.0, 0.02);
            tell(fighters(), "message.finalera.titan_mud_beached");
            act(Act.BEACHED);
        }
    }

    private void beached() {
        settle(0.3);
        if (stateTicks % 12 == 0) {
            sound(SoundEvents.FROG_HURT, 2.0F, 0.4F);
        }
        if (stateTicks >= TitanConfig.MUD_BEACHED.get()) {
            act(Act.RETURN);
        }
    }

    private void leave() {
        Vec3 way = flat(center().subtract(position()));
        if (way.length() > 0.5) {
            Vec3 next = position().add(way.normalize().scale(0.35));
            setPos(next.x, getY(), next.z);
        }
        settle(0.15);
        if (way.length() < 1.0 || stateTicks > 200) {
            reset();
        }
    }

    private static void tell(List<Player> fighters, String key) {
        fighters.forEach(player -> player.displayClientMessage(Component.translatable(key), true));
    }

    // --- la laguna ---

    private Vec3 center() {
        return Vec3.atBottomCenterOf(home());
    }

    private static Vec3 flat(Vec3 way) {
        return new Vec3(way.x, 0.0, way.z);
    }

    private Vec3 mouth() {
        return position().add(heading(getYRot()).scale(MOUTH)).add(0.0, 1.2, 0.0);
    }

    private static boolean isMud(FluidState fluid) {
        return fluid.getFluidType() == ModFluids.MUD_TYPE.get() || fluid.is(FluidTags.WATER);
    }

    /** Si ahí la laguna llega. También vale agua, por si el lugar la tiene. */
    public boolean isMud(double x, double z) {
        return isMud(level().getFluidState(BlockPos.containing(x, home().getY() - 0.5, z)));
    }

    /** A qué altura va: hundido en el barro, o apoyado en el piso. */
    private void settle(double step) {
        settle(step, DRAFT);
    }

    private void settle(double step, double draft) {
        double wanted;
        if (isMud(getX(), getZ())) {
            BlockPos.MutableBlockPos pos = BlockPos.containing(getX(), home().getY() - 0.5, getZ()).mutable();
            while (isMud(level().getFluidState(pos)) && pos.getY() > home().getY() - 24) {
                pos.move(0, -1, 0);
            }
            // Donde el barro es playo se mete en el fondo blando: siempre asoma lo mismo.
            wanted = Math.max(Math.min(pos.getY() + 1.0, home().getY() - DRAFT), home().getY() - draft);
        } else {
            wanted = ground(getX(), getZ(), Math.max(getY(), home().getY() - 1.0));
        }
        setPos(getX(), Mth.approach((float) getY(), (float) wanted, (float) step), getZ());
    }

    /** Va hacia ahí sin salir del barro. */
    private void slide(Vec3 goal, double speed) {
        Vec3 way = flat(goal.subtract(position()));
        double far = way.length();
        if (far < 0.05) {
            return;
        }
        Vec3 next = position().add(way.scale(Math.min(speed, far) / far));
        if (isMud(next.x, next.z)) {
            setPos(next.x, getY(), next.z);
        }
    }

    /** Repta para adelante. Una pared lo frena: no la atraviesa. */
    private void crawl(double speed) {
        Vec3 next = position().add(heading(getYRot()).scale(speed));
        double floor = isMud(next.x, next.z) ? home().getY() : ground(next.x, next.z, Math.max(getY(), home().getY() - 1.0));
        if (level().noBlockCollision(null, new AABB(next.x - 1.0, floor + 1.2, next.z - 1.0, next.x + 1.0, floor + 2.4, next.z + 1.0))) {
            setPos(next.x, getY(), next.z);
        }
    }

    private static int side(Vec3 way) {
        return Math.floorMod((int) Math.round(Math.atan2(way.z, way.x) / (Math.PI * 2.0) * SIDES), SIDES);
    }

    /** Mide la laguna una vez, sin contar lo crecido: hasta dónde llega el barro y hasta dónde puede crecer, para cada lado. */
    private void measure() {
        if (shore != null) {
            return;
        }
        shore = new double[SIDES];
        edge = new double[SIDES];
        List<BlockPos> marks = arena().points(TitanArena.FLOOD);
        for (int i = 0; i < SIDES; i++) {
            double angle = i * Math.PI * 2.0 / SIDES;
            double far = 0.0;
            while (far < radius() && isLagoon(home().getX() + 0.5 + Math.cos(angle) * far, home().getZ() + 0.5 + Math.sin(angle) * far)) {
                far += 0.5;
            }
            shore[i] = far;
            edge[i] = marks.isEmpty() ? far : Math.max(far, between(marks, angle));
        }
    }

    private boolean isLagoon(double x, double z) {
        return isMud(x, z) && !level().getBlockState(BlockPos.containing(x, home().getY() - 0.5, z)).is(ModBlocks.FLOOD_MUD.get());
    }

    /** La distancia al borde marcado en esa dirección, entre las dos marcas más cercanas. */
    private double between(List<BlockPos> marks, double angle) {
        double left = 99.0;
        double right = 99.0;
        double a = 0.0;
        double b = 0.0;
        for (BlockPos mark : marks) {
            double x = mark.getX() - home().getX();
            double z = mark.getZ() - home().getZ();
            double far = Math.sqrt(x * x + z * z);
            double turn = Math.IEEEremainder(Math.atan2(z, x) - angle, Math.PI * 2.0);
            if (turn >= 0.0 && turn < right) {
                right = turn;
                b = far;
            }
            if (turn <= 0.0 && -turn < left) {
                left = -turn;
                a = far;
            }
        }
        return a == 0.0 ? b : b == 0.0 ? a : left + right < 1.0E-4 ? a : (a * right + b * left) / (left + right);
    }

    /** Hasta dónde llega hoy el barro para ese lado. */
    private double limit(Vec3 spot) {
        int side = side(spot.subtract(center()));
        return floods() ? Math.min(edge[side], shore[side] + flood) : shore[side];
    }

    /** Crece un poco: llena solo lugares vacíos, pegados al barro, sin pasar el borde marcado. */
    private void rise() {
        flood = Math.min(flood + TitanConfig.MUD_RISE.get() * 10.0, 64.0);
        int far = Mth.ceil(java.util.Arrays.stream(edge).max().orElse(0.0)) + 1;
        java.util.List<BlockPos> wet = new java.util.ArrayList<>();
        for (int dx = -far; dx <= far; dx++) {
            for (int dz = -far; dz <= far; dz++) {
                Vec3 way = new Vec3(dx, 0.0, dz);
                if (way.length() > Math.min(edge[side(way)], shore[side(way)] + flood)) {
                    continue;
                }
                BlockPos pos = home().offset(dx, -1, dz);
                if (level().isEmptyBlock(pos) && !level().getBlockState(pos.below()).getCollisionShape(level(), pos.below()).isEmpty() && touchesMud(pos)) {
                    wet.add(pos);
                }
            }
        }
        wet.forEach(pos -> level().setBlock(pos, ModBlocks.FLOOD_MUD.get().defaultBlockState(), 2));
        if (!wet.isEmpty() && tickCount % 20 == 0) {
            sound(SoundEvents.MUD_STEP, 3.0F, 0.4F);
        }
    }

    private boolean touchesMud(BlockPos pos) {
        return isMud(level().getFluidState(pos.north())) || isMud(level().getFluidState(pos.south())) || isMud(level().getFluidState(pos.east())) || isMud(level().getFluidState(pos.west()));
    }

    /** La grieta queda en la orilla, y no en el fondo. */
    @Override
    protected Vec3 riftSpot() {
        measure();
        Vec3 way = flat(position().subtract(center()));
        way = way.length() < 1.0 ? heading(getYRot()) : way.normalize();
        Vec3 spot = isMud(getX(), getZ()) ? center().add(way.scale(edge[side(way)] + 3.0)) : position();
        return new Vec3(spot.x, ground(spot.x, spot.z, home().getY()), spot.z);
    }

    // --- el que lleva en la boca ---

    @Override
    protected void positionRider(Entity rider, MoveFunction move) {
        Vec3 spot = position().add(heading(yBodyRot).scale(MOUTH - 0.4)).add(0.0, 0.5, 0.0);
        move.accept(rider, spot.x, spot.y, spot.z);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity rider) {
        return rider.position();
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    public boolean canBeRiddenUnderFluidType(FluidType type, Entity rider) {
        return true;
    }

    // --- el cuerpo ---

    @Override
    protected TitanPart[] createParts() {
        TitanPart[] made = new TitanPart[ALONG.length];
        for (int i = 0; i < made.length; i++) {
            made[i] = new TitanPart(this, i, 2.5F, 2.5F);
        }
        return made;
    }

    @Override
    protected void placeParts() {
        Vec3 way = heading(yBodyRot);
        parts[0].place(position().add(way.scale(ALONG[0])));
        parts[1].place(position().add(way.scale(ALONG[1])));
        Vec3 spot = position().add(way.scale(HIPS));
        float yaw = yBodyRot;
        int part = 2;
        double behind = 0.0;
        for (int link = 1; link <= 8 && part < parts.length; link++) {
            yaw += motion().bend(link, 1.0F);
            while (part < parts.length && (HIPS - ALONG[part] <= behind + 1.25 || link == 8)) {
                parts[part].place(spot.subtract(heading(yaw).scale(HIPS - ALONG[part] - behind)));
                part++;
            }
            spot = spot.subtract(heading(yaw).scale(1.25));
            behind += 1.25;
        }
    }

    // --- dibujo ---

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            return;
        }
        Act act = isDeadOrDying() ? Act.SLEEP : act();
        rollBefore = roll;
        roll = Mth.approach(roll, act == Act.BLOWN || act == Act.BEACHED ? 1.0F : 0.0F, 0.06F);
    }

    /** Cuánto está panza arriba, de 0 a 1. */
    public float roll(float partialTick) {
        return Mth.lerp(partialTick, rollBefore, roll);
    }

    @Override
    public TitanClip clip() {
        if (isDeadOrDying()) {
            return TitanClip.once("death", -1.0, 4);
        }
        int t = stateTicks;
        boolean moving = motion().pace() > 0.02;
        return switch (act()) {
            case SLEEP -> TitanClip.loop("lurk", 1.0, 8);
            case ROAR -> TitanClip.once("roar", t, 5);
            case LURK -> TitanClip.loop(moving ? "swim" : "lurk", 1.0, 5);
            case WARN -> TitanClip.once("lunge_warn", t * 30.0 / TitanConfig.MUD_WARNING.get(), 3);
            case LUNGE -> TitanClip.once("lunge", t * (double) SNAP / LUNGE_TICKS, 1);
            case SINK -> {
                // Primero termina lo que hacía: cerrar la boca, o soltar de dolor.
                if (t < SNAP && before() == Act.LUNGE.ordinal()) {
                    yield TitanClip.once("lunge", SNAP + t, 1);
                }
                if (t < SNAP && before() == Act.DRAG.ordinal()) {
                    yield TitanClip.once("release", t, 1);
                }
                yield TitanClip.once("submerge", Math.max(0, t - SNAP) * 20.0 / (SINKING - SNAP), 3);
            }
            case DRAG -> t < 7 ? TitanClip.once("grab", 5 + t, 1) : TitanClip.loop("drag", 24.0 / HOLD, 3);
            case SNIFF -> TitanClip.once("sniff", t, 4);
            case EAT -> TitanClip.once("eat", t * 48.0 / 40.0, 4);
            case BITE -> TitanClip.once("bite", TitanClip.hit(t, 18.0, 11.0), 2);
            case SWEEP -> TitanClip.once("tail_sweep", TitanClip.hit(t, 20.0, 14.0), 2);
            case BLOWN -> TitanClip.once("gas_burst", t * 24.0 / FLIGHT, 1);
            case BEACHED -> TitanClip.loop("beached", 1.0, 3);
            case COME, CHASE -> TitanClip.loop(moving ? "walk" : "idle", 1.3, 5);
            // Después de estar panza arriba, tarda en darse vuelta.
            case RETURN -> TitanClip.loop("run", 1.0, before() == Act.BEACHED.ordinal() ? 10 : 5);
            case LEAVE -> TitanClip.loop("swim");
        };
    }

    /** El aviso del salto, y los otros golpes: los ojos y lo que tiene encendido se avivan. */
    @Override
    public float flash(float partialTick) {
        float time = stateTime(partialTick);
        return isDeadOrDying() ? 0.0F : switch (act()) {
            case WARN -> Mth.clamp(time / TitanConfig.MUD_WARNING.get(), 0.0F, 1.0F) * (0.7F + 0.3F * Mth.sin(time * 1.4F));
            case BITE -> Mth.clamp(time / 18.0F, 0.0F, 1.0F) * 0.8F * (time < 24.0F ? 1.0F : 0.0F);
            case SWEEP -> Mth.clamp(time / 20.0F, 0.0F, 1.0F) * 0.8F * (time < 26.0F ? 1.0F : 0.0F);
            default -> 0.0F;
        };
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.FROG_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RAVAGER_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.4F;
    }

    @Override
    protected float getSoundVolume() {
        return 3.0F;
    }

    // --- guardado ---

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("PhaseSeen", seen);
        tag.putInt("Ashore", ashore);
        tag.putInt("Fullness", fullness);
        tag.putDouble("Flood", flood);
        tag.putLongArray("Flight", new long[] {Double.doubleToLongBits(from.x), Double.doubleToLongBits(from.y), Double.doubleToLongBits(from.z), Double.doubleToLongBits(to.x),
                Double.doubleToLongBits(to.y), Double.doubleToLongBits(to.z)});
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        seen = Math.max(1, tag.getInt("PhaseSeen"));
        ashore = tag.getInt("Ashore");
        fullness = tag.getInt("Fullness");
        flood = tag.getDouble("Flood");
        long[] flight = tag.getLongArray("Flight");
        if (flight.length == 6) {
            from = new Vec3(Double.longBitsToDouble(flight[0]), Double.longBitsToDouble(flight[1]), Double.longBitsToDouble(flight[2]));
            to = new Vec3(Double.longBitsToDouble(flight[3]), Double.longBitsToDouble(flight[4]), Double.longBitsToDouble(flight[5]));
        }
    }
}
