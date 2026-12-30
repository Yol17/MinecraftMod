package io.github.yol17.finalera.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.yol17.finalera.block.RiftCellBlock;
import io.github.yol17.finalera.block.entity.CellDockBlockEntity;
import io.github.yol17.finalera.item.RiftCellItem;
import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Las celdas enchufadas, con lo que les queda adentro. */
public class CellDockRenderer implements BlockEntityRenderer<CellDockBlockEntity> {
    private static final float SIZE = 0.6F;
    private final BlockRenderDispatcher blocks;

    public CellDockRenderer(BlockEntityRendererProvider.Context context) {
        blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(CellDockBlockEntity dock, float partial, PoseStack stack, MultiBufferSource buffers, int light, int overlay) {
        for (int slot = 0; slot < CellDockBlockEntity.SLOTS; slot++) {
            ItemStack cell = dock.cell(slot);
            if (cell.isEmpty()) {
                continue;
            }
            int charge = RiftCellItem.charge(cell);
            stack.pushPose();
            stack.translate(0.45F - SIZE / 2.0F, 0.72F, 0.2F + slot * 0.3F - SIZE / 2.0F);
            stack.scale(SIZE, SIZE, SIZE);
            blocks.renderSingleBlock(ModBlocks.RIFT_CELL.get().defaultBlockState().setValue(RiftCellBlock.FILL, RiftCellBlock.fill(charge)), stack, buffers,
                    charge > 0 ? LightTexture.FULL_BRIGHT : light, overlay, ModelData.EMPTY, null);
            stack.popPose();
        }
    }
}
