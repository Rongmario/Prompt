/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.PartialModel;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelBehaviour;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelBlock;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import zone.rong.prompt.content.logistics.factoryBoard.PanelSlot;

/** A gauge's panels, each with its bulb. */
@SideOnly(Side.CLIENT)
public final class FactoryPanelRenderer extends BlockEntityRenderer<FactoryPanelBlockEntity> {

    private static final int FULL_BRIGHT = 0xF000F0;

    @Override
    public void render(FactoryPanelBlockEntity gauge, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        IBlockState state = gauge.getBlockState();
        if (!(state.getBlock() instanceof FactoryPanelBlock)) {
            return;
        }
        EnumFacing front = state.getValue(FactoryPanelBlock.FACING).getOpposite();
        for (PanelSlot slot : PanelSlot.values()) {
            FactoryPanelBehaviour panel = gauge.getPanel(slot);
            if (!panel.active) {
                continue;
            }
            pose.pushPose();
            pose.translate(0.5F, 0.5F, 0.5F);
            pose.mulPose(new Quaternionf()
                .rotateY((float) Math.toRadians(PanelSlot.yRot(front)))
                .rotateX((float) Math.toRadians(PanelSlot.xRot(front) + 90))
                .rotateY((float) Math.PI));
            pose.translate(-0.5F, -0.5F, -0.5F);
            pose.translate(slot.xOffset * 0.5F, 0, slot.yOffset * 0.5F);
            boolean bulb = !panel.isEmpty();
            PartialModel body = gauge.restocker
                ? bulb ? AllPartialModels.FACTORY_PANEL_RESTOCKER_WITH_BULB
                    : AllPartialModels.FACTORY_PANEL_RESTOCKER
                : bulb ? AllPartialModels.FACTORY_PANEL_WITH_BULB : AllPartialModels.FACTORY_PANEL;
            ModelBuffer.emit(body.get(), pose,
                buffer.getBuffer(PromptRenderTypes.BLOCK_TRANSLUCENT_LIT), packedLight,
                packedOverlay);
            if (bulb && (panel.satisfied || panel.waitingForNetwork)) {
                PartialModel glow = panel.satisfied ? AllPartialModels.FACTORY_PANEL_LIGHT
                    : AllPartialModels.FACTORY_PANEL_RED;
                ModelBuffer.emit(glow.get(), pose,
                    buffer.getBuffer(PromptRenderTypes.BLOCK_TRANSLUCENT_LIT), FULL_BRIGHT,
                    packedOverlay);
            }
            pose.popPose();
        }
    }
}
