package io.github.yol17.finalera.titan;

import io.github.yol17.finalera.gas.GasPocket;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModItems;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * El milpiés del cráter de turba. Primero está cubierto de costras: hay que hacerlo chocar contra los troncos. Después se entierra, y el gas lo saca.
 * Pelado, se enrosca y rueda; cuando frena, mareado, muestra la panza encendida, y ahí sí se lo lastima.
 */
public class TitanArthropleura extends Titan {
    /** Lo que puede estar haciendo. El orden se guarda en los mundos: sumar siempre al final. */
    public enum Act { SLEEP, ROAR, AIM, WINDUP, CHARGE, SKID, STUN, DIG, TUNNEL, RUMBLE, ERUPT, CURL, ROLL, OPEN, LEAVE }

    /** El hueso de cada costra: el dibujo esconde "costra_" más este nombre. */
    public static final String[] CRUST_BONES = {"f4", "f3", "f2", "f1", "body", "b1", "b2", "b3", "b4", "b5", "b6", "b7"};
    /** Dónde va cada pedazo a lo largo del cuerpo, en bloques; positivo es para adelante. */
    private static final double[] ALONG = {8.6, 6.1, 3.6, 1.1, -1.6, -4.7, -8.1};
    /** Hasta dónde llega la punta de las mandíbulas. */
    private static final double SNOUT = 11.0;
    private static final double DEEP = 5.0;
    private static final int SINK = 24;
    private static final int RISE = 7;
    /** Lo que se ve del golpe contra el tronco, o de cuando se desenrosca. */
    private static final int CRASH = 12;
    /** Radio de la rueda. */
    public static final float WHEEL = 3.7F;
    /** Cuánto se levanta cada tramo de adelante cuando muestra la panza, sumando los anteriores. */
    private static final double[] LIFT = {0.2, 0.54, 0.88, 1.1, 0.96};

    private static final DustParticleOptions GLOW = new DustParticleOptions(new Vector3f(1.0F, 0.42F, 0.08F), 2.2F);

    private final Map<Integer, Integer> struck = new HashMap<>();
    private Player prey;
    private int charges;
    private int seen = 1;
    private double run;
    private int gasRest;
    /** Para qué lado está rodeando un tronco. */
    private int flank;
    // Solo para el dibujo
    private float curl;
    private float curlBefore;
    private float turn;
    private float turnBefore;

    public TitanArthropleura(EntityType<? extends TitanArthropleura> type, Level level) {
        super(type, level, 0.14);
    }

    // --- quién es ---

    @Override
    public TitanKind kind() {
        return TitanKind.ARTHROPLEURA;
    }

    @Override
    protected int allCrusts() {
        return CRUST_BONES.length;
    }

    @Override
    protected double baseHealth() {
        return TitanConfig.HEALTH.get();
    }

    @Override
    public int phase() {
        return crusts() == 0 ? 3 : crusts() <= TitanConfig.SECOND_PHASE.get() ? 2 : 1;
    }

    @Override
    protected List<ItemStack> rewards() {
        return List.of(new ItemStack(ModItems.ARTHROPLEURA_PLATE.get(), 4));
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
        if (isDeadOrDying()) {
            return false;
        }
        Act act = act();
        return act == Act.DIG || act == Act.TUNNEL || act == Act.RUMBLE || act == Act.LEAVE || act == Act.ERUPT && stateTicks < RISE;
    }

    @Override
    public boolean isInvisible() {
        return super.isInvisible() || !isDeadOrDying() && (act() == Act.TUNNEL || act() == Act.RUMBLE);
    }

    /** Solo lo que brilla: la parte de adelante, cuando la levanta mareado. */
    @Override
    protected boolean isExposed(TitanPart part) {
        return act() == Act.OPEN && part.index <= 2;
    }

    @Override
    protected void provoke() {
        act(Act.ROAR);
    }

    @Override
    protected void restore() {
        setCrustMask((1 << allCrusts()) - 1);
        act(Act.SLEEP);
        prey = null;
        charges = 0;
        seen = 1;
        struck.clear();
        noPhysics = false;
        setNoGravity(false);
        setDeltaMovement(Vec3.ZERO);
        setPos(home().getX() + 0.5, home().getY(), home().getZ() + 0.5);
    }

