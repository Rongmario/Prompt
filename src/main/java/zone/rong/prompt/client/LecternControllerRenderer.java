/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import zone.rong.prompt.content.redstone.lectern.LecternBlock;
import zone.rong.prompt.content.redstone.link.controller.LecternControllerBlockEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;

/** The controller lying on its lectern, lit while someone is using it. */
public class LecternControllerRenderer
    extends TileEntitySpecialRenderer<LecternControllerBlockEntity> {

    private final LinkedControllerItemRenderer item;

    public LecternControllerRenderer(LinkedControllerItemRenderer item) {
        this.item = item;
    }

    @Override
    public void render(LecternControllerBlockEntity stand, double x, double y, double z,
                       float partialTicks, int destroyStage, float alpha) {
        IBlockState state = stand.getWorld().getBlockState(stand.getPos());
        if (!(state.getBlock() instanceof LecternBlock)) {
            return;
        }
        GlStateManager.pushMatrix();
        GlStateManager.translate(x + 0.5, y + 1.45, z + 0.5);
        GlStateManager.rotate(
            AngleHelper.horizontalAngle(state.getValue(LecternBlock.FACING)) - 90, 0, 1, 0);
        GlStateManager.translate(0.28, 0, 0);
        GlStateManager.rotate(-22, 0, 0, 1);
        GlStateManager.translate(-0.5, -0.5, -0.5);
        RenderHelper.enableStandardItemLighting();
        this.item.draw(stand.hasUser(), stand.isUsedBy(Minecraft.getMinecraft().player),
            partialTicks);
        GlStateManager.popMatrix();
    }
}
