package io.github.yol17.finalera.block;

import io.github.yol17.finalera.fossil.BoneCondition;
import io.github.yol17.finalera.fossil.FossilBone;
import io.github.yol17.finalera.fossil.LayeredDig;
import io.github.yol17.finalera.fossil.PlasterState;
import io.github.yol17.finalera.registry.ModItems;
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
import net.neoforged.neoforge.common.ItemAbilities;

/** Un hueso en su lugar, tapado por hasta cuatro capas de sedimento. */
public class FossilBlock extends Block implements LayeredDig {
    public static final int MAX_COVER = 4;
    /** Con menos capas que estas, el hueso asoma y una herramienta bruta lo alcanza. */
    public static final int SAFE_COVER = 2;
    public static final int PLASTER_TICKS = 200;

    public static final EnumProperty<FossilBone> BONE = EnumProperty.create("bone", FossilBone.class);
    public static final EnumProperty<BoneCondition> CONDITION = EnumProperty.create("condition", BoneCondition.class);
    public static final EnumProperty<PlasterState> PLASTER = EnumProperty.create("plaster", PlasterState.class);
    public static final IntegerProperty COVER = IntegerProperty.create("cover", 0, MAX_COVER);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    private static final int[] SEDIMENT_HEIGHT = {2, 5, 9, 13, 16};
    private static final VoxelShape[] SEDIMENT = new VoxelShape[MAX_COVER + 1];
    private static final VoxelShape EXPOSED = Block.box(0, 0, 0, 16, 9, 16);

    static {
        for (int i = 0; i <= MAX_COVER; i++) {
            SEDIMENT[i] = Block.box(0, 0, 0, 16, SEDIMENT_HEIGHT[i], 16);
        }
    }

    public FossilBlock(Properties properties) {
        super(properties);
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
        int cover = state.getValue(COVER);
        return cover > SAFE_COVER ? SEDIMENT[cover] : EXPOSED;
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return SEDIMENT[state.getValue(COVER)];
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return state.getValue(COVER) < MAX_COVER;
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
        }
        return true;
    }

    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest, FluidState fluid) {
        int cover = state.getValue(COVER);
        if (player.isCreative() || cover == 0) {
            return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
        }
        ItemStack tool = player.getMainHandItem();
        int after = Math.max(0, cover - (tool.canPerformAction(ItemAbilities.SHOVEL_DIG) ? 2 : 1));
        BlockState result = state.setValue(COVER, after);
        // A mano se cava lento pero sin peligro; cualquier herramienta que llegue al hueso lo daña.
        if (after < SAFE_COVER && !tool.isEmpty()) {
            result = result.setValue(CONDITION, state.getValue(CONDITION).worse());
            level.playSound(player, pos, SoundEvents.BONE_BLOCK_BREAK, SoundSource.BLOCKS, 1.0F, 0.7F);
        }
        level.setBlock(pos, result, Block.UPDATE_ALL);
        return false;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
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
            return List.of(ModItems.plastered(bone, condition));
        }
        if (state.getValue(COVER) > 0) {
            condition = BoneCondition.BROKEN;
        } else if (params.getLevel().random.nextBoolean()) {
            condition = condition.worse();
        }
        return List.of(ModItems.bone(bone, condition));
    }
}
