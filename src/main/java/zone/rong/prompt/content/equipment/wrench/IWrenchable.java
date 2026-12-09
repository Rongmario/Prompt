/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.equipment.wrench;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;
import zone.rong.prompt.content.kinetics.base.DirectionalAxisKineticBlock;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.base.HorizontalAxisKineticBlock;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;

/**
 * A block the wrench turns, and that a sneaking player picks up with one click.
 */
public interface IWrenchable {

    default EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos,
                                        EnumFacing face, EntityPlayer player) {
        KineticBlockEntity.switchToBlockState(world, pos, this.getRotatedBlockState(state, face));
        if (world.getBlockState(pos) != state) {
            playRotateSound(world, pos);
        }
        return EnumActionResult.SUCCESS;
    }

    default EnumActionResult onSneakWrenched(IBlockState state, World world, BlockPos pos,
                                             EntityPlayer player) {
        if (world.isRemote || !(player instanceof EntityPlayerMP serverPlayer)) {
            return EnumActionResult.SUCCESS;
        }
        // Posts the break event, so block protection still gets its say.
        if (ForgeHooks.onBlockBreakEvent(world, serverPlayer.interactionManager.getGameType(),
            serverPlayer, pos) == -1) {
            return EnumActionResult.SUCCESS;
        }

        if (!player.isCreative()) {
            NonNullList<ItemStack> drops = NonNullList.create();
            state.getBlock().getDrops(drops, world, pos, state, 0);
            for (ItemStack drop : drops) {
                if (!player.inventory.addItemStackToInventory(drop)) {
                    Block.spawnAsEntity(world, pos, drop);
                }
            }
        }

        world.destroyBlock(pos, false);
        playRemoveSound(world, pos);
        return EnumActionResult.SUCCESS;
    }

    /**
     * Turns the block clockwise around the face the player clicked. An axis property turns with
     * the face, a facing property walks round until it leaves that face's axis.
     */
    default IBlockState getRotatedBlockState(IBlockState state, EnumFacing face) {
        EnumFacing.Axis around = face.getAxis();

        if (around == EnumFacing.Axis.Y) {
            if (state.getPropertyKeys().contains(HorizontalAxisKineticBlock.HORIZONTAL_AXIS)) {
                return state.withProperty(HorizontalAxisKineticBlock.HORIZONTAL_AXIS,
                    turn(state.getValue(HorizontalAxisKineticBlock.HORIZONTAL_AXIS), around));
            }
            if (state.getPropertyKeys().contains(HorizontalKineticBlock.HORIZONTAL_FACING)) {
                return state.withProperty(HorizontalKineticBlock.HORIZONTAL_FACING,
                    state.getValue(HorizontalKineticBlock.HORIZONTAL_FACING).rotateY());
            }
        }

        if (state.getPropertyKeys().contains(RotatedPillarKineticBlock.AXIS)) {
            return state.withProperty(RotatedPillarKineticBlock.AXIS,
                turn(state.getValue(RotatedPillarKineticBlock.AXIS), around));
        }

        if (!state.getPropertyKeys().contains(DirectionalKineticBlock.FACING)) {
            return state;
        }

        if (state.getValue(DirectionalKineticBlock.FACING).getAxis() == around) {
            return state.getPropertyKeys().contains(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE)
                ? state.cycleProperty(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE)
                : state;
        }

        IBlockState turned = state;
        do {
            turned = turned.withProperty(DirectionalKineticBlock.FACING,
                rotate(turned.getValue(DirectionalKineticBlock.FACING), around));
            if (around == EnumFacing.Axis.Y
                && turned.getPropertyKeys().contains(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE)) {
                turned = turned.cycleProperty(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE);
            }
        } while (turned.getValue(DirectionalKineticBlock.FACING).getAxis() == around);
        return turned;
    }

    /** An axis turned about another axis, taken through the face that points along it. */
    static EnumFacing.Axis turn(EnumFacing.Axis axis, EnumFacing.Axis around) {
        return rotate(EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, axis), around)
            .getAxis();
    }

    /** Clockwise about any axis, which {@link EnumFacing#rotateY} only does for Y. */
    static EnumFacing rotate(EnumFacing facing, EnumFacing.Axis around) {
        return facing.getAxis() == around ? facing : facing.rotateAround(around);
    }

    static void playRotateSound(World world, BlockPos pos) {
        world.playSound(null, pos, SoundEvents.BLOCK_WOOD_BREAK, SoundCategory.BLOCKS, 0.25F,
            world.rand.nextFloat() + 0.5F);
    }

    static void playRemoveSound(World world, BlockPos pos) {
        world.playSound(null, pos, SoundEvents.BLOCK_WOOD_BREAK, SoundCategory.BLOCKS, 0.25F,
            world.rand.nextFloat() * 0.5F + 0.5F);
    }
}
