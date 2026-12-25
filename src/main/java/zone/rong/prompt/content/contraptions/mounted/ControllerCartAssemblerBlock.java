/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.mounted;

import zone.rong.prompt.content.redstone.rail.ControllerRailBlock;
import java.util.Random;

import net.minecraft.block.BlockRailBase;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;

import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.block.BlockProperties;

/** The cart assembler over a controller rail, which also has a way it points. */
public class ControllerCartAssemblerBlock extends CartAssemblerBlock {

    public static final PropertyBool BACKWARDS = PropertyBool.create("backwards");

    public ControllerCartAssemblerBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.getDefaultState()
            .withProperty(RAIL_TYPE, CartAssembleRailType.CONTROLLER_RAIL)
            .withProperty(BACKWARDS, false));
    }

    @Override
    protected IBlockState getRailState(IBlockState state) {
        return super.getRailState(state)
            .withProperty(ControllerRailBlock.BACKWARDS, state.getValue(BACKWARDS));
    }

    @Override
    public IBlockState withRotation(IBlockState state, Rotation rotation) {
        boolean northSouth = state.getValue(RAIL_SHAPE) == BlockRailBase.EnumRailDirection.NORTH_SOUTH;
        EnumFacing pointing = northSouth ? EnumFacing.NORTH : EnumFacing.WEST;
        if (state.getValue(BACKWARDS)) {
            pointing = pointing.getOpposite();
        }
        return pointing(state, rotation.rotate(pointing));
    }

    @Override
    public IBlockState withMirror(IBlockState state, Mirror mirror) {
        boolean northSouth = state.getValue(RAIL_SHAPE) == BlockRailBase.EnumRailDirection.NORTH_SOUTH;
        EnumFacing pointing = northSouth ? EnumFacing.NORTH : EnumFacing.WEST;
        if (state.getValue(BACKWARDS)) {
            pointing = pointing.getOpposite();
        }
        return pointing(state, mirror.mirror(pointing));
    }

    private static IBlockState pointing(IBlockState state, EnumFacing facing) {
        boolean northSouth = facing.getAxis() == EnumFacing.Axis.Z;
        return state
            .withProperty(RAIL_SHAPE, northSouth ? BlockRailBase.EnumRailDirection.NORTH_SOUTH
                : BlockRailBase.EnumRailDirection.EAST_WEST)
            .withProperty(BACKWARDS, facing.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE);
    }

    @Override
    public String getTranslationKey() {
        return AllBlocks.CART_ASSEMBLER.get().getTranslationKey();
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos,
                                  EntityPlayer player) {
        return new ItemStack(AllBlocks.CART_ASSEMBLER.get());
    }

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return Item.getItemFromBlock(AllBlocks.CART_ASSEMBLER.get());
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, RAIL_SHAPE, POWERED, RAIL_TYPE, BACKWARDS);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(RAIL_SHAPE, (meta & 1) == 0
                ? BlockRailBase.EnumRailDirection.NORTH_SOUTH
                : BlockRailBase.EnumRailDirection.EAST_WEST)
            .withProperty(POWERED, (meta & 2) != 0)
            .withProperty(BACKWARDS, (meta & 4) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return (state.getValue(RAIL_SHAPE) == BlockRailBase.EnumRailDirection.NORTH_SOUTH ? 0 : 1)
            | (state.getValue(POWERED) ? 2 : 0)
            | (state.getValue(BACKWARDS) ? 4 : 0);
    }
}
