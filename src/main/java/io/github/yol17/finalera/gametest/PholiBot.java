package io.github.yol17.finalera.gametest;

import com.mojang.authlib.GameProfile;
import io.github.yol17.finalera.entity.ThrownGasBottle;
import io.github.yol17.finalera.item.HookItem;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.titan.TitanConfig;
import io.github.yol17.finalera.titan.TitanGround;
import io.github.yol17.finalera.titan.TitanPart;
import io.github.yol17.finalera.titan.TitanPholiderpeton;
import io.github.yol17.finalera.titan.TitanPholiderpeton.Act;
import java.util.Comparator;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Un jugador que sabe pelear contra el Pholiderpeton: se esconde, salta las olas, espera el salto hasta lo último y guarda el frasco para la boca. */
public class PholiBot extends Player {
    private static final double SPRINT = 0.28;

    private final TitanPholiderpeton titan;
    private Act last = Act.SLEEP;
    private int swing;
    private int busy;
    private int air = -1;
    private ItemEntity bait;
    private Vec3 side;
    private Vec3 mound;
    private float health = 20.0F;
    public int hitsTaken;
    public int hitsGiven;
    public int meats;
    public int bottles;
    public int grabs;

    public PholiBot(Level level, Vec3 spot, TitanPholiderpeton titan) {
        super(level, BlockPos.containing(spot), 0.0F, new GameProfile(UUID.randomUUID(), "bot"));
        this.titan = titan;
        setPos(spot);
        titan.guests.add(this);
    }

    @Override
    public boolean isSpectator() {
        return false;
    }

    @Override
    public boolean isCreative() {
        return false;
    }

    /** No está en el mundo: lo mueve play(), y el titán cuando lo lleva. */
    @Override
    public void tick() {
    }

    @Override
    public void rideTick() {
        if (getVehicle() != null) {
            getVehicle().positionRider(this);
        }
    }

    public void play() {
        invulnerableTime = Math.max(0, invulnerableTime - 1);
        if (getHealth() < health - 1.0F) {
            hitsTaken++;
        }
        setHealth(Math.min(20.0F, getHealth() + 0.02F));
        health = getHealth();
        Act act = titan.act();
        if (act != last) {
            busy = 0;
            side = null;
            grabs += act == Act.DRAG ? 1 : 0;
            last = act;
        }
        busy++;
        swing--;
        setShiftKeyDown(false);
        if (act != Act.WHIRL && isUsingItem()) {
            stopUsingItem();
        }
        if (isPassenger()) {
            if (act == Act.DRAG && busy > 15) {
                hit(0);
            }
            return;
        }
        // La ola se salta, haga lo que haga.
        if (air < 0 && titan.nextWave(this) < 3.0) {
            air = 0;
        }
        switch (act) {
            case SLEEP -> go(titan.position());
            case WARN, LUNGE -> aside(act == Act.LUNGE || busy > titan.warning() - 8);
            case COIL -> hold();
            case LEAP -> aside(busy >= 7);
            case SWEEP, LASH, SWAT -> flee();
            case EAT, STRANDED, BEACHED -> flank(act);
            case FEINT -> go(out(wet() + 9.0));
            case BREATHE -> feed();
            case WHIRL -> hook();
            default -> wait(act);
        }
        if (air >= 0) {
            // Un salto de los de verdad: doce ticks, un bloque y cuarto.
            air++;
            setPos(getX(), feet(position()) + 1.25 * Math.sin(Math.PI * air / 12.0), getZ());
            air = air >= 12 ? -1 : air;
        }
    }

    private double wet() {
        return titan.floods() ? TitanGround.FLOOD : TitanGround.LAGOON;
    }

    private Vec3 out(double far) {
        Vec3 way = position().subtract(Vec3.atBottomCenterOf(titan.home())).multiply(1.0, 0.0, 1.0).normalize();
        return Vec3.atBottomCenterOf(titan.home()).add(way.scale(far));
    }

    private void wait(Act act) {
        if (titan.phase() == 1) {
            hide(act);
        } else if (titan.phase() == 2) {
            // De carnada, en la loma más cercana que siga en pie.
            mound = titan.dryLand().stream().min(Comparator.comparingDouble(spot -> flat(spot))).orElse(out(wet() + 4.0));
            go(mound);
        } else {
            go(out(wet() + 3.0));
        }
    }

