/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PartialModel;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.fan.EncasedFanBlockEntity;

/**
 * The shaft stub out of the back and the propeller inside. The casing is chunk geometry.
 */
@SideOnly(Side.CLIENT)
public final class EncasedFanRenderer extends BlockEntityRenderer<EncasedFanBlockEntity> {

    /** The propeller spins five times the network speed, floored and capped so it reads as a fan. */
    private static final float PROPELLER_FACTOR = 5.0F;
    private static final float PROPELLER_MIN = 80.0F;
    private static final float PROPELLER_MAX = 64.0F * 20.0F;

    @Override
    public void render(EncasedFanBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        EnumFacing facing = blockEntity.getBlockState().getValue(DirectionalKineticBlock.FACING);
        EnumFacing.Axis axis = facing.getAxis();
        float speed = blockEntity.getSpeed();
        // The casing takes the block's own light, so each part reads it from the side it shows on.
        World world = blockEntity.getWorld();
        int behind = world == null ? packedLight
            : world.getCombinedLight(blockEntity.getPos().offset(facing.getOpposite()), 0);
        int inFront = world == null ? packedLight
            : world.getCombinedLight(blockEntity.getPos().offset(facing), 0);

        this.part(AllPartialModels.SHAFT_HALF, facing, axis,
            KineticBlockEntityRenderer.angle(blockEntity, partialTick, speed),
            pose, buffer, behind, packedOverlay);

        this.part(AllPartialModels.ENCASED_FAN_INNER, facing, axis,
            KineticBlockEntityRenderer.angle(partialTick, propellerSpeed(speed)),
            pose, buffer, inFront, packedOverlay);
    }

    /** What a visual draws in place of this renderer. */
    public static void parts(EncasedFanBlockEntity blockEntity, IBlockState state, KineticParts parts) {
        EnumFacing facing = state.getValue(DirectionalKineticBlock.FACING);
        EnumFacing.Axis axis = facing.getAxis();
        float speed = blockEntity.getSpeed();
        parts.turning(SuperByteBufferCache.partialFacing(AllPartialModels.SHAFT_HALF, facing.getOpposite()), axis,
            speed, KineticBlockEntityRenderer.angleOffset(blockEntity, axis), facing.getOpposite());
        parts.turning(SuperByteBufferCache.partialFacing(AllPartialModels.ENCASED_FAN_INNER, facing.getOpposite()),
            axis, propellerSpeed(speed), 0, facing);
    }

    private static float propellerSpeed(float speed) {
        float scaled = speed * PROPELLER_FACTOR;
        if (scaled > 0) {
            return MathHelper.clamp(scaled, PROPELLER_MIN, PROPELLER_MAX);
        }
        if (scaled < 0) {
            return MathHelper.clamp(scaled, -PROPELLER_MAX, -PROPELLER_MIN);
        }
        return 0;
    }

    /**
     * Both models are authored pointing south and sit behind the fan, so they are aimed at the
     * back of the block and then turned about the rotation axis.
     */
    private void part(PartialModel model, EnumFacing facing, EnumFacing.Axis axis, float angle,
                      PoseStack pose, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        SuperByteBufferCache.partialFacing(model, facing.getOpposite())
            .rotateCentered((float) Math.toRadians(angle), axis)
            .light(packedLight)
            .overlay(packedOverlay)
            .renderInto(pose, buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT));
    }
}
