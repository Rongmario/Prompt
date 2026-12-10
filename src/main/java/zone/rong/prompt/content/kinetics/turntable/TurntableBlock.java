/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.turntable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.kinetics.base.KineticBlock;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * The turntable. It turns the mobs standing on it, and sweeps players around with it.
 */
public class TurntableBlock extends KineticBlock {

    private static final AxisAlignedBB SHAPE =
        new AxisAlignedBB(0, 0, 0, 1, 6 / 16.0D, 1);

    public TurntableBlock(BlockProperties properties) {
        super(properties);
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
        return SHAPE;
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
    public void onEntityWalk(World world, BlockPos pos, Entity entity) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (!(blockEntity instanceof TurntableBlockEntity turntable)
            || entity.motionY > 0 || entity.posY < pos.getY() + 0.5F) {
            return;
        }
        float speed = turntable.getSpeed() * 3 / 10;
        if (speed == 0) {
            return;
        }

        if (world.isRemote && entity instanceof EntityPlayer) {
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
    }
}
