package io.github.yol17.finalera.gametest;

import com.mojang.authlib.GameProfile;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.titan.TitanArena;
import io.github.yol17.finalera.titan.TitanMeganeura;
import io.github.yol17.finalera.titan.TitanMeganeura.Act;
import io.github.yol17.finalera.titan.TitanPart;
import java.util.Comparator;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Un jugador que sabe pelear contra la Meganeura. Entre plataformas va a la velocidad del gancho; parado, a la de correr. No se cae. */
public class MegaBot extends Player {
    private final TitanMeganeura titan;
    private Act last = Act.SLEEP;
    private int swing;
    private int busy;
    private Vec3 escape;
    private float health = 20.0F;
    public int hitsTaken;
    public int hitsGiven;
    public int carried;
    public int thrown;
    public double windiest;

    public MegaBot(Level level, Vec3 spot, TitanMeganeura titan) {
        super(level, BlockPos.containing(spot), 0.0F, new GameProfile(UUID.randomUUID(), "bot"));
        this.titan = titan;
        setPos(spot);
        setItemInHand(InteractionHand.MAIN_HAND, ModItems.HOOK.toStack());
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
        windiest = Math.max(windiest, getDeltaMovement().horizontalDistance());
        setDeltaMovement(Vec3.ZERO);
        Act act = titan.act();
        if (act != last) {
            busy = 0;
            escape = null;
            if (act == Act.CARRY) {
                carried++;
            }
            if (last == Act.BUCK && !isPassenger()) {
                thrown++;
            }
            last = act;
        }
        busy++;
        swing--;
        setShiftKeyDown(act == Act.GUST);
        boolean grip = act == Act.CARRY && busy > 12 || act == Act.BUCK;
        if (grip && !isUsingItem()) {
            startUsingItem(InteractionHand.MAIN_HAND);
        } else if (!grip && isUsingItem()) {
            stopUsingItem();
        }
        if (isPassenger()) {
            if (act == Act.RIDDEN) {
                hit(2);
            }
            return;
        }
        switch (act) {
            case SLEEP -> go(titan.position(), 0.28);
            case REST, GUST, STUNNED -> {
                Vec3 way = titan.getForward().multiply(1.0, 0.0, 1.0).normalize();
                go(titan.position().add(way.scale(0.9)).add(new Vec3(-way.z, 0.0, way.x).scale(2.4)), 0.7);
                hit(1);
            }
            case DASH -> dodge();
            default -> wait(act);
        }
    }

    private void wait(Act act) {
        if (titan.phase() == 2) {
            // Al lado de la punta más baja: ahí tiene que venir.
            BlockPos tip = titan.arena().points(TitanArena.TIP).stream().min(Comparator.comparingInt(BlockPos::getY)).orElseThrow();
            go(Vec3.atBottomCenterOf(tip), 0.7);
        } else if (act != Act.AIM) {
            BlockPos deck = titan.arena().points(TitanArena.PERCH).stream().min(Comparator.comparingInt(BlockPos::getY)).orElseThrow();
            go(Vec3.atBottomCenterOf(deck), 0.7);
        }
    }

    /** Corre de costado cuando ya la tiene encima. En la última fase se deja agarrar. */
    private void dodge() {
        if (titan.phase() == 3 || distanceTo(titan) > 18.0) {
            return;
        }
        if (escape == null) {
            Vec3 way = position().subtract(titan.position()).multiply(1.0, 0.0, 1.0).normalize();
            escape = position().add(new Vec3(-way.z, 0.0, way.x).scale(5.0));
        }
        go(escape, 0.28);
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

    private void go(Vec3 goal, double pace) {
        Vec3 way = goal.subtract(position());
        double far = way.length();
        if (far > 0.02) {
            setPos(position().add(way.scale(Math.min(pace, far) / far)));
            if (way.horizontalDistance() > 0.05) {
                setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
            }
        }
    }
}
