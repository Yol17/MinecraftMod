package io.github.yol17.finalera.block;

import com.mojang.serialization.MapCodec;
import io.github.yol17.finalera.block.entity.TimeMachineBlockEntity;
import io.github.yol17.finalera.client.screen.ClientScreens;
import io.github.yol17.finalera.ship.Interior;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Los mandos del puente que no llevan dibujo aparte: la palanca de cobre y la mesa de rumbo. Miran siempre al que está de frente a la ventana. */
public class BridgeBlock extends Block {
    /** La palanca está baja mientras dura el viaje. */
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 13, 16);
    private final boolean lever;

    public BridgeBlock(Properties properties, boolean lever) {
        super(properties);
        this.lever = lever;
        registerDefaultState(stateDefinition.any().setValue(POWERED, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(properties -> new BridgeBlock(properties, lever));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POWERED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** El núcleo que maneja ese mando, o nulo si no está en una base. */
    static TimeMachineBlockEntity core(Level level, BlockPos pos) {
        return level.dimension() == Interior.LEVEL && level.getBlockEntity(Interior.centerOf(pos)) instanceof TimeMachineBlockEntity machine && machine.isShip() ? machine : null;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        TimeMachineBlockEntity machine = core(level, pos);
        if (machine == null) {
            return InteractionResult.PASS;
        }
        if (!lever) {
            if (level.isClientSide) {
                ClientScreens.openTimeMachine(machine.getBlockPos());
            }
        } else if (!level.isClientSide && !state.getValue(POWERED)) {
            boolean gone = machine.pull(player);
            level.playSound(null, pos, gone ? SoundEvents.COPPER_DOOR_CLOSE : SoundEvents.COPPER_HIT, SoundSource.BLOCKS, 1.2F, gone ? 0.6F : 0.8F);
            if (gone) {
                level.setBlock(pos, state.setValue(POWERED, true), 3);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
