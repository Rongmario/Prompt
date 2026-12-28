/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.belt.item;

import java.util.LinkedList;
import java.util.List;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllDataComponents;
import zone.rong.prompt.backport.component.DataComponents;
import zone.rong.prompt.backport.item.BaseItem;
import zone.rong.prompt.backport.item.ItemProperties;
import zone.rong.prompt.content.kinetics.base.AbstractSimpleShaftBlock;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.content.kinetics.belt.BeltBlock;
import zone.rong.prompt.content.kinetics.belt.BeltPart;
import zone.rong.prompt.content.kinetics.belt.BeltSlope;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import zone.rong.prompt.foundation.utility.AxisHelper;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/**
 * Makes a belt run between two shafts.
 *
 * <p>The first shaft clicked is remembered on the stack, the second one creates the run. The two
 * have to share a rotation axis, lie on a straight or diagonal line across it, and already agree
 * on which way they turn, otherwise the belt would fight itself.
 */
public class BeltConnectorItem extends BaseItem {

    public BeltConnectorItem(ItemProperties properties) {
        super(properties);
    }

    public static int maxLength() {
        return KineticsConfig.MAX_BELT_LENGTH;
    }

    public static boolean validateAxis(World world, BlockPos pos) {
        return world.isBlockLoaded(pos) && BeltBlock.isShaft(world.getBlockState(pos));
    }

    public static boolean canConnect(World world, BlockPos first, BlockPos second) {
        if (!world.isBlockLoaded(first) || !world.isBlockLoaded(second)) {
            return false;
        }
        if (first.distanceSq(second) > (double) KineticsConfig.MAX_BELT_LENGTH * KineticsConfig.MAX_BELT_LENGTH) {
            return false;
        }

        BlockPos diff = second.subtract(first);
        EnumFacing.Axis shaftAxis = world.getBlockState(first).getValue(AbstractSimpleShaftBlock.AXIS);

        int x = diff.getX();
        int y = diff.getY();
        int z = diff.getZ();
        // Exactly one pair of the three spans must match, which is what makes the line straight or
        // diagonal rather than some arbitrary slope.
        int sames = (Math.abs(x) == Math.abs(y) ? 1 : 0)
            + (Math.abs(y) == Math.abs(z) ? 1 : 0)
            + (Math.abs(z) == Math.abs(x) ? 1 : 0);

        if (AxisHelper.choose(shaftAxis, diff) != 0 || sames != 1) {
            return false;
        }
        if (shaftAxis != world.getBlockState(second).getValue(AbstractSimpleShaftBlock.AXIS)) {
            return false;
        }
        if (shaftAxis == EnumFacing.Axis.Y && x != 0 && z != 0) {
            return false;
        }

        TileEntity firstBE = world.getTileEntity(first);
        TileEntity secondBE = world.getTileEntity(second);
        if (!(firstBE instanceof KineticBlockEntity firstKinetic)
            || !(secondBE instanceof KineticBlockEntity secondKinetic)) {
            return false;
        }

        float speed1 = firstKinetic.getTheoreticalSpeed();
        float speed2 = secondKinetic.getTheoreticalSpeed();
        if (Math.signum(speed1) != Math.signum(speed2) && speed1 != 0 && speed2 != 0) {
            return false;
        }

        BlockPos step = new BlockPos(Math.signum(x), Math.signum(y), Math.signum(z));
        for (BlockPos current = first.add(step); !current.equals(second); current = current.add(step)) {
            IBlockState state = world.getBlockState(current);
            if (BeltBlock.isShaft(state)
                && state.getValue(AbstractSimpleShaftBlock.AXIS) == shaftAxis) {
                continue;
            }
            if (!state.getBlock().isReplaceable(world, current)) {
                return false;
            }
        }
        return true;
    }

