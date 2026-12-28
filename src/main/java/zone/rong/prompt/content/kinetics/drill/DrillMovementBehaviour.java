/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.drill;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.client.DrillRenderer;
import zone.rong.prompt.content.contraptions.ContraptionWorld;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.content.kinetics.base.BlockBreakingMovementBehaviour;
import zone.rong.prompt.foundation.damageTypes.PromptDamageSources;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * A drill riding a contraption, which breaks the block in front of it.
 */
public class DrillMovementBehaviour extends BlockBreakingMovementBehaviour {

    @Override
    public boolean isActive(MovementContext context) {
        // Pulling the structure back out of its own hole must not re-break what is behind it.
        return super.isActive(context) && !VecHelper.isVecPointingTowards(context.relativeMotion,
            context.state.getValue(DrillBlock.FACING).getOpposite());
    }

    @Override
    public Vec3d getActiveAreaOffset(MovementContext context) {
        return new Vec3d(context.state.getValue(DrillBlock.FACING).getDirectionVec()).scale(0.65D);
    }

    @Override
    protected DamageSource getDamageSource() {
        return PromptDamageSources.DRILL;
    }

    @Override
    public boolean canBreak(World world, BlockPos breakingPos, IBlockState state) {
        return super.canBreak(world, breakingPos, state)
            && state.getCollisionBoundingBox(world, breakingPos) != null;
    }

    @Override
    public boolean disableBlockEntityRendering() {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInContraption(MovementContext context, ContraptionWorld renderWorld, PoseStack pose,
                                    MultiBufferSource buffer, float partialTick, int packedLight) {
        DrillRenderer.renderInContraption(context, pose, buffer, partialTick, packedLight);
    }
}
