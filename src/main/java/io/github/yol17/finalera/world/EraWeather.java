package io.github.yol17.finalera.world;

import io.github.yol17.finalera.ship.Interior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.horse.SkeletonHorse;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.level.storage.WorldData;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.level.SleepFinishedTimeEvent;

/** El cielo propio de una época. Las que no tienen clima definido siguen el del presente. */
public class EraWeather extends DerivedLevelData {
    public static final int CYCLE = 16000;
    private final Era era;

    /**
     * Qué parte del tiempo llueve y qué parte truena, de 0 a 1, y hasta dónde deja ver la neblina con cielo abierto y con lluvia.
     * Sin neblina, sight es cero.
     */
    public record Climate(double rain, double storm, float sight, float rainSight, int mist) {
    }

    /** Nulo si no tiene. */
    public static Climate of(Era era) {
        return switch (era) {
            case PANTANO -> new Climate(0.85, 0.55, 112.0F, 70.0F, 0x8F9E8C);
            // El clima se secó: llueve poco, y lo que hay son tormentas que prenden fuego.
            case QUEMADO -> new Climate(0.12, 0.1, 150.0F, 110.0F, 0xC4AE88);
            case CENIZA -> new Climate(0.35, 0.12, 170.0F, 110.0F, 0xB9B6AC);
            case SALINA -> new Climate(0.1, 0.03, 0.0F, 0.0F, 0);
            case POLAR -> new Climate(0.5, 0.05, 135.0F, 90.0F, 0x9FB0B4);
            case SABANA -> new Climate(0.25, 0.12, 0.0F, 0.0F, 0);
            default -> null;
        };
    }

    public EraWeather(Era era, WorldData world, ServerLevelData present) {
        super(world, present);
        this.era = era;
    }

    /** En qué momento del ciclo está. Al Carbonífero se llega en plena tormenta; a las demás, con buen tiempo. */
    private static double phase(Era era, long time) {
        return Math.floorMod(time + (era == Era.PANTANO ? 800L : 9600L + era.millions * 7L), (long) CYCLE) / (double) CYCLE;
    }

    public static boolean rains(Era era, long time) {
        return phase(era, time) < of(era).rain;
    }

    public static boolean storms(Era era, long time) {
        return phase(era, time) < of(era).storm;
    }

    @Override
    public boolean isRaining() {
        return rains(era, getGameTime());
    }

    @Override
    public boolean isThundering() {
        return storms(era, getGameTime());
    }

    /** Adentro de la máquina, por las ventanas se ve el mismo tiempo que afuera. */
    private static class Borrowed extends DerivedLevelData {
        private static ServerLevel outside;

        Borrowed(WorldData world, ServerLevelData present) {
            super(world, present);
        }

        @Override
        public boolean isRaining() {
            return outside != null && outside.getLevelData().isRaining();
        }

        @Override
        public boolean isThundering() {
            return outside != null && outside.getLevelData().isThundering();
        }
    }

    /** Qué época tiene del otro lado del vidrio la máquina que está ocupada. */
    public static void follow(ServerLevel outside) {
        Borrowed.outside = outside;
    }

    public static void install(ServerLevel level) {
        if (level.dimension() == Interior.LEVEL) {
            Borrowed.outside = null;
            Borrowed sky = new Borrowed(level.getServer().getWorldData(), level.getServer().getWorldData().overworldData());
            level.serverLevelData = sky;
            level.levelData = sky;
        }
        Era era = Era.of(level.dimension());
        if (era != null && of(era) != null) {
            EraWeather weather = new EraWeather(era, level.getServer().getWorldData(), level.getServer().getWorldData().overworldData());
            level.serverLevelData = weather;
            level.levelData = weather;
        }
    }

    public static void onLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level) {
            install(level);
        }
    }

    /** La hora es una sola y la lleva el presente: si se duerme en otra época, hay que adelantarla allá. */
    public static void onWake(SleepFinishedTimeEvent event) {
        if (event.getLevel() instanceof ServerLevel level && (Era.of(level.dimension()) != null || level.dimension() == Interior.LEVEL)) {
            level.getServer().overworld().setDayTime(event.getNewTime());
        }
    }

    /** Un rayo a veces trae un caballo esqueleto. Acá faltan cientos de millones de años para los caballos. */
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof SkeletonHorse && Era.of(event.getLevel().dimension()) != null) {
            event.setCanceled(true);
        }
    }

    /** Hasta dónde deja ver la neblina. Se cierra con la lluvia y va y viene sola. */
    public static float sight(Climate climate, long time, float partial, float rain) {
        double drift = Math.sin((time % 240000L + partial) / 900.0) * 14.0 + Math.sin((time % 240000L + partial) / 370.0) * 6.0;
        return (float) (Mth.lerp(rain, climate.sight, climate.rainSight) + drift);
    }
}
