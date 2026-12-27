/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import zone.rong.prompt.content.contraptions.IDisplayAssemblyExceptions;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.ITextComponent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.backport.text.Component;
import zone.rong.prompt.content.contraptions.piston.MechanicalPistonBlock;
import zone.rong.prompt.content.contraptions.piston.PistonExtensionPoleBlock;
import zone.rong.prompt.content.equipment.goggles.GogglesItem;
import zone.rong.prompt.content.equipment.goggles.IHaveCustomOverlayIcon;
import zone.rong.prompt.content.equipment.goggles.IHaveGoggleInformation;
import zone.rong.prompt.content.equipment.goggles.IHaveHoveringInformation;
import zone.rong.prompt.content.equipment.goggles.IProxyHoveringInformation;
import zone.rong.prompt.foundation.gui.ComponentRenderer;
import zone.rong.prompt.foundation.gui.element.BoxElement;
import zone.rong.prompt.foundation.gui.element.GuiGameElement;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.config.ClientConfig;

/** The box of information beside the crosshair. */
@SideOnly(Side.CLIENT)
public final class GoggleOverlayRenderer {

    private static final float FADE_FRAMES = 24;

    private static int hoverFrames;

    private GoggleOverlayRenderer() {}

    /** The overlay at full strength, for placing it. */
    static void preview(Minecraft mc, List<ITextComponent> tooltip) {
        draw(mc, tooltip, AllItems.GOGGLES.asStack(), FADE_FRAMES);
    }

    public static void render(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) {
            return;
        }

        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null || mc.gameSettings.hideGUI
            || mc.player.isSpectator()) {
            return;
        }

        RayTraceResult hit = mc.objectMouseOver;
        if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) {
            hoverFrames = 0;
            return;
        }
        if (ValueBoxRenderer.isHovering()) {
            return;
        }

        hoverFrames++;
        BlockPos pos = hit.getBlockPos();
        IBlockState state = mc.world.getBlockState(pos);
        TileEntity blockEntity = mc.world.getTileEntity(
            state.getBlock() instanceof IProxyHoveringInformation proxy
                ? proxy.getInformationSource(mc.world, pos, state) : pos);

        boolean goggles = GogglesItem.isWearingGoggles(mc.player);
        boolean sneaking = mc.player.isSneaking();
        ItemStack icon = blockEntity instanceof IHaveCustomOverlayIcon custom
            ? custom.getIcon(sneaking) : AllItems.GOGGLES.asStack();

        List<ITextComponent> tooltip = new ArrayList<>();
        if (goggles && blockEntity instanceof IHaveGoggleInformation informer) {
            informer.addToGoggleTooltip(tooltip, sneaking);
        }
        if (blockEntity instanceof IHaveHoveringInformation informer) {
            boolean spaced = !tooltip.isEmpty();
            if (spaced) {
                tooltip.add(Component.empty());
            }
            if (!informer.addToTooltip(tooltip, sneaking) && spaced) {
                tooltip.remove(tooltip.size() - 1);
            }
        }
        if (blockEntity instanceof IDisplayAssemblyExceptions failed) {
            failed.addExceptionToTooltip(tooltip);
        }
        if (goggles && state.getBlock() == AllBlocks.PISTON_EXTENSION_POLE.get()) {
            addPoleLength(mc, pos, state, tooltip);
        }

        if (tooltip.isEmpty()) {
            hoverFrames = 0;
            return;
        }
        draw(mc, tooltip, icon, event.getPartialTicks());
    }

    /** A run of poles says how long it is, but only when a piston is on one end of it. */
    private static void addPoleLength(Minecraft mc, BlockPos pos, IBlockState state,
                                      List<ITextComponent> tooltip) {
        EnumFacing.Axis axis = state.getValue(PistonExtensionPoleBlock.FACING).getAxis();
        int poles = 1;
        boolean piston = false;
        for (EnumFacing direction : EnumFacing.VALUES) {
            if (direction.getAxis() != axis) {
                continue;
            }
            BlockPos end = pos.offset(direction);
            IBlockState next = mc.world.getBlockState(end);
            while (next.getBlock() == state.getBlock()
                && next.getValue(PistonExtensionPoleBlock.FACING).getAxis() == axis) {
                poles++;
                end = end.offset(direction);
                next = mc.world.getBlockState(end);
            }
            piston |= next.getBlock() instanceof MechanicalPistonBlock;
        }
        if (!piston) {
            return;
        }
        if (!tooltip.isEmpty()) {
            tooltip.add(Component.empty());
        }
        PromptLang.translate("gui.goggles.pole_length").text(" " + poles).forGoggles(tooltip);
    }

    private static void draw(Minecraft mc, List<ITextComponent> tooltip, ItemStack icon,
                             float partialTicks) {
        ScaledResolution resolution = new ScaledResolution(mc);
        int width = 0;
        for (ITextComponent line : tooltip) {
            width = Math.max(width, mc.fontRenderer.getStringWidth(line.getFormattedText()));
        }
        int height = tooltip.size() == 1 ? 8 : tooltip.size() * 10;
        int left = Math.min(resolution.getScaledWidth() / 2 + ClientConfig.OVERLAY_OFFSET_X,
            resolution.getScaledWidth() - width - 20);
        int top = Math.min(resolution.getScaledHeight() / 2 + ClientConfig.OVERLAY_OFFSET_Y,
            resolution.getScaledHeight() - height - 20);

        boolean custom = ClientConfig.OVERLAY_CUSTOM_COLOR;
        int background = custom ? ClientConfig.OVERLAY_BACKGROUND_COLOR
            : BoxElement.scaleAlpha(BoxElement.VANILLA_BACKGROUND, 0.75F);
        int borderTop = custom ? ClientConfig.OVERLAY_BORDER_COLOR_TOP
            : BoxElement.VANILLA_BORDER_TOP;
        int borderBottom = custom ? ClientConfig.OVERLAY_BORDER_COLOR_BOTTOM
            : BoxElement.VANILLA_BORDER_BOTTOM;

        GlStateManager.pushMatrix();
        float fade = MathHelper.clamp((hoverFrames + partialTicks) / FADE_FRAMES, 0, 1);
        if (fade < 1) {
            GlStateManager.translate(Math.pow(1 - fade, 3)
                * Math.signum(ClientConfig.OVERLAY_OFFSET_X + 0.5F) * 8, 0, 0);
            background = BoxElement.scaleAlpha(background, fade);
            borderTop = BoxElement.scaleAlpha(borderTop, fade);
            borderBottom = BoxElement.scaleAlpha(borderBottom, fade);
        }

        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        new BoxElement().at(left + 11, top - 13)
            .withBounds(width + 2, height + 2)
            .withBorderOffset(1)
            .withBackground(background)
            .gradientBorder(borderTop, borderBottom)
            .render();
        ComponentRenderer.drawLines(tooltip, left + 12, top - 12);
        GlStateManager.enableDepth();
        GuiGameElement.of(icon).at(left + 10, top - 16, 200).render();
        GlStateManager.popMatrix();
    }
}
