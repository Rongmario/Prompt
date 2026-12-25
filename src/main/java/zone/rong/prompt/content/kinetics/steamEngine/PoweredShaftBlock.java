/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.steamEngine;

import java.util.Random;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.kinetics.base.AbstractSimpleShaftBlock;

/**
 * The shaft a steam engine turns. It stands in for a plain shaft two blocks in front of an engine and
 * turns back into one when the last engine goes.
 */
public class PoweredShaftBlock extends AbstractSimpleShaftBlock {

    private static final AxisAlignedBB SHAPE_X = new AxisAlignedBB(0, 0.25, 0.25, 1, 0.75, 0.75);
    private static final AxisAlignedBB SHAPE_Y = new AxisAlignedBB(0.25, 0, 0.25, 0.75, 1, 0.75);
    private static final AxisAlignedBB SHAPE_Z = new AxisAlignedBB(0.25, 0.25, 0, 0.75, 0.75, 1);

    public PoweredShaftBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.ENTITYBLOCK_ANIMATED;
    }

    /** The powered shaft that takes a plain one's place. */
    public static IBlockState getEquivalent(IBlockState shaft) {
        return AllBlocks.POWERED_SHAFT.getDefaultState().withProperty(AXIS, shaft.getValue(AXIS));
    }

    /** Whether an engine stands two blocks away and faces a shaft with this state. */
    public static boolean stillValid(IBlockState state, World world, BlockPos pos) {
        for (EnumFacing side : EnumFacing.VALUES) {
            BlockPos enginePos = pos.offset(side, 2);
            IBlockState engine = world.getBlockState(enginePos);
            if (engine.getBlock() instanceof SteamEngineBlock
                && SteamEngineBlock.getShaftPos(engine, enginePos).equals(pos)
                && SteamEngineBlock.isShaftValid(engine, state)) {
                return true;
            }
        }
        return false;
    }

    /** The wrench may not turn the shaft out of its engine's reach. */
    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos, EnumFacing face,
                                       EntityPlayer player) {
        return stillValid(this.getRotatedBlockState(state, face), world, pos)
            ? super.onWrenched(state, world, pos, face, player) : EnumActionResult.PASS;
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        if (!stillValid(state, world, pos)) {
            world.setBlockState(pos, AllBlocks.SHAFT.getDefaultState()
                .withProperty(AXIS, state.getValue(AXIS)));
        }
    }

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return AllBlocks.SHAFT.asItem();
    }

    @Override
    public ItemStack getItem(World world, BlockPos pos, IBlockState state) {
        return AllBlocks.SHAFT.asStack();
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return switch (state.getValue(AXIS)) {
            case X -> SHAPE_X;
            case Y -> SHAPE_Y;
            case Z -> SHAPE_Z;
        };
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new PoweredShaftBlockEntity();
    }
}
