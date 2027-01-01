package io.github.yol17.finalera.titan;

import io.github.yol17.finalera.gas.GasPocket;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.registry.ModSounds;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * El milpiés del cráter de turba. Primero está cubierto de costras: hay que hacerlo chocar contra los troncos. Después se entierra, y el gas lo saca.
 * Pelado, se enrosca y rueda llevándose los troncos por delante: solo lo traba un pozo de los que dejó él mismo, y ahí muestra la panza encendida.
 * Dos cosas no se le pueden cortar: el acoso desde abajo, que se aguanta corriendo, y el incendio de toda la turba, que se aguanta arriba de un tronco.
 */
public class TitanArthropleura extends Titan {
    /** Lo que puede estar haciendo. El orden se guarda en los mundos: sumar siempre al final. */
    public enum Act { SLEEP, ROAR, AIM, WINDUP, CHARGE, SKID, STUN, DIG, TUNNEL, RUMBLE, ERUPT, CURL, ROLL, OPEN, LEAVE, STALK, SHAKE, BREACH, THRASH, KINDLE, BLAZE, UNCURL }

    /** El hueso de cada costra: el dibujo esconde "costra_" más este nombre. */
    public static final String[] CRUST_BONES = {"f4", "f3", "f2", "f1", "body", "b1", "b2", "b3", "b4", "b5", "b6", "b7"};
    /** Dónde va cada pedazo a lo largo del cuerpo, en bloques; positivo es para adelante. */
    private static final double[] ALONG = {8.6, 6.1, 3.6, 1.1, -1.6, -4.7, -8.1};
    /** Hasta dónde llega la punta de las mandíbulas. */
    private static final double SNOUT = 11.0;
    private static final double DEEP = 5.0;
    private static final int SINK = 24;
    private static final int RISE = 7;
    /** Lo que tarda en saltar afuera y volver a meterse, en el acoso. */
    private static final int BREACH_TICKS = 22;
    private static final double PIT = 2.7;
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
    /** Cuántos ataques lleva en esta fase, y en cuál fue el último acoso y el último incendio. */
    private int count;
    private int lastSiege;
    private int lastBlaze;
    private Act last = Act.AIM;
    /** Ticks que le quedan de acoso. */
    private int siege;
    /** Embiste otra vez enseguida. */
    private boolean again;
    /** Hace cuánto que alguien está pegado a ella. */
    private int hugged;
    /** Los pozos sin usar: el lugar del medio, abajo de todo. El último es el más nuevo. */
    private final List<BlockPos> pits = new ArrayList<>();
    private BlockPos trap;
    private final List<BlockPos> flames = new ArrayList<>();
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
        return switch (act) {
            case DIG, TUNNEL, RUMBLE, LEAVE, STALK, SHAKE -> true;
            case ERUPT -> stateTicks < RISE;
            case BREACH -> stateTicks < 3 || stateTicks > BREACH_TICKS - 4;
            default -> false;
        };
    }

    @Override
    public boolean isInvisible() {
        return super.isInvisible() || !isDeadOrDying() && (act() == Act.TUNNEL || act() == Act.RUMBLE || act() == Act.STALK || act() == Act.SHAKE);
    }

    @Override
    protected boolean isAdrift() {
        return isBuried() || act() == Act.BREACH;
    }

    public void act(Act act, int span) {
        setState(act.ordinal(), span);
    }

    /** Los pozos que todavía sirven. */
    public List<BlockPos> pits() {
        return List.copyOf(pits);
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
        count = 0;
        lastSiege = 0;
        lastBlaze = 0;
        siege = 0;
        again = false;
        pits.clear();
        trap = null;
        flames.clear();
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
        count = 0;
        lastSiege = 0;
        lastBlaze = 0;
        siege = 0;
        leavePit();
        if (isBuried()) {
            surface();
        }
        act(Act.ROAR);
    }

    @Override
    public void force(TitanMove move) {
        prey = nearest(fighters());
        siege = 0;
        switch (move) {
            case CHARGE -> {
                struck.clear();
                run = 0.0;
                begin(move, prey);
                act(Act.WINDUP, hurried(TitanConfig.CHARGE_WARNING.get()));
            }
            case ERUPTION -> act(Act.DIG);
            case SIEGE -> besiege();
            case ROLL -> act(Act.CURL, hurried(TitanConfig.CURL_WARNING.get()));
            case THRASH -> {
                begin(move, prey);
                act(Act.THRASH, TitanConfig.THRASH_WARNING.get());
            }
            case WILDFIRE -> act(Act.KINDLE, TitanConfig.BLAZE_WARNING.get());
            default -> throw new IllegalArgumentException(move + " no es de este titán");
        }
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
            case SKID -> skid();
            case STUN -> stunned();
            case DIG -> dig();
            case TUNNEL -> tunnel();
            case RUMBLE -> rumble();
            case ERUPT -> erupt();
            case CURL -> curlUp();
            case ROLL -> roll();
            case OPEN -> dizzy();
            case LEAVE -> leave();
            case STALK -> stalk();
            case SHAKE -> shake();
            case BREACH -> breach();
            case THRASH -> thrash(fighters);
            case KINDLE -> kindle(fighters);
            case BLAZE -> blaze(fighters);
            case UNCURL -> rest(14);
        }
    }

    /** Qué hace cuando termina lo que estaba haciendo. */
    private void next() {
        prey = null;
        if (phase() != seen) {
            seen = phase();
            count = 0;
            lastSiege = 0;
            lastBlaze = 0;
            act(Act.ROAR);
            return;
        }
        count++;
        switch (seen) {
            case 1 -> act(Act.AIM);
            case 2 -> {
                if (count - lastSiege >= 4 && random.nextInt(2) == 0 || count - lastSiege >= 6) {
                    besiege();
                } else {
                    last = pick(charges >= 2 ? Act.AIM : null, Act.AIM, Act.DIG);
                    charges = last == Act.AIM ? charges : 0;
                    act(last);
                }
            }
            default -> {
                // Nunca se queda sin pozos: si faltan, los hace.
                if (count == 1 || pits.isEmpty() && count - lastSiege >= 2 || count - lastSiege >= 6) {
                    besiege();
                } else if (count - lastBlaze >= 5 && random.nextInt(2) == 0 || count - lastBlaze >= 7) {
                    lastBlaze = count;
                    act(Act.KINDLE, TitanConfig.BLAZE_WARNING.get());
                } else if (pits.isEmpty()) {
                    act(Act.DIG);
                } else {
                    last = random.nextInt(3) == 0 ? pick(last, Act.DIG, Act.CURL) : Act.CURL;
                    act(last, last == Act.CURL ? hurried(TitanConfig.CURL_WARNING.get()) : SINK);
                }
            }
        }
    }

    private void besiege() {
        lastSiege = count;
        siege = TitanConfig.SIEGE_TIME.get();
        charges = 0;
        act(Act.DIG);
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
            sound(ModSounds.titan("titan_arthropleura.roar"), 4.0F, 1.0F);
        }
        if (stateTicks >= (count == 0 && seen > 1 ? 40 : 62)) {
            next();
        }
    }

    /** Lo busca y se acomoda. Si está muy lejos, se acerca; si tiene un tronco en la cara, retrocede para tomar carrera. */
    private void aim() {
        if (prey == null) {
            halt();
            return;
        }
        // Pegarse al costado no es un lugar seguro.
        Player close = fighters().stream().filter(player -> gap(player) < 3.4).findFirst().orElse(null);
        hugged = close == null ? Math.max(0, hugged - 1) : hugged + 1;
        if (hugged > 24) {
            hugged = 0;
            begin(TitanMove.THRASH, close);
            sound(ModSounds.titan("titan_arthropleura.thrash_warn"), 3.0F, 1.0F);
            act(Act.THRASH, TitanConfig.THRASH_WARNING.get() + 4);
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
        if (off < 6.0F && stateTicks > (again ? 1 : 8) && (distance < 32.0 || stateTicks > 110)) {
            struck.clear();
            run = 0.0;
            flank = 0;
            int span = hurried(TitanConfig.CHARGE_WARNING.get());
            act(Act.WINDUP, again ? span * 3 / 4 : span);
            again = false;
            begin(TitanMove.CHARGE, prey);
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

    /** El aviso: levanta la cola, raspa y se le avivan las brasas. Al final ya no corrige. */
    private void windUp() {
        halt();
        int total = span();
        if (prey != null && stateTicks < total - 10) {
            turnTo(prey.position(), 3.0F);
        }
        if (stateTicks == 1) {
            sound(ModSounds.titan("titan_arthropleura.charge_warn"), 3.0F, Mth.clamp(30.0F / total, 0.9F, 1.6F));
        }
        if (stateTicks % 3 == 0) {
            // La turba que levanta con las patas de adelante.
            Vec3 spot = position().add(heading(getYRot()).scale(7.0)).add(0.0, 0.3, 0.0);
            sparkle(ParticleTypes.CAMPFIRE_COSY_SMOKE, spot, 2, 1.6, 0.02);
            sparkle(ParticleTypes.LAVA, spot, 2, 1.6, 0.0);
        }
        if (stateTicks >= total) {
            sound(ModSounds.titan("titan_arthropleura.charge"), 3.0F, 1.0F);
            act(Act.CHARGE);
        }
    }

    /** Frenó sin darle a nada. A veces se da vuelta y embiste otra vez, sin respiro. */
    private void skid() {
        halt();
        if (stateTicks >= hurried(12)) {
            finish(TitanMove.CHARGE);
            if (!again && random.nextInt(seen == 1 ? 3 : 2) == 0) {
                again = true;
                act(Act.AIM);
            } else {
                again = false;
                next();
            }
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
            sound(ModSounds.titan("titan_arthropleura.dig"), 2.0F, 1.3F);
            sparkle(ParticleTypes.CAMPFIRE_COSY_SMOKE, snout, 12, 1.5, 0.02);
            act(Act.SKID);
            return;
        }
        march(speed);
        run += speed;
        if (stateTicks % 3 == 0) {
            sound(ModSounds.titan("titan_arthropleura.step"), 2.5F, 0.95F + random.nextFloat() * 0.1F);
            sparkle(ParticleTypes.CAMPFIRE_COSY_SMOKE, position(), 3, 1.5, 0.01);
        }
        // Lastima con la cabeza y lo que viene atrás, no con el costado.
        for (double far = 4.0; far <= 10.0; far += 3.0) {
            Vec3 spot = position().add(way.scale(far));
            for (LivingEntity victim : victims(new AABB(spot, spot).inflate(2.0, 1.4, 2.0).move(0.0, 1.4, 0.0))) {
                if (struck.putIfAbsent(victim.getId(), tickCount) == null) {
                    Vec3 side = new Vec3(-way.z, 0.0, way.x);
                    double hand = Math.signum(side.dot(victim.position().subtract(position())) + 0.01);
                    strike(TitanMove.CHARGE, victim, TitanConfig.DAMAGE.get(), side.scale(hand * 0.9).add(way.scale(0.5)).add(0.0, 0.45, 0.0));
                }
            }
        }
    }

    /** Se la pegó contra un tronco. */
    private void crash() {
        halt();
        Vec3 spot = position().add(heading(getYRot()).scale(SNOUT)).add(0.0, 1.5, 0.0);
        sparkle(ParticleTypes.EXPLOSION, spot, 3, 0.8, 0.0);
        sound(ModSounds.titan("titan_arthropleura.crash"), 4.0F, 1.0F);
        sound(ModSounds.titan("titan_arthropleura.stunned"), 3.0F, 1.0F);
        finish(TitanMove.CHARGE);
        again = false;
        discover();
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
            sound(ModSounds.titan("titan_arthropleura.dig"), 3.0F, 1.0F);
        }
        sink();
        if (stateTicks >= SINK) {
            if (siege > 0) {
                begin(TitanMove.SIEGE, prey);
            }
            act(siege > 0 ? Act.STALK : Act.TUNNEL);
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
        double floor = ground(getX(), getZ(), getY() + DEEP);
        Vec3 goal = under(prey == null ? Vec3.atBottomCenterOf(home()) : prey.position());
        double dx = goal.x - getX();
        double dz = goal.z - getZ();
        double distance = Math.sqrt(dx * dx + dz * dz);
        boolean clear = level().noBlockCollision(null, new AABB(getX() - 1.8, floor + 1.2, getZ() - 1.8, getX() + 1.8, floor + 2.8, getZ() + 1.8));
        if (stateTicks > 12 && (clear || stateTicks > 90) && (distance < 1.3 || stateTicks > 200)) {
            begin(TitanMove.ERUPTION, prey);
            act(Act.RUMBLE, hurried(TitanConfig.ERUPT_WARNING.get()));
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
            sound(ModSounds.titan("titan_arthropleura.tunnel"), 2.5F, 0.95F + random.nextFloat() * 0.1F);
        }
    }

    /** Se paró abajo tuyo: el círculo encendido es todo lo que va a lastimar. */
    private void rumble() {
        setDeltaMovement(Vec3.ZERO);
        double floor = ground(getX(), getZ(), getY() + DEEP);
        int total = span();
        if (stateTicks == 1) {
            face(clearYaw());
            sound(ModSounds.titan("titan_arthropleura.erupt_warn"), 3.0F, Mth.clamp(30.0F / total, 0.9F, 1.6F));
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
                burstOut(TitanMove.ERUPTION, 4.0);
            }
        } else if (stateTicks >= hurried(30)) {
            finish(TitanMove.ERUPTION);
            if (seen == 3 && !pits.isEmpty()) {
                // Sale y ahí mismo se enrosca.
                prey = null;
                last = Act.CURL;
                act(Act.CURL, hurried(TitanConfig.CURL_WARNING.get()) * 3 / 4);
            } else {
                next();
            }
        }
    }

    /** Revienta el piso: pega a todo lo que está arriba, y desde la fase 2 deja un pozo. */
    private void burstOut(TitanMove move, double reach) {
        double floor = ground(getX(), getZ(), getY() + DEEP);
        Vec3 spot = new Vec3(getX(), floor + 0.5, getZ());
        sound(ModSounds.titan("titan_arthropleura.burst"), 4.0F, 0.95F + random.nextFloat() * 0.1F);
        sparkle(ParticleTypes.EXPLOSION, spot, 8, 2.0, 0.0);
        sparkle(ParticleTypes.LAVA, spot, 50, 2.2, 0.0);
        for (LivingEntity victim : victims(new AABB(spot, spot).inflate(reach, 2.5, reach))) {
            double x = victim.getX() - getX();
            double z = victim.getZ() - getZ();
            if (x * x + z * z < reach * reach) {
                strike(move, victim, TitanConfig.DAMAGE.get(), new Vec3(x, 0.0, z).normalize().scale(0.5).add(0.0, 0.85, 0.0));
            }
        }
        dent(getX(), floor, getZ());
    }

    /** Lo más cerca de ahí que puede salir: pegarse al borde no salva a nadie. */
    private Vec3 under(Vec3 spot) {
        Vec3 middle = Vec3.atBottomCenterOf(home());
        Vec3 way = spot.subtract(middle).multiply(1.0, 0.0, 1.0);
        double most = radius() - 2.5;
        return way.length() <= most ? spot : middle.add(way.normalize().scale(most)).add(0.0, spot.y - middle.y, 0.0);
    }

    // --- el acoso: sale abajo de uno, se mete y vuelve a salir ---

    private void stalk() {
        setDeltaMovement(Vec3.ZERO);
        siege--;
        double floor = ground(getX(), getZ(), getY() + DEEP);
        // Adivina para dónde va.
        Vec3 goal = prey == null ? Vec3.atBottomCenterOf(home()) : prey.position().add(pace(prey).scale(9.0));
        goal = under(goal);
        Vec3 way = goal.subtract(position()).multiply(1.0, 0.0, 1.0);
        double far = way.length();
        double step = Math.min(TitanConfig.TUNNEL_SPEED.get() * 1.7, far);
        if (far > 0.05) {
            face(yawTo(goal));
            double x = getX() + way.x / far * step;
            double z = getZ() + way.z / far * step;
            setPos(x, ground(x, z, floor) - DEEP, z);
        }
        ignite(getX(), getZ(), floor, false);
        sparkle(ParticleTypes.CAMPFIRE_COSY_SMOKE, new Vec3(getX(), floor + 0.3, getZ()), 2, 0.8, 0.02);
        if (stateTicks % 4 == 0) {
            sound(ModSounds.titan("titan_arthropleura.tunnel"), 2.5F, 0.95F + random.nextFloat() * 0.1F);
        }
        if (stateTicks > 4 && far < 1.5 || stateTicks > 26) {
            begin(TitanMove.SIEGE, prey);
            act(Act.SHAKE, TitanConfig.SIEGE_WARNING.get());
        }
    }

    private void shake() {
        setDeltaMovement(Vec3.ZERO);
        siege--;
        double floor = ground(getX(), getZ(), getY() + DEEP);
        if (stateTicks == 1) {
            face(clearYaw());
            sound(ModSounds.titan("titan_arthropleura.siege_warn"), 3.0F, Mth.clamp(15.0F / span(), 0.9F, 1.6F));
            for (int i = 0; i < 16; i++) {
                double angle = i * Math.PI / 8.0;
                ignite(getX() + Math.cos(angle) * 3.2, getZ() + Math.sin(angle) * 3.2, floor, false);
            }
        }
        sparkle(ParticleTypes.FLAME, new Vec3(getX(), floor + 0.2, getZ()), 6, 1.6, 0.03);
        if (stateTicks >= span()) {
            act(Act.BREACH);
        }
    }

    private void breach() {
        setDeltaMovement(Vec3.ZERO);
        siege--;
        int t = stateTicks;
        double up = t < 7 ? t / 7.0 : t > 13 ? Math.max(0.0, (BREACH_TICKS - t) / 9.0) : 1.0;
        double floor = home().getY();
        if (t == 2) {
            burstOut(TitanMove.SIEGE, 3.7);
        }
        setPos(getX(), ground(getX(), getZ(), floor + 1.0) - DEEP * (1.0 - up), getZ());
        if (t >= BREACH_TICKS) {
            if (siege > 0) {
                prey = null;
                act(Act.STALK);
            } else {
                finish(TitanMove.SIEGE);
                begin(TitanMove.ERUPTION, prey);
                act(Act.RUMBLE, hurried(TitanConfig.ERUPT_WARNING.get()));
            }
        }
    }

    // --- los pozos ---

    /** Deja un pozo con bordes para poder salir. Si hay demasiados, el más viejo se tapa. */
    private void dent(double x, double floor, double z) {
        if (seen < 2) {
            return;
        }
        BlockPos middle = BlockPos.containing(x, floor + 0.01, z);
        if (pits.stream().anyMatch(pit -> Math.hypot(pit.getX() - middle.getX(), pit.getZ() - middle.getZ()) < 6.5) || !arenaHolds(Vec3.atCenterOf(middle), -3.0)) {
            return;
        }
        ServerLevel level = (ServerLevel) level();
        boolean dug = false;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                double far = Math.hypot(dx, dz);
                int deep = far < 1.8 ? 2 : far < PIT + 0.4 ? 1 : 0;
                for (int down = 1; down <= deep; down++) {
                    BlockPos pos = middle.offset(dx, -down, dz);
                    if (!isSoft(level.getBlockState(pos)) || !level.getBlockState(pos.below()).blocksMotion()) {
                        break;
                    }
                    if (down == 1 && level.getBlockState(pos.above()).is(ModBlocks.TITAN_FIRE.get())) {
                        level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), 2);
                    } else if (down == 1 && !level.isEmptyBlock(pos.above())) {
                        break;
                    }
                    scars().set(level, pos, Blocks.AIR.defaultBlockState());
                    dug |= far < 0.5 && down == 2;
                }
            }
        }
        if (dug) {
            pits.add(middle.below(2));
            if (pits.size() > TitanConfig.PITS.get()) {
                fill(pits.removeFirst());
            }
        }
    }

    /** Lo que un titán puede remover: tierra, turba y barro. Lo que puso un jugador no se toca. */
    private static boolean isSoft(BlockState state) {
        return state.is(ModBlocks.PEAT.get()) || state.is(ModBlocks.SCORCHED_GROUND.get()) || state.is(Blocks.MUD) || state.is(Blocks.COARSE_DIRT) || state.is(BlockTags.DIRT);
    }

    private void fill(BlockPos pit) {
        ServerLevel level = (ServerLevel) level();
        scars().heal(level, pos -> Math.abs(pos.getX() - pit.getX()) <= 3 && Math.abs(pos.getZ() - pit.getZ()) <= 3 && pos.getY() >= pit.getY() && pos.getY() <= pit.getY() + 1);
        sparkle(ParticleTypes.CAMPFIRE_COSY_SMOKE, Vec3.atBottomCenterOf(pit).add(0.0, 2.2, 0.0), 12, 1.6, 0.02);
        level.playSound(null, pit, SoundEvents.ROOTED_DIRT_BREAK, getSoundSource(), 2.0F, 0.6F);
        fighters().forEach(this::unstick);
    }

    /** Sale del pozo donde estaba trabado. El pozo se tapa: cada uno sirve una vez. */
    private void leavePit() {
        if (trap != null) {
            BlockPos pit = trap;
            trap = null;
            fill(pit);
            setPos(getX(), ground(getX(), getZ(), pit.getY() + 2.0), getZ());
        }
    }

    // --- los troncos ---

    /** Se lleva puesto un tronco: queda el tocón. */
    private void smash(BlockPos hit) {
        ServerLevel level = (ServerLevel) level();
        int floor = Mth.floor(getY() + 0.1);
        Set<BlockPos> wood = new HashSet<>(Set.of(hit));
        ArrayDeque<BlockPos> next = new ArrayDeque<>(wood);
        while (!next.isEmpty() && wood.size() < 3000) {
            BlockPos from = next.poll();
            for (BlockPos pos : BlockPos.betweenClosed(from.offset(-1, -1, -1), from.offset(1, 1, 1))) {
                if (pos.getY() >= floor && Math.abs(pos.getX() - hit.getX()) <= 9 && Math.abs(pos.getZ() - hit.getZ()) <= 9 && isWood(level.getBlockState(pos)) && !wood.contains(pos)) {
                    BlockPos found = pos.immutable();
                    wood.add(found);
                    next.add(found);
                }
            }
        }
        for (BlockPos pos : wood) {
            int up = pos.getY() - floor;
            boolean inner = wood.contains(pos.north()) && wood.contains(pos.south()) && wood.contains(pos.east()) && wood.contains(pos.west());
            if (up == 0 || up == 1 && inner) {
                continue;
            }
            if (random.nextInt(12) == 0) {
                level.levelEvent(2001, pos, net.minecraft.world.level.block.Block.getId(level.getBlockState(pos)));
            }
            scars().set(level, pos, Blocks.AIR.defaultBlockState());
        }
        sound(ModSounds.titan("titan_arthropleura.crash"), 4.0F, 0.9F);
        sparkle(ParticleTypes.EXPLOSION, Vec3.atCenterOf(hit), 4, 1.5, 0.0);
    }

    private static boolean isWood(BlockState state) {
        return state.is(BlockTags.LOGS) || state.is(ModBlocks.COAL_EMBERS.get());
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
        // En el acoso no hay con qué pararlo, y pelado ya no tiene costras que perder.
        if (gasRest > 0 || isAsleep() || act() == Act.LEAVE || !isAlive() || siege > 0 || phase() == 3) {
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
            sound(ModSounds.titan("titan_arthropleura.clang"), 2.0F, 0.8F);
            return;
        }
        if (isBuried()) {
            surface();
        }
        sound(ModSounds.titan("titan_arthropleura.stunned"), 3.0F, 1.0F);
        finish(TitanMove.ERUPTION);
        finish(TitanMove.CHARGE);
        discover();
        loseCrusts(TitanConfig.GAS_CRUSTS.get());
        act(Act.STUN);
    }

    // --- la rueda ---

    private void curlUp() {
        halt();
        if (stateTicks == 1) {
            sound(ModSounds.titan("titan_arthropleura.curl_warn"), 3.0F, Mth.clamp(36.0F / span(), 0.9F, 1.6F));
        }
        if (prey != null) {
            turnTo(prey.position(), 5.0F);
        }
        sparkle(ParticleTypes.FLAME, position().add(0.0, 2.0, 0.0), 6, 2.0, 0.03);
        if (stateTicks >= span()) {
            struck.clear();
            begin(TitanMove.ROLL, prey);
            act(Act.ROLL);
        }
    }

    private void roll() {
        Vec3 way = heading(getYRot());
        BlockPos trunk = bigTrunk(WHEEL - 0.4, WHEEL + 0.8);
        if (trunk != null) {
            smash(trunk);
        }
        for (BlockPos pit : pits) {
            if (stateTicks > 4 && Math.hypot(pit.getX() + 0.5 - getX(), pit.getZ() + 0.5 - getZ()) < 1.9) {
                snare(pit);
                return;
            }
        }
        boolean leaving = !arenaHolds(position(), -4.0) && way.dot(Vec3.atBottomCenterOf(home()).subtract(position())) < 0.0;
        if (leaving || horizontalCollision && stateTicks > 4) {
            // Rebota para adentro.
            face((leaving ? yawTo(Vec3.atBottomCenterOf(home())) : getYRot() + 180.0F) + random.nextInt(50) - 25);
            sound(ModSounds.titan("titan_arthropleura.roll"), 3.0F, 0.8F);
        } else if (prey != null) {
            turnTo(prey.position(), 2.4F);
        }
        drive(TitanConfig.ROLL_SPEED.get());
        Vec3 behind = position().subtract(heading(getYRot()).scale(2.0));
        ignite(behind.x + random.nextGaussian() * 0.8, behind.z + random.nextGaussian() * 0.8, getY(), true);
        sparkle(ParticleTypes.FLAME, position().add(0.0, 1.0, 0.0), 4, 1.4, 0.04);
        if (stateTicks % 4 == 0) {
            sound(ModSounds.titan("titan_arthropleura.roll"), 2.5F, 0.95F + random.nextFloat() * 0.1F);
        }
        for (LivingEntity victim : victims(getBoundingBox().inflate(0.9, 1.0, 0.9))) {
            Integer last = struck.get(victim.getId());
            if (last == null || tickCount - last > 25) {
                struck.put(victim.getId(), tickCount);
                Vec3 away = victim.position().subtract(position()).multiply(1.0, 0.0, 1.0).normalize();
                strike(TitanMove.ROLL, victim, TitanConfig.ROLL_DAMAGE.get(), away.scale(0.9).add(0.0, 0.5, 0.0));
            }
        }
        if (stateTicks >= TitanConfig.ROLL_TIME.get()) {
            halt();
            finish(TitanMove.ROLL);
            sound(ModSounds.titan("titan_arthropleura.stunned"), 2.5F, 1.1F);
            act(Act.UNCURL);
        }
    }

    /** Se le hundió el piso: queda trabado, con la panza encendida a la vista. */
    private void snare(BlockPos pit) {
        halt();
        pits.remove(pit);
        trap = pit;
        setPos(pit.getX() + 0.5, pit.getY(), pit.getZ() + 0.5);
        finish(TitanMove.ROLL);
        discover();
        sound(ModSounds.titan("titan_arthropleura.trapped"), 4.0F, 1.0F);
        sparkle(ParticleTypes.CAMPFIRE_COSY_SMOKE, position().add(0.0, 1.5, 0.0), 24, 2.5, 0.03);
        act(Act.OPEN);
    }

    private void dizzy() {
        halt();
        stars(6.9, 7.2);
        for (int i = 0; i <= 2; i++) {
            sparkle(ParticleTypes.FLAME, parts[i].getBoundingBox().getCenter(), 3, 1.0, 0.03);
        }
        if (stateTicks >= TitanConfig.DIZZY.get()) {
            List<Player> close = fighters().stream().filter(player -> gap(player) < 7.0).toList();
            leavePit();
            if (close.isEmpty()) {
                next();
            } else {
                begin(TitanMove.THRASH, close);
                sound(ModSounds.titan("titan_arthropleura.thrash_warn"), 3.0F, 1.0F);
                act(Act.THRASH, TitanConfig.THRASH_WARNING.get());
            }
        }
    }

    /** A cuánto está del pedazo más cercano. */
    private double gap(LivingEntity one) {
        double least = 99.0;
        for (TitanPart part : parts) {
            least = Math.min(least, part.position().subtract(one.position()).horizontalDistance());
        }
        return least;
    }

    /** Se sacude al que se quedó pegándole de más. */
    private void thrash(List<Player> fighters) {
        halt();
        if (stateTicks == span()) {
            sound(ModSounds.titan("titan_arthropleura.thrash"), 3.0F, 0.95F + random.nextFloat() * 0.1F);
            for (TitanPart part : parts) {
                sparkle(ParticleTypes.CAMPFIRE_COSY_SMOKE, part.position().add(0.0, 0.5, 0.0), 6, 2.0, 0.05);
                sparkle(ParticleTypes.LAVA, part.position().add(0.0, 1.0, 0.0), 4, 1.5, 0.0);
            }
            for (LivingEntity victim : victims(getBoundingBox().inflate(16.0, 4.0, 16.0))) {
                if (gap(victim) < 4.4) {
                    strike(TitanMove.THRASH, victim, TitanConfig.DAMAGE.get(), victim.position().subtract(position()).multiply(1.0, 0.0, 1.0).normalize().scale(1.1).add(0.0, 0.5, 0.0));
                }
            }
        }
        if (stateTicks >= span() + 8) {
            finish(TitanMove.THRASH);
            next();
        }
    }

    // --- el incendio: no se esquiva, hay que subirse a la madera ---

    private void kindle(List<Player> fighters) {
        halt();
        if (stateTicks == 1) {
            begin(TitanMove.WILDFIRE, fighters);
            sound(ModSounds.titan("titan_arthropleura.wildfire_warn"), 6.0F, Mth.clamp(64.0F / span(), 0.8F, 1.5F));
        }
        // Las brasas se van corriendo por la turba, desde ella hasta el borde.
        double reach = (radius() + 4.0) * stateTicks / span();
        for (int i = 0; i < 14; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            burn(getX() + Math.cos(angle) * reach, getZ() + Math.sin(angle) * reach, false);
        }
        sparkle(ParticleTypes.FLAME, position().add(0.0, 2.0, 0.0), 8, 2.5, 0.06);
        if (stateTicks >= span()) {
            sound(ModSounds.titan("titan_arthropleura.wildfire"), 6.0F, 1.0F);
            act(Act.BLAZE, TitanConfig.BLAZE_TIME.get());
        }
    }

    private void burn(double x, double z, boolean tall) {
        if (!arenaHolds(new Vec3(x, 0.0, z), 1.0)) {
            return;
        }
        BlockPos pos = BlockPos.containing(x, ground(x, z, home().getY()) + 0.1, z);
        if (level().getBlockState(pos.below()).is(BlockTags.LOGS)) {
            return;
        }
        ignite(x, z, home().getY(), tall);
        if (level().getBlockState(pos).is(ModBlocks.TITAN_FIRE.get())) {
            flames.add(pos);
        }
    }

    private void blaze(List<Player> fighters) {
        halt();
        if (stateTicks <= 12) {
            for (int i = 0; i < 90; i++) {
                double angle = random.nextDouble() * Math.PI * 2.0;
                double far = (radius() + 1.0) * Math.sqrt(random.nextDouble());
                burn(home().getX() + 0.5 + Math.cos(angle) * far, home().getZ() + 0.5 + Math.sin(angle) * far, true);
            }
        }
        if (stateTicks % 11 == 3) {
            for (Player player : fighters) {
                if (!isOnWood(player)) {
                    sparkle(ParticleTypes.FLAME, player.position().add(0.0, 0.8, 0.0), 14, 0.4, 0.06);
                    player.invulnerableTime = 0;
                    strike(TitanMove.WILDFIRE, player, TitanConfig.DAMAGE.get() * 0.8, new Vec3(0.0, 0.25, 0.0));
                }
            }
        }
        if (stateTicks >= span()) {
            flames.stream().filter(pos -> level().getBlockState(pos).is(ModBlocks.TITAN_FIRE.get())).forEach(pos -> level().removeBlock(pos, false));
            flames.clear();
            finish(TitanMove.WILDFIRE);
            next();
        }
    }

    /** Parado, o saltando, arriba de un tronco o un tocón. */
    public boolean isOnWood(Player player) {
        if (player.getY() < home().getY() + 0.8) {
            return false;
        }
        AABB box = player.getBoundingBox();
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, player.getY() - 1.6, box.minZ), BlockPos.containing(box.maxX, player.getY() - 0.1, box.maxZ))) {
            if (isWood(level().getBlockState(pos))) {
                return true;
            }
        }
        return false;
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
        boolean raised = act == Act.OPEN || act == Act.ERUPT && !isBuried() || act == Act.BREACH || act == Act.KINDLE || act == Act.BLAZE;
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
            case WINDUP -> TitanClip.once("windup", t * 30.0 / span(), 3);
            case CHARGE -> TitanClip.loop("charge", TitanConfig.CHARGE_SPEED.get() / 0.85, 2);
            case STUN -> t < CRASH ? TitanClip.once("crash", t, 1) : TitanClip.loop("stunned");
            case DIG, LEAVE -> TitanClip.once("dig", t * 24.0 / SINK, 2);
            case ERUPT -> TitanClip.once("emerge", t, 0);
            case CURL -> TitanClip.once("curl", t * 36.0 / span(), 3);
            case ROLL -> TitanClip.loop("roll", 1.0, 2);
            case BREACH -> TitanClip.once("breach", t * 22.0 / BREACH_TICKS, 0);
            case UNCURL -> TitanClip.once("uncurl", t, 0);
            case THRASH -> t < span() ? TitanClip.once("hiss", t * 12.0 / span(), 2) : TitanClip.once("thrash", t - span(), 0);
            case KINDLE -> TitanClip.once("kindle", t * 64.0 / span(), 4);
            case BLAZE -> TitanClip.loop("blaze", 1.0, 4);
            // Rodando, lo único que la abre es caerse en un pozo.
            case OPEN -> rolled() ? t < 7 ? TitanClip.once("uncurl", t, 0) : TitanClip.loop("snared", 1.0, 5) : t < CRASH ? TitanClip.once("crash", t, 1) : TitanClip.loop("exposed");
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

    /** Al pararse, las grietas se le encienden de abajo hacia arriba. "part" va de 0, la cola, a 3, la cabeza. */
    public float kindled(int part, float partialTick) {
        float time = stateTime(partialTick);
        return isDeadOrDying() || act() != Act.KINDLE ? 0.0F : Mth.clamp(time / span() * 4.4F - part, 0.0F, 1.0F) * (0.8F + 0.2F * Mth.sin(time * 0.9F));
    }

    /** Dormido, las brasas laten despacio. Antes de embestir y al enroscarse se avivan. */
    @Override
    public float flash(float partialTick) {
        float time = stateTime(partialTick);
        return isDeadOrDying() ? 0.0F : switch (act()) {
            case SLEEP -> 0.3F + 0.3F * Mth.sin(time * Mth.TWO_PI / 120.0F);
            case WINDUP -> Mth.clamp(time / span(), 0.0F, 1.0F) * (0.7F + 0.3F * Mth.sin(time * 1.4F));
            case CURL -> Mth.clamp(time / span(), 0.0F, 1.0F) * 0.8F;
            case BLAZE -> 1.0F;
            case THRASH -> 0.8F;
            case CHARGE, ROLL -> 0.6F;
            default -> 0.0F;
        };
    }

    // --- voz ---

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.titan("titan_arthropleura.hurt");
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.titan("titan_arthropleura.death");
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
        tag.putIntArray("Count", new int[] {count, lastSiege, lastBlaze, siege});
        tag.putLongArray("Pits", pits.stream().mapToLong(BlockPos::asLong).toArray());
        if (trap != null) {
            tag.putLong("Trap", trap.asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        charges = tag.getInt("Charges");
        seen = Math.max(1, tag.getInt("PhaseSeen"));
        run = tag.getDouble("Run");
        int[] counts = tag.getIntArray("Count");
        if (counts.length == 4) {
            count = counts[0];
            lastSiege = counts[1];
            lastBlaze = counts[2];
            siege = counts[3];
        }
        pits.clear();
        for (long pit : tag.getLongArray("Pits")) {
            pits.add(BlockPos.of(pit));
        }
        trap = tag.contains("Trap") ? BlockPos.of(tag.getLong("Trap")) : null;
    }
}
