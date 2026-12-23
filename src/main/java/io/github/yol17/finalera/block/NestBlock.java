package io.github.yol17.finalera.block;

import io.github.yol17.finalera.entity.Dinosaur;
import io.github.yol17.finalera.entity.Species;
import io.github.yol17.finalera.registry.ModDataComponents;
import io.github.yol17.finalera.registry.ModItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Nido salvaje. Sacar un huevo enfurece a los adultos que estén cerca. */
public class NestBlock extends Block {
    public static final EnumProperty<Species> SPECIES = EnumProperty.create("species", Species.class);
    public static final IntegerProperty EGGS = IntegerProperty.create("eggs", 0, 3);
    private static final double PARENTS = 24.0;
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 7, 16);

    public NestBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(SPECIES, Species.GASPARINISAURA).setValue(EGGS, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SPECIES, EGGS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    private static List<Dinosaur> parents(Level level, BlockPos pos, Species species) {
        return level.getEntitiesOfClass(Dinosaur.class, new AABB(pos).inflate(PARENTS),
                dinosaur -> dinosaur.species() == species && !dinosaur.isBaby() && !dinosaur.isClone());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(EGGS) == 0) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            Species species = state.getValue(SPECIES);
            ItemStack egg = ModItems.egg(species, 100);
            egg.set(ModDataComponents.WILD.get(), true);
            if (!player.getInventory().add(egg)) {
                player.drop(egg, false);
            }
            level.setBlock(pos, state.setValue(EGGS, state.getValue(EGGS) - 1), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.GRASS_BREAK, SoundSource.BLOCKS, 1.0F, 0.8F);
            boolean seen = false;
            for (Dinosaur parent : parents(level, pos, species)) {
                seen |= parent.defendNest(player);
            }
            player.displayClientMessage(Component.translatable(seen ? "message.finalera.nest_seen" : "message.finalera.nest_taken"), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Mientras haya adultos cerca, de a ratos aparece un huevo nuevo. */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(EGGS) < 2 && random.nextInt(12) == 0 && !parents(level, pos, state.getValue(SPECIES)).isEmpty()) {
            level.setBlock(pos, state.setValue(EGGS, state.getValue(EGGS) + 1), Block.UPDATE_ALL);
        }
    }
}
