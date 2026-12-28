/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.actors.harvester;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLeaves;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.common.IShearable;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.api.behaviour.MovementBehaviour;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.client.HarvesterRenderer;
import zone.rong.prompt.content.contraptions.ContraptionWorld;
import zone.rong.prompt.content.contraptions.actors.AttachedActorBlock;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.foundation.utility.VecHelper;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/**
 * A harvester riding a contraption, which cuts whatever crop it passes over.
 *
 * <p>Which blocks it cuts and what it leaves behind is {@link HarvesterLogic}; this is only the
 * part that needs a moving structure.
 */
public class HarvesterMovementBehaviour implements MovementBehaviour {

    @Override
    public boolean isActive(MovementContext context) {
        return MovementBehaviour.super.isActive(context)
            && !VecHelper.isVecPointingTowards(context.relativeMotion,
                context.state.getValue(AttachedActorBlock.FACING).getOpposite());
    }

    @Override
    public Vec3d getActiveAreaOffset(MovementContext context) {
        return new Vec3d(context.state.getValue(AttachedActorBlock.FACING).getDirectionVec())
            .scale(0.45D);
    }

    @Override
    public void visitNewPosition(MovementContext context, BlockPos pos) {
        World world = context.world;
        if (world.isRemote) {
            return;
        }

        IBlockState visited = world.getBlockState(pos);
        if (world.isAirBlock(pos) || !HarvesterLogic.isHarvestable(world, pos, visited)) {
            return;
        }

        Block block = visited.getBlock();
        List<ItemStack> drops;
        if (block instanceof BlockLeaves && block instanceof IShearable shearable) {
            drops = shearable.onSheared(new ItemStack(Items.SHEARS), world, pos, 0);
        } else {
            NonNullList<ItemStack> own = NonNullList.create();
            block.getDrops(own, world, pos, visited, 0);
            drops = own;
        }

        // What is replanted costs one seed out of what the crop gave.
        boolean seedOwed = KineticsConfig.HARVESTER_REPLANTS && HarvesterLogic.isValidCrop(world, pos, visited);
        ItemStack seed = block.getItem(world, pos, visited);
        IBlockState cut = HarvesterLogic.cutCrop(world, pos, visited);

        if (world.rand.nextFloat() < HarvesterLogic.effectChance(visited)) {
            world.playEvent(2001, pos, Block.getStateId(visited));
        }
        // The ripe crop still standing there would refuse the young one.
        world.setBlockToAir(pos);
        if (cut.getBlock().canPlaceBlockAt(world, pos)) {
            world.setBlockState(pos, cut);
        }

        for (ItemStack drop : drops) {
            if (seedOwed && drop.isItemEqual(seed)) {
                drop.shrink(1);
                seedOwed = false;
            }
            this.collectOrDropItem(context, drop);
        }
    }

    @Override
    public boolean disableBlockEntityRendering() {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInContraption(MovementContext context, ContraptionWorld renderWorld, PoseStack pose,
                                    MultiBufferSource buffer, float partialTick, int packedLight) {
        HarvesterRenderer.renderInContraption(context, pose, buffer, partialTick, packedLight);
    }
}