    public static void createBelts(World world, BlockPos start, BlockPos end) {
        world.playSound(null, start, SoundEvents.BLOCK_CLOTH_PLACE, SoundCategory.BLOCKS, 0.5F, 1.0F);

        BeltSlope slope = getSlopeBetween(start, end);
        EnumFacing facing = getFacingFromTo(start, end);

        BlockPos diff = end.subtract(start);
        if (diff.getX() == diff.getZ()) {
            EnumFacing.Axis shaftAxis = world.getBlockState(start).getValue(AbstractSimpleShaftBlock.AXIS);
            facing = EnumFacing.getFacingFromAxis(facing.getAxisDirection(),
                shaftAxis == EnumFacing.Axis.X ? EnumFacing.Axis.Z : EnumFacing.Axis.X);
        }

        List<BlockPos> beltsToCreate = getBeltChainBetween(start, end, slope, facing);

        for (BlockPos pos : beltsToCreate) {
            IBlockState existing = world.getBlockState(pos);
            BeltPart part = pos.equals(start) ? BeltPart.START : pos.equals(end) ? BeltPart.END : BeltPart.MIDDLE;
            boolean pulley = BeltBlock.isShaft(existing);
            if (part == BeltPart.MIDDLE && pulley) {
                part = BeltPart.PULLEY;
            }

            if (pulley && existing.getValue(AbstractSimpleShaftBlock.AXIS) == EnumFacing.Axis.Y) {
                slope = BeltSlope.SIDEWAYS;
            }

            if (!existing.getBlock().isReplaceable(world, pos) && !BeltBlock.isShaft(existing)) {
                world.destroyBlock(pos, false);
            }

            KineticBlockEntity.switchToBlockState(world, pos, AllBlocks.belt(slope).getDefaultState()
                .withProperty(HorizontalKineticBlock.HORIZONTAL_FACING, facing)
                .withProperty(BeltBlock.PART, part));
        }
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        ItemStack held = player.getHeldItem(hand);

        if (player.isSneaking()) {
            DataComponents.remove(held, AllDataComponents.BELT_FIRST_SHAFT);
            return EnumActionResult.SUCCESS;
        }

        boolean validAxis = validateAxis(world, pos);
        if (world.isRemote) {
            return validAxis ? EnumActionResult.SUCCESS : EnumActionResult.FAIL;
        }

        BlockPos firstPulley = null;
        if (DataComponents.has(held, AllDataComponents.BELT_FIRST_SHAFT)) {
            firstPulley = DataComponents.get(held, AllDataComponents.BELT_FIRST_SHAFT);
            if (!validateAxis(world, firstPulley)
                || firstPulley.distanceSq(pos)
                > 4.0D * KineticsConfig.MAX_BELT_LENGTH * KineticsConfig.MAX_BELT_LENGTH) {
                DataComponents.remove(held, AllDataComponents.BELT_FIRST_SHAFT);
                firstPulley = null;
            }
        }

        if (!validAxis) {
            return EnumActionResult.FAIL;
        }

        if (firstPulley != null) {
            if (!canConnect(world, firstPulley, pos)) {
                return EnumActionResult.FAIL;
            }
            if (!firstPulley.equals(pos)) {
                createBelts(world, firstPulley, pos);
                AllAdvancements.BELT.awardTo(player);
                if (!player.isCreative()) {
                    held.shrink(1);
                }
            }
            if (!held.isEmpty()) {
                DataComponents.remove(held, AllDataComponents.BELT_FIRST_SHAFT);
            }
            return EnumActionResult.SUCCESS;
        }

        DataComponents.set(held, AllDataComponents.BELT_FIRST_SHAFT, pos);
        return EnumActionResult.SUCCESS;
    }

    private static EnumFacing getFacingFromTo(BlockPos start, BlockPos end) {
        EnumFacing.Axis beltAxis = start.getX() == end.getX() ? EnumFacing.Axis.Z : EnumFacing.Axis.X;
        BlockPos diff = end.subtract(start);

        EnumFacing.AxisDirection axisDirection;
        if (diff.getX() == 0 && diff.getZ() == 0) {
            axisDirection = diff.getY() > 0
                ? EnumFacing.AxisDirection.POSITIVE : EnumFacing.AxisDirection.NEGATIVE;
        } else {
            axisDirection = AxisHelper.choose(beltAxis, diff.getX(), 0, diff.getZ()) > 0
                ? EnumFacing.AxisDirection.POSITIVE : EnumFacing.AxisDirection.NEGATIVE;
        }
        return EnumFacing.getFacingFromAxis(axisDirection, beltAxis);
    }

    private static BeltSlope getSlopeBetween(BlockPos start, BlockPos end) {
        BlockPos diff = end.subtract(start);
        if (diff.getY() == 0) {
            return BeltSlope.HORIZONTAL;
        }
        if (diff.getX() != 0 || diff.getZ() != 0) {
            return diff.getY() > 0 ? BeltSlope.UPWARD : BeltSlope.DOWNWARD;
        }
        return BeltSlope.VERTICAL;
    }

    private static List<BlockPos> getBeltChainBetween(BlockPos start, BlockPos end, BeltSlope slope,
                                                      EnumFacing direction) {
        List<BlockPos> positions = new LinkedList<>();
        BlockPos current = start;
        int limit = 1000;

        do {
            positions.add(current);
            if (slope == BeltSlope.VERTICAL) {
                current = current.up(
                    direction.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE ? 1 : -1);
                continue;
            }
            current = current.offset(direction);
            if (slope != BeltSlope.HORIZONTAL) {
                current = current.up(slope == BeltSlope.UPWARD ? 1 : -1);
            }
        } while (!current.equals(end) && limit-- > 0);

        positions.add(end);
        return positions;
    }
}
