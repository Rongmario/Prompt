/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.backport.render.VertexConsumer;
import zone.rong.prompt.content.kinetics.base.IRotate;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.content.kinetics.gearbox.GearboxBlockEntity;
import zone.rong.prompt.content.kinetics.transmission.SplitShaftBlockEntity;

/** A shaft half out of every face that has one, each turning at that face's own speed. */
@SideOnly(Side.CLIENT)
public final class ShaftHalvesRenderer extends KineticBlockEntityRenderer<KineticBlockEntity> {

    @Override
    protected void renderSafe(KineticBlockEntity blockEntity, IBlockState state, float partialTick,
                              PoseStack pose, VertexConsumer consumer, int packedLight) {
        IRotate block = (IRotate) state.getBlock();
        for (EnumFacing face : EnumFacing.VALUES) {
            if (!block.hasShaftTowards(blockEntity.getWorld(), blockEntity.getPos(), state, face)) {
                continue;
            }
            EnumFacing.Axis axis = face.getAxis();
            float angle = angle(partialTick, blockEntity.getSpeed() * modifier(blockEntity, face))
                + shaftOffset(blockEntity, axis);
            renderRotating(SuperByteBufferCache.partialFacing(AllPartialModels.SHAFT_HALF, face),
                blockEntity, axis, angle, pose, consumer, packedLight);
        }
    }

    private static float modifier(KineticBlockEntity blockEntity, EnumFacing face) {
        if (blockEntity instanceof SplitShaftBlockEntity split) {
            return split.getRotationSpeedModifier(face);
        }
        if (blockEntity instanceof GearboxBlockEntity gearbox && gearbox.hasSource()) {
            return GearboxBlockEntity.modifierFor(gearbox.getSourceFacing(), face);
        }
        return 1;
    }
}
