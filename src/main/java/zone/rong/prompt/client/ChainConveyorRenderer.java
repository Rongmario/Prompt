/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.nio.FloatBuffer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.BufferUtils;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.logistics.chainConveyor.ChainConveyorBlockEntity;

/**
 * The chains a wheel holds, and the packages riding them.
 *
 * <p>Create draws the strand from the vanilla chain texture, which 1.12.2 does not have, so iron
 * bars stand in for the links. See {@code docs/divergences.md}.
 */
@SideOnly(Side.CLIENT)
public final class ChainConveyorRenderer extends BlockEntityRenderer<ChainConveyorBlockEntity> {

    private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);

    /** Segments per chain. Enough for the sag to read as a curve rather than a kink. */
    private static final int SEGMENTS = 12;

    private static final float WIDTH = 2 / 16.0F;

    @Override
    public void render(ChainConveyorBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        if (blockEntity.getConnections().isEmpty()) {
            return;
        }

        MATRIX.clear();
        pose.last().pose().get(MATRIX);

        GlStateManager.pushMatrix();
        GlStateManager.multMatrix(MATRIX);
        this.renderChains(blockEntity, packedLight);
        GlStateManager.popMatrix();

        this.renderPackages(blockEntity, partialTick, pose);
    }

    private void renderChains(ChainConveyorBlockEntity blockEntity, int packedLight) {
        TextureAtlasSprite sprite = Minecraft.getMinecraft().getTextureMapBlocks()
            .getAtlasSprite("minecraft:blocks/iron_bars");

        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.disableCull();
        Minecraft.getMinecraft().getTextureManager()
            .bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);

        BufferBuilder builder = Tessellator.getInstance().getBuffer();
        builder.begin(7, DefaultVertexFormats.BLOCK);
        for (BlockPos offset : blockEntity.getConnections()) {
            if (drawnByOtherEnd(offset)) {
                continue;
            }
            strand(builder, sprite, packedLight, offset);
        }
        Tessellator.getInstance().draw();

        GlStateManager.enableCull();
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
    }

    /**
     * Both wheels hold the same chain, so one of them draws it. The far end is the one with the
     * lower position, which keeps the choice the same from either side.
     */
    private static boolean drawnByOtherEnd(BlockPos offset) {
        if (offset.getX() != 0) {
            return offset.getX() < 0;
        }
        if (offset.getZ() != 0) {
            return offset.getZ() < 0;
        }
        return offset.getY() < 0;
    }

    private static void strand(BufferBuilder builder, TextureAtlasSprite sprite, int packedLight,
                               BlockPos offset) {
        int sky = packedLight / 65536;
        int block = packedLight % 65536;
        float u0 = sprite.getInterpolatedU(7);
        float u1 = sprite.getInterpolatedU(9);

        for (int i = 0; i < SEGMENTS; i++) {
            Vec3d from = pointOn(offset, i / (float) SEGMENTS);
            Vec3d to = pointOn(offset, (i + 1) / (float) SEGMENTS);
            float v0 = sprite.getInterpolatedV(0);
            float v1 = sprite.getInterpolatedV(16);

            // Two upright strips crossed along the run, so the chain reads from every angle.
            for (int plane = 0; plane < 2; plane++) {
                double dx = plane == 0 ? WIDTH / 2 : 0;
                double dz = plane == 0 ? 0 : WIDTH / 2;
                builder.pos(from.x - dx, from.y - WIDTH / 2, from.z - dz)
                    .color(255, 255, 255, 255).tex(u0, v1).lightmap(sky, block).endVertex();
                builder.pos(to.x - dx, to.y - WIDTH / 2, to.z - dz)
                    .color(255, 255, 255, 255).tex(u0, v0).lightmap(sky, block).endVertex();
                builder.pos(to.x + dx, to.y + WIDTH / 2, to.z + dz)
                    .color(255, 255, 255, 255).tex(u1, v0).lightmap(sky, block).endVertex();
                builder.pos(from.x + dx, from.y + WIDTH / 2, from.z + dz)
                    .color(255, 255, 255, 255).tex(u1, v1).lightmap(sky, block).endVertex();
            }
        }
    }

    /** Where the chain is at that fraction of its run, sagging in the middle. */
    public static Vec3d pointOn(BlockPos offset, float progress) {
        double length = ChainConveyorBlockEntity.length(offset);
        double sag = Math.sin(progress * Math.PI) * length * 0.06D;
        return new Vec3d(0.5D + offset.getX() * progress,
            0.5D + offset.getY() * progress - sag,
            0.5D + offset.getZ() * progress);
    }

    /** The chains leave the wheel's own chunk section, which may be out of sight. */
    @Override
    public boolean shouldRenderOffScreen(ChainConveyorBlockEntity blockEntity) {
        return true;
    }

    private void renderPackages(ChainConveyorBlockEntity blockEntity, float partialTick,
                                PoseStack pose) {
        if (blockEntity.getPackages().isEmpty()) {
            return;
        }

        for (ChainConveyorBlockEntity.TravellingPackage riding : blockEntity.getPackages()) {
            Vec3d at = pointOn(riding.to, riding.progress);

            pose.pushPose();
            pose.translate((float) at.x, (float) at.y - 0.25F, (float) at.z);
            pose.scale(0.5F, 0.5F, 0.5F);

            MATRIX.clear();
            pose.last().pose().get(MATRIX);

            GlStateManager.pushMatrix();
            GlStateManager.multMatrix(MATRIX);
            RenderHelper.enableStandardItemLighting();
            Minecraft.getMinecraft().getRenderItem()
                .renderItem(riding.stack, ItemCameraTransforms.TransformType.FIXED);
            RenderHelper.disableStandardItemLighting();
            GlStateManager.popMatrix();
            pose.popPose();
        }
    }
}
