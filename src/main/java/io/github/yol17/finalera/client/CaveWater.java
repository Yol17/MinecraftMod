package io.github.yol17.finalera.client;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.PaleoMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.FastColor;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** El agua de las cuevas del Carbonífero es clara: la filtró la roca. La del pantano sigue oscura, y en las bocas una pasa de a poco a la otra. */
@EventBusSubscriber(modid = FinalEra.MOD_ID, value = Dist.CLIENT)
public final class CaveWater {
    /** Casi sin color y mucho más transparente que la común. */
    private static final int CLEAR = 0x66C4EDEA;
    /** La del lago subterráneo, que nunca vio el sol. */
    private static final int DARK = 0xCC16282C;

    /** Se llama también desde los hilos que arman los chunks: solo lee. */
    public static int tint(FluidState state, BlockAndTintGetter level, BlockPos pos, int usual) {
        if (!state.is(FluidTags.WATER) || !covers(Minecraft.getInstance().level)) {
            return usual;
        }
        int sky = Math.max(level.getBrightness(LightLayer.SKY, pos), level.getBrightness(LightLayer.SKY, pos.above()));
        return sky >= 12 ? usual : FastColor.ARGB32.lerp(sky / 12.0F, pos.getY() <= io.github.yol17.finalera.world.CaveSite.LAKE_LEVEL && pos.getY() > -10 ? DARK : CLEAR, usual);
    }

    private static boolean covers(ClientLevel level) {
        Era era = level == null ? null : Era.of(level.dimension());
        return era != null && PaleoMap.covers(era);
    }

    /** Buceando en una cueva, la niebla del agua toma la luz que haya cerca. */
    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (event.getCamera().getFluidInCamera() != FogType.WATER || !covers(level) || !level.getFluidState(event.getCamera().getBlockPosition()).is(FluidTags.WATER)) {
            return;
        }
        BlockPos pos = event.getCamera().getBlockPosition();
        float cave = 1.0F - Math.min(1.0F, level.getBrightness(LightLayer.SKY, pos) / 12.0F);
        float light = 0.12F + 0.88F * level.getBrightness(LightLayer.BLOCK, pos) / 15.0F;
        event.setRed(event.getRed() + (0.16F * light - event.getRed()) * cave);
        event.setGreen(event.getGreen() + (0.36F * light - event.getGreen()) * cave);
        event.setBlue(event.getBlue() + (0.38F * light - event.getBlue()) * cave);
    }

    private CaveWater() {
    }
}