    @Override
    protected void retreat() {
        if (isBuried()) {
            reset();
            return;
        }
        act(Act.LEAVE);
    }

    @Override
    public void skipTo(int phase) {
        int left = phase <= 1 ? allCrusts() : phase == 2 ? TitanConfig.SECOND_PHASE.get() : 0;
        setCrustMask((1 << left) - 1);
        setHealth(getMaxHealth() * (0.5F + 0.5F * left / allCrusts()));
        seen = phase;
        charges = 1;
        if (isBuried()) {
            surface();
        }
        act(Act.ROAR);
    }

    // --- la pelea ---

    @Override
    protected void fight(List<Player> fighters) {
        gasRest--;
        if (prey != null && !fighters.contains(prey)) {
            prey = null;
        }
        if (prey == null) {
            prey = nearest(fighters);
        }
        if (phase() > 1 && tickCount % 4 == 0) {
            touchGas();
        }
        switch (act()) {
            case SLEEP -> sleep(fighters);
            case ROAR -> roar();
            case AIM -> aim();
            case WINDUP -> windUp();
            case CHARGE -> charge();
            case SKID -> rest(20);
            case STUN -> stunned();
            case DIG -> dig();
            case TUNNEL -> tunnel();
            case RUMBLE -> rumble();
            case ERUPT -> erupt();
            case CURL -> curlUp();
            case ROLL -> roll();
            case OPEN -> dizzy();
            case LEAVE -> leave();
        }
    }

    /** Qué hace cuando termina lo que estaba haciendo. */
    private void next() {
        if (phase() != seen) {
            seen = phase();
            charges = 1;
            act(Act.ROAR);
        } else if (seen == 1 || charges < 1) {
            act(Act.AIM);
        } else {
            charges = 0;
            act(seen == 2 ? Act.DIG : Act.CURL);
        }
    }

    private void sleep(List<Player> fighters) {
        halt();
        double near = TitanConfig.WAKE_DISTANCE.get();
        if (fighters.stream().anyMatch(player -> distanceToSqr(player) < near * near)) {
            act(Act.ROAR);
        }
    }

    private void roar() {
        halt();
        if (stateTicks == 14) {
            sound(SoundEvents.RAVAGER_ROAR, 3.0F, 0.5F);
            sound(SoundEvents.SPIDER_AMBIENT, 3.0F, 0.4F);
        }
        if (stateTicks >= 62) {
            next();
        }
    }

    /** Lo busca y se acomoda. Si está muy lejos, se acerca; si tiene un tronco en la cara, retrocede para tomar carrera. */
    private void aim() {
        if (prey == null) {
            halt();
            return;
        }
        float off = turnTo(prey.position(), 4.0F);
        double distance = Math.sqrt(distanceToSqr(prey));
        // No es tonto: al que se esconde atrás de un tronco lo rodea, en vez de darse la cabeza solo.
        if (stateTicks < 110 && distance < 40.0 && hides(distance)) {
            Vec3 way = heading(getYRot());
            Vec3 side = new Vec3(-way.z, 0.0, way.x);
            if (flank == 0) {
                // Para el lado del centro; si ya está en el medio, para cualquiera.
                double inward = side.dot(Vec3.atBottomCenterOf(home()).subtract(position()));
                flank = Math.abs(inward) < 3.0 ? random.nextBoolean() ? 1 : -1 : inward > 0.0 ? 1 : -1;
            }
            Vec3 next = position().add(side.scale(flank * 0.24));
            halt();
            setPos(next.x, ground(next.x, next.z, getY()), next.z);
            return;
        }
        if (off < 8.0F && stateTicks < 70 && bigTrunk(SNOUT - 1.0, SNOUT + 4.0) != null) {
            march(-0.2);
            return;
        }
        if (distance > 26.0) {
            march(0.18);
        } else {
            halt();
        }
        // Si no logra acercarse, embiste igual.
        if (off < 6.0F && stateTicks > 14 && (distance < 32.0 || stateTicks > 110)) {
            struck.clear();
            run = 0.0;
            flank = 0;
            act(Act.WINDUP);
        }
    }

