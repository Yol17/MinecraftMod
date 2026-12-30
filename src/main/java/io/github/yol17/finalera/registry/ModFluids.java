package io.github.yol17.finalera.registry;

import io.github.yol17.finalera.FinalEra;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModFluids {
    private static final DeferredRegister<FluidType> TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, FinalEra.MOD_ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, FinalEra.MOD_ID);

    /** Mucho más espesa que la lava: corre poco, despacio, y no se nada. */
    public static final DeferredHolder<FluidType, FluidType> TAR_TYPE = TYPES.register("tar", () -> new FluidType(FluidType.Properties.create()
            .descriptionId("block.finalera.tar").density(3000).viscosity(9000).canSwim(false).canDrown(true).supportsBoating(false).motionScale(0.001)
            .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL_LAVA).sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA)));
    public static final DeferredHolder<Fluid, FlowingFluid> TAR = FLUIDS.register("tar", () -> new BaseFlowingFluid.Source(tar()));
    public static final DeferredHolder<Fluid, FlowingFluid> FLOWING_TAR = FLUIDS.register("flowing_tar", () -> new BaseFlowingFluid.Flowing(tar()));

    /** Barro líquido: denso y turbio, pero se nada. No corre: ver SwampMudBlock. */
    public static final DeferredHolder<FluidType, FluidType> MUD_TYPE = TYPES.register("swamp_mud", () -> new FluidType(FluidType.Properties.create()
            .descriptionId("block.finalera.swamp_mud").density(1800).viscosity(3000).canSwim(true).canDrown(true).canExtinguish(true).supportsBoating(true).fallDistanceModifier(0.0F).motionScale(0.0)));
    public static final DeferredHolder<Fluid, FlowingFluid> MUD = FLUIDS.register("swamp_mud", () -> new BaseFlowingFluid.Source(mud()));
    public static final DeferredHolder<Fluid, FlowingFluid> FLOWING_MUD = FLUIDS.register("flowing_swamp_mud", () -> new BaseFlowingFluid.Flowing(mud()));

    private static BaseFlowingFluid.Properties mud() {
        return new BaseFlowingFluid.Properties(MUD_TYPE, MUD, FLOWING_MUD).block(ModBlocks.SWAMP_MUD).levelDecreasePerBlock(7).slopeFindDistance(1).tickRate(60).explosionResistance(100.0F);
    }

    private static BaseFlowingFluid.Properties tar() {
        return new BaseFlowingFluid.Properties(TAR_TYPE, TAR, FLOWING_TAR).bucket(ModItems.TAR_BUCKET).block(ModBlocks.TAR)
                .levelDecreasePerBlock(3).slopeFindDistance(2).tickRate(50).explosionResistance(100.0F);
    }

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        FLUIDS.register(bus);
    }

    private ModFluids() {
    }
}
