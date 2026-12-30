package io.github.yol17.finalera.block;

import com.mojang.serialization.MapCodec;
import io.github.yol17.finalera.block.entity.DepotMouthBlockEntity;
import io.github.yol17.finalera.client.screen.ClientScreens;
import io.github.yol17.finalera.menu.DepotMenu;
import io.github.yol17.finalera.ship.Depot;
import io.github.yol17.finalera.ship.DepotWall;
import io.github.yol17.finalera.ship.Interior;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Una boca de nácar. Todas abren el mismo depósito. */
public class DepotMouthBlock extends BaseEntityBlock {
    public static final MapCodec<DepotMouthBlock> CODEC = simpleCodec(DepotMouthBlock::new);

    public DepotMouthBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DepotMouthBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return open(level, pos, player);
    }

    /** Sin construir muestra lo que pide; construido, lo que hay. */
    static InteractionResult open(Level level, BlockPos pos, Player player) {
        BlockPos main = DepotWall.mouth(Interior.centerOf(pos));
        if (level.isClientSide) {
            if (level.getBlockEntity(main) instanceof DepotMouthBlockEntity mouth && mouth.stage() == 0) {
                ClientScreens.openUpgrade(main);
            }
        } else if (Depot.at((ServerLevel) level, pos) instanceof Depot depot && depot.level() > 0) {
            player.openMenu(new SimpleMenuProvider((id, inventory, any) -> new DepotMenu(id, inventory, depot, pos), Component.translatable("block.finalera.depot_mouth")));
            level.playSound(null, pos, SoundEvents.ENDER_CHEST_OPEN, SoundSource.BLOCKS, 0.5F, 1.3F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
