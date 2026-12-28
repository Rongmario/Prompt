/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.gearbox;

import net.minecraft.block.state.BlockStateContainer;
import zone.rong.prompt.backport.block.Surroundings;
import java.util.Random;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;

/**
 * Takes rotation in on one of the four faces around its axis and hands it out on the other three,
 * reversed where the geometry demands it. The ratios are in
 * {@code RotationPropagator#getAxisModifier}.
 */
public class GearboxBlock extends RotatedPillarKineticBlock {

    public GearboxBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing face) {
        return face.getAxis() != state.getValue(AXIS);
    }

    /** Upright, unless it comes out of the vertical gearbox item. */
    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta, EntityLivingBase placer,
                                            EnumHand hand) {
        boolean sideways = placer != null
            && placer.getHeldItem(hand).getItem() instanceof VerticalGearboxItem;
        return this.getDefaultState().withProperty(AXIS, sideways
            ? VerticalGearboxItem.getAxisForPlacement(world, pos, placer) : EnumFacing.Axis.Y);
    }

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return state.getValue(AXIS) == EnumFacing.Axis.Y
            ? super.getItemDropped(state, random, fortune) : AllItems.VERTICAL_GEARBOX.get();
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos,
                                  EntityPlayer player) {
        return state.getValue(AXIS) == EnumFacing.Axis.Y
            ? super.getPickBlock(state, target, world, pos, player)
            : new ItemStack(AllItems.VERTICAL_GEARBOX.get());
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new GearboxBlockEntity();
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return Surroundings.container(this, AXIS);
    }
}
