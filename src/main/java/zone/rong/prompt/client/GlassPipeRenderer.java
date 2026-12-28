/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.util.EnumFacing;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.fluids.FluidTransportBehaviour;
import zone.rong.prompt.content.fluids.PipeConnection;
import zone.rong.prompt.content.fluids.pipes.StraightPipeBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/** The fluid seen creeping through a glass pipe. */
public final class GlassPipeRenderer extends BlockEntityRenderer<StraightPipeBlockEntity> {

    @Override
    public void render(StraightPipeBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        FluidTransportBehaviour pipe = blockEntity.getBehaviour(FluidTransportBehaviour.TYPE);
        if (pipe == null) {
            return;
        }
        for (EnumFacing side : EnumFacing.VALUES) {
            PipeConnection.Flow flow = flow(pipe, side);
            if (flow == null) {
                continue;
            }
            float progress = flow.previousProgress + (flow.progress - flow.previousProgress) * partialTick;
            FluidCuboid.stream(pose, flow.fluid, packedLight, side, 3 / 16.0F, progress, flow.inbound,
                progress < 1 || !continues(blockEntity, pipe, side, flow.inbound));
        }
    }

    /** Whether something takes over where this half of the run ends. */
    private static boolean continues(StraightPipeBlockEntity blockEntity, FluidTransportBehaviour pipe,
                                     EnumFacing side, boolean inbound) {
        if (inbound) {
            return flow(pipe, side.getOpposite()) != null;
        }
        FluidTransportBehaviour next = BlockEntityBehaviour.get(blockEntity.getWorld(),
            blockEntity.getPos().offset(side), FluidTransportBehaviour.TYPE);
        if (next == null) {
            return false;
        }
        PipeConnection.Flow other = flow(next, side.getOpposite());
        return other != null && (other.inbound || other.complete);
    }

    private static PipeConnection.Flow flow(FluidTransportBehaviour pipe, EnumFacing side) {
        PipeConnection connection = pipe.getConnection(side);
        return connection == null ? null : connection.getFlow();
    }
}
