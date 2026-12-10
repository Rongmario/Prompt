/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions.actors.seat;

import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityShulker;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * A seat. Clicking it sits the player down, and a mob dropped on it stays put.
 *
 * <p>Create ties seats into contraptions, so a seat on a moving structure carries its rider.
 * Prompt's seat sits still, and the rider steps off when the block goes. See
 * {@code docs/divergences.md}.
 */
public class SeatBlock extends BaseBlock {

    private static final AxisAlignedBB SHAPE =
        new AxisAlignedBB(0, 0, 0, 1, 6 / 16.0D, 1);

    private final EnumDyeColor colour;

    public SeatBlock(BlockProperties properties, EnumDyeColor colour) {
        super(properties);
        this.colour = colour;
    }

    public EnumDyeColor getColour() {
        return this.colour;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, net.minecraft.world.IBlockAccess world,
                                        BlockPos pos) {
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
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        if (player.isSneaking() || isOccupied(world, pos)) {
            return false;
        }
        sitDown(world, pos, player);
        return true;
    }

    /** A mob that lands on an empty seat takes it. */
    @Override
    public void onLanded(World world, Entity entity) {
        BlockPos pos = new BlockPos(entity);
        if (!canSit(entity) || isOccupied(world, pos)
            || !(world.getBlockState(pos).getBlock() instanceof SeatBlock)) {
            super.onLanded(world, entity);
            return;
        }
        sitDown(world, pos, entity);
    }

    @Override
    public void onFallenUpon(World world, BlockPos pos, Entity entity, float fallDistance) {
        super.onFallenUpon(world, pos, entity, fallDistance * 0.5F);
    }

    public static boolean isOccupied(World world, BlockPos pos) {
        List<SeatEntity> seats = world.getEntitiesWithinAABB(SeatEntity.class,
            new AxisAlignedBB(pos));
        return !seats.isEmpty();
    }

    public static boolean canSit(Entity entity) {
        return entity instanceof EntityLivingBase
            && !(entity instanceof EntityPlayer)
            && !(entity instanceof EntityShulker);
    }

    public static void sitDown(World world, BlockPos pos, Entity entity) {
        if (world.isRemote) {
            return;
        }
        SeatEntity seat = new SeatEntity(world);
        seat.setPosition(pos.getX() + 0.5, pos.getY() + 0.25, pos.getZ() + 0.5);
        world.spawnEntity(seat);
        entity.startRiding(seat, true);
        if (entity instanceof EntityTameable tameable) {
            tameable.setSitting(true);
        }
        if (entity instanceof EntityLiving living) {
            living.setNoAI(false);
        }
    }
}
