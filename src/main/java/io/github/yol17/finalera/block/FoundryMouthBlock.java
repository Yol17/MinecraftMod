package io.github.yol17.finalera.block;

import com.mojang.serialization.MapCodec;
import io.github.yol17.finalera.block.entity.FoundryBlockEntity;
import io.github.yol17.finalera.registry.ModBlockEntities;
import io.github.yol17.finalera.ship.Foundry;
import io.github.yol17.finalera.ship.Interior;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** La boca de una cámara de fuego. Son varios bloques por cámara; lo guardado está en uno solo. */
public class FoundryMouthBlock extends BaseEntityBlock {
    public static final MapCodec<FoundryMouthBlock> CODEC = simpleCodec(FoundryMouthBlock::new);
    public static final IntegerProperty CHAMBER = IntegerProperty.create("chamber", 1, Foundry.CHAMBERS);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public FoundryMouthBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(CHAMBER, 1).setValue(LIT, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CHAMBER, LIT);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FoundryBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.FOUNDRY.get(), FoundryBlockEntity::serverTick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        FoundryBlockEntity foundry = Foundry.find(level, pos);
        if (foundry == null) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            if (state.getValue(CHAMBER) > Foundry.WORKING) {
                player.displayClientMessage(Component.translatable("message.finalera.chamber_cold"), true);
            } else {
                player.openMenu(foundry);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** La turba chisporrotea; la antracita ruge. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) {
            return;
        }
        boolean fierce = state.getValue(CHAMBER) > 1;
        double x = pos.getX() + random.nextDouble();
        double y = pos.getY() + random.nextDouble() * 0.8;
        level.addParticle(fierce ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, x, y, pos.getZ() - 0.08, 0.0, 0.02, -0.01);
        if (random.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.LARGE_SMOKE, x, pos.getY() + 1.0, pos.getZ() - 0.1, 0.0, 0.04, -0.01);
        }
        if (random.nextInt(24) == 0) {
            level.playLocalSound(pos, fierce ? SoundEvents.BLASTFURNACE_FIRE_CRACKLE : SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, fierce ? 1.6F : 1.0F, fierce ? 0.6F : 0.9F, false);
        }
        if (fierce && random.nextInt(60) == 0) {
            level.playLocalSound(pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.35F, 0.5F, false);
        }
    }

    /** Todas las bocas de esa cámara, prendidas o apagadas. */
    public static void light(Level level, BlockPos pos, int chamber, boolean lit) {
        BlockPos core = Foundry.core(Interior.centerOf(pos));
        for (BlockPos any : BlockPos.betweenClosed(core.offset(-5, 0, 0), core.offset(5, 1, 1))) {
            BlockState state = level.getBlockState(any);
            if (state.getBlock() instanceof FoundryMouthBlock && state.getValue(CHAMBER) == chamber && state.getValue(LIT) != lit) {
                level.setBlock(any, state.setValue(LIT, lit), 3);
            }
        }
    }
}