    /** Camina. El medio del cuerpo es más ancho que un paso entre dos troncos: si se traba contra uno, pasa por encima. */
    private void march(double speed) {
        if (horizontalCollision) {
            Vec3 next = position().add(heading(getYRot()).scale(speed));
            setPos(next.x, ground(next.x, next.z, getY()), next.z);
        }
        drive(speed);
    }

    /** El aviso: la línea por donde va a pasar se marca en el piso. Al final ya no corrige. */
    private void windUp() {
        halt();
        int total = TitanConfig.CHARGE_WARNING.get();
        if (prey != null && stateTicks < total - 10) {
            turnTo(prey.position(), 3.0F);
        }
        if (stateTicks == 1) {
            sound(SoundEvents.CAT_HISS, 3.0F, 0.4F);
            sound(SoundEvents.RAVAGER_STEP, 2.0F, 0.5F);
        }
        if (stateTicks % 3 == 0) {
            Vec3 way = heading(getYRot());
            Vec3 side = new Vec3(-way.z, 0.0, way.x);
            for (double far = SNOUT; far < SNOUT + 24.0; far += 1.0) {
                for (int lane = -1; lane <= 1; lane++) {
                    Vec3 spot = position().add(way.scale(far)).add(side.scale(lane * 2.3));
                    spot = new Vec3(spot.x, ground(spot.x, spot.z, getY()) + 0.15, spot.z);
                    if (lane == 0) {
                        sparkle(GLOW, spot, 2, 0.9, 0.0);
                    } else {
                        sparkle(ParticleTypes.FLAME, spot, 1, 0.05, 0.0);
                    }
                }
            }
            sound(SoundEvents.RAVAGER_STEP, 1.5F, 0.6F + stateTicks * 0.02F);
        }
        if (stateTicks >= total) {
            sound(SoundEvents.RAVAGER_ATTACK, 3.0F, 0.5F);
            act(Act.CHARGE);
        }
    }

    private void charge() {
        double speed = TitanConfig.CHARGE_SPEED.get();
        if (stateTicks == 1) {
            charges++;
        }
        if (run > 2.5 && bigTrunk(SNOUT - 0.5, SNOUT + speed) != null) {
            crash();
            return;
        }
        Vec3 way = heading(getYRot());
        Vec3 snout = position().add(way.scale(SNOUT));
        boolean leaving = !arenaHolds(snout, 0.0) && way.dot(Vec3.atCenterOf(home()).subtract(position())) < 0.0;
        if (run > 46.0 || leaving || run > 6.0 && horizontalCollision || isWalled(snout)) {
            halt();
            sound(SoundEvents.GRAVEL_BREAK, 2.0F, 0.6F);
            sparkle(ParticleTypes.CAMPFIRE_COSY_SMOKE, snout, 12, 1.5, 0.02);
            act(Act.SKID);
            return;
        }
        march(speed);
        run += speed;
        if (stateTicks % 3 == 0) {
            sound(SoundEvents.RAVAGER_STEP, 2.0F, 0.6F);
            sparkle(ParticleTypes.CAMPFIRE_COSY_SMOKE, position(), 3, 1.5, 0.01);
        }
        // Lastima con la cabeza y lo que viene atrás, no con el costado.
        for (double far = 4.0; far <= 10.0; far += 3.0) {
            Vec3 spot = position().add(way.scale(far));
            for (LivingEntity victim : victims(new AABB(spot, spot).inflate(2.0, 1.4, 2.0).move(0.0, 1.4, 0.0))) {
                if (struck.putIfAbsent(victim.getId(), tickCount) == null) {
                    Vec3 side = new Vec3(-way.z, 0.0, way.x);
                    double hand = Math.signum(side.dot(victim.position().subtract(position())) + 0.01);
                    strike(victim, TitanConfig.DAMAGE.get(), side.scale(hand * 0.9).add(way.scale(0.5)).add(0.0, 0.45, 0.0));
                }
            }
        }
    }

    /** Se la pegó contra un tronco. */
    private void crash() {
        halt();
        Vec3 spot = position().add(heading(getYRot()).scale(SNOUT)).add(0.0, 1.5, 0.0);
        sparkle(ParticleTypes.EXPLOSION, spot, 3, 0.8, 0.0);
        sound(SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 3.0F, 0.4F);
        sound(SoundEvents.RAVAGER_STUNNED, 3.0F, 0.5F);
        if (crusts() == 0) {
            show(true);
            return;
        }
        loseCrusts(1);
        act(Act.STUN);
    }

