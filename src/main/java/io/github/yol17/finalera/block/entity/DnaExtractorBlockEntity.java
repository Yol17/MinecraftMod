package io.github.yol17.finalera.block.entity;

import io.github.yol17.finalera.block.DnaExtractorBlock;
import io.github.yol17.finalera.fossil.BoneCondition;
import io.github.yol17.finalera.item.FossilItem;
import io.github.yol17.finalera.registry.ModBlockEntities;
import io.github.yol17.finalera.registry.ModDataComponents;
import io.github.yol17.finalera.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Gasta un ámbar por hueso y junta ADN hasta completar una muestra. */
public class DnaExtractorBlockEntity extends BlockEntity {
    public static final int PROCESS_TICKS = 100;
    public static final int SAMPLE = 100;
    public static final int MAX_AMBER = 16;

    private int amber;
    private int dna;
    private int pending;
    private int ticksLeft;

    public DnaExtractorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DNA_EXTRACTOR.get(), pos, state);
    }

    /** Un esqueleto intacto alcanza para una muestra y sobra un poco. */
    private static int yield(ItemStack stack) {
        if (stack.is(ModItems.BONE_FRAGMENT.get())) {
            return 3;
        }
        if (stack.getItem() instanceof FossilItem && !stack.is(ModItems.PLASTERED_FOSSIL.get())) {
            return stack.getOrDefault(ModDataComponents.CONDITION.get(), BoneCondition.INTACT) == BoneCondition.INTACT ? 25 : 15;
        }
        return 0;
    }

    public static boolean accepts(ItemStack stack) {
        return stack.is(ModItems.AMBER.get()) || yield(stack) > 0;
    }

    /** @return si usó una unidad del objeto */
    public boolean insert(ItemStack stack) {
        if (stack.is(ModItems.AMBER.get())) {
            if (amber >= MAX_AMBER) {
                return false;
            }
            amber++;
            setChanged();
            return true;
        }
        if (ticksLeft > 0 || amber == 0 || yield(stack) == 0) {
            return false;
        }
        amber--;
        pending = yield(stack);
        ticksLeft = PROCESS_TICKS;
        setLit(true);
        return true;
    }

    public Component status() {
        return Component.translatable(ticksLeft > 0 ? "message.finalera.extractor_busy"
                : amber == 0 ? "message.finalera.needs_amber" : "message.finalera.extractor", dna, amber);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DnaExtractorBlockEntity machine) {
        if (machine.ticksLeft == 0 || --machine.ticksLeft > 0) {
            return;
        }
        machine.dna += machine.pending;
        machine.pending = 0;
        machine.setLit(false);
        level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 1.0F, 1.2F);
        if (machine.dna >= SAMPLE) {
            machine.dna -= SAMPLE;
            Block.popResourceFromFace(level, pos, Direction.UP, new ItemStack(ModItems.GASPARINISAURA_DNA.get()));
        }
    }

    private void setLit(boolean lit) {
        setChanged();
        level.setBlock(worldPosition, getBlockState().setValue(DnaExtractorBlock.LIT, lit), Block.UPDATE_ALL);
    }

    public void dropContents() {
        if (amber > 0) {
            Block.popResource(level, worldPosition, new ItemStack(ModItems.AMBER.get(), amber));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Amber", amber);
        tag.putInt("Dna", dna);
        tag.putInt("Pending", pending);
        tag.putInt("TicksLeft", ticksLeft);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        amber = tag.getInt("Amber");
        dna = tag.getInt("Dna");
        pending = tag.getInt("Pending");
        ticksLeft = tag.getInt("TicksLeft");
    }
}
