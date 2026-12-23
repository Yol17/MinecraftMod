package io.github.yol17.finalera.block;

import io.github.yol17.finalera.entity.Species;
import io.github.yol17.finalera.fossil.BoneCondition;
import io.github.yol17.finalera.fossil.FossilBone;
import io.github.yol17.finalera.fossil.LayeredDig;
import io.github.yol17.finalera.fossil.PlasterState;
import io.github.yol17.finalera.item.FossilItem;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModDataComponents;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.rift.Skeleton;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Un hueso en su lugar, medio enterrado. Se limpia en un segundo con el pincel. */
public class FossilBlock extends Block implements LayeredDig {
    public static final int MAX_COVER = 2;
    public static final int PLASTER_TICKS = 100;

    public static final EnumProperty<FossilBone> BONE = EnumProperty.create("bone", FossilBone.class);
    public static final EnumProperty<BoneCondition> CONDITION = EnumProperty.create("condition", BoneCondition.class);
    public static final EnumProperty<PlasterState> PLASTER = EnumProperty.create("plaster", PlasterState.class);
    public static final IntegerProperty COVER = IntegerProperty.create("cover", 0, MAX_COVER);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    private static final double[] SEDIMENT_HEIGHT = {2.0, 3.1, 4.1};
    private static final VoxelShape[] SEDIMENT = new VoxelShape[MAX_COVER + 1];
    private static final VoxelShape EXPOSED = Block.box(0, 0, 0, 16, 9, 16);
    private static final VoxelShape EXPOSED_LARGE = Block.box(0, 0, 0, 16, 14, 16);

    static {
        for (int i = 0; i <= MAX_COVER; i++) {
            SEDIMENT[i] = Block.box(0, 0, 0, 16, SEDIMENT_HEIGHT[i], 16);
        }
    }

    private final Species species;

    public FossilBlock(Species species, Properties properties) {
        super(properties);
        this.species = species;
        registerDefaultState(stateDefinition.any().setValue(BONE, FossilBone.SKULL)
                .setValue(CONDITION, BoneCondition.INTACT).setValue(PLASTER, PlasterState.NONE)
                .setValue(COVER, MAX_COVER).setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BONE, CONDITION, PLASTER, COVER, FACING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return species.fossilStep > 1 ? EXPOSED_LARGE : EXPOSED;
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return SEDIMENT[state.getValue(COVER)];
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public boolean brushLayer(BlockState state, ServerLevel level, BlockPos pos) {
        int cover = state.getValue(COVER);
        if (cover == 0) {
            return false;
        }
        level.setBlock(pos, state.setValue(COVER, cover - 1), Block.UPDATE_ALL);
        if (cover == 1) {
            level.playSound(null, pos, SoundEvents.BRUSH_GRAVEL_COMPLETED, SoundSource.BLOCKS, 1.0F, 1.0F);
            Skeleton.of(state, pos).check(level);
        }
        return true;
    }

    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest, FluidState fluid) {
        int cover = state.getValue(COVER);
        if (player.isCreative() || cover == 0) {
            return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
        }
        BlockState result = state.setValue(COVER, 0);
        // Un golpe destapa el hueso igual que el pincel, pero con una herramienta lo agrieta.
        if (!player.getMainHandItem().isEmpty()) {
            result = result.setValue(CONDITION, state.getValue(CONDITION).worse());
            level.playSound(player, pos, SoundEvents.BONE_BLOCK_BREAK, SoundSource.BLOCKS, 1.0F, 0.7F);
        }
        level.setBlock(pos, result, Block.UPDATE_ALL);
        if (level instanceof ServerLevel server) {
            Skeleton.of(result, pos).check(server);
        }
        return false;
    }

    public Species species() {
        return species;
    }

    /** Usar un hueso suelto sobre cualquier pieza limpia lo acomoda en su lugar del esqueleto. */
    private boolean addBone(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player) {
        if (!(stack.getItem() instanceof FossilItem item) || item.bone() == null || item.speciesOf(stack) != species
                || state.getValue(COVER) > 0) {
            return false;
        }
        BlockPos place = Skeleton.of(state, pos).piece(item.bone());
        BlockState current = level.getBlockState(place);
        if (!current.canBeReplaced() && !current.is(ModBlocks.SEDIMENT.get()) && !current.is(ModBlocks.LOOSE_SEDIMENT.get())) {
            return false;
        }
        if (level instanceof ServerLevel server) {
            BlockState piece = state.setValue(BONE, item.bone()).setValue(PLASTER, PlasterState.NONE)
                    .setValue(CONDITION, stack.getOrDefault(ModDataComponents.CONDITION.get(), BoneCondition.INTACT));
            level.setBlock(place, piece, Block.UPDATE_ALL);
            level.playSound(null, place, SoundEvents.BONE_BLOCK_PLACE, SoundSource.BLOCKS, 1.0F, 0.9F);
            stack.consume(1, player);
            Skeleton.of(piece, place).check(server);
        }
        return true;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!level.isClientSide && (!newState.is(this) || newState.getValue(PLASTER) != PlasterState.NONE)) {
            Skeleton.of(state, pos).close(level);
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (addBone(stack, state, level, pos, player)) {
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!stack.is(ModItems.PLASTER.get()) || state.getValue(COVER) > 0 || state.getValue(PLASTER) != PlasterState.NONE
                || state.getValue(CONDITION) == BoneCondition.BROKEN) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (!level.isClientSide) {
            level.setBlock(pos, state.setValue(PLASTER, PlasterState.WET), Block.UPDATE_ALL);
            level.scheduleTick(pos, this, PLASTER_TICKS);
            level.playSound(null, pos, SoundEvents.MUD_PLACE, SoundSource.BLOCKS, 1.0F, 1.2F);
            stack.consume(1, player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(PLASTER) == PlasterState.WET) {
            level.setBlock(pos, state.setValue(PLASTER, PlasterState.DRY), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.CALCITE_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        FossilBone bone = state.getValue(BONE);
        BoneCondition condition = state.getValue(CONDITION);
        if (state.getValue(PLASTER) == PlasterState.DRY) {
            return List.of(ModItems.plastered(species, bone, condition));
        }
        if (state.getValue(COVER) > 0) {
            condition = BoneCondition.BROKEN;
        } else if (params.getLevel().random.nextBoolean()) {
            condition = condition.worse();
        }
        return List.of(ModItems.bone(species, bone, condition));
    }
}