    private void stunned() {
        halt();
        stars(9.0, 3.4);
        if (stateTicks >= TitanConfig.STUN.get()) {
            next();
        }
    }

    private void rest(int ticks) {
        halt();
        if (stateTicks >= ticks) {
            next();
        }
    }

    // --- bajo la turba ---

    private void dig() {
        if (stateTicks == 1) {
            sound(SoundEvents.WARDEN_DIG, 3.0F, 0.7F);
        }
        sink();
        if (stateTicks >= SINK) {
            act(Act.TUNNEL);
        }
    }

    private void sink() {
        setDeltaMovement(Vec3.ZERO);
        double floor = ground(getX(), getZ(), getY() + DEEP * Math.min(1.0, (stateTicks - 1.0) / SINK));
        setPos(getX(), floor - DEEP * Math.min(1.0, (double) stateTicks / SINK), getZ());
        for (TitanPart part : parts) {
            sparkle(ParticleTypes.CAMPFIRE_COSY_SMOKE, new Vec3(part.getX(), floor + 0.2, part.getZ()), 1, 1.4, 0.01);
        }
    }

    private void tunnel() {
        setDeltaMovement(Vec3.ZERO);
        // Si no hay a quién seguir, o si salir acá rompería algo, busca el centro.
        double floor = ground(getX(), getZ(), getY() + DEEP);
        Vec3 goal = prey == null || !arenaHolds(prey.position(), -2.0) ? Vec3.atBottomCenterOf(home()) : prey.position();
        double dx = goal.x - getX();
        double dz = goal.z - getZ();
        double distance = Math.sqrt(dx * dx + dz * dz);
        boolean clear = level().noBlockCollision(null, new AABB(getX() - 1.8, floor + 1.2, getZ() - 1.8, getX() + 1.8, floor + 2.8, getZ() + 1.8));
        if (stateTicks > 20 && clear && (distance < 1.3 || stateTicks > 200)) {
            act(Act.RUMBLE);
            return;
        }
        double step = Math.min(TitanConfig.TUNNEL_SPEED.get(), distance);
        if (distance > 0.05) {
            face(yawTo(goal));
            double x = getX() + dx / distance * step;
            double z = getZ() + dz / distance * step;
            setPos(x, ground(x, z, floor) - DEEP, z);
        }
        for (int i = 0; i < 2; i++) {
            ignite(getX() + random.nextGaussian() * 0.7, getZ() + random.nextGaussian() * 0.7, floor, false);
        }
        sparkle(ParticleTypes.LAVA, new Vec3(getX(), floor + 0.3, getZ()), 1, 0.6, 0.0);
        sparkle(ParticleTypes.CAMPFIRE_COSY_SMOKE, new Vec3(getX(), floor + 0.3, getZ()), 1, 0.8, 0.01);
        if (stateTicks % 5 == 0) {
            sound(SoundEvents.RAVAGER_STEP, 1.6F, 0.4F);
        }
    }

    /** Se paró abajo tuyo: el círculo encendido es todo lo que va a lastimar. */
    private void rumble() {
        setDeltaMovement(Vec3.ZERO);
        double floor = ground(getX(), getZ(), getY() + DEEP);
        int total = TitanConfig.ERUPT_WARNING.get();
        if (stateTicks == 1) {
            face(clearYaw());
            sound(SoundEvents.WARDEN_EMERGE, 3.0F, 1.4F);
            for (int i = 0; i < 24; i++) {
                double angle = i * Math.PI / 12.0;
                ignite(getX() + Math.cos(angle) * 3.5, getZ() + Math.sin(angle) * 3.5, floor, false);
            }
        }
        for (int i = 0; i < 10; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double far = 4.0 * Math.sqrt(random.nextDouble());
            sparkle(i < 7 ? ParticleTypes.FLAME : ParticleTypes.LAVA, new Vec3(getX() + Math.cos(angle) * far, floor + 0.2, getZ() + Math.sin(angle) * far), 1, 0.05, 0.02);
        }
        if (stateTicks >= total) {
            act(Act.ERUPT);
        }
    }

