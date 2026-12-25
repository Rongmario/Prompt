/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.turntable;

import java.util.List;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;
import zone.rong.prompt.content.kinetics.base.KineticBlock;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * The turntable. It turns the mobs standing on it, and sweeps players around with it.
 */
public class TurntableBlock extends KineticBlock {

    private static final VoxelShape SHAPE = Shapes.or(Shapes.boxPixels(1, 4, 1, 15, 8, 15),
        Shapes.boxPixels(5, 0, 5, 11, 4, 11));

    public TurntableBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public EnumFacing.Axis getRotationAxis(IBlockState state) {
        return EnumFacing.Axis.Y;
    }

    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state,
                                   EnumFacing face) {
        return face == EnumFacing.DOWN;
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new TurntableBlockEntity();
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE.bounds();
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB area,
                                      List<AxisAlignedBB> boxes, Entity entity, boolean isActualState) {
        SHAPE.addBoxesTo(pos, area, boxes);
    }

    @Override
    public RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos, Vec3d start,
                                            Vec3d end) {
        return SHAPE.clip(start, end, pos);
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
    public void onEntityCollision(World world, BlockPos pos, IBlockState state, Entity entity) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (!(blockEntity instanceof TurntableBlockEntity turntable)
            || !entity.onGround || entity.motionY > 0 || entity.posY < pos.getY() + 0.5F) {
            return;
        }
        float speed = turntable.getSpeed() * 3 / 10;
        if (speed == 0) {
            return;
        }

        if (world.isRemote && entity instanceof EntityPlayer) {
            // Only a player hanging over the rim is swept along. Nearer in, the view turns instead.
            if (world.getBlockState(new BlockPos(entity)) == state) {
                return;
            }
            Vec3d origin = VecHelper.getCenterOf(pos);
            Vec3d offset = VecHelper.rotate(entity.getPositionVector().subtract(origin),
                MathHelper.clamp(speed, -16, 16), EnumFacing.Axis.Y);
            Vec3d movement = origin.add(offset).subtract(entity.getPositionVector());
            entity.motionX += movement.x;
            entity.motionY += movement.y;
            entity.motionZ += movement.z;
            entity.velocityChanged = true;
            return;
        }
        if (world.isRemote || entity instanceof EntityPlayer) {
            return;
        }
        if (entity instanceof EntityLivingBase living) {
            float facing = entity.getRotationYawHead() - speed;
            living.setJumping(false);
            living.rotationYawHead = facing;
            living.renderYawOffset = facing;
            living.onGround = false;
            living.velocityChanged = true;
        }
        entity.rotationYaw -= speed;
    }
}
