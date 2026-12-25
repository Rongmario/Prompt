/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.waterwheel;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.foundation.utility.AxisHelper;

/**
 * Only places the wheel where its whole ring fits. Where it does not, the wheel goes one block
 * further from the face that was clicked, which is what lifts it off the ground.
 */
public class LargeWaterWheelBlockItem extends ItemBlock {

    public LargeWaterWheelBlockItem(Block block) {
        super(block);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        BlockPos placed = placedAt(world, pos, facing);
        EnumFacing.Axis axis = this.axisAt(player, world, placed, hand, facing);
        EnumActionResult result = EnumActionResult.FAIL;
        if (hasRoom(world, placed, axis)) {
            result = super.onItemUse(player, world, pos, hand, facing, hitX, hitY, hitZ);
        }

        if (result == EnumActionResult.FAIL && facing.getAxis() != axis) {
            BlockPos further = placed.offset(facing);
            placed = placedAt(world, further, facing);
            if (hasRoom(world, placed, this.axisAt(player, world, placed, hand, facing))) {
                result = super.onItemUse(player, world, further, hand, facing, hitX, hitY, hitZ);
            }
        }

        if (result == EnumActionResult.FAIL && world.isRemote) {
            player.sendStatusMessage(
                new TextComponentTranslation("prompt.large_water_wheel.not_enough_space")
                    .setStyle(new Style().setColor(TextFormatting.RED)), true);
        }
        return result;
    }

    private static BlockPos placedAt(World world, BlockPos pos, EnumFacing facing) {
        return world.getBlockState(pos).getBlock().isReplaceable(world, pos) ? pos
            : pos.offset(facing);
    }

    private EnumFacing.Axis axisAt(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                   EnumFacing facing) {
        return this.block.getStateForPlacement(world, pos, facing, 0, 0, 0, 0, player, hand)
            .getValue(RotatedPillarKineticBlock.AXIS);
    }

    private static boolean hasRoom(World world, BlockPos pos, EnumFacing.Axis axis) {
        for (BlockPos ring : BlockPos.getAllInBox(pos.add(-1, -1, -1), pos.add(1, 1, 1))) {
            if (AxisHelper.choose(axis, ring.subtract(pos)) == 0 && !ring.equals(pos)
                && !world.getBlockState(ring).getBlock().isReplaceable(world, ring)) {
                return false;
            }
        }
        return true;
    }

    /** The client would otherwise give up on a blocked position without asking {@link #onItemUse}. */
    @Override
    @SideOnly(Side.CLIENT)
    public boolean canPlaceBlockOnSide(World world, BlockPos pos, EnumFacing side,
                                       EntityPlayer player, ItemStack stack) {
        return true;
    }
}
