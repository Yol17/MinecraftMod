package io.github.yol17.finalera.fire;

import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import io.github.yol17.finalera.block.FloatingPlantBlock;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

/** Qué arde y con qué ganas. */
public enum Fuel {
    /** Pasto, helechos, lianas: prende enseguida y no dura nada. */
    TINDER(0.9F, 0.45F),
    LEAVES(0.6F, 0.2F),
    PLANKS(0.35F, 0.08F),
    /** No desaparece: queda el tronco quemado. */
    LOG(0.25F, 0.07F),
    /** Casi no prende, pero después sigue por su cuenta. */
    PEAT(0.0F, 0.03F);

    /** Con qué probabilidad deja que la llama se le acerque, y con cuál se consume en cada turno de una llama pegada. */
    public final float catches;
    public final float burns;

    Fuel(float catches, float burns) {
        this.catches = catches;
        this.burns = burns;
    }

    /** Nulo si no arde. */
    public static Fuel of(Level level, BlockPos pos, Direction face) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return null;
        }
        if (state.is(ModBlocks.PEAT.get())) {
            return PEAT;
        }
        if (!state.isFlammable(level, pos, face)) {
            return null;
        }
        if (state.is(BlockTags.LOGS)) {
            return state.hasProperty(RotatedPillarBlock.AXIS) ? LOG : PLANKS;
        }
        return state.is(BlockTags.LEAVES) ? LEAVES : state.getCollisionShape(level, pos).isEmpty() ? TINDER : PLANKS;
    }

    /**
     * Anota la vegetación y la madera del mod como cosas a las que una llama se puede agarrar. Que el fuego común no las consuma es a propósito:
     * apenas las toca pasa a ser el del mod, que tiene límites. Ver {@link Wildfires}.
     */
    public static void onSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(Fuel::register);
    }

    private static void register() {
        FireBlock fire = (FireBlock) Blocks.FIRE;
        for (Holder<Block> entry : ModBlocks.BLOCKS.getEntries()) {
            Block block = entry.value();
            // Lo que flota en el agua no arde, y la turba solo se pone al rojo.
            if (block.defaultBlockState().ignitedByLava() && !(block instanceof FloatingPlantBlock)) {
                fire.setFlammable(block, 0, 5);
            }
        }
    }
}