    private void erupt() {
        setDeltaMovement(Vec3.ZERO);
        if (stateTicks <= RISE) {
            double floor = ground(getX(), getZ(), getY() + DEEP * (1.0 - (stateTicks - 1.0) / RISE));
            setPos(getX(), floor - DEEP * (1.0 - (double) stateTicks / RISE), getZ());
            if (stateTicks == 2) {
                Vec3 spot = new Vec3(getX(), floor + 0.5, getZ());
                sound(SoundEvents.GENERIC_EXPLODE.value(), 2.5F, 0.6F);
                sound(SoundEvents.RAVAGER_ROAR, 3.0F, 0.6F);
                sparkle(ParticleTypes.EXPLOSION, spot, 8, 2.0, 0.0);
                sparkle(ParticleTypes.LAVA, spot, 50, 2.2, 0.0);
                for (LivingEntity victim : victims(new AABB(spot, spot).inflate(4.0, 2.5, 4.0))) {
                    double x = victim.getX() - getX();
                    double z = victim.getZ() - getZ();
                    if (x * x + z * z < 16.0) {
                        strike(victim, TitanConfig.DAMAGE.get(), new Vec3(x, 0.0, z).normalize().scale(0.5).add(0.0, 0.85, 0.0));
                    }
                }
            }
        } else if (stateTicks >= 36) {
            next();
        }
    }

    /** Para dónde salir sin quedar atravesado en un tronco. Total, enterrado no se ve para dónde mira. */
    private float clearYaw() {
        float best = getYRot();
        int fewest = Integer.MAX_VALUE;
        for (int i = 0; i < 12; i++) {
            float yaw = getYRot() + (i % 2 == 0 ? 1 : -1) * ((i + 1) / 2) * 30.0F;
            Vec3 way = heading(yaw);
            Vec3 side = new Vec3(-way.z, 0.0, way.x);
            int logs = 0;
            for (double far = -10.0; far <= SNOUT + 2.0; far += 1.0) {
                for (int lane = -2; lane <= 2; lane++) {
                    Vec3 spot = position().add(way.scale(far)).add(side.scale(lane));
                    logs += level().getBlockState(BlockPos.containing(spot.x, getY() + DEEP + 1.5, spot.z)).is(BlockTags.LOGS) ? 1 : 0;
                }
            }
            if (logs < fewest) {
                fewest = logs;
                best = yaw;
            }
        }
        return best;
    }

    private void surface() {
        face(isBuried() ? clearYaw() : getYRot());
        setPos(getX(), ground(getX(), getZ(), getY() + DEEP), getZ());
        noPhysics = false;
        setNoGravity(false);
    }

    /** Las brasas que lleva entre las placas prenden solas el gas que toque. Cubierto de costras, no. */
    private void touchGas() {
        ServerLevel level = (ServerLevel) level();
        if (isBuried()) {
            BlockPos top = BlockPos.containing(getX(), ground(getX(), getZ(), getY() + DEEP), getZ());
            light(level, top.offset(-2, -1, -2), top.offset(2, 3, 2));
            return;
        }
        for (TitanPart part : parts) {
            AABB box = part.getBoundingBox().inflate(0.6);
            if (light(level, BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
                return;
            }
        }
    }

    private static boolean light(ServerLevel level, BlockPos from, BlockPos to) {
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
            if (level.getBlockState(pos).is(ModBlocks.SWAMP_GAS.get())) {
                GasPocket.ignite(level, pos.immutable());
                return true;
            }
        }
        return false;
    }

    @Override
    public void onGas(Vec3 center) {
        if (gasRest > 0 || isAsleep() || act() == Act.LEAVE || !isAlive()) {
            return;
        }
        boolean near = isBuried() ? Mth.square(center.x - getX()) + Mth.square(center.z - getZ()) < 25.0 : false;
        for (TitanPart part : parts) {
            near |= !isBuried() && part.getBoundingBox().inflate(3.0).contains(center);
        }
        if (!near) {
            return;
        }
        gasRest = 30;
        if (phase() == 1) {
            // Todavía es una sola coraza cerrada.
            sound(SoundEvents.SHIELD_BLOCK, 2.0F, 0.5F);
            return;
        }
        if (isBuried()) {
            surface();
        }
        sound(SoundEvents.RAVAGER_STUNNED, 3.0F, 0.5F);
        if (crusts() == 0) {
            if (act() != Act.OPEN) {
                show(true);
            }
            return;
        }
        loseCrusts(TitanConfig.GAS_CRUSTS.get());
        act(Act.STUN);
    }

