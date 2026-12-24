package io.github.yol17.finalera.world;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.horse.SkeletonHorse;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.level.storage.WorldData;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.level.SleepFinishedTimeEvent;

/** El cielo del Carbonífero: casi siempre llueve, la mitad del tiempo con tormenta eléctrica. Las demás épocas siguen el clima del presente. */
public class EraWeather extends DerivedLevelData {
    public static final int CYCLE = 16000;
    private static final int CLEAR = 2400;
    private static final int STORM = 6000;

    public EraWeather(WorldData world, ServerLevelData present) {
        super(world, present);
    }

    /** Arranca en plena tormenta, sigue con lluvia, se abre un rato y vuelve a cargarse. */
    public static boolean rains(long time) {
        long phase = Math.floorMod(time + STORM, (long) CYCLE);
        return phase >= CLEAR;
    }

    public static boolean storms(long time) {
        long phase = Math.floorMod(time + STORM, (long) CYCLE);
        return phase >= STORM - 800 && phase < CYCLE - 1600;
    }

    @Override
    public boolean isRaining() {
        return rains(getGameTime());
    }

    @Override
    public boolean isThundering() {
        return storms(getGameTime());
    }

    public static void install(ServerLevel level) {
        EraWeather weather = new EraWeather(level.getServer().getWorldData(), level.getServer().getWorldData().overworldData());
        level.serverLevelData = weather;
        level.levelData = weather;
    }

    public static void onLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Era.PANTANO.dimension) {
            install(level);
        }
    }

    /** La hora es una sola y la lleva el presente: si se duerme en otra época, hay que adelantarla allá. */
    public static void onWake(SleepFinishedTimeEvent event) {
        if (event.getLevel() instanceof ServerLevel level && Era.of(level.dimension()) != null) {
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
    public static float sight(long time, float partial, float rain) {
        double drift = Math.sin((time % 240000L + partial) / 900.0) * 14.0 + Math.sin((time % 240000L + partial) / 370.0) * 6.0;
        return (float) (Mth.lerp(rain, 112.0F, 70.0F) + drift);
    }
}
