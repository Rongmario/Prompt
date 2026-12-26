/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelConnection;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelSupportBehaviour;
import zone.rong.prompt.content.redstone.displayLink.DisplayLinkBlockEntity;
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
            renderPanel(gauge, panel, partialTick, pose, buffer, packedLight, packedOverlay);
            for (FactoryPanelConnection connection : panel.targetedBy.values()) {
                renderPath(panel, connection, null, partialTick, pose, buffer, packedLight,
                    packedOverlay);
            }
            for (Entry<BlockPos, FactoryPanelConnection> link : panel.targetedByLinks.entrySet()) {
                renderPath(panel, link.getValue(),
                    FactoryPanelSupportBehaviour.at(gauge.getWorld(), link.getKey()), partialTick,
                    pose, buffer, packedLight, packedOverlay);
            }
            pose.popPose();
        }
    }

    private static void renderPanel(FactoryPanelBlockEntity gauge, FactoryPanelBehaviour panel,
                                    float partialTick, PoseStack pose, MultiBufferSource buffer,
                                    int light, int overlay) {
        boolean bulb = panel.getAmount() > 0;
        PartialModel body = gauge.restocker
            ? bulb ? AllPartialModels.FACTORY_PANEL_RESTOCKER_WITH_BULB
                : AllPartialModels.FACTORY_PANEL_RESTOCKER
            : bulb ? AllPartialModels.FACTORY_PANEL_WITH_BULB : AllPartialModels.FACTORY_PANEL;
        ModelBuffer.emit(body.get(), pose,
            buffer.getBuffer(PromptRenderTypes.BLOCK_TRANSLUCENT_LIT), light, overlay);
        if (!bulb) {
            return;
        }
        boolean red = panel.redstonePowered || panel.waitingForNetwork || panel.isMissingAddress();
        if (red || panel.bulb.getValue(partialTick) > 0.125F) {
            PartialModel glow = red ? AllPartialModels.FACTORY_PANEL_RED
                : AllPartialModels.FACTORY_PANEL_LIGHT;
            ModelBuffer.emit(glow.get(), pose,
                buffer.getBuffer(PromptRenderTypes.BLOCK_TRANSLUCENT_LIT), FULL_BRIGHT, overlay);
        }
    }

    /** The arrow into {@code panel}, or out of it when the link on the end only listens to it. */
    private static void renderPath(FactoryPanelBehaviour panel, FactoryPanelConnection connection,
                                   FactoryPanelSupportBehaviour link, float partialTick,
                                   PoseStack pose, MultiBufferSource buffer, int light,
                                   int overlay) {
        List<EnumFacing> path = connection.getPath(panel.getWorld(),
            panel.blockEntity.getBlockState(), panel.position());
        boolean dotted = link != null && link.blockEntity instanceof DisplayLinkBlockEntity;
        boolean reversed = link != null && !link.isOutput();
        boolean flowing = false;
        int colour;
        float height = 0;
        if (dotted) {
            colour = 0x3C9852;
        } else if (link != null) {
            boolean lit = reversed ? panel.satisfied : panel.redstonePowered;
            colour = reversed && panel.getAmount() == 0 ? 0x888898 : lit ? 0xEF0000 : 0x580101;
            height = 0.5F;
        } else {
            colour = panel.statusColor();
            height = panel.promisedSatisfied ? 2 : panel.satisfied ? 1 : 3;
            flowing = !panel.isMissingAddress() && !panel.waitingForNetwork && !panel.satisfied
                && !panel.redstonePowered;
            if (flowing && !connection.success && panel.bulb.getValue(partialTick) > 0.125F) {
                colour = 0xE5654B;
                height += 2;
            }
        }

        float x = 0;
        float z = 0;
        for (int index = 0; index < path.size(); index++) {
            EnumFacing way = path.get(index);
            if (!reversed) {
                x += way.getXOffset() * 0.5F;
                z += way.getZOffset() * 0.5F;
            }
            boolean head = reversed ? index == path.size() - 1 : index == 0;
            Map<EnumFacing, PartialModel> models = dotted ? AllPartialModels.FACTORY_PANEL_DOTTED
                : head ? flowing ? AllPartialModels.FACTORY_PANEL_ARROWS_FLOWING
                    : AllPartialModels.FACTORY_PANEL_ARROWS
                : flowing ? AllPartialModels.FACTORY_PANEL_LINES_FLOWING
                    : AllPartialModels.FACTORY_PANEL_LINES;
            pose.pushPose();
            pose.translate(0.25F + x, (height + way.getHorizontalIndex() % 2 * 0.125F) / 512,
                0.25F + z);
            ModelBuffer.emit(models.get(reversed ? way : way.getOpposite()).get(), pose,
                buffer.getBuffer(PromptRenderTypes.BLOCK_TRANSLUCENT_LIT), light, overlay,
                0xFF000000 | colour);
            pose.popPose();
            if (reversed) {
                x += way.getXOffset() * 0.5F;
                z += way.getZOffset() * 0.5F;
            }
        }
    }
}