    // --- la rueda ---

    private void curlUp() {
        halt();
        if (stateTicks == 1) {
            sound(SoundEvents.ARMADILLO_ROLL, 3.0F, 0.4F);
            sound(SoundEvents.FIRECHARGE_USE, 2.0F, 0.6F);
        }
        if (prey != null) {
            turnTo(prey.position(), 5.0F);
        }
        sparkle(ParticleTypes.FLAME, position().add(0.0, 2.0, 0.0), 6, 2.0, 0.03);
        if (stateTicks >= TitanConfig.CURL_WARNING.get()) {
            struck.clear();
            act(Act.ROLL);
        }
    }

    private void roll() {
        Vec3 way = heading(getYRot());
        if (bigTrunk(WHEEL - 0.4, WHEEL + 0.8) != null) {
            crash();
            return;
        }
        boolean leaving = !arenaHolds(position(), -4.0) && way.dot(Vec3.atBottomCenterOf(home()).subtract(position())) < 0.0;
        if (leaving || horizontalCollision && stateTicks > 4) {
            // Rebota para adentro.
            face((leaving ? yawTo(Vec3.atBottomCenterOf(home())) : getYRot() + 180.0F) + random.nextInt(50) - 25);
            sound(SoundEvents.RAVAGER_STEP, 3.0F, 0.4F);
        } else if (prey != null) {
            turnTo(prey.position(), 2.2F);
        }
        drive(TitanConfig.ROLL_SPEED.get());
        Vec3 behind = position().subtract(heading(getYRot()).scale(2.0));
        ignite(behind.x + random.nextGaussian() * 0.8, behind.z + random.nextGaussian() * 0.8, getY(), true);
        sparkle(ParticleTypes.FLAME, position().add(0.0, 1.0, 0.0), 4, 1.4, 0.04);
        if (stateTicks % 4 == 0) {
            sound(SoundEvents.RAVAGER_STEP, 2.0F, 0.5F);
        }
        for (LivingEntity victim : victims(getBoundingBox().inflate(0.9, 1.0, 0.9))) {
            Integer last = struck.get(victim.getId());
            if (last == null || tickCount - last > 25) {
                struck.put(victim.getId(), tickCount);
                Vec3 away = victim.position().subtract(position()).multiply(1.0, 0.0, 1.0).normalize();
                strike(victim, TitanConfig.ROLL_DAMAGE.get(), away.scale(0.9).add(0.0, 0.5, 0.0));
            }
        }
        if (stateTicks >= TitanConfig.ROLL_TIME.get()) {
            show(false);
        }
    }

    /** Se desenrosca mareado y queda con la panza encendida a la vista. Por un tronco, más tiempo. */
    private void show(boolean crashed) {
        halt();
        act(Act.OPEN);
        stateTicks = crashed ? TitanConfig.DIZZY.get() - TitanConfig.DIZZY_CRASH.get() : 0;
        charges = 0;
        sound(SoundEvents.RAVAGER_STUNNED, 3.0F, 0.7F);
        fighters().forEach(player -> player.displayClientMessage(Component.translatable("message.finalera.titan_open"), true));
    }

    private void dizzy() {
        halt();
        stars(6.9, 7.2);
        for (int i = 0; i <= 2; i++) {
            sparkle(ParticleTypes.FLAME, parts[i].getBoundingBox().getCenter(), 3, 1.0, 0.03);
        }
        if (stateTicks >= TitanConfig.DIZZY.get()) {
            next();
        }
    }

    private void leave() {
        sink();
        if (stateTicks >= SINK) {
            reset();
        }
    }

    // --- ayudas ---

    private void stars(double ahead, double up) {
        if (tickCount % 3 == 0) {
            double angle = tickCount * 0.35;
            Vec3 spot = position().add(heading(getYRot()).scale(ahead)).add(Math.cos(angle) * 1.6, up, Math.sin(angle) * 1.6);
            sparkle(ParticleTypes.CRIT, spot, 4, 0.1, 0.02);
        }
    }

