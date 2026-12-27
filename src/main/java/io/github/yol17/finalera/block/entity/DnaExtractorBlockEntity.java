package io.github.yol17.finalera.block.entity;

import io.github.yol17.finalera.ship.Room;
import io.github.yol17.finalera.ship.Interior;
import io.github.yol17.finalera.block.DnaExtractorBlock;
import io.github.yol17.finalera.entity.Species;
import io.github.yol17.finalera.fossil.BoneCondition;
import io.github.yol17.finalera.item.AncientDnaItem;
import io.github.yol17.finalera.item.FossilItem;
import io.github.yol17.finalera.registry.ModBlockEntities;
import io.github.yol17.finalera.registry.ModDataComponents;
import io.github.yol17.finalera.registry.ModItems;
import java.util.EnumMap;
import java.util.Map;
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
    private final Map<Species, Integer> dna = new EnumMap<>(Species.class);
    /** La última especie procesada, que es la que muestra el panel. */
    private Species current = Species.GASPARINISAURA;
    private int pending;
    /** Un fósil perfecto alcanza solo para una muestra entera, y recién ahí se sabe de quién era. */
    private boolean perfect;
    private int ticksLeft;

    public DnaExtractorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DNA_EXTRACTOR.get(), pos, state);
    }

    /** Un esqueleto intacto alcanza para una muestra y sobra un poco. */
    private static int dnaIn(ItemStack stack) {
        if (stack.is(ModItems.PERFECT_FOSSIL.get())) {
            return SAMPLE;
        }
        if (stack.is(ModItems.BONE_FRAGMENT.get())) {
            return 3;
        }
        if (stack.getItem() instanceof FossilItem && !stack.is(ModItems.PLASTERED_FOSSIL.get())) {
            return stack.getOrDefault(ModDataComponents.CONDITION.get(), BoneCondition.INTACT) == BoneCondition.INTACT ? 25 : 15;
        }
        return 0;
    }

    public static boolean accepts(ItemStack stack) {
        return stack.is(ModItems.AMBER.get()) || dnaIn(stack) > 0;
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
        if (ticksLeft > 0 || amber == 0 || dnaIn(stack) == 0) {
            return false;
        }
        amber--;
        pending = dnaIn(stack);
        perfect = stack.is(ModItems.PERFECT_FOSSIL.get());
        if (stack.getItem() instanceof FossilItem fossil) {
            current = fossil.speciesOf(stack);
        }
        ticksLeft = PROCESS_TICKS;
        setLit(true);
        return true;
    }

    public int storedDna(Species species) {
        return dna.getOrDefault(species, 0);
    }

    public Component status() {
        if (perfect && ticksLeft > 0) {
            return Component.translatable("message.finalera.extractor_perfect");
        }
        return Component.translatable(ticksLeft > 0 ? "message.finalera.extractor_busy"
                : amber == 0 ? "message.finalera.needs_amber" : "message.finalera.extractor", current.displayName(), storedDna(current), amber);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DnaExtractorBlockEntity machine) {
        if (machine.ticksLeft == 0) {
            return;
        }
        // En el laboratorio de la máquina trabaja el doble de rápido y, desde el segundo nivel, le saca más a cada hueso.
        int stage = Interior.stage(level, pos, Room.LABORATORY);
        machine.ticksLeft = Math.max(0, machine.ticksLeft - (stage > 0 ? 2 : 1));
        if (machine.ticksLeft > 0) {
            return;
        }
        if (machine.perfect) {
            machine.perfect = false;
            machine.pending = 0;
            machine.setLit(false);
            level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 1.0F, 1.2F);
            ItemStack found = AncientDnaItem.roll(level.random);
            // En el laboratorio más avanzado, un fósil así rinde dos muestras.
            found.setCount(stage >= 3 ? 2 : 1);
            Block.popResourceFromFace(level, pos, Direction.UP, found);
            return;
        }
        int total = machine.storedDna(machine.current) + (stage >= 3 ? machine.pending * 2 : stage == 2 ? machine.pending * 3 / 2 : machine.pending);
        machine.pending = 0;
        machine.setLit(false);
        level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 1.0F, 1.2F);
        machine.dna.put(machine.current, total % SAMPLE);
        if (total >= SAMPLE) {
            Block.popResourceFromFace(level, pos, Direction.UP, new ItemStack(ModItems.dna(machine.current)));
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
        dna.forEach((species, amount) -> tag.putInt("Dna_" + species.getSerializedName(), amount));
        tag.putInt("Current", current.ordinal());
        tag.putInt("Pending", pending);
        tag.putBoolean("Perfect", perfect);
        tag.putInt("TicksLeft", ticksLeft);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        amber = tag.getInt("Amber");
        for (Species species : Species.values()) {
            dna.put(species, tag.getInt("Dna_" + species.getSerializedName()));
        }
        // Las máquinas de versiones anteriores solo conocían una especie.
        dna.merge(Species.GASPARINISAURA, tag.getInt("Dna"), Integer::sum);
        current = Species.values()[Math.floorMod(tag.getInt("Current"), Species.values().length)];
        pending = tag.getInt("Pending");
        perfect = tag.getBoolean("Perfect");
        ticksLeft = tag.getInt("TicksLeft");
    }
}
