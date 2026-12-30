package io.github.yol17.finalera.block;

import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.titan.TitanKind;
import io.github.yol17.finalera.titan.TitanRifts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** La grieta que deja un titán al morir. No lleva a ningún lado y no se va nunca: espera a que alguien traiga ámbar. */
public class TitanRiftBlock extends Block {
    public static final EnumProperty<TitanKind> TITAN = EnumProperty.create("titan", TitanKind.class);
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 16, 13);

    public TitanRiftBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(TITAN, TitanKind.ARTHROPLEURA));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TITAN);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(ModItems.AMBER.get())) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (level instanceof ServerLevel server) {
            stack.consume(1, player);
            level.removeBlock(pos, false);
            TitanKind titan = state.getValue(TITAN);
            TitanRifts rifts = TitanRifts.get(server.getServer());
            rifts.capture(titan);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.5F, 0.6F);
            level.playSound(null, pos, SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 0.7F, 1.6F);
            server.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 160, 0.3, 0.7, 0.3, 0.4);
            int have = rifts.count(titan.era);
            Component news = have == 3 ? Component.translatable("message.finalera.titan_rifts_done") : Component.translatable("message.finalera.titan_rift_caught", have);
            server.getServer().getPlayerList().broadcastSystemMessage(news, false);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        player.displayClientMessage(Component.translatable("message.finalera.titan_rift_waits"), true);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        for (int i = 0; i < 4; i++) {
            level.addParticle(ParticleTypes.REVERSE_PORTAL, pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble() * 2.0, pos.getZ() + random.nextDouble(),
                    (random.nextDouble() - 0.5) * 0.1, 0.03, (random.nextDouble() - 0.5) * 0.1);
        }
        if (random.nextInt(80) == 0) {
            level.playLocalSound(pos, SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 1.0F, 0.5F, false);
        }
    }
}
