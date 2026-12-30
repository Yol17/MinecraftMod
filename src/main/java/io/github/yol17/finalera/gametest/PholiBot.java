package io.github.yol17.finalera.gametest;

import com.mojang.authlib.GameProfile;
import io.github.yol17.finalera.entity.ThrownGasBottle;
import io.github.yol17.finalera.titan.TitanConfig;
import io.github.yol17.finalera.titan.TitanGround;
import io.github.yol17.finalera.titan.TitanPart;
import io.github.yol17.finalera.titan.TitanPholiderpeton;
import io.github.yol17.finalera.titan.TitanPholiderpeton.Act;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Un jugador que sabe pelear contra el Pholiderpeton: carne, distancia y frascos. */
public class PholiBot extends Player {
    private final TitanPholiderpeton titan;
    private Act last = Act.SLEEP;
    private int swing;
    private int busy;
    private ItemEntity bait;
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
            if (act == Act.DRAG) {
                grabs++;
            }
            last = act;
        }
        busy++;
        swing--;
        if (isPassenger()) {
            if (act == Act.DRAG && busy > 15) {
                hit(0);
            }
            return;
        }
        switch (act) {
            case SLEEP -> go(titan.position());
            case WARN, LUNGE, SWEEP -> flee();
            case EAT, CHASE, BITE, BEACHED -> flank();
            case RETURN -> go(out(28.0));
            default -> bait();
        }
    }

    private double wet() {
        return titan.floods() ? TitanGround.FLOOD : TitanGround.LAGOON;
    }

    private Vec3 out(double far) {
        Vec3 way = position().subtract(Vec3.atBottomCenterOf(titan.home())).multiply(1.0, 0.0, 1.0).normalize();
        return Vec3.atBottomCenterOf(titan.home()).add(way.scale(far));
    }

    /** Deja la carne en la orilla y se aleja; al final, frascos. */
    private void bait() {
        if (titan.phase() == 3) {
            go(out(24.0));
            if (titan.act() == Act.LURK && busy == 30) {
                bottles++;
                ThrownGasBottle bottle = new ThrownGasBottle(level(), this);
                bottle.setPos(titan.getX(), titan.home().getY() + 4.0, titan.getZ());
                level().addFreshEntity(bottle);
            }
            return;
        }
        if ((bait == null || !bait.isAlive()) && titan.act() == Act.LURK && busy > 40) {
            Vec3 spot = out(wet() + 3.0);
            bait = new ItemEntity(level(), spot.x, titan.home().getY() + 0.1, spot.z, new ItemStack(Items.BEEF), 0.0, 0.0, 0.0);
            level().addFreshEntity(bait);
            meats++;
        }
        Vec3 from = bait != null && bait.isAlive() ? bait.position() : Vec3.atBottomCenterOf(titan.home());
        if (from.subtract(position()).multiply(1.0, 0.0, 1.0).length() < TitanConfig.MUD_SUSPICION.get() + 1.5) {
            // Por la orilla, de costado, si ya no hay para dónde alejarse.
            Vec3 far = out(32.0);
            go(far.distanceTo(position()) > 1.0 ? far : position().add(new Vec3(-(far.z - titan.home().getZ()), 0.0, far.x - titan.home().getX()).normalize().scale(4.0)));
        }
    }

    private void flee() {
        Vec3 way = position().subtract(titan.position()).multiply(1.0, 0.0, 1.0);
        Vec3 line = titan.getForward().multiply(1.0, 0.0, 1.0).normalize();
        Vec3 side = new Vec3(-line.z, 0.0, line.x);
        go(titan.act() == Act.SWEEP ? position().add(way.normalize().scale(5.0)) : position().add(side.scale(side.dot(way) >= 0.0 ? 5.0 : -5.0)));
    }

    /** Al costado, a la altura del hombro. */
    private void flank() {
        Vec3 line = titan.getForward().multiply(1.0, 0.0, 1.0).normalize();
        Vec3 side = new Vec3(-line.z, 0.0, line.x);
        double hand = side.dot(position().subtract(titan.position())) >= 0.0 ? 1.0 : -1.0;
        go(titan.position().add(line.scale(2.2)).add(side.scale(hand * 3.0)));
        hit(2);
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

    private void go(Vec3 goal) {
        Vec3 way = goal.subtract(position()).multiply(1.0, 0.0, 1.0);
        double far = way.length();
        if (far < 0.05) {
            return;
        }
        Vec3 next = position().add(way.scale(Math.min(0.28, far) / far));
        Vec3 away = next.subtract(Vec3.atBottomCenterOf(titan.home())).multiply(1.0, 0.0, 1.0);
        double edge = titan.radius() - 1.0;
        if (away.length() > edge) {
            next = Vec3.atBottomCenterOf(titan.home()).add(away.normalize().scale(edge));
        }
        setPos(next.x, titan.home().getY(), next.z);
        setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
    }
}
