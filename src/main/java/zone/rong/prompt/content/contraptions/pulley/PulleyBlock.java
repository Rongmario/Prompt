/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions.pulley;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.kinetics.base.HorizontalAxisKineticBlock;

/**
 * The rope pulley, and the rope and magnet it leaves behind.
 *
 * <p>The rope is not a contraption while it hangs there. It is real blocks, which is what lets a
 * player walk onto the magnet, and they are swapped for an entity only while the platform moves.
 */
public class PulleyBlock extends HorizontalAxisKineticBlock {

    /** Set while a pulley takes its own rope in. Only the server thread breaks blocks. */
    static boolean reeling;

    public PulleyBlock(BlockProperties properties) {
        super(properties);
    }

    /** Breaking any part of the rope voids the pulley's travel, since the run is gone. */
    private static void onRopeBroken(World world, BlockPos pulleyPos) {
        if (world.getTileEntity(pulleyPos) instanceof PulleyBlockEntity pulley) {
            pulley.resetInitialOffset();
            pulley.onLengthBroken();
        }
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote && !Contraption.isLifting()
            && world.getBlockState(pos.down()).getBlock() instanceof RopeBlockBase) {
            world.destroyBlock(pos.down(), true);
        }
        super.breakBlock(world, pos, state);
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY,
                                    float hitZ) {
        if (!player.capabilities.allowEdit || !player.getHeldItem(hand).isEmpty()) {
            return false;
        }
        if (world.isRemote) {
            return true;
        }
        if (!(world.getTileEntity(pos) instanceof PulleyBlockEntity pulley)) {
            return false;
        }
        if (player.isSneaking()) {
            player.sendStatusMessage(
                new TextComponentString(pulley.cycleMovementMode().description()), true);
            return true;
        }
        pulley.assembleNextTick = true;
        return true;
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new PulleyBlockEntity();
    }

    /**
     * Shared by the rope and the magnet. Both are placed and removed by the pulley alone, so they
     * refuse to be pushed and take the rest of the run with them when broken.
     */
    private abstract static class RopeBlockBase extends BaseBlock {

        protected RopeBlockBase(BlockProperties properties) {
            super(properties);
        }

        protected abstract VoxelShape shape();

        @Override
        public EnumPushReaction getPushReaction(IBlockState state) {
            return EnumPushReaction.BLOCK;
        }

        @Override
        public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world,
                                      BlockPos pos, EntityPlayer player) {
            return new ItemStack(AllBlocks.ROPE_PULLEY.get());
        }

        @Override
        public void breakBlock(World world, BlockPos pos, IBlockState state) {
            if (!world.isRemote && !reeling && !Contraption.isLifting()) {
                onRopeBroken(world, pos.up());
                if (world.getBlockState(pos.up()).getBlock() instanceof RopeBlockBase) {
                    world.destroyBlock(pos.up(), true);
                }
                if (world.getBlockState(pos.down()).getBlock() instanceof RopeBlockBase) {
                    world.destroyBlock(pos.down(), true);
                }
            }
            super.breakBlock(world, pos, state);
        }

        @Override
        public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos,
                                          AxisAlignedBB area, List<AxisAlignedBB> boxes,
                                          Entity entity, boolean isActualState) {
            this.shape().addBoxesTo(pos, area, boxes);
        }

        @Override
        public RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos,
                                                Vec3d start, Vec3d end) {
            return this.shape().clip(start, end, pos);
        }

        @Override
        public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
            return this.shape().bounds();
        }

        @Override
        public boolean isFullCube(IBlockState state) {
            return false;
        }

        @Override
        public boolean isOpaqueCube(IBlockState state) {
            return false;
        }
    }

    public static class RopeBlock extends RopeBlockBase {

        private static final VoxelShape SHAPE = Shapes.boxPixels(6, 0, 6, 10, 16, 10);

        public RopeBlock(BlockProperties properties) {
            super(properties);
        }

        @Override
        protected VoxelShape shape() {
            return SHAPE;
        }
    }

    /**
     * The plate on the end of the rope. Its box reaches a little below the block it sits in, which
     * is what makes standing on a descending platform feel solid.
     */
    public static class MagnetBlock extends RopeBlockBase {

        private static final VoxelShape SHAPE = Shapes.or(Shapes.boxPixels(3, -3, 3, 13, 2, 13),
            Shapes.boxPixels(6, 0, 6, 10, 16, 10));

        public MagnetBlock(BlockProperties properties) {
            super(properties);
        }

        @Override
        protected VoxelShape shape() {
            return SHAPE;
        }
    }

    public static boolean isRope(Block block) {
        return block instanceof RopeBlockBase;
    }
}