    private boolean arenaHolds(Vec3 spot, double extra) {
        double dx = spot.x - home().getX() - 0.5;
        double dz = spot.z - home().getZ() - 0.5;
        return dx * dx + dz * dz <= (radius() + extra) * (radius() + extra);
    }

    /** Si hay un tronco entre su cabeza y la presa. */
    private boolean hides(double distance) {
        return distance > SNOUT + 3.0 && bigTrunk(SNOUT, distance - 1.5) != null;
    }

    /** Un tronco grande adelante, entre esas dos distancias, o nulo. */
    private BlockPos bigTrunk(double from, double to) {
        Vec3 way = heading(getYRot());
        Vec3 side = new Vec3(-way.z, 0.0, way.x);
        for (double far = from; far <= to + 0.01; far += 0.7) {
            for (double lane = -1.8; lane <= 1.8; lane += 0.9) {
                Vec3 spot = position().add(way.scale(far)).add(side.scale(lane));
                for (int up = 1; up <= 2; up++) {
                    BlockPos pos = BlockPos.containing(spot.x, getY() + up, spot.z);
                    if (isBigTrunk(level(), pos)) {
                        return pos;
                    }
                }
            }
        }
        return null;
    }

    /** Dos por dos o más de ancho, y que siga para arriba. */
    public static boolean isBigTrunk(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(BlockTags.LOGS) && logs(level, pos) >= 4 && logs(level, pos.above(2)) >= 4;
    }

