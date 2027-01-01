package io.github.yol17.finalera.registry;

import io.github.yol17.finalera.block.entity.FoundryBlockEntity;
import io.github.yol17.finalera.block.entity.ShowcaseBlockEntity;
import io.github.yol17.finalera.block.entity.RiftCellBlockEntity;
import io.github.yol17.finalera.block.entity.RiftTearBlockEntity;
import io.github.yol17.finalera.block.entity.CoreRiftBlockEntity;
import io.github.yol17.finalera.block.entity.CellDockBlockEntity;
import io.github.yol17.finalera.block.entity.CabinChestBlockEntity;
import io.github.yol17.finalera.block.entity.DepotMouthBlockEntity;
import io.github.yol17.finalera.block.entity.EraDialBlockEntity;
import io.github.yol17.finalera.block.entity.EraChestBlockEntity;
import io.github.yol17.finalera.block.entity.HotStoneOvenBlockEntity;
import io.github.yol17.finalera.block.entity.EraFurnaceBlockEntity;
import io.github.yol17.finalera.block.entity.RoomConsoleBlockEntity;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.entity.DnaExtractorBlockEntity;
import io.github.yol17.finalera.block.entity.IncubatorBlockEntity;
import io.github.yol17.finalera.block.entity.TimeMachineBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, FinalEra.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DnaExtractorBlockEntity>> DNA_EXTRACTOR = TYPES.register("dna_extractor",
            () -> BlockEntityType.Builder.of(DnaExtractorBlockEntity::new, ModBlocks.DNA_EXTRACTOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<IncubatorBlockEntity>> INCUBATOR = TYPES.register("incubator",
            () -> BlockEntityType.Builder.of(IncubatorBlockEntity::new, ModBlocks.INCUBATOR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TimeMachineBlockEntity>> TIME_MACHINE = TYPES.register("time_machine",
            () -> BlockEntityType.Builder.of(TimeMachineBlockEntity::new, ModBlocks.TIME_MACHINE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CellDockBlockEntity>> CELL_DOCK = TYPES.register("cell_dock",
            () -> BlockEntityType.Builder.of(CellDockBlockEntity::new, ModBlocks.CELL_DOCK.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FoundryBlockEntity>> FOUNDRY = TYPES.register("foundry",
            () -> BlockEntityType.Builder.of(FoundryBlockEntity::new, ModBlocks.FOUNDRY_MOUTH.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ShowcaseBlockEntity>> SHOWCASE = TYPES.register("showcase",
            () -> BlockEntityType.Builder.of(ShowcaseBlockEntity::new, ModBlocks.SHOWCASE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DepotMouthBlockEntity>> DEPOT_MOUTH = TYPES.register("depot_mouth",
            () -> BlockEntityType.Builder.of(DepotMouthBlockEntity::new, ModBlocks.DEPOT_MOUTH.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CabinChestBlockEntity>> CABIN_CHEST = TYPES.register("cabin_chest",
            () -> BlockEntityType.Builder.of(CabinChestBlockEntity::new, ModBlocks.CABIN_CHEST.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CoreRiftBlockEntity>> CORE_RIFT = TYPES.register("core_rift",
            () -> BlockEntityType.Builder.of(CoreRiftBlockEntity::new, ModBlocks.CORE_RIFT.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EraDialBlockEntity>> ERA_DIAL = TYPES.register("era_dial",
            () -> BlockEntityType.Builder.of(EraDialBlockEntity::new, ModBlocks.ERA_DIAL.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RiftTearBlockEntity>> RIFT_TEAR = TYPES.register("rift_tear",
            () -> BlockEntityType.Builder.of(RiftTearBlockEntity::new, ModBlocks.RIFT_TEAR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RoomConsoleBlockEntity>> ROOM_CONSOLE = TYPES.register("room_console",
            () -> BlockEntityType.Builder.of(RoomConsoleBlockEntity::new, ModBlocks.ROOM_CONSOLE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EraFurnaceBlockEntity>> ERA_FURNACE = TYPES.register("era_furnace",
            () -> BlockEntityType.Builder.of(EraFurnaceBlockEntity::new, ModBlocks.PEAT_FURNACE.get(), ModBlocks.VOLCANIC_FURNACE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HotStoneOvenBlockEntity>> HOT_STONE_OVEN = TYPES.register("hot_stone_oven",
            () -> BlockEntityType.Builder.of(HotStoneOvenBlockEntity::new, ModBlocks.HOT_STONE_OVEN.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EraChestBlockEntity>> ERA_CHEST = TYPES.register("era_chest",
            () -> BlockEntityType.Builder.of(EraChestBlockEntity::new, ModBlocks.CHITIN_CHEST.get(), ModBlocks.BONE_CHEST.get(), ModBlocks.SEQUOIA_CHEST.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RiftCellBlockEntity>> RIFT_CELL = TYPES.register("rift_cell",
            () -> BlockEntityType.Builder.of(RiftCellBlockEntity::new, ModBlocks.RIFT_CELL.get()).build(null));

    private ModBlockEntities() {
    }
}