    /** Deja la carne y se esconde, agachado y lejos. */
    private void hide(Act act) {
        if ((bait == null || !bait.isAlive()) && act == Act.LURK && busy > 3) {
            Vec3 spot = out(wet() + 3.0);
            bait = new ItemEntity(level(), spot.x, titan.home().getY() + 0.1, spot.z, new ItemStack(Items.BEEF), 0.0, 0.0, 0.0);
            level().addFreshEntity(bait);
            meats++;
        }
        Vec3 from = bait != null && bait.isAlive() ? bait.position() : Vec3.atBottomCenterOf(titan.home());
        Vec3 way = from.subtract(Vec3.atBottomCenterOf(titan.home())).multiply(1.0, 0.0, 1.0);
        Vec3 round = way.length() < 1.0 ? out(26.0) : Vec3.atBottomCenterOf(titan.home()).add(way.normalize().yRot(0.62F).scale(25.0));
        if (flat(round) > 1.0) {
            go(round);
        } else {
            setShiftKeyDown(true);
        }
    }

    private void hold() {
        // Quieto, para que apunte acá.
    }

    private void aside(boolean now) {
        if (!now) {
            return;
        }
        if (side == null) {
            Vec3 line = titan.getForward().multiply(1.0, 0.0, 1.0).normalize();
            Vec3 left = new Vec3(-line.z, 0.0, line.x);
            side = left.scale(left.dot(position().subtract(titan.position())) >= 0.0 ? 1.0 : -1.0);
        }
        go(position().add(side.scale(4.0)));
    }

    private void flee() {
        Vec3 way = position().subtract(titan.position()).multiply(1.0, 0.0, 1.0).normalize();
        go(position().add(way.scale(5.0)));
    }

    /** Un frasco derecho a la boca, con lo que tarda en llegar. */
    private void feed() {
        go(out(wet() + 3.0));
        if (busy == 14) {
            bottles++;
            ThrownGasBottle bottle = new ThrownGasBottle(level(), this);
            bottle.setPos(titan.maw().add(0.0, 1.0, 0.0));
            level().addFreshEntity(bottle);
        }
    }

    private void hook() {
        go(out(wet() + 6.0));
        if (busy == 30) {
            setItemInHand(InteractionHand.MAIN_HAND, ModItems.HOOK.toStack());
            setXRot(80.0F);
            ModItems.HOOK.get().use(level(), this, InteractionHand.MAIN_HAND);
        }
        if (busy > titan.warning() && !HookItem.isHooked(this)) {
            // Sin gancho, se lo lleva.
            setPos(position().add(getDeltaMovement().multiply(1.0, 0.0, 1.0)));
        }
    }

    /** Al costado, a la altura del hombro, y se va antes de que se dé cuenta. */
    private void flank(Act act) {
        int total = act == Act.EAT ? TitanConfig.MUD_EAT.get() : act == Act.STRANDED ? TitanConfig.MUD_STRANDED.get() : TitanConfig.MUD_BEACHED.get();
        if (busy > total - 13) {
            flee();
            return;
        }
        Vec3 line = titan.getForward().multiply(1.0, 0.0, 1.0).normalize();
        Vec3 left = new Vec3(-line.z, 0.0, line.x);
        double hand = left.dot(position().subtract(titan.position())) >= 0.0 ? 2.9 : -2.9;
        go(titan.position().add(line.scale(3.0)).add(left.scale(hand)));
        hit(2);
        hit(1);
    }

    private void hit(int part) {
        TitanPart target = (TitanPart) titan.getParts()[part];
        if (swing <= 0 && getEyePosition().distanceTo(target.getBoundingBox().getCenter()) < 4.4) {
            swing = 13;
            if (target.hurt(level().damageSources().playerAttack(this), TitanBot.SPEAR)) {
                hitsGiven++;
            }
        }
    }

    private double flat(Vec3 spot) {
        return spot.subtract(position()).multiply(1.0, 0.0, 1.0).length();
    }

    /** Arriba de las lomas, o adentro del barro hasta la cintura. */
    private double feet(Vec3 spot) {
        for (int up = 2; up >= -1; up--) {
            BlockPos pos = BlockPos.containing(spot.x, titan.home().getY() + up - 0.5, spot.z);
            if (!level().getBlockState(pos).getCollisionShape(level(), pos).isEmpty() && level().isEmptyBlock(pos.above())) {
                return pos.getY() + 1.0;
            }
        }
        return titan.home().getY() - 1.0;
    }

    private void go(Vec3 goal) {
        Vec3 way = goal.subtract(position()).multiply(1.0, 0.0, 1.0);
        double far = way.length();
        if (far < 0.05) {
            return;
        }
        Vec3 next = position().add(way.scale(Math.min(SPRINT, far) / far));
        Vec3 from = next.subtract(Vec3.atBottomCenterOf(titan.home())).multiply(1.0, 0.0, 1.0);
        double edge = titan.radius() - 1.0;
        if (from.length() > edge) {
            next = Vec3.atBottomCenterOf(titan.home()).add(from.normalize().scale(edge));
        }
        setPos(next.x, feet(next), next.z);
        setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
    }
}
