/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.crank;

import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;

/**
 * A crank that turns a set amount and stops, so it can open a valve by a known angle rather than
 * spin for as long as it is clicked. Dye repaints it.
 *
 * <p>Create lets the angle be scrolled between 1 and 180 degrees through its value settings UI.
 * That UI is a behaviour subsystem Prompt has not ported, so every click here turns a quarter.
 */
public class ValveHandleBlock extends HandCrankBlock {

    private static final Map<EnumFacing, VoxelShape> SHAPES = Shapes.forDirectional(
        Shapes.or(Shapes.boxPixels(5, 0, 5, 11, 4, 11), Shapes.boxPixels(1, 3, 1, 15, 8, 15)));

    /** Null on the copper handle, which is the undyed one. */
    private final EnumDyeColor color;

    private ValveHandleBlock(BlockProperties properties, @Nullable EnumDyeColor color) {
        super(properties);
        this.color = color;
    }

    public static ValveHandleBlock copper(BlockProperties properties) {
        return new ValveHandleBlock(properties, null);
    }

    public static ValveHandleBlock dyed(BlockProperties properties, EnumDyeColor color) {
        return new ValveHandleBlock(properties, color);
    }

    public @Nullable EnumDyeColor getColor() {
        return this.color;
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        ItemStack held = player.getHeldItem(hand);
        if (held.getItem() == Items.DYE) {
            EnumDyeColor dye = EnumDyeColor.byDyeDamage(held.getMetadata());
            if (dye != this.color) {
                if (!world.isRemote) {
                    world.setBlockState(pos, AllBlocks.dyedValveHandle(dye).getDefaultState()
                        .withProperty(FACING, state.getValue(FACING)), 3);
                }
                return true;
            }
        }
        if (world.getTileEntity(pos) instanceof ValveHandleBlockEntity handle) {
            handle.activate(player.isSneaking());
        }
        return true;
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        // Dyeing swaps one handle for another around the same block entity.
        if (!(world.getBlockState(pos).getBlock() instanceof ValveHandleBlock)) {
            super.breakBlock(world, pos, state);
        }
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB area,
                                      List<AxisAlignedBB> boxes, Entity entity, boolean isActualState) {
        SHAPES.get(state.getValue(FACING)).addBoxesTo(pos, area, boxes);
    }

    @Override
    public RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos, Vec3d start,
                                            Vec3d end) {
        return SHAPES.get(state.getValue(FACING)).clip(start, end, pos);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPES.get(state.getValue(FACING)).bounds();
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new ValveHandleBlockEntity();
    }
}
