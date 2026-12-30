/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.animation.AnimationTickHolder;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBuffer;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.backport.render.VertexConsumer;
import zone.rong.prompt.content.kinetics.base.IRotate;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.content.kinetics.simpleRelays.ICogWheel;
import zone.rong.prompt.foundation.utility.ColorHelper;

/**
 * Turns a component at its own speed. As it stands it turns the block's own model, and a subclass
 * picks another model or draws several.
 */
@SideOnly(Side.CLIENT)
public class KineticBlockEntityRenderer<T extends KineticBlockEntity> extends BlockEntityRenderer<T> {

    /** Half the angle between two teeth of a small cogwheel. */
    private static final float SMALL_TOOTH = 22.5F;

    /** Half the angle between two teeth of a large cogwheel. */
    private static final float LARGE_TOOTH = 11.25F;

    private static final int OVERSTRESSED_TINT = 0xFF0000;

    private static final int RECOVERED_TINT = 0x00FFBB;

    @Override
    public final void render(T blockEntity, float partialTick, PoseStack pose,
                             MultiBufferSource buffer, int packedLight, int packedOverlay) {
        IBlockState state = blockEntity.getBlockState();
        // The block can be gone for a frame before its block entity is.
        if (state.getBlock() instanceof IRotate) {
            this.renderSafe(blockEntity, state, partialTick, pose,
                buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight);
        }
    }

    protected void renderSafe(T blockEntity, IBlockState state, float partialTick, PoseStack pose,
                              VertexConsumer consumer, int packedLight) {
        this.parts(blockEntity, state, new KineticParts() {

            @Override
            public void turning(SuperByteBuffer model, EnumFacing.Axis axis, float speed, float offset) {
                renderRotating(model, blockEntity, axis, angle(partialTick, speed) + offset, pose, consumer,
                    packedLight);
            }

            @Override
            public void still(SuperByteBuffer model) {
                model.light(packedLight).renderInto(pose, consumer);
            }
        });
    }

    /** The models this component is drawn from, when it draws nothing else. */
    public void parts(T blockEntity, IBlockState state, KineticParts parts) {
        EnumFacing.Axis axis = axisOf(state);
        parts.turning(this.getRotatedModel(blockEntity, state), axis, blockEntity.getSpeed(),
            angleOffset(blockEntity, axis));
    }

    protected SuperByteBuffer getRotatedModel(T blockEntity, IBlockState state) {
        return SuperByteBufferCache.block(
            state.getActualState(blockEntity.getWorld(), blockEntity.getPos()));
    }

    /** Draws a model turned about the middle of the block, tinted by the component's stress. */
    public static void renderRotating(SuperByteBuffer model, KineticBlockEntity blockEntity,
                                      EnumFacing.Axis axis, float degrees, PoseStack pose,
                                      VertexConsumer consumer, int packedLight) {
        model.rotateCentered((float) Math.toRadians(degrees), axis)
            .color(tint(blockEntity))
            .light(packedLight)
            .renderInto(pose, consumer);
    }

    /** White, or the colour that shows the component's stress. */
    public static int tint(KineticBlockEntity blockEntity) {
        if (blockEntity.network != null && KineticDebugger.isActive()) {
            return KineticDebugger.colorOf(blockEntity.network);
        }
        float effect = blockEntity.effects.getOverStressedEffect();
        return ColorHelper.mix(0xFFFFFF, effect > 0 ? OVERSTRESSED_TINT : RECOVERED_TINT,
            Math.abs(effect));
    }

    public static EnumFacing.Axis axisOf(IBlockState state) {
        return state.getBlock() instanceof IRotate rotate ? rotate.getRotationAxis(state)
            : EnumFacing.Axis.Y;
    }

    public static IBlockState shaft(EnumFacing.Axis axis) {
        return AllBlocks.SHAFT.getDefaultState().withProperty(RotatedPillarKineticBlock.AXIS, axis);
    }

    /** How far a component has turned, set off so its teeth fall between its neighbours'. */
    public static float angle(KineticBlockEntity blockEntity, float partialTick, float speed) {
        return angle(partialTick, speed) + angleOffset(blockEntity, axisOf(blockEntity.getBlockState()));
    }

    protected static float angleOffset(KineticBlockEntity blockEntity, EnumFacing.Axis axis) {
        float offset = shaftOffset(blockEntity, axis);
        return ICogWheel.isLargeCog(blockEntity.getBlockState()) && staggerOffset(blockEntity.getPos(), axis) == 0
            ? offset + LARGE_TOOTH : offset;
    }

    /**
     * Create's own conversion: three tenths of a degree per tick per unit of speed.
     */
    public static float angle(float partialTick, float speed) {
        return (float) (AnimationTickHolder.getRenderTime(partialTick) * speed * 3.0D / 10.0D % 360.0D);
    }

    /** What to add to a shaft's angle so it lines up with the shafts on either side of it. */
    public static float shaftOffset(KineticBlockEntity blockEntity, EnumFacing.Axis axis) {
        return staggerOffset(blockEntity.getPos(), axis) + blockEntity.getRotationAngleOffset(axis);
    }

    /** Half a tooth at every other position across the axis, so two small cogwheels can mesh. */
    protected static float staggerOffset(BlockPos pos, EnumFacing.Axis axis) {
        int across = switch (axis) {
            case X -> pos.getY() + pos.getZ();
            case Y -> pos.getX() + pos.getZ();
            case Z -> pos.getX() + pos.getY();
        };
        return across % 2 == 0 ? SMALL_TOOTH : 0;
    }

    public static Quaternionf spin(EnumFacing.Axis axis, float degrees) {
        float radians = (float) Math.toRadians(degrees);
        return switch (axis) {
            case X -> new Quaternionf().rotateX(radians);
            case Y -> new Quaternionf().rotateY(radians);
            case Z -> new Quaternionf().rotateZ(radians);
        };
    }
}
