/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.BufferUtils;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.backport.render.VertexConsumer;
import zone.rong.prompt.content.logistics.box.PackageItem;

/** A package and its rigging, drawn into the block space of whatever carries it. */
@SideOnly(Side.CLIENT)
final class HangingPackages {

    private static final java.nio.FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);

    private HangingPackages() {}

    /** The box as an item, centred on the middle of the current block space. */
    static void box(ItemStack box, PoseStack pose, int packedLight) {
        MATRIX.clear();
        pose.last().pose().get(MATRIX);
        GlStateManager.pushMatrix();
        GlStateManager.multMatrix(MATRIX);
        GlStateManager.translate(0.5F, 0.5F, 0.5F);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit,
            packedLight % 65536, packedLight / 65536);
        GlStateManager.enableRescaleNormal();
        RenderHelper.enableStandardItemLighting();
        Minecraft.getMinecraft().getTextureManager()
            .bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        Minecraft.getMinecraft().getRenderItem()
            .renderItem(box, ItemCameraTransforms.TransformType.NONE);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
        GlStateManager.popMatrix();
    }

    /** The ropes that hold the box by the chain. */
    static void rigging(ItemStack box, PoseStack pose, VertexConsumer consumer, int packedLight) {
        if (box.getItem() instanceof PackageItem item) {
            SuperByteBufferCache.partial(AllPartialModels.rigging(item.getStyle()))
                .light(packedLight)
                .renderInto(pose, consumer);
        }
    }

    /** How far below the chain the box hangs. */
    static float hookDistance(ItemStack box) {
        return box.getItem() instanceof PackageItem item
            ? item.getStyle().riggingOffset() / 16.0F : 1;
    }
}
