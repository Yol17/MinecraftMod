package io.github.yol17.finalera.gametest;

import com.mojang.authlib.GameProfile;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.titan.TitanArena;
import io.github.yol17.finalera.titan.TitanArthropleura;
import io.github.yol17.finalera.titan.TitanArthropleura.Act;
import io.github.yol17.finalera.titan.TitanConfig;
import io.github.yol17.finalera.titan.TitanPart;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Un jugador que sabe pelear contra el Arthropleura: corre a la velocidad de uno de verdad. Lo usan las pruebas y los videos. */
public class TitanBot extends Player {
    private static final double SPRINT = 0.28;
    public static final float SPEAR = 6.0F;

    private final TitanArthropleura titan;
    private Vec3 tree;
    private Vec3 escape;
    private Vec3 perch;
    private Act last = Act.SLEEP;
    private int swing;
    private boolean bottled;
    public int bottles;
    public int hitsTaken;
    public int hitsGiven;
    private float health = 20.0F;

    public TitanBot(Level level, Vec3 spot, TitanArthropleura titan) {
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

    /** Un tick de juego. Nadie más lo mueve: no está en el mundo. */
    public void play() {
        invulnerableTime = Math.max(0, invulnerableTime - 1);
        if (getHealth() < health - 2.0F) {
            hitsTaken++;
        }
        // Come entre golpe y golpe.
        setHealth(Math.min(20.0F, getHealth() + 0.02F));
        health = getHealth();
        Act act = titan.act();
        if (act != last) {
            changed(act);
            last = act;
        }
        swing--;
        switch (act) {
            case SLEEP -> go(titan.position());
            case ROAR, AIM, SKID, STUN, DIG -> wait(act);
            case WINDUP, CHARGE -> dodge(act);
            case TUNNEL -> bait();
            case RUMBLE, ERUPT -> away(6.0);
            case CURL, ROLL -> lure();
            case STALK, SHAKE, BREACH -> survive(act);
            case KINDLE, BLAZE -> climb();
            case THRASH -> away(14.0);
            case UNCURL -> away(9.0);
            case OPEN -> hit();
            default -> {
            }
        }
    }

    private void changed(Act act) {
        if (act == Act.ROAR || act == Act.AIM || act == Act.DIG) {
            tree = pickTree();
        }
        if (act == Act.DIG) {
            bottled = false;
        }
        escape = null;
        perch = null;
    }

    /** El tronco más cercano que le deje carrera al titán. */
    private Vec3 pickTree() {
        Vec3 best = null;
        for (BlockPos corner : titan.arena().points(TitanArena.TREE)) {
            Vec3 spot = new Vec3(corner.getX() + 1.5, getY(), corner.getZ() + 1.5);
            double far = spot.distanceTo(titan.position());
            if (far > 17.0 && far < 40.0 && (best == null || spot.distanceTo(position()) < best.distanceTo(position()))) {
                best = spot;
            }
        }
        return best == null ? position() : best;
    }

    private void wait(Act act) {
        if (tree == null) {
            tree = pickTree();
        }
        go(tree.add(titan.position().subtract(tree).multiply(1.0, 0.0, 1.0).normalize().scale(4.0)));
    }

    private void dodge(Act act) {
        if (act == Act.WINDUP && titan.stateTime(0.0F) < titan.warning() - 9) {
            return;
        }
        Vec3 way = titan.getForward().multiply(1.0, 0.0, 1.0).normalize();
        Vec3 side = new Vec3(-way.z, 0.0, way.x);
        double lane = side.dot(position().subtract(titan.position()));
        if (Math.abs(lane) < 5.0) {
            go(position().add(side.scale(lane >= 0.0 ? 6.0 : -6.0)));
        }
    }

    /** Lo espera, le deja un frasco abierto y se corre. */
    private void bait() {
        double far = flat(titan.position());
        if (!bottled && far < 11.0) {
            bottled = true;
            BlockPos pos = blockPosition();
            if (level().isEmptyBlock(pos) || level().getBlockState(pos).is(ModBlocks.TITAN_FIRE.get())) {
                level().setBlockAndUpdate(pos, ModBlocks.SWAMP_GAS.get().defaultBlockState());
                bottles++;
            }
        }
        if (bottled) {
            away(30.0);
        }
    }

    private void away(double enough) {
        Vec3 from = position().subtract(titan.position()).multiply(1.0, 0.0, 1.0);
        if (from.length() < enough) {
            go(position().add((from.length() < 0.1 ? new Vec3(1.0, 0.0, 0.0) : from.normalize()).scale(4.0)));
        }
    }

    /** Corre, y cuando tiembla abajo se vuelve por donde vino. */
    private void survive(Act act) {
        if (act == Act.SHAKE) {
            away(6.0);
            return;
        }
        Vec3 out = position().subtract(Vec3.atBottomCenterOf(titan.home())).multiply(1.0, 0.0, 1.0);
        // En ronda, a media distancia del borde.
        Vec3 round = new Vec3(-out.z, 0.0, out.x).normalize().scale(5.0).add(out.normalize().scale(17.0 - out.length()));
        go(position().add(round));
    }

    /** Arriba de la raíz más cercana hasta que se apague. */
    private void climb() {
        if (perch == null) {
            for (BlockPos corner : titan.arena().points(TitanArena.TREE)) {
                for (BlockPos root : BlockPos.betweenClosed(corner.offset(-4, 0, -4), corner.offset(6, 0, 6))) {
                    if (level().getBlockState(root).is(net.minecraft.tags.BlockTags.LOGS) && level().isEmptyBlock(root.above()) && level().isEmptyBlock(root.above(2))) {
                        Vec3 spot = Vec3.atBottomCenterOf(root.above());
                        if (perch == null || spot.distanceTo(position()) < perch.distanceTo(position())) {
                            perch = spot;
                        }
                    }
                }
            }
        }
        if (perch == null) {
            return;
        }
        if (flat(perch) < 0.35) {
            setPos(perch);
        } else {
            go(perch);
        }
    }

    /** Se para atrás de un pozo, y si se le viene encima igual, se corre. */
    private void lure() {
        BlockPos pit = titan.pits().stream().min(java.util.Comparator.comparingDouble(one -> flat(Vec3.atCenterOf(one)))).orElse(null);
        if (pit == null || titan.act() == Act.ROLL && flat(titan.position()) < 7.0) {
            sidestep();
            return;
        }
        Vec3 middle = new Vec3(pit.getX() + 0.5, getY(), pit.getZ() + 0.5);
        Vec3 line = middle.subtract(titan.position()).multiply(1.0, 0.0, 1.0);
        Vec3 spot = middle.add(line.normalize().scale(8.0));
        Vec3 out = spot.subtract(Vec3.atBottomCenterOf(titan.home())).multiply(1.0, 0.0, 1.0);
        go(out.length() > titan.radius() - 2.0 ? middle.add(line.normalize().scale(4.5)) : spot);
    }

    private void sidestep() {
        Vec3 way = titan.getForward().multiply(1.0, 0.0, 1.0).normalize();
        Vec3 to = position().subtract(titan.position());
        if (to.dot(way) < -1.0) {
            return;
        }
        if (escape == null) {
            Vec3 side = new Vec3(-way.z, 0.0, way.x);
            escape = side.scale(side.dot(position().subtract(Vec3.atCenterOf(titan.home()))) > 0.0 ? -1.0 : 1.0);
        }
        if (titan.act() == Act.ROLL && flat(titan.position()) < 16.0) {
            go(position().add(escape.scale(4.0)));
        }
    }

    private void hit() {
        // Se va antes de que se sacuda.
        if (titan.stateTime(0.0F) > TitanConfig.DIZZY.get() - 14) {
            away(14.0);
            return;
        }
        TitanPart belly = (TitanPart) titan.getParts()[2];
        Vec3 way = titan.getForward().multiply(1.0, 0.0, 1.0).normalize();
        Vec3 spot = titan.position().add(way.scale(4.0)).add(new Vec3(-way.z, 0.0, way.x).scale(2.6));
        go(spot);
        if (swing <= 0 && getEyePosition().distanceTo(belly.getBoundingBox().getCenter()) < 4.5) {
            swing = 13;
            if (belly.hurt(level().damageSources().playerAttack(this), SPEAR)) {
                hitsGiven++;
            }
        }
    }

    /** A qué altura se camina: los pozos también. */
    private double feet(Vec3 spot) {
        double y = titan.home().getY();
        for (int down = 0; down < 2 && level().getBlockState(BlockPos.containing(spot.x, y - 0.5, spot.z)).getCollisionShape(level(), BlockPos.containing(spot.x, y - 0.5, spot.z)).isEmpty(); down++) {
            y--;
        }
        return y;
    }

    private double flat(Vec3 spot) {
        return spot.subtract(position()).multiply(1.0, 0.0, 1.0).length();
    }

    private void go(Vec3 goal) {
        Vec3 way = goal.subtract(position()).multiply(1.0, 0.0, 1.0);
        double far = way.length();
        if (far < 0.05) {
            return;
        }
        Vec3 next = position().add(way.scale(Math.min(SPRINT, far) / far));
        // Nunca se sale del campo.
        Vec3 out = next.subtract(Vec3.atBottomCenterOf(titan.home())).multiply(1.0, 0.0, 1.0);
        double edge = titan.radius() - 1.0;
        if (out.length() > edge) {
            next = Vec3.atBottomCenterOf(titan.home()).add(out.normalize().scale(edge));
        }
        setPos(next.x, feet(next), next.z);
        setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
    }
}
