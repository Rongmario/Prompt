/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import zone.rong.prompt.content.contraptions.StructureBlockInfo;
import zone.rong.prompt.content.trains.bogey.AbstractBogeyBlock;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import org.joml.Quaternionf;

import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.trains.bogey.AbstractBogeyBlockEntity;
import zone.rong.prompt.content.trains.entity.CarriageContraptionEntity;

/** A carriage, whose bogeys roll and lean into curves under it. */
public class CarriageContraptionEntityRenderer
    extends OrientedContraptionEntityRenderer<CarriageContraptionEntity> {

    @Override
    protected void poseBlockEntity(CarriageContraptionEntity entity, BlockPos local,
                                   TileEntity blockEntity, PoseStack pose, float partialTick) {
        if (!(blockEntity instanceof AbstractBogeyBlockEntity bogey)) {
            return;
        }
        // The structure is anchored on its leading bogey.
        boolean leading = local.equals(BlockPos.ORIGIN);
        bogey.setWheelAngle(entity.getWheelAngle(leading, partialTick));
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf()
            .rotateY((float) Math.toRadians(entity.getBogeyTurn(leading))));
        boolean upsideDown = isUpsideDown(entity, local);
        if (upsideDown) {
            pose.mulPose(new Quaternionf().rotateZ((float) Math.PI));
        }
        if (upsideDown != isUpsideDown(entity, BlockPos.ORIGIN)) {
            pose.translate(0, 2, 0);
        }
        pose.translate(-0.5F, -0.5F, -0.5F);
    }

    private static boolean isUpsideDown(CarriageContraptionEntity entity, BlockPos local) {
        StructureBlockInfo info = entity.getContraption().getBlocks().get(local);
        return info != null && info.state().getBlock() instanceof AbstractBogeyBlock bogey
            && bogey.isUpsideDown(info.state());
    }
}