    private static int logs(Level level, BlockPos center) {
        int found = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, 0, -1), center.offset(1, 0, 1))) {
            found += level.getBlockState(pos).is(BlockTags.LOGS) ? 1 : 0;
        }
        return found;
    }

    /** Una pared de dos o más de alto justo adelante de la cara. */
    private boolean isWalled(Vec3 snout) {
        BlockPos foot = BlockPos.containing(snout.x, getY(), snout.z);
        for (int up = 1; up <= 3; up++) {
            BlockPos pos = foot.above(up);
            if (level().getBlockState(pos).getCollisionShape(level(), pos).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    protected Vec3 crustSpot(int crust) {
        return position().add(heading(getYRot()).scale(6.25 - crust * 1.25)).add(0.0, 2.4, 0.0);
    }

    // --- el cuerpo ---

    @Override
    protected TitanPart[] createParts() {
        TitanPart[] made = new TitanPart[ALONG.length];
        for (int i = 0; i < made.length; i++) {
            made[i] = new TitanPart(this, i, 3.4F, 2.8F);
        }
        return made;
    }

    @Override
    protected void placeParts() {
        Act act = act();
        if (act == Act.ROLL || act == Act.CURL && stateTicks > 18) {
            // Repartidos por el borde de la rueda.
            for (int i = 0; i < parts.length; i++) {
                double angle = i * Math.PI * 2.0 / parts.length;
                parts[i].place(position().add(heading(yBodyRot).scale(Math.sin(angle) * 2.2)).add(0.0, WHEEL - 1.4 + Math.cos(angle) * 2.2, 0.0));
            }
            return;
        }
        boolean raised = act == Act.OPEN || act == Act.ERUPT && !isBuried();
        Vec3 way = heading(yBodyRot);
        for (int i = 0; i <= 3; i++) {
            if (!raised || i == 3) {
                parts[i].place(position().add(way.scale(ALONG[i])));
                continue;
            }
            double far = 2.5;
            double up = 0.35;
            for (int link = 0; link < LIFT.length; link++) {
                double step = Mth.clamp(ALONG[i] - 2.5 - link * 1.25, 0.0, 1.25);
                far += Math.cos(LIFT[link]) * step;
                up += Math.sin(LIFT[link]) * step;
            }
            parts[i].place(position().add(way.scale(far)).add(0.0, up, 0.0));
        }
        // La cola va por donde pasó el cuerpo.
        Vec3 spot = position();
        float yaw = yBodyRot;
        int part = 4;
        double behind = 0.0;
        for (int link = 1; link <= 8 && part < parts.length; link++) {
            yaw += motion().bend(link, 1.0F);
            while (part < parts.length && (-ALONG[part] <= behind + 1.25 || link == 8)) {
                parts[part].place(spot.subtract(heading(yaw).scale(-ALONG[part] - behind)));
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
        curlBefore = curl;
        turnBefore = turn;
        curl = Mth.approach(curl, act == Act.CURL || act == Act.ROLL ? 1.0F : 0.0F, act == Act.CURL ? 0.045F : 0.1F);
        if (act == Act.ROLL) {
            turn += (float) (Math.sqrt(distanceToSqr(xo, yo, zo)) / WHEEL);
        } else {
            // Completa la vuelta, o la desanda si le falta menos, para desenroscarse derecho.
            float whole = Mth.floor(turn / Mth.TWO_PI) * Mth.TWO_PI;
            turn -= whole;
            turnBefore -= whole;
            float full = turn > Mth.PI ? Mth.TWO_PI : 0.0F;
            turn = Mth.approach(turn, full, 0.5F);
            if (full > 0.0F && turn >= full) {
                turnBefore -= full;
                turn = 0.0F;
            }
        }
    }

    /** Cuánto está enroscado, de 0 a 1. */
    public float curl(float partialTick) {
        return Mth.lerp(partialTick, curlBefore, curl);
    }

    /** Lo que lleva girado la rueda, en radianes. */
    public float turn(float partialTick) {
        return Mth.lerp(partialTick, turnBefore, turn);
    }

    @Override
    public TitanClip clip() {
        if (isDeadOrDying()) {
            return TitanClip.once("death", -1.0, 4);
        }
        int t = stateTicks;
        return switch (act()) {
            case SLEEP -> TitanClip.loop("sleep", 1.0, 10);
            case ROAR -> TitanClip.once("roar", t, 5);
            case AIM -> TitanClip.loop("walk", 1.2, 4);
            case WINDUP -> TitanClip.once("windup", t * 30.0 / TitanConfig.CHARGE_WARNING.get(), 3);
            case CHARGE -> TitanClip.loop("charge", TitanConfig.CHARGE_SPEED.get() / 0.85, 2);
            case STUN -> t < CRASH ? TitanClip.once("crash", t, 1) : TitanClip.loop("stunned");
            case DIG, LEAVE -> TitanClip.once("dig", t * 24.0 / SINK, 2);
            case ERUPT -> TitanClip.once("emerge", t, 0);
            case CURL -> TitanClip.once("curl", t * 36.0 / TitanConfig.CURL_WARNING.get(), 3);
            case ROLL -> TitanClip.loop("roll", 1.0, 2);
            case OPEN -> t >= CRASH ? TitanClip.loop("exposed") : rolled() ? TitanClip.once("uncurl", t, 0) : TitanClip.once("crash", t, 1);
            default -> TitanClip.loop("idle");
        };
    }

    private boolean rolled() {
        return before() == Act.ROLL.ordinal() || before() == Act.CURL.ordinal();
    }

    /** La panza: late fuerte mientras está a la vista. */
    @Override
    public float exposedGlow(float partialTick) {
        float time = stateTime(partialTick);
        return isDeadOrDying() || act() != Act.OPEN ? 0.0F : Mth.clamp(time / 10.0F, 0.0F, 1.0F) * (0.72F + 0.28F * Mth.sin(time * 0.45F));
    }

    /** Dormido, las brasas laten despacio. Antes de embestir y al enroscarse se avivan. */
    @Override
    public float flash(float partialTick) {
        float time = stateTime(partialTick);
        return isDeadOrDying() ? 0.0F : switch (act()) {
            case SLEEP -> 0.3F + 0.3F * Mth.sin(time * Mth.TWO_PI / 120.0F);
            case WINDUP -> Mth.clamp(time / TitanConfig.CHARGE_WARNING.get(), 0.0F, 1.0F) * (0.7F + 0.3F * Mth.sin(time * 1.4F));
            case CURL -> Mth.clamp(time / TitanConfig.CURL_WARNING.get(), 0.0F, 1.0F) * 0.8F;
            case CHARGE, ROLL -> 0.6F;
            default -> 0.0F;
        };
    }

    // --- voz ---

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RAVAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RAVAGER_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.5F;
    }

    @Override
    protected float getSoundVolume() {
        return 3.0F;
    }

    // --- guardado ---

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Charges", charges);
        tag.putInt("PhaseSeen", seen);
        tag.putDouble("Run", run);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        charges = tag.getInt("Charges");
        seen = Math.max(1, tag.getInt("PhaseSeen"));
        run = tag.getDouble("Run");
    }
}
