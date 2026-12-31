package io.github.yol17.finalera.gametest;

import com.mojang.authlib.GameProfile;
import io.github.yol17.finalera.titan.Titan;
import io.github.yol17.finalera.titan.TitanPart;
import java.util.Arrays;
import java.util.Comparator;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** El que llega por primera vez: corre hacia el titán, pega cuando puede y se corre tarde. No sabe ningún truco. */
public class NovatoBot extends Player {
    private final Titan titan;
    private int swing;
    private int flee;
    private float health = 20.0F;
    public int hitsTaken;
    public int hitsGiven;

    public NovatoBot(Level level, Vec3 spot, Titan titan) {
        super(level, BlockPos.containing(spot), 0.0F, new GameProfile(UUID.randomUUID(), "novato"));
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
            // Recién se corre después de que le pegaron.
            flee = 25;
        }
        setHealth(Math.min(20.0F, getHealth() + 0.012F));
        health = getHealth();
        swing--;
        flee--;
        TitanPart near = Arrays.stream(titan.getParts()).map(TitanPart.class::cast).min(Comparator.comparingDouble(part -> part.distanceToSqr(this))).orElseThrow();
        if (swing <= 0 && getEyePosition().distanceTo(near.getBoundingBox().getCenter()) < 4.4) {
            swing = 13;
            hitsGiven += near.hurt(level().damageSources().playerAttack(this), TitanBot.SPEAR) ? 1 : 0;
        }
        if (isPassenger()) {
            return;
        }
        Vec3 way = near.position().subtract(position()).multiply(1.0, 0.0, 1.0);
        if (way.length() > 0.5) {
            Vec3 step = way.normalize().scale(flee > 0 ? -0.28 : Math.min(0.28, Math.max(0.0, way.length() - 2.0)));
            Vec3 next = position().add(step);
            Vec3 out = next.subtract(Vec3.atBottomCenterOf(titan.home())).multiply(1.0, 0.0, 1.0);
            if (out.length() < titan.radius() - 1.0) {
                setPos(next.x, titan.home().getY(), next.z);
            }
            setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
        }
    }
}
