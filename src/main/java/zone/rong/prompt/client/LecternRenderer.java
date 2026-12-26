/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.model.ModelBook;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.util.ResourceLocation;
import zone.rong.prompt.content.redstone.lectern.LecternBlock;
import zone.rong.prompt.content.redstone.lectern.LecternBlockEntity;

/** The open book lying on a lectern, drawn with the enchanting table's model. */
public class LecternRenderer extends TileEntitySpecialRenderer<LecternBlockEntity> {

    private static final ResourceLocation TEXTURE =
        new ResourceLocation("textures/entity/enchanting_table_book.png");

    private final ModelBook model = new ModelBook();

    @Override
    public void render(LecternBlockEntity lectern, double x, double y, double z,
                       float partialTicks, int destroyStage, float alpha) {
        if (lectern.getBook().isEmpty()) {
            return;
        }
        IBlockState state = lectern.getWorld().getBlockState(lectern.getPos());
        if (!(state.getBlock() instanceof LecternBlock)) {
            return;
        }
        GlStateManager.pushMatrix();
        GlStateManager.translate(x + 0.5, y + 1.0625, z + 0.5);
        GlStateManager.rotate(
            -state.getValue(LecternBlock.FACING).rotateY().getHorizontalAngle(), 0, 1, 0);
        GlStateManager.rotate(67.5F, 0, 0, 1);
        GlStateManager.translate(0, -0.125, 0);
        this.bindTexture(TEXTURE);
        GlStateManager.enableCull();
        this.model.render(null, 0, 0.1F, 0.9F, 1.2F, 0, 0.0625F);
        GlStateManager.popMatrix();
    }
}
