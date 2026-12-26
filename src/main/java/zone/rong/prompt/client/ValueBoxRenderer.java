/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.nio.FloatBuffer;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Matrix4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.logistics.filter.FilterItem;
import zone.rong.prompt.content.redstone.link.RedstoneLinkBlock;
import zone.rong.prompt.content.redstone.link.RedstoneLinkBlockEntity;
import zone.rong.prompt.content.redstone.link.RedstoneLinkFrequencySlot;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.INamedIconOptions;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueBoxTransform;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueSettingsBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueSettingsInputHandler;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.scrollValue.ScrollOptionBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import zone.rong.prompt.foundation.gui.AllIcons;

/**
 * Draws the filtered item on nearby blocks, and the value boxes of the block being looked at.
 */
@SideOnly(Side.CLIENT)
public final class ValueBoxRenderer {

    private static final double ITEM_RANGE = 10.0D;
    private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);

    private ValueBoxRenderer() {}

    /** Whether the crosshair is on a value box, which the goggle overlay makes way for. */
    private static boolean hovering;

    static boolean isHovering() {
        return hovering;
    }

    static void render(Vec3d camera) {
        hovering = false;
        Minecraft client = Minecraft.getMinecraft();
        if (client.world == null || client.player == null) {
            return;
        }
        renderFilterItems(client, camera);
        renderHovered(client, camera);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void renderFilterItems(Minecraft client, Vec3d camera) {
        for (TileEntity tile : client.world.loadedTileEntityList) {
            if (!(tile instanceof SmartBlockEntity blockEntity)
                || tile.getPos().distanceSqToCenter(camera.x, camera.y, camera.z)
                    > ITEM_RANGE * ITEM_RANGE) {
                continue;
            }
            if (blockEntity instanceof RedstoneLinkBlockEntity link) {
                renderFrequencies(client, camera, link);
            }
            for (BlockEntityBehaviour behaviour : blockEntity.getAllBehaviours()) {
                if (behaviour instanceof FilteringBehaviour filtering) {
                    renderFilterItem(client, camera, blockEntity, filtering);
                }
            }
        }
    }

    private static void renderFrequencies(Minecraft client, Vec3d camera,
                                          RedstoneLinkBlockEntity link) {
        IBlockState state = link.getBlockState();
        if (!(state.getBlock() instanceof RedstoneLinkBlock)) {
            return;
        }
        for (boolean second : new boolean[] {false, true}) {
            ItemStack stack = second ? link.getSecondFrequency() : link.getFirstFrequency();
            if (!stack.isEmpty()) {
                renderItem(client, camera, link.getPos(), state,
                    RedstoneLinkFrequencySlot.transform(second), state.getValue(RedstoneLinkBlock.FACING),
                    stack);
            }
        }
    }

    private static void renderFilterItem(Minecraft client, Vec3d camera,
                                         SmartBlockEntity blockEntity,
                                         FilteringBehaviour filtering) {
        if (filtering.getSlotPositioning() == null || !filtering.isActive()) {
            return;
        }
        IBlockState state = blockEntity.getBlockState();
        ValueBoxTransform slot = filtering.getSlotPositioning();
        // A sided slot shows its item on every face it sits on. Others pick their own face.
        boolean sided = slot instanceof ValueBoxTransform.Sided;
        for (EnumFacing side : EnumFacing.values()) {
            ItemStack filter = filtering.getFilter(side);
            if (!filter.isEmpty() && slot.shouldRender(state, side)) {
                renderItem(client, camera, blockEntity.getPos(), state, slot, side, filter);
                if (!sided) {
                    return;
                }
            }
        }
    }

    private static void renderItem(Minecraft client, Vec3d camera, BlockPos pos, IBlockState state,
                                   ValueBoxTransform slot, EnumFacing side, ItemStack stack) {
        push(camera, pos, state, slot, side);
        boolean block = client.getRenderItem().getItemModelWithOverrides(stack, client.world, null)
            .isGui3d();
        float scale = (block ? 1.0F : 0.5F) + 1 / 64.0F;
        GlStateManager.scale(scale, scale, scale);
        GlStateManager.translate(0, 0, block ? 0 : -0.15F);

        int light = client.world.getCombinedLight(pos, 0);
        client.entityRenderer.enableLightmap();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light & 0xFFFF,
            light >> 16);
        GlStateManager.enableRescaleNormal();
        RenderHelper.enableStandardItemLighting();
        client.getRenderItem().renderItem(stack, ItemCameraTransforms.TransformType.FIXED);
        RenderHelper.disableStandardItemLighting();
        client.entityRenderer.disableLightmap();
        GlStateManager.popMatrix();
    }

    private static void push(Vec3d camera, BlockPos pos, IBlockState state, ValueBoxTransform slot,
                             EnumFacing side) {
        Matrix4f matrix = new Matrix4f().translate((float) (pos.getX() - camera.x),
            (float) (pos.getY() - camera.y), (float) (pos.getZ() - camera.z));
        slot.transform(state, side, matrix);
        matrix.get(MATRIX);
        GlStateManager.pushMatrix();
        GlStateManager.multMatrix(MATRIX);
    }

    private static void renderHovered(Minecraft client, Vec3d camera) {
        RayTraceResult hit = client.objectMouseOver;
        if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK || client.player.isSneaking()
            || !(client.world.getTileEntity(hit.getBlockPos()) instanceof SmartBlockEntity blockEntity)) {
            return;
        }
        BlockPos pos = blockEntity.getPos();
        IBlockState state = blockEntity.getBlockState();
        ItemStack held = client.player.getHeldItemMainhand();
        for (BlockEntityBehaviour behaviour : blockEntity.getAllBehaviours()) {
            if (!(behaviour instanceof ValueSettingsBehaviour settings)
                || settings.getSlotPositioning() == null || !settings.isActive()
                || settings.onlyVisibleWithWrench() && held.getItem() != AllItems.WRENCH.get()
                || !settings.getSlotPositioning().shouldRender(state, hit.sideHit)) {
                continue;
            }
            boolean hovered = !settings.bypassesInput(held)
                && settings.testHit(behaviour, hit.hitVec, hit.sideHit);
            push(camera, pos, state, settings.getSlotPositioning(), hit.sideHit);
            GlStateManager.disableLighting();
            GlStateManager.disableCull();
            GlStateManager.enableBlend();
            boolean filled = behaviour instanceof FilteringBehaviour filtering
                && !filtering.getFilter(hit.sideHit).isEmpty();
            boolean wide = filled || behaviour instanceof ScrollValueBehaviour;
            if (hovered) {
                hovering = true;
                GlStateManager.pushMatrix();
                GlStateManager.scale(-2.01F, -2.01F, 2.01F);
                GlStateManager.translate(-0.5F, -0.5F, -0.5F / 16);
                icon(wide ? AllIcons.VALUE_BOX_HOVER_6PX : AllIcons.VALUE_BOX_HOVER_4PX);
                GlStateManager.popMatrix();
                ValueSettingsClient.showHoverTip(tip(behaviour, hit.sideHit));
            }
            GlStateManager.scale(-1 / 64.0F, -1 / 64.0F, -1 / 64.0F);
            contents(client, behaviour);
            GlStateManager.enableCull();
            GlStateManager.popMatrix();
        }
    }

    private static String[] tip(BlockEntityBehaviour behaviour, EnumFacing side) {
        if (behaviour instanceof FilteringBehaviour filtering) {
            String label = I18n.format(filtering.getLabel());
            String click = I18n.format(filtering.getFilter(side).isEmpty()
                ? "prompt.logistics.filter.click_to_set"
                : "prompt.logistics.filter.click_to_replace");
            return filtering.isCountVisible()
                ? new String[] { label, click,
                    I18n.format("prompt.logistics.filter.hold_to_set_amount") }
                : new String[] { label, click };
        }
        ScrollValueBehaviour scroll = (ScrollValueBehaviour) behaviour;
        return new String[] { I18n.format(scroll.getLabel()),
            I18n.format("prompt.gui.value_settings.hold_to_edit") };
    }

    private static void contents(Minecraft client, BlockEntityBehaviour behaviour) {
        FontRenderer font = client.fontRenderer;
        if (behaviour instanceof ScrollOptionBehaviour<?> option) {
            INamedIconOptions chosen = option.get();
            GlStateManager.scale(32, 32, 32);
            GlStateManager.translate(-0.5F, -0.5F, 5 / 32.0F);
            icon(AllIcons.at(chosen.iconColumn(), chosen.iconRow()));
        } else if (behaviour instanceof ScrollValueBehaviour scroll) {
            String text = scroll.formatValue();
            int width = Math.max(1, font.getStringWidth(text));
            boolean narrow = width < 10;
            float scale = (float) font.FONT_HEIGHT / width / (narrow ? 2 : 1);
            float margin = (width - font.FONT_HEIGHT) / 2.0F;
            GlStateManager.scale(3, 3, 1);
            GlStateManager.translate(-4, -3.75F, 5);
            GlStateManager.scale(scale, scale, scale);
            GlStateManager.translate(narrow ? width / 2 : 0, narrow ? -margin : margin, 0);
            outlined(font, text, 0xEDEDED);
        } else if (behaviour instanceof FilteringBehaviour filtering) {
            String count = filtering.getCountLabel();
            if (count.isEmpty()) {
                return;
            }
            ItemStack stack = filtering.getFilter();
            boolean isFilter = FilterItem.isFilter(stack);
            float scale = 1.5F;
            GlStateManager.translate(17.5F - font.getStringWidth(count), -5, 7);
            if (isFilter) {
                GlStateManager.translate(-5, 8, 0);
            } else if (stack.isEmpty()) {
                GlStateManager.translate(-15, -1, -2.75F);
                scale = 1.65F;
            } else {
                boolean block = client.getRenderItem()
                    .getItemModelWithOverrides(stack, client.world, null).isGui3d();
                GlStateManager.translate(-7, 10, block ? 10.25F : 0);
            }
            if (count.equals("*")) {
                GlStateManager.translate(-1, 3, 0);
            }
            GlStateManager.scale(scale, scale, scale);
            outlined(font, count, isFilter ? 0xFFFFFF : 0xEDEDED);
        }
    }

    private static void outlined(FontRenderer font, String text, int color) {
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                if (x != 0 || y != 0) {
                    font.drawString(text, x, y, 0x333333);
                }
            }
        }
        GlStateManager.translate(0, 0, 0.1F);
        font.drawString(text, 0, 0, color);
    }

    /** An icon one unit wide. */
    private static void icon(AllIcons icon) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(AllIcons.ICON_ATLAS);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        double size = AllIcons.ICON_ATLAS_SIZE;
        double u0 = icon.iconX / size;
        double v0 = icon.iconY / size;
        double u1 = (icon.iconX + AllIcons.ICON_SIZE) / size;
        double v1 = (icon.iconY + AllIcons.ICON_SIZE) / size;
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        buffer.pos(0, 0, 0).tex(u0, v0).endVertex();
        buffer.pos(0, 1, 0).tex(u0, v1).endVertex();
        buffer.pos(1, 1, 0).tex(u1, v1).endVertex();
        buffer.pos(1, 0, 0).tex(u1, v0).endVertex();
        Tessellator.getInstance().draw();
    }
}
