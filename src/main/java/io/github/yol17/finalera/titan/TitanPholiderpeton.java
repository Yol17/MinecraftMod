package io.github.yol17.finalera.titan;

import io.github.yol17.finalera.entity.ThrownGasBottle;
import io.github.yol17.finalera.item.HookItem;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModEffects;
import io.github.yol17.finalera.registry.ModFluids;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.registry.ModSounds;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidType;
import org.joml.Vector3f;

/**
 * El anfibio de la laguna de barro. Hundido no se lo lastima, y persigue más rápido de lo que uno corre: busca la espalda, corta el paso y engaña.
 * Primero sale por carne, si no nota a nadie; después la carnada es uno, y queda varado si le erra por poco; al final solo sirve un frasco en la boca,
 * cuando sale a respirar. El remolino no se esquiva: hay que engancharse a algo firme.
 */
public class TitanPholiderpeton extends Titan {
    /** El orden se guarda en los mundos: sumar siempre al final. */
    public enum Act { SLEEP, ROAR, LURK, WARN, LUNGE, SINK, COME, SNIFF, EAT, CHASE, BITE, SWEEP, RETURN, DRAG, BLOWN, BEACHED, LEAVE, COIL, LEAP, STRANDED, HEAVE, SPIT, LASH, FEINT, BREATHE, SWAT, WHIRL }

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
    private static final int LEAP_TICKS = 17;
    /** Espuma y barro, en manchas grandes: se tienen que ver desde la otra orilla. */
    private static final DustParticleOptions FOAM = new DustParticleOptions(new Vector3f(0.74F, 0.6F, 0.42F), 4.0F);
    private static final DustParticleOptions SLUDGE = new DustParticleOptions(new Vector3f(0.3F, 0.21F, 0.13F), 4.0F);
    private static final DustParticleOptions BUBBLE = new DustParticleOptions(new Vector3f(0.66F, 0.52F, 0.36F), 1.7F);
    private static final BlockParticleOption MUD = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MUD.defaultBlockState());
    /** Lo que tarda en volver a esconderse, y cada cuánto lastima al que tiene agarrado. */
    private static final int SINKING = 30;
    private static final int HOLD = 30;
    /** En qué tick de su animación cierra la boca, y lo que le queda después. */
    private static final int SNAP = 14;
    private static final int SIDES = 64;

    private Player prey;
    private int seen = 1;
    /** Ticks hasta el próximo ataque, y hasta que vuelva a tener hambre. */
    private int rest;
    private int fullness;
    /** Cuántos ataques más van pegados a este. */
    private int chain;
    private int count;
    private int lastWhirl;
    private int lastBreath;
    private Act last = Act.LURK;
    /** Hace cuánto que no nota a nadie. */
    private int unnoticed;
    private int struggle;
    private boolean letGo;
    private double flood;
    private Vec3 from = Vec3.ZERO;
    private Vec3 to = Vec3.ZERO;
    /** El salto pasó cerca: el que estaba ahí se corrió a último momento. */
    private boolean narrow;
    /** Lo que muerde ahora viene de un engaño. */
    private boolean tricked;
    private ItemEntity meat;
    /** Las olas y las escupidas que andan sueltas. No se guardan: duran un instante. */
    private final List<Wave> waves = new ArrayList<>();
    private final List<Glob> globs = new ArrayList<>();
    private int bottles;
    private int bottleTick;
    private Entity bottle;
    private List<Mound> mounds;
    /** Hasta dónde llega el barro para cada lado: sin crecer y crecido. */
    private double[] shore;
    private double[] edge;
    private float roll;
    private float rollBefore;

    public TitanPholiderpeton(EntityType<? extends TitanPholiderpeton> type, Level level) {
        super(type, level, 0.0875);
    }

    private static final class Wave {
        private final Vec3 middle;
        private double reach = 1.5;
        private final Set<UUID> hit = new HashSet<>();

        private Wave(Vec3 middle) {
            this.middle = middle;
        }
    }

    private static final class Glob {
        private Vec3 spot;
        private Vec3 way;
        private int life = 60;

        private Glob(Vec3 spot, Vec3 way) {
            this.spot = spot;
            this.way = way;
        }
    }

    /** Una loma seca adentro de lo que se inunda. */
    private static final class Mound {
        private final List<BlockPos> columns = new ArrayList<>();
        private Vec3 middle = Vec3.ZERO;
        /** Hace cuánto que alguien la pisa, y cuánto falta para que vuelva. */
        private int worn;
        private int gone;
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
            case EAT, STRANDED, BEACHED -> true;
            case DRAG -> part.index <= 1;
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
        setCrustMask((1 << allCrusts()) - 1);
        act(Act.SLEEP);
        prey = null;
        meat = null;
        seen = 1;
        rest = 0;
        chain = 0;
        count = 0;
        lastWhirl = 0;
        lastBreath = 0;
        unnoticed = 0;
        waves.clear();
        globs.clear();
        mounds = null;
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
        count = 0;
        lastWhirl = 0;
        lastBreath = 0;
        rest = 0;
        fullness = 0;
        act(isMud(getX(), getZ()) ? Act.ROAR : Act.RETURN);
    }

    /** La laguna está crecida. */
    @Override
    public boolean floods() {
        return isAlive() && !isAsleep() && act() != Act.LEAVE && seen >= 2;
    }

    @Override
    public void force(TitanMove move) {
        prey = nearest(fighters());
        chain = 0;
        tricked = false;
        switch (move) {
            case BITE -> start(Act.WARN);
            case LEAP -> start(Act.COIL);
            case WAVE -> start(Act.HEAVE);
            case SPIT -> start(Act.SPIT);
            case TAIL -> start(Act.LASH);
            case FEINT -> start(Act.FEINT);
            case DRAG -> {
                letGo = false;
                struggle = 0;
                prey.startRiding(this, true);
                begin(move, prey);
                act(Act.DRAG);
            }
            case SWAT -> {
                begin(move, prey);
                act(Act.SWAT, 5);
            }
            case WHIRLPOOL -> act(Act.WHIRL, TitanConfig.MUD_WHIRL_WARNING.get());
            default -> throw new IllegalArgumentException(move + " no es de este titán");
        }
    }

    /** A cuánto está la ola más cercana que todavía no le pasó por abajo, o mucho si no viene ninguna. */
    public double nextWave(Player player) {
        double least = 99.0;
        for (Wave wave : waves) {
            double gap = flat(player.position().subtract(wave.middle)).length() - wave.reach;
            least = gap > -0.8 ? Math.min(least, gap) : least;
        }
        return least;
    }

    /** Dónde tiene la boca. */
    public Vec3 maw() {
        return mouth().add(0.0, 1.0, 0.0);
    }

    // --- la pelea ---

    public void act(Act act, int span) {
        setState(act.ordinal(), span);
    }

    @Override
    protected void fight(List<Player> fighters) {
        setDeltaMovement(Vec3.ZERO);
        measure();
        rest--;
        fullness--;
        setCrustMask((1 << Mth.ceil(allCrusts() * getHealth() / getMaxHealth())) - 1);
        if (prey != null && !fighters.contains(prey)) {
            prey = null;
        }
        if (prey == null) {
            prey = nearest(fighters);
        }
        unnoticed = fighters.stream().anyMatch(this::notices) ? 0 : unnoticed + 1;
        if (floods() && tickCount % 10 == 0) {
            rise();
        }
        roll();
        spatter();
        wear(fighters);
        // Al cambiar de fase deja todo y se mete en el barro.
        if (phase() > seen && act() != Act.BLOWN && act() != Act.LEAP) {
            seen = phase();
            free(true);
            count = 0;
            lastWhirl = 0;
            lastBreath = 0;
            sound(ModSounds.titan("titan_pholiderpeton.roar"), 3.0F, 1.0F);
            act(Act.RETURN);
        }
        switch (act()) {
            case SLEEP -> sleep(fighters);
            case ROAR -> roar();
            case LURK -> lurk();
            case WARN -> warn();
            case LUNGE -> lunge();
            case SINK -> sink();
            case COME -> come();
            case EAT -> eat(fighters);
            case SWEEP -> sweep();
            case DRAG -> drag();
            case BLOWN -> fly();
            case BEACHED -> beached();
            case LEAVE -> leave();
            case COIL -> coil();
            case LEAP -> leap(fighters);
            case STRANDED -> stranded(fighters);
            case HEAVE -> heave();
            case SPIT -> spit();
            case LASH -> lash();
            case FEINT -> feint();
            case BREATHE -> breathe();
            case SWAT -> swat();
            case WHIRL -> whirl(fighters);
            default -> goBack();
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
            sound(ModSounds.titan("titan_pholiderpeton.roar"), 4.0F, 1.0F);
        }
        if (stateTicks >= 66) {
            act(Act.LURK);
        }
    }

    // --- persigue ---

    /** Agachado y lejos, no lo nota. */
    private boolean notices(Player player) {
        double far = flat(player.position().subtract(position())).length();
        return !player.isShiftKeyDown() || far < TitanConfig.MUD_STEALTH.get() || isMud(player.getX(), player.getZ()) && player.getY() < home().getY() + 0.5;
    }

    /** Persigue por adentro del barro. Mientras nada, burbujea; cuando va a atacar, el barro se queda quieto. */
    private void lurk() {
        settle(0.16, prey != null && unnoticed == 0 ? DRAFT + 0.7 : DRAFT);
        bubble(position().add(heading(getYRot()).scale(5.0)), 3);
        if (seen == 1 && fullness <= 0 && unnoticed > 30 && stateTicks % 5 == 0) {
            meat = smell();
            if (meat != null) {
                act(Act.COME);
                return;
            }
        }
        if (prey == null || unnoticed > 25) {
            // Perdió el rastro: da vueltas.
            double angle = tickCount * 0.02;
            Vec3 goal = center().add(Math.cos(angle) * 5.0, 0.0, Math.sin(angle) * 5.0);
            turnTo(goal, 3.0F);
            slide(goal, TitanConfig.MUD_SWIM.get() * 0.4);
            return;
        }
        Vec3 goal = ambush();
        double distance = flat(prey.position().subtract(position())).length();
        turnTo(flat(goal.subtract(position())).length() > 5.0 ? goal : prey.position(), 7.0F);
        slide(goal, TitanConfig.MUD_SWIM.get() / hurry());
        if (rest <= 0 && stateTicks > 6) {
            if (flat(goal.subtract(position())).length() < 3.0 || distance < MOUTH + 4.0 || stateTicks > 60) {
                choose(distance);
            }
        }
    }

    /** El mejor lugar para atacar: en el barro, a tiro, y si se puede a espaldas del jugador. Apunta a donde va a estar. */
    private Vec3 ambush() {
        Vec3 target = prey.position().add(pace(prey).scale(14.0));
        Vec3 look = flat(prey.getLookAngle());
        Vec3 best = null;
        double most = -999.0;
        for (int i = 0; i < 16; i++) {
            double angle = i * Math.PI / 8.0;
            Vec3 way = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
            Vec3 spot = target.add(way.scale(MOUTH + 1.5));
            if (!isMud(spot.x, spot.z)) {
                continue;
            }
            double score = -way.dot(look) * 5.0 - flat(spot.subtract(position())).length() * 0.25;
            if (score > most) {
                most = score;
                best = spot;
            }
        }
        if (best != null) {
            return best;
        }
        Vec3 way = flat(target.subtract(center()));
        double far = way.length();
        double reach = Math.max(0.0, Math.min(limit(target), far) - MOUTH - 1.0);
        return far < 0.1 ? center() : center().add(way.scale(reach / far));
    }

    private void bubble(Vec3 spot, int amount) {
        if (tickCount % 2 == 0 && isMud(spot.x, spot.z)) {
            Vec3 top = new Vec3(spot.x, home().getY() + 0.05, spot.z);
            sparkle(ParticleTypes.BUBBLE_POP, top, amount, 1.0, 0.02);
            sparkle(BUBBLE, top.add(0.0, 0.1, 0.0), 1 + amount / 3, 0.9, 0.0);
            if (tickCount % 8 == 0) {
                level().playSound(null, top.x, top.y, top.z, ModSounds.titan("titan_pholiderpeton.bubbles"), getSoundSource(), 2.0F, 0.95F + random.nextFloat() * 0.1F);
            }
        }
    }

    /** Qué hace ahora. Nunca dos veces lo mismo, y cada tanto dos o tres seguidas. */
    private void choose(double distance) {
        count++;
        tricked = false;
        if (chain <= 0) {
            chain = random.nextInt(3) == 0 ? 0 : seen;
        } else {
            chain--;
        }
        if (seen >= 2 && (count - lastWhirl >= 7 && random.nextInt(2) == 0 || count - lastWhirl >= 9)) {
            lastWhirl = count;
            chain = 0;
            act(Act.WHIRL, TitanConfig.MUD_WHIRL_WARNING.get());
            return;
        }
        if (seen == 3 && count - lastBreath >= 3) {
            lastBreath = count;
            chain = 0;
            act(Act.BREATHE, TitanConfig.MUD_BREATH.get());
            return;
        }
        boolean dry = !isMud(prey.getX(), prey.getZ());
        boolean bites = distance < MOUTH + LUNGE_TICKS * LUNGE_SPEED + 1.0;
        boolean leaps = dry && distance < 21.0;
        Act next = last;
        for (int i = 0; i < 20 && next == last; i++) {
            next = switch (random.nextInt(seen == 2 ? 9 : 7)) {
                case 0 -> bites ? Act.WARN : last;
                case 1 -> leaps ? Act.COIL : last;
                case 2 -> Act.HEAVE;
                case 3 -> distance > 7.0 ? Act.SPIT : last;
                case 4 -> distance < 10.0 ? Act.LASH : last;
                case 5 -> Act.FEINT;
                case 6 -> bites ? Act.WARN : leaps ? Act.COIL : last;
                // En la fase 2 la carnada es uno: salta el doble.
                default -> leaps ? Act.COIL : last;
            };
        }
        start(next);
    }

    private void start(Act next) {
        last = next;
        switch (next) {
            case WARN -> {
                begin(TitanMove.BITE, prey);
                act(next, hurried(TitanConfig.MUD_WARNING.get()));
            }
            case COIL -> act(next, hurried(TitanConfig.MUD_LEAP_WARNING.get()));
            case HEAVE -> act(next, hurried(TitanConfig.MUD_WAVE_WARNING.get()));
            case SPIT -> act(next, hurried(TitanConfig.MUD_SPIT_WARNING.get()));
            case LASH -> act(next, hurried(TitanConfig.MUD_TAIL_WARNING.get()));
            case FEINT -> act(next, 34);
            default -> act(Act.LURK);
        }
    }

    /** Terminó un ataque: o sigue con otro, o descansa. */
    private void after() {
        prey = fighters().size() > 1 ? fighters().get(random.nextInt(fighters().size())) : prey;
        rest = chain > 0 ? 2 : hurried(TitanConfig.MUD_REST.get());
        act(Act.LURK);
    }

    /** La carne más cercana que esté en tierra, no muy lejos del barro. */
    private ItemEntity smell() {
        return level().getEntitiesOfClass(ItemEntity.class, new AABB(home()).inflate(radius(), 8.0, radius()), item -> item.isAlive() && item.getItem().is(ItemTags.MEAT)
                && !isMud(item.getX(), item.getZ()) && flat(item.position().subtract(center())).length() < Math.min(radius(), limit(item.position()) + 13.0))
                .stream().min(java.util.Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    // --- mordisco ---

    /** El barro deja de burbujear, y asoma la boca. */
    private void warn() {
        settle(0.2);
        if (prey != null && stateTicks < span() - 7) {
            turnTo(prey.position(), 7.0F);
        }
        if (stateTicks == 1) {
            sound(ModSounds.titan("titan_pholiderpeton.bite_warn"), 3.0F, Mth.clamp(22.0F / span(), 0.9F, 1.6F));
        }
        if (stateTicks >= span()) {
            sound(ModSounds.titan("titan_pholiderpeton.bite"), 3.0F, 1.0F);
            act(Act.LUNGE);
        }
    }

    private TitanMove bite() {
        return tricked ? TitanMove.FEINT : TitanMove.BITE;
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
            strike(bite(), victim, TitanConfig.MUD_DAMAGE.get(), heading(getYRot()).scale(1.0).add(0.0, 0.4, 0.0));
            finish(bite());
            act(Act.SINK);
            return;
        }
        if (stateTicks >= LUNGE_TICKS) {
            finish(bite());
            act(Act.SINK);
        }
    }

    private void sink() {
        settle(0.1);
        slide(position().subtract(heading(getYRot()).scale(4.0)), 0.16);
        if (stateTicks >= (chain > 0 ? SNAP + 3 : SINKING)) {
            after();
        }
    }

    // --- el salto a tierra ---

    /** Se junta como un resorte, con los ojos encendidos. */
    private void coil() {
        settle(0.2, DRAFT - 0.6);
        if (stateTicks == 1) {
            begin(TitanMove.LEAP, prey);
            sound(ModSounds.titan("titan_pholiderpeton.leap_warn"), 3.0F, Mth.clamp(18.0F / span(), 0.9F, 1.6F));
        }
        if (prey == null) {
            after();
            return;
        }
        turnTo(prey.position(), 10.0F);
        if (stateTicks >= span()) {
            Vec3 goal = prey.position().add(pace(prey).scale(LEAP_TICKS * 0.55));
            Vec3 way = flat(goal.subtract(position()));
            // Cae con el pecho encima.
            double far = Math.min(22.0, Math.max(0.0, way.length() - 3.0));
            from = position();
            Vec3 land = position().add(way.normalize().scale(far));
            // Al que está en una loma le cae encima de la loma, y no al lado.
            if (floods()) {
                for (Mound mound : mounds()) {
                    if (mound.gone <= 0 && flat(mound.middle.subtract(goal)).length() < 4.5 && flat(mound.middle.subtract(position())).length() < 24.0) {
                        land = mound.middle;
                        face(yawTo(land));
                    }
                }
            }
            to = new Vec3(land.x, isMud(land.x, land.z) ? home().getY() - DRAFT : ground(land.x, land.z, home().getY() + 1.0), land.z);
            narrow = false;
            sound(ModSounds.titan("titan_pholiderpeton.leap"), 3.0F, 1.0F);
            sparkle(ParticleTypes.SPLASH, position().add(0.0, 2.5, 0.0), 120, 3.0, 0.4);
            act(Act.LEAP);
        }
    }

    /** Lo que va a aplastar: el pecho y la cabeza. */
    private boolean isUnder(Vec3 spot) {
        Vec3 way = heading(getYRot());
        Vec3 off = flat(spot.subtract(to));
        double along = off.dot(way);
        return along > -4.0 && along < MOUTH + 1.0 && off.subtract(way.scale(along)).length() < 2.4 && Math.abs(spot.y - to.y) < 3.0;
    }

    private void leap(List<Player> fighters) {
        double t = Math.min(1.0, (double) stateTicks / LEAP_TICKS);
        Vec3 spot = from.lerp(to, t);
        setPos(spot.x, spot.y + Math.sin(t * Math.PI) * 5.5, spot.z);
        // Diez ticks antes de caer todavía estaba abajo: lo esquivó a último momento.
        if (stateTicks == LEAP_TICKS - 10) {
            narrow = fighters.stream().anyMatch(player -> isUnder(player.position()));
        }
        if (t < 1.0) {
            return;
        }
        sound(ModSounds.titan("titan_pholiderpeton.land"), 4.0F, 1.0F);
        sparkle(ParticleTypes.CAMPFIRE_COSY_SMOKE, position().add(heading(getYRot()).scale(3.0)), 24, 3.0, 0.03);
        boolean hit = false;
        for (LivingEntity victim : victims(new AABB(to, to).inflate(MOUTH + 2.0, 3.0, MOUTH + 2.0))) {
            if (isUnder(victim.position())) {
                Vec3 side = new Vec3(-heading(getYRot()).z, 0.0, heading(getYRot()).x);
                strike(TitanMove.LEAP, victim, TitanConfig.MUD_DAMAGE.get() * 1.1, side.scale(Math.signum(side.dot(victim.position().subtract(to)) + 0.01)).add(0.0, 0.45, 0.0));
                hit |= victim instanceof Player;
            }
        }
        finish(TitanMove.LEAP);
        crumble(to);
        if (isMud(getX(), getZ())) {
            act(Act.SINK);
        } else if (seen == 2 && !hit && narrow) {
            discover();
            act(Act.STRANDED, TitanConfig.MUD_STRANDED.get());
        } else {
            // Si cayó en tierra, antes de volver barre con la cola.
            begin(TitanMove.TAIL, fighters.stream().filter(player -> gap(player) < 8.0).toList());
            act(Act.SWEEP, hurried(TitanConfig.MUD_TAIL_WARNING.get()));
        }
    }

    /** Le erró por nada y quedó patinando en el barro seco. */
    private void stranded(List<Player> fighters) {
        settle(0.3);
        if (stateTicks % 9 == 0) {
            sound(ModSounds.titan("titan_pholiderpeton.stranded"), 2.5F, 0.95F + random.nextFloat() * 0.1F);
            sparkle(ParticleTypes.CAMPFIRE_COSY_SMOKE, position(), 6, 3.0, 0.03);
        }
        if (stateTicks >= span()) {
            counter(fighters);
        }
    }

    /** Al que se quedó pegándole de más, un coletazo antes de volver. */
    private void counter(List<Player> fighters) {
        List<Player> close = fighters.stream().filter(player -> gap(player) < 5.5).toList();
        if (close.isEmpty()) {
            act(Act.RETURN);
        } else {
            begin(TitanMove.TAIL, close);
            act(Act.SWEEP, 11);
        }
    }

    private double gap(LivingEntity one) {
        double least = 99.0;
        for (TitanPart part : parts) {
            least = Math.min(least, flat(part.position().subtract(one.position())).length());
        }
        return least;
    }

    // --- el coletazo ---

    /** En tierra, y después vuelve. */
    private void sweep() {
        settle(0.15);
        if (swing()) {
            act(Act.RETURN);
        }
    }

    /** Desde el barro: le da el costado y barre la orilla. */
    private void lash() {
        settle(0.2, DRAFT - 1.0);
        if (stateTicks == 1) {
            begin(TitanMove.TAIL, prey);
        }
        if (prey != null && stateTicks < span() - 6) {
            // La cola es la que mira al jugador.
            face(Mth.approachDegrees(getYRot(), yawTo(prey.position()) + 180.0F, 24.0F));
            slide(prey.position(), 0.22);
        }
        if (swing()) {
            after();
        }
    }

    private boolean swing() {
        int warning = span();
        if (stateTicks == 1) {
            sound(ModSounds.titan("titan_pholiderpeton.tail_warn"), 3.0F, Mth.clamp(16.0F / warning, 0.9F, 1.6F));
        }
        if (stateTicks == warning) {
            sound(ModSounds.titan("titan_pholiderpeton.tail"), 3.0F, 0.95F + random.nextFloat() * 0.1F);
            sparkle(ParticleTypes.SPLASH, position().subtract(heading(getYRot()).scale(6.0)).add(0.0, 1.5, 0.0), 60, 4.0, 0.3);
            for (LivingEntity victim : victims(getBoundingBox().inflate(10.0, 2.5, 10.0))) {
                Vec3 way = flat(victim.position().subtract(position()));
                // Barre todo menos lo que tiene justo adelante. La cola llega más lejos.
                double front = way.normalize().dot(heading(getYRot()));
                if (way.length() < (front < 0.0 ? 9.5 : 7.0) && front < 0.72) {
                    strike(TitanMove.TAIL, victim, TitanConfig.MUD_DAMAGE.get(), way.normalize().scale(1.1).add(0.0, 0.4, 0.0));
                }
            }
        }
        if (stateTicks >= warning + 10) {
            finish(TitanMove.TAIL);
            return true;
        }
        return false;
    }

    // --- la ola ---

    /** Se para, hincha el cuello y cae de panza: la ola sale para todos lados y hay que saltarla. */
    private void heave() {
        settle(0.3, stateTicks < span() - 3 ? 0.0 : DRAFT);
        if (stateTicks == 1) {
            begin(TitanMove.WAVE, fighters());
            sound(ModSounds.titan("titan_pholiderpeton.wave_warn"), 4.0F, Mth.clamp(24.0F / span(), 0.9F, 1.6F));
        }
        if (stateTicks == span()) {
            sound(ModSounds.titan("titan_pholiderpeton.wave"), 4.0F, 1.0F);
            waves.add(new Wave(position()));
            // Más adelante, vienen de a dos.
        } else if (seen >= 2 && stateTicks == span() + 16) {
            sound(ModSounds.titan("titan_pholiderpeton.wave"), 4.0F, 1.1F);
            waves.add(new Wave(position()));
        }
        if (stateTicks >= span() + (seen >= 2 ? 26 : 12)) {
            after();
        }
    }

    /** Mueve las olas. Le pega al que tiene los pies en el suelo cuando pasa. */
    private void roll() {
        for (Wave wave : List.copyOf(waves)) {
            wave.reach += TitanConfig.MUD_WAVE_SPEED.get();
            int steps = (int) (wave.reach * 2.6);
            for (int i = 0; i < steps; i++) {
                double angle = (i + random.nextDouble()) * Math.PI * 2.0 / steps;
                double x = wave.middle.x + Math.cos(angle) * wave.reach;
                double z = wave.middle.z + Math.sin(angle) * wave.reach;
                double y = isMud(x, z) ? home().getY() : ground(x, z, home().getY() + 1.0);
                show(i % 3 == 0 ? FOAM : SLUDGE, new Vec3(x, y + (i % 3 == 0 ? 0.85 : 0.35), z), 1, 0.15, 0.0);
                if (i % 4 == 0) {
                    show(MUD, new Vec3(x, y + 0.7, z), 1, 0.25, 0.08);
                }
            }
            if (tickCount % 6 == 0) {
                level().playSound(null, wave.middle.x, wave.middle.y + 3.0, wave.middle.z, ModSounds.titan("titan_pholiderpeton.wave_run"), getSoundSource(), 4.0F, 0.95F + random.nextFloat() * 0.1F);
            }
            for (LivingEntity victim : victims(new AABB(wave.middle, wave.middle).inflate(wave.reach + 1.0, 5.0, wave.reach + 1.0))) {
                Vec3 way = flat(victim.position().subtract(wave.middle));
                if (Math.abs(way.length() - wave.reach) > 0.8 || !wave.hit.add(victim.getUUID())) {
                    continue;
                }
                double floor = isMud(victim.getX(), victim.getZ()) ? home().getY() - 0.4 : ground(victim.getX(), victim.getZ(), victim.getY());
                if (victim.getY() - floor < 0.4) {
                    strike(TitanMove.WAVE, victim, TitanConfig.MUD_DAMAGE.get() * 0.9, way.normalize().scale(0.8).add(0.0, 0.5, 0.0));
                }
            }
            if (wave.reach > radius()) {
                waves.remove(wave);
                if (waves.isEmpty()) {
                    finish(TitanMove.WAVE);
                }
            }
        }
    }

    // --- la escupida ---

    private void spit() {
        settle(0.2, 1.2);
        if (stateTicks == 1) {
            begin(TitanMove.SPIT, prey);
            sound(ModSounds.titan("titan_pholiderpeton.spit_warn"), 3.0F, Mth.clamp(16.0F / span(), 0.9F, 1.6F));
        }
        if (prey == null) {
            after();
            return;
        }
        turnTo(prey.position(), 9.0F);
        int shot = stateTicks - span();
        if (shot >= 0 && shot % 7 == 0 && shot <= 7 * (seen - 1)) {
            sound(ModSounds.titan("titan_pholiderpeton.spit"), 4.0F, 0.95F + random.nextFloat() * 0.1F);
            Vec3 start = mouth().add(0.0, 1.0, 0.0);
            Vec3 goal = prey.getEyePosition().add(pace(prey).scale(6.0));
            double time = Math.max(4.0, goal.distanceTo(start) / 1.15);
            // Va en arco.
            globs.add(new Glob(start, goal.subtract(start).scale(1.0 / time).add(0.0, 0.03 * time / 2.0, 0.0)));
        }
        if (shot > 7 * (seen - 1) + 6) {
            after();
        }
    }

    private void spatter() {
        for (Glob glob : List.copyOf(globs)) {
            Vec3 next = glob.spot.add(glob.way);
            boolean wall = level().clip(new ClipContext(glob.spot, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS;
            LivingEntity hit = null;
            for (LivingEntity victim : victims(new AABB(glob.spot, next).inflate(0.7))) {
                hit = victim;
            }
            for (int i = 0; i < 3; i++) {
                show(MUD, glob.spot.lerp(next, i / 3.0), 3, 0.18, 0.02);
                show(SLUDGE, glob.spot.lerp(next, i / 3.0), 1, 0.08, 0.0);
            }
            if (hit != null) {
                if (strike(TitanMove.SPIT, hit, TitanConfig.MUD_DAMAGE.get() * 0.45, glob.way.multiply(0.3, 0.0, 0.3))) {
                    hit.addEffect(new MobEffectInstance(ModEffects.MUD_EYES, TitanConfig.MUD_BLIND.get(), 0, false, false, false));
                }
                level().playSound(null, next.x, next.y, next.z, ModSounds.titan("titan_pholiderpeton.splat"), getSoundSource(), 2.0F, 0.95F + random.nextFloat() * 0.1F);
            }
            glob.spot = next;
            glob.way = glob.way.add(0.0, -0.03, 0.0);
            if (hit != null || wall || --glob.life <= 0) {
                show(MUD, next, 24, 0.5, 0.1);
                globs.remove(glob);
                if (globs.isEmpty()) {
                    finish(TitanMove.SPIT);
                }
            }
        }
    }

    // --- las burbujas falsas ---

    /** Se hunde del todo. Las burbujas suben de un lado, y él sale del otro: el de verdad no hace ninguna. */
    private void feint() {
        settle(0.2, DRAFT + 2.5);
        if (prey == null) {
            after();
            return;
        }
        if (stateTicks == 1) {
            begin(TitanMove.FEINT, prey);
            // Donde mira el jugador, para que mire ahí.
            Vec3 look = flat(prey.getLookAngle()).normalize();
            Vec3 best = null;
            for (int i = 0; i < 16; i++) {
                double angle = i * Math.PI / 8.0;
                Vec3 spot = prey.position().add(Math.cos(angle) * 8.0, 0.0, Math.sin(angle) * 8.0);
                if (isMud(spot.x, spot.z) && (best == null || flat(spot.subtract(prey.position())).dot(look) > flat(best.subtract(prey.position())).dot(look))) {
                    best = spot;
                }
            }
            from = best == null ? center() : best;
        }
        for (int i = 0; i < 3; i++) {
            bubble(from.add(random.nextGaussian() * 1.4, 0.0, random.nextGaussian() * 1.4), 6);
        }
        if (stateTicks % 9 == 0) {
            level().playSound(null, from.x, home().getY(), from.z, ModSounds.titan("titan_pholiderpeton.bubbles"), getSoundSource(), 3.0F, 0.95F + random.nextFloat() * 0.1F);
        }
        // Mientras, da la vuelta.
        Vec3 away = flat(prey.position().subtract(from)).normalize();
        Vec3 goal = prey.position().add(away.scale(MOUTH + 1.5));
        if (!isMud(goal.x, goal.z)) {
            goal = ambush();
        }
        turnTo(prey.position(), 12.0F);
        slide(goal, TitanConfig.MUD_SWIM.get() * 1.6);
        if (stateTicks >= span()) {
            tricked = true;
            if (flat(prey.position().subtract(position())).length() < MOUTH + LUNGE_TICKS * LUNGE_SPEED + 1.5) {
                act(Act.WARN, 12);
            } else {
                drop(TitanMove.FEINT);
                start(Act.COIL);
            }
        }
    }

    // --- por la carne ---

    private void come() {
        if (meat == null || !meat.isAlive() || stateTicks > 300 || unnoticed == 0) {
            // Vio a alguien: era una trampa.
            fullness = 40;
            meat = null;
            act(Act.RETURN);
            return;
        }
        turnTo(meat.position(), 5.0F);
        double far = flat(meat.position().subtract(position())).length();
        if (far > MOUTH - 0.4) {
            crawl(TitanConfig.MUD_CRAWL.get() * 1.6);
        } else if (far < MOUTH - 2.5) {
            crawl(-0.12);
        } else {
            act(Act.EAT, TitanConfig.MUD_EAT.get());
        }
        settle(0.2);
    }

    /** Termina de salir: arrastra todo el cuerpo a la orilla. */
    private void haul() {
        if (isMud(getX(), getZ())) {
            Vec3 way = flat(position().subtract(center()));
            Vec3 next = position().add((way.length() < 0.5 ? heading(getYRot()) : way.normalize()).scale(0.17));
            setPos(next.x, getY(), next.z);
        }
    }

    /** Con la cabeza en la carne no mira a nadie. Dura poco, y al que se queda le tira un coletazo. */
    private void eat(List<Player> fighters) {
        settle(0.15);
        haul();
        if (stateTicks % 8 == 0) {
            sound(ModSounds.titan("titan_pholiderpeton.eat"), 2.5F, 0.95F + random.nextFloat() * 0.1F);
        }
        if (stateTicks == 40 && meat != null && meat.isAlive()) {
            ItemStack left = meat.getItem().copy();
            left.shrink(1);
            meat.setItem(left);
            if (left.isEmpty()) {
                meat.discard();
            }
        }
        if (stateTicks >= span()) {
            meat = null;
            fullness = TitanConfig.MUD_FULL.get();
            counter(fighters);
        }
    }

    private void goBack() {
        settle(0.15);
        turnTo(center(), 6.0F);
        Vec3 way = flat(center().subtract(position()));
        if (way.length() > 0.5) {
            Vec3 next = position().add(way.normalize().scale(0.34));
            setPos(next.x, getY(), next.z);
        }
        if (isMud(getX(), getZ()) && way.length() < Math.max(7.0, limit(position()) - 6.0)) {
            after();
        }
    }

    // --- lo agarra ---

    private boolean grab(Player player) {
        letGo = false;
        if (!player.startRiding(this, true)) {
            return false;
        }
        finish(bite());
        landed(bite(), player);
        begin(TitanMove.DRAG, player);
        player.hurt(damageSources().mobAttack(this), (float) (TitanConfig.MUD_DAMAGE.get() * 0.5));
        struggle = 0;
        act(Act.DRAG);
        return true;
    }

    private void drag() {
        Entity victim = getFirstPassenger();
        if (victim == null || !victim.isAlive()) {
            free(false);
            drop(TitanMove.DRAG);
            act(Act.SINK);
            return;
        }
        if (stateTicks > 4) {
            // Para atrás, hacia lo hondo.
            slide(center().subtract(heading(getYRot()).scale(MOUTH * 0.6)), 0.25);
            settle(0.14, 20.0);
        }
        if (stateTicks % HOLD == 0) {
            victim.invulnerableTime = 0;
            strike(TitanMove.DRAG, (LivingEntity) victim, TitanConfig.MUD_DRAG_DAMAGE.get(), Vec3.ZERO);
            sound(ModSounds.titan("titan_pholiderpeton.drag"), 2.5F, 0.95F + random.nextFloat() * 0.1F);
        }
        boolean freed = victim instanceof Player player && stateTicks > 5 && HookItem.isHooked(player) || struggle >= TitanConfig.MUD_STRUGGLE.get();
        if (freed || stateTicks > 130) {
            if (freed) {
                begin(TitanMove.DRAG, (Player) victim);
            }
            finish(TitanMove.DRAG);
            free(true);
            sound(ModSounds.titan("titan_pholiderpeton.release"), 3.0F, 1.0F);
            chain = 0;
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

    // --- respira: ahí, y solo ahí, le entra el gas ---

    /** Saca la cabeza lo más cerca del jugador que puede, abre la boca y toma aire. */
    private void breathe() {
        settle(0.45, 0.2);
        if (stateTicks == 1) {
            sound(ModSounds.titan("titan_pholiderpeton.breathe"), 4.0F, 1.0F);
        }
        if (prey != null) {
            turnTo(prey.position(), 3.0F);
        }
        sparkle(ParticleTypes.CLOUD, mouth().add(0.0, 1.2, 0.0), 1, 0.5, 0.01);
        if (stateTicks >= span()) {
            bottles = 0;
            act(Act.SINK);
        }
    }

    /** Si un frasco que pasa por ahí le entra en la boca. */
    public boolean swallows(Vec3 spot) {
        return act() == Act.BREATHE && stateTicks > 2 && spot.distanceTo(mouth().add(0.0, 1.0, 0.0)) < TitanConfig.MUD_GAS_REACH.get();
    }

    /** Vio venir un frasco. Uno lo deja pasar; si le tiran seguido, lo devuelve. */
    public void onBottle(Entity thrown) {
        if (seen < 3 || isAsleep() || act() == Act.SWAT || act() == Act.BREATHE || act() == Act.BLOWN || act() == Act.BEACHED || act() == Act.WHIRL || act() == Act.LEAP) {
            return;
        }
        bottles = tickCount - bottleTick < 100 ? bottles + 1 : 1;
        bottleTick = tickCount;
        if (bottles >= 2) {
            bottle = thrown;
            act(Act.SWAT, 5);
        }
    }

    private void swat() {
        settle(0.4, 0.8);
        if (stateTicks == span() && bottle != null && bottle.isAlive()) {
            Player thrower = bottle instanceof ThrownGasBottle one && one.getOwner() instanceof Player player ? player : prey;
            sound(ModSounds.titan("titan_pholiderpeton.swat"), 3.0F, 0.95F + random.nextFloat() * 0.1F);
            if (thrower != null && bottle instanceof ThrownGasBottle one) {
                begin(TitanMove.SWAT, thrower);
                one.sendBack(this, thrower.position().add(0.0, 0.8, 0.0));
            }
        }
        if (stateTicks >= 34) {
            finish(TitanMove.SWAT);
            bottle = null;
            after();
        }
    }

    public List<LivingEntity> caught(AABB box) {
        return victims(box);
    }

    /** Le explotó en la cara el frasco devuelto. */
    public void onReturned(LivingEntity victim) {
        strike(TitanMove.SWAT, victim, TitanConfig.MUD_DAMAGE.get(), flat(victim.position().subtract(position())).normalize().scale(0.8).add(0.0, 0.5, 0.0));
    }

    // --- el gas ---

    /** Fuera de cuando respira, el gas no le hace nada. */
    @Override
    public void onGas(Vec3 spot) {
        if (seen < 3 || isAsleep() || !isAlive() || !swallows(spot)) {
            return;
        }
        blowUp();
    }

    /** Le reventó adentro de la boca. */
    public void blowUp() {
        discover();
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
        sound(ModSounds.titan("titan_pholiderpeton.gas_burst"), 4.0F, 1.0F);
        sparkle(ParticleTypes.EXPLOSION, position().add(0.0, 2.0, 0.0), 6, 2.5, 0.0);
        sparkle(ParticleTypes.SPLASH, position().add(0.0, 2.5, 0.0), 200, 3.0, 0.4);
        act(Act.BLOWN);
    }

    private void fly() {
        double t = Math.min(1.0, (double) stateTicks / FLIGHT);
        Vec3 spot = from.lerp(to, t);
        setPos(spot.x, spot.y + Math.sin(t * Math.PI) * 5.0, spot.z);
        if (t >= 1.0) {
            sound(ModSounds.titan("titan_pholiderpeton.land"), 3.0F, 1.0F);
            sparkle(ParticleTypes.CAMPFIRE_COSY_SMOKE, position(), 20, 3.0, 0.02);
            act(Act.BEACHED);
        }
    }

    private void beached() {
        settle(0.3);
        if (stateTicks % 12 == 0) {
            sound(ModSounds.titan("titan_pholiderpeton.beached"), 2.5F, 0.95F + random.nextFloat() * 0.1F);
        }
        if (stateTicks >= TitanConfig.MUD_BEACHED.get()) {
            counter(fighters());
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

    // --- el remolino: no se esquiva, hay que clavar el gancho ---

    private void whirl(List<Player> fighters) {
        int warning = span();
        settle(0.2, stateTicks < warning ? DRAFT - 1.0 : DRAFT);
        if (stateTicks == 1) {
            begin(TitanMove.WHIRLPOOL, fighters);
        }
        if (flat(center().subtract(position())).length() > 0.6) {
            slide(center(), TitanConfig.MUD_SWIM.get() * 1.4);
        }
        // Cada vez gira más rápido.
        double k = Math.min(1.0, (double) stateTicks / warning);
        face(getYRot() + (float) (6.0 + 26.0 * k));
        if (stateTicks % Math.max(4, (int) (16 - 12 * k)) == 0) {
            sound(ModSounds.titan("titan_pholiderpeton.whirl"), 4.0F, (float) (0.8 + 0.6 * k));
        }
        double edge = limit(center().add(1.0, 0.0, 0.0));
        // Tres brazos que se van cerrando hacia el medio.
        for (int i = 0; i < 8 + (int) (34 * k); i++) {
            double far = 2.5 + random.nextDouble() * (edge - 2.5);
            double angle = random.nextInt(3) * Math.PI * 2.0 / 3.0 + tickCount * (0.12 + 0.16 * k) + far * 0.26;
            show(i % 5 == 0 ? MUD : i % 2 == 0 ? FOAM : SLUDGE, new Vec3(center().x + Math.cos(angle) * far, home().getY() + 0.2, center().z + Math.sin(angle) * far), 1, 0.12, 0.0);
        }
        if (stateTicks < warning) {
            return;
        }
        for (Player player : fighters) {
            Vec3 way = flat(center().subtract(player.position()));
            double far = way.length();
            if (!HookItem.isHooked(player)) {
                // Tira más fuerte que lo que uno corre, y sube los escalones.
                Vec3 in = way.normalize();
                Vec3 spin = new Vec3(-in.z, 0.0, in.x);
                double pull = 0.62;
                drag(player, in.scale(pull).add(spin.scale(0.22)));
            }
            if (far < 6.5 && stateTicks % 10 == 0) {
                player.invulnerableTime = 0;
                strike(TitanMove.WHIRLPOOL, player, TitanConfig.MUD_DAMAGE.get() * 1.1, new Vec3(0.0, 0.1, 0.0));
            }
        }
        if (stateTicks >= warning + TitanConfig.MUD_WHIRL.get()) {
            finish(TitanMove.WHIRLPOOL);
            chain = 0;
            act(Act.SINK);
        }
    }

    /** Lo arrastra a esa velocidad, haga lo que haga con las piernas. */
    private void drag(Player player, Vec3 speed) {
        Vec3 ahead = player.position().add(speed.normalize().scale(0.8));
        boolean step = player.onGround() && !level().noBlockCollision(player, player.getBoundingBox().move(ahead.subtract(player.position())));
        player.setDeltaMovement(speed.x, step ? 0.42 : Math.min(0.1, player.getDeltaMovement().y), speed.z);
        player.hurtMarked = true;
    }

    // --- las lomas ---

    /** Busca las partes secas adentro de lo que se inunda. */
    private List<Mound> mounds() {
        if (mounds != null) {
            return mounds;
        }
        mounds = new ArrayList<>();
        int far = Mth.ceil(java.util.Arrays.stream(edge).max().orElse(0.0));
        Set<BlockPos> dry = new LinkedHashSet<>();
        for (int dx = -far; dx <= far; dx++) {
            for (int dz = -far; dz <= far; dz++) {
                Vec3 way = new Vec3(dx, 0.0, dz);
                int side = side(way);
                BlockPos pos = home().offset(dx, -1, dz);
                if (way.length() > shore[side] + 0.8 && way.length() < edge[side] - 0.3 && isSoft(level().getBlockState(pos))) {
                    dry.add(pos);
                }
            }
        }
        while (!dry.isEmpty()) {
            Mound mound = new Mound();
            ArrayDeque<BlockPos> next = new ArrayDeque<>(List.of(dry.iterator().next()));
            dry.remove(next.peek());
            while (!next.isEmpty()) {
                BlockPos pos = next.poll();
                mound.columns.add(pos);
                mound.middle = mound.middle.add(Vec3.atBottomCenterOf(pos));
                for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1))) {
                    if (dry.remove(near)) {
                        next.add(near.immutable());
                    }
                }
            }
            mound.middle = mound.middle.scale(1.0 / mound.columns.size());
            // Un borde desparejo no es una loma.
            if (mound.columns.size() >= 6 && mound.columns.size() <= 90) {
                mounds.add(mound);
            }
        }
        return mounds;
    }

    private static boolean isSoft(BlockState state) {
        return state.is(Blocks.MUD) || state.is(Blocks.PACKED_MUD) || state.is(Blocks.CLAY) || state.is(ModBlocks.PEAT.get()) || state.is(BlockTags.DIRT);
    }

    /** Las lomas que siguen en pie, para los que las buscan. */
    public List<Vec3> dryLand() {
        measure();
        return mounds().stream().filter(mound -> mound.gone <= 0).map(mound -> mound.middle).toList();
    }

    /** Se gastan de estar arriba: tiemblan, y se deshacen. Al rato vuelven a asomar. */
    private void wear(List<Player> fighters) {
        if (!floods()) {
            return;
        }
        for (Mound mound : mounds()) {
            if (mound.gone > 0) {
                if (--mound.gone == 0) {
                    scars().heal((ServerLevel) level(), pos -> isOn(mound, pos));
                    fighters.forEach(this::unstick);
                }
                continue;
            }
            boolean used = fighters.stream().anyMatch(player -> player.getY() < home().getY() + 5.0 && isOn(mound, player.blockPosition()));
            mound.worn = Math.max(0, mound.worn + (used ? 1 : tickCount % 3 == 0 ? -1 : 0));
            int most = TitanConfig.MUD_MOUND.get();
            if (mound.worn > most / 2 && tickCount % 4 == 0) {
                sparkle(MUD, mound.middle.add(0.0, 1.6, 0.0), 10, 1.6, 0.05);
                if (tickCount % 12 == 0) {
                    level().playSound(null, mound.middle.x, mound.middle.y, mound.middle.z, SoundEvents.MUD_BREAK, getSoundSource(), 2.0F, 0.5F);
                }
            }
            if (mound.worn >= most) {
                melt(mound);
            }
        }
    }

    private static boolean isOn(Mound mound, BlockPos pos) {
        return mound.columns.stream().anyMatch(column -> column.getX() == pos.getX() && column.getZ() == pos.getZ());
    }

    /** Donde cae él, no queda loma: pero recién cuando se va. */
    private void crumble(Vec3 spot) {
        if (floods()) {
            mounds().stream().filter(mound -> mound.gone <= 0 && flat(mound.middle.subtract(spot)).length() < 7.0).forEach(mound -> mound.worn = Math.max(mound.worn, TitanConfig.MUD_MOUND.get() - TitanConfig.MUD_STRANDED.get() - 12));
        }
    }

    private void melt(Mound mound) {
        ServerLevel level = (ServerLevel) level();
        mound.worn = 0;
        mound.gone = TitanConfig.MUD_MOUND_BACK.get();
        for (BlockPos column : mound.columns) {
            for (int up = 4; up >= 1; up--) {
                BlockPos pos = column.above(up);
                if (isSoft(level.getBlockState(pos)) && level.isEmptyBlock(pos.above())) {
                    scars().set(level, pos, Blocks.AIR.defaultBlockState());
                }
            }
            if (isSoft(level.getBlockState(column)) && level.isEmptyBlock(column.above()) && level.getBlockState(column.below()).blocksMotion()) {
                scars().set(level, column, ModBlocks.FLOOD_MUD.get().defaultBlockState());
            }
        }
        level.playSound(null, mound.middle.x, mound.middle.y, mound.middle.z, SoundEvents.MUD_BREAK, getSoundSource(), 4.0F, 0.4F);
        sparkle(MUD, mound.middle.add(0.0, 1.0, 0.0), 60, 2.0, 0.1);
    }

    /** Partículas que se ven de lejos: las normales se cortan a los 32 bloques. */
    private void show(ParticleOptions kind, Vec3 spot, int amount, double spread, double pace) {
        for (ServerPlayer player : ((ServerLevel) level()).players()) {
            if (player.distanceToSqr(spot) < 6400.0) {
                ((ServerLevel) level()).sendParticles(player, kind, true, spot.x, spot.y, spot.z, amount, spread, spread, spread, pace);
            }
        }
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

    /** Cuánto lleva girando en el remolino, de 0 a 1. Solo para el dibujo. */
    public float whirl(float partialTick) {
        return act() == Act.WHIRL ? Mth.clamp(stateTime(partialTick) / 10.0F, 0.0F, 1.0F) : 0.0F;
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
            case WARN -> TitanClip.once("lunge_warn", t * 30.0 / span(), 3);
            case COIL -> TitanClip.once("coil", t * 18.0 / span(), 3);
            case LEAP -> TitanClip.once("leap", t * 17.0 / LEAP_TICKS, 1);
            case STRANDED -> TitanClip.loop("stranded", 1.0, 2);
            case HEAVE -> TitanClip.once("heave", TitanClip.hit(t, span(), 24.0), 3);
            case SPIT -> t < span() ? TitanClip.once("spit_warn", t * 16.0 / span(), 3) : TitanClip.beat("spit", (t - span()) % 7, 0);
            case FEINT -> TitanClip.loop("swim", 1.4, 3);
            case BREATHE -> TitanClip.once("breathe", t * 36.0 / span(), 2);
            case SWAT -> TitanClip.once("swat", TitanClip.hit(t, span(), 5.0), 1);
            case WHIRL -> TitanClip.loop("whirl", 0.8 + 1.2 * Math.min(1.0, (double) t / span()), 5);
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
            case EAT -> TitanClip.once("eat", (t % 40) * 48.0 / 40.0, 4);
            case BITE -> TitanClip.once("bite", TitanClip.hit(t, 18.0, 11.0), 2);
            // Desde el barro avisa con la cola parada, y a último momento la baja y barre.
            case LASH -> t < span() - 3 ? TitanClip.once("tail_warn", t * 16.0 / (span() - 3), 3) : TitanClip.once("tail_sweep", TitanClip.hit(t, span(), 14.0), 2);
            case SWEEP -> TitanClip.once("tail_sweep", TitanClip.hit(t, span(), 14.0), 2);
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
            case WARN, COIL, HEAVE, SPIT, WHIRL -> Mth.clamp(time / span(), 0.0F, 1.0F) * (0.7F + 0.3F * Mth.sin(time * 1.4F));
            case BITE -> Mth.clamp(time / 18.0F, 0.0F, 1.0F) * 0.8F * (time < 24.0F ? 1.0F : 0.0F);
            case SWEEP, LASH, SWAT -> Mth.clamp(time / span(), 0.0F, 1.0F) * 0.8F * (time < span() + 6 ? 1.0F : 0.0F);
            default -> 0.0F;
        };
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.titan("titan_pholiderpeton.hurt");
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.titan("titan_pholiderpeton.death");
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
        tag.putIntArray("Count", new int[] {count, lastWhirl, lastBreath, rest, chain});
        tag.putInt("Fullness", fullness);
        tag.putDouble("Flood", flood);
        tag.putLongArray("Flight", new long[] {Double.doubleToLongBits(from.x), Double.doubleToLongBits(from.y), Double.doubleToLongBits(from.z), Double.doubleToLongBits(to.x),
                Double.doubleToLongBits(to.y), Double.doubleToLongBits(to.z)});
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        seen = Math.max(1, tag.getInt("PhaseSeen"));
        int[] counts = tag.getIntArray("Count");
        if (counts.length == 5) {
            count = counts[0];
            lastWhirl = counts[1];
            lastBreath = counts[2];
            rest = counts[3];
            chain = counts[4];
        }
        // Al que tenía agarrado no lo guarda.
        if (act() == Act.DRAG) {
            act(Act.SINK);
        }
        fullness = tag.getInt("Fullness");
        flood = tag.getDouble("Flood");
        long[] flight = tag.getLongArray("Flight");
        if (flight.length == 6) {
            from = new Vec3(Double.longBitsToDouble(flight[0]), Double.longBitsToDouble(flight[1]), Double.longBitsToDouble(flight[2]));
            to = new Vec3(Double.longBitsToDouble(flight[3]), Double.longBitsToDouble(flight[4]), Double.longBitsToDouble(flight[5]));
        }
    }
}
