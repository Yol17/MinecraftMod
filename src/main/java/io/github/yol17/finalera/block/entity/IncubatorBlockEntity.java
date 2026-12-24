package io.github.yol17.finalera.block.entity;

import io.github.yol17.finalera.ship.Room;
import io.github.yol17.finalera.ship.Interior;
import io.github.yol17.finalera.block.IncubatorBlock;
import io.github.yol17.finalera.entity.Dinosaur;
import io.github.yol17.finalera.item.GeneticItem;
import io.github.yol17.finalera.registry.ModBlockEntities;
import io.github.yol17.finalera.registry.ModDataComponents;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Empolla un huevo mientras tenga una fuente de calor debajo. Si se enfría, espera. */
public class IncubatorBlockEntity extends BlockEntity {
    public static final int HATCH_TICKS = 2400;
    private static final double IMPRINT_RANGE = 8.0;

    private ItemStack egg = ItemStack.EMPTY;
    private int progress;

    public IncubatorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.INCUBATOR.get(), pos, state);
    }

    public static boolean accepts(ItemStack stack) {
        return stack.getItem() instanceof GeneticItem item && stack.is(ModItems.egg(item.species(), 0).getItem());
    }

    public boolean insert(ItemStack stack) {
        if (!egg.isEmpty() || !accepts(stack)) {
            return false;
        }
        egg = stack.copyWithCount(1);
        progress = 0;
        setChanged();
        level.setBlock(worldPosition, getBlockState().setValue(IncubatorBlock.EGG, true), Block.UPDATE_ALL);
        return true;
    }

    public ItemStack takeEgg() {
        ItemStack taken = egg;
        egg = ItemStack.EMPTY;
        progress = 0;
        setChanged();
        if (!taken.isEmpty()) {
            level.setBlock(worldPosition, getBlockState().setValue(IncubatorBlock.EGG, false), Block.UPDATE_ALL);
        }
        return taken;
    }

    /** Lo que cae al romper la incubadora, sin tocar el bloque que ya no está. */
    public ItemStack eggToDrop() {
        return egg;
    }

    public static boolean isWarm(Level level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.is(ModTags.INCUBATOR_HEAT)
                && (!below.hasProperty(BlockStateProperties.LIT) || below.getValue(BlockStateProperties.LIT));
    }

    public Component status() {
        if (egg.isEmpty()) {
            return Component.translatable("message.finalera.incubator_empty");
        }
        return Component.translatable(isWarm(level, worldPosition) ? "message.finalera.incubator" : "message.finalera.incubator_cold",
                progress * 100 / HATCH_TICKS);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, IncubatorBlockEntity machine) {
        if (machine.egg.isEmpty() || !isWarm(level, pos)) {
            return;
        }
        // En la sala de incubación, dos, tres y cuatro veces más rápido.
        int speed = 1 + Interior.stage(level, pos, Room.INCUBATOR);
        machine.progress += speed;
        if (machine.progress % 20 < speed) {
            machine.setChanged();
        }
        // Al final el huevo se mueve cada vez más seguido.
        if (machine.progress > HATCH_TICKS * 3 / 4 && machine.progress % (machine.progress > HATCH_TICKS * 9 / 10 ? 20 : 60) < speed) {
            level.playSound(null, pos, SoundEvents.TURTLE_EGG_CRACK, SoundSource.BLOCKS, 0.7F, 0.9F);
        }
        if (machine.progress >= HATCH_TICKS) {
            machine.hatch((ServerLevel) level, pos);
        }
    }

    private void hatch(ServerLevel level, BlockPos pos) {
        ItemStack hatching = takeEgg();
        int stage = Interior.stage(level, pos, Room.INCUBATOR);
        hatch(level, pos, hatching, stage);
        // En la sala completa, uno de cada cuatro huevos trae mellizos.
        if (stage >= 3 && level.random.nextInt(4) == 0 && !hatching.getOrDefault(ModDataComponents.WILD.get(), false)) {
            hatch(level, pos, hatching, stage);
            Player witness = level.getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), IMPRINT_RANGE, false);
            if (witness != null) {
                witness.displayClientMessage(Component.translatable("message.finalera.twins"), true);
            }
        }
    }

    private static void hatch(ServerLevel level, BlockPos pos, ItemStack hatching, int stage) {
        if (!(hatching.getItem() instanceof GeneticItem item)) {
            return;
        }
        int genome = hatching.getOrDefault(ModDataComponents.GENOME.get(), 0);
        level.playSound(null, pos, SoundEvents.TURTLE_EGG_HATCH, SoundSource.BLOCKS, 1.0F, 0.9F);
        Dinosaur baby = item.species().type().create(level);
        if (baby == null) {
            return;
        }
        baby.setBaby(true);
        baby.moveTo(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
        boolean wild = hatching.getOrDefault(ModDataComponents.WILD.get(), false);
        if (!wild) {
            baby.becomeClone(genome);
            baby.setTrait(hatching.get(ModDataComponents.TRAIT.get()));
        }
        baby.setPersistenceRequired();
        level.addFreshEntity(baby);
        Player witness = level.getNearestPlayer(baby, IMPRINT_RANGE);
        if (witness != null && wild) {
            witness.displayClientMessage(Component.translatable("message.finalera.wild_hatched"), true);
        } else if (witness != null) {
            baby.imprint(witness);
            // Desde el segundo nivel nacen ya encariñados.
            baby.addTrust(stage >= 2 ? 25 : 0);
            witness.displayClientMessage(Component.translatable("message.finalera.imprinted." + item.species().getSerializedName()), true);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!egg.isEmpty()) {
            tag.put("Egg", egg.save(registries));
        }
        tag.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        egg = ItemStack.parseOptional(registries, tag.getCompound("Egg"));
        progress = tag.getInt("Progress");
    }
}
