/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.saw;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.client.SawRenderer;
import zone.rong.prompt.content.contraptions.ContraptionWorld;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.content.kinetics.base.BlockBreakingMovementBehaviour;
import zone.rong.prompt.foundation.damageTypes.PromptDamageSources;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * A saw riding a contraption, which cuts the block in front of it.
 *
 * <p>One cut at the base fells the whole tree, into the structure's inventories.
 */
public class SawMovementBehaviour extends BlockBreakingMovementBehaviour {

    @Override
    public boolean isActive(MovementContext context) {
        return super.isActive(context) && !VecHelper.isVecPointingTowards(context.relativeMotion,
            context.state.getValue(SawBlock.FACING).getOpposite());
    }

    @Override
    public Vec3d getActiveAreaOffset(MovementContext context) {
        return new Vec3d(context.state.getValue(SawBlock.FACING).getDirectionVec()).scale(0.65D);
    }

    @Override
    public void visitNewPosition(MovementContext context, BlockPos pos) {
        super.visitNewPosition(context, pos);

        // A blade turned to face up or down cuts nothing, so it must not hold the structure still.
        Vec3d facing = context.rotation.apply(
            new Vec3d(context.state.getValue(SawBlock.FACING).getDirectionVec()));
        EnumFacing closest = EnumFacing.getFacingFromVector((float) facing.x, (float) facing.y,
            (float) facing.z);
        if (closest.getAxis().isVertical() && context.data.hasKey("BreakingPos")) {
            context.data.removeTag("BreakingPos");
            context.stall = false;
        }
    }

    @Override
    protected DamageSource getDamageSource() {
        return PromptDamageSources.SAW;
    }

    @Override
    public boolean canBreak(World world, BlockPos breakingPos, IBlockState state) {
        return super.canBreak(world, breakingPos, state)
            && SawBlockEntity.isSawable(world, breakingPos, state);
    }

    @Override
    protected void onBlockBroken(MovementContext context, BlockPos pos, IBlockState brokenState) {
        super.onBlockBroken(context, pos, brokenState);
        if (brokenState.getBlock().isLeaves(brokenState, context.world, pos)) {
            return;
        }
        TreeCutter.fell(context.world, pos, brokenState, (from, stack) -> this.collectOrDropItem(context,
            ItemHandlerHelper.insertItemStacked(context.contraption.getStorage().getItems(), stack, false)));
    }

    @Override
    public boolean disableBlockEntityRendering() {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInContraption(MovementContext context, ContraptionWorld renderWorld, PoseStack pose,
                                    MultiBufferSource buffer, float partialTick, int packedLight) {
        SawRenderer.renderInContraption(context, pose, buffer, packedLight);
    }
}
