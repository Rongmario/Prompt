/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.crank;

import zone.rong.prompt.foundation.advancement.AllAdvancements;
import zone.rong.prompt.content.equipment.extendoGrip.ExtendoGripItem;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/**
 * Turned by hand. One click drives the network for ten ticks at a fixed speed, which is what makes
 * a crank the starter generator before water is involved.
 */
public class HandCrankBlock extends DirectionalKineticBlock {

    private static final Map<EnumFacing, VoxelShape> SHAPES = Shapes.forDirectional(
        Shapes.or(Shapes.boxPixels(5, 0, 5, 11, 6, 11), Shapes.boxPixels(1, 3, 1, 15, 8, 15)));

    public HandCrankBlock(BlockProperties properties) {
        super(properties);
    }

    public int getRotationSpeed() {
        return 32;
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (player.isSpectator()) {
            return false;
        }
        if (world.getTileEntity(pos) instanceof HandCrankBlockEntity crank) {
            crank.turn(player.isSneaking());
        }
        if (!(player.getHeldItem(hand).getItem() instanceof ExtendoGripItem)) {
            player.addExhaustion(this.getRotationSpeed() * KineticsConfig.CRANK_HUNGER_MULTIPLIER);
        }
        if (player.getFoodStats().getFoodLevel() == 0) {
            AllAdvancements.HAND_CRANK.awardTo(player);
        }
        return true;
    }

    /**
     * A crank has to be bolted to something, so it breaks when whatever it is mounted on goes.
     */
    public boolean canSurvive(IBlockAccess world, BlockPos pos, IBlockState state) {
        BlockPos behind = pos.offset(state.getValue(FACING).getOpposite());
        IBlockState neighbour = world.getBlockState(behind);
        return neighbour.getCollisionBoundingBox(world, behind) != NULL_AABB;
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos fromPos) {
        super.neighborChanged(state, world, pos, block, fromPos);
        if (world.isRemote) {
            return;
        }
        if (fromPos.equals(pos.offset(state.getValue(FACING).getOpposite())) && !this.canSurvive(world, pos, state)) {
            world.destroyBlock(pos, true);
        }
    }

    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing face) {
        return face == state.getValue(FACING).getOpposite();
    }

    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.ENTITYBLOCK_ANIMATED;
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
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new HandCrankBlockEntity();
    }
}
