/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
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
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.oredict.DyeUtils;
import net.minecraft.entity.monster.IMob;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.infrastructure.config.LogisticsConfig;

/**
 * A seat. Clicking it sits the player down, or the mob the player leads, and a mob dropped on it
 * stays put. A dye recolours it.
 *
 * <p>Create ties seats into contraptions, so a seat on a moving structure carries its rider.
 * Prompt's seat sits still, and the rider steps off when the block goes.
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
        if (player.isSneaking() || player instanceof FakePlayer) {
            return false;
        }

        EnumDyeColor dye = DyeUtils.colorFromStack(player.getHeldItem(hand)).orElse(this.colour);
        if (dye != this.colour) {
            if (!world.isRemote) {
                world.setBlockState(pos, AllBlocks.seat(dye).getDefaultState());
            }
            return true;
        }

        List<SeatEntity> seats = seatsAt(world, pos);
        if (seats.isEmpty()) {
            sitDown(world, pos, leashedBy(world, player));
            return true;
        }
        SeatEntity seat = seats.get(0);
        if (seat.isBeingRidden() && seat.getPassengers().get(0) instanceof EntityPlayer) {
            return false;
        }
        if (!world.isRemote) {
            seat.removePassengers();
            player.startRiding(seat, true);
        }
        return true;
    }

    /** The mob the player leads here, or the player when there is none that can sit. */
    public static Entity leashedBy(World world, EntityPlayer player) {
        for (EntityLiving mob : world.getEntitiesWithinAABB(EntityLiving.class,
            player.getEntityBoundingBox().grow(10))) {
            if (mob.getLeashHolder() == player && canSit(mob)) {
                return mob;
            }
        }
        return player;
    }

    /** A mob that lands on an empty seat takes it. */
    @Override
    public void onLanded(World world, Entity entity) {
        BlockPos pos = new BlockPos(entity);
        if (canSit(entity) && !isOccupied(world, pos)
            && world.getBlockState(pos).getBlock() instanceof SeatBlock) {
            sitDown(world, pos, entity);
            return;
        }
        // Whatever does not sit is bounced off the cushion, unless it is sneaking.
        if (entity.isSneaking() || entity.motionY >= 0) {
            super.onLanded(world, entity);
            return;
        }
        entity.motionY *= entity instanceof EntityLivingBase ? -0.66D : -0.528D;
    }

    @Override
    public void onFallenUpon(World world, BlockPos pos, Entity entity, float fallDistance) {
        super.onFallenUpon(world, pos, entity, fallDistance * 0.5F);
    }

    public static boolean isOccupied(World world, BlockPos pos) {
        return !seatsAt(world, pos).isEmpty();
    }

    public static List<SeatEntity> seatsAt(World world, BlockPos pos) {
        return world.getEntitiesWithinAABB(SeatEntity.class, new AxisAlignedBB(pos),
            seat -> !seat.isDead);
    }

    public static boolean canSit(Entity entity) {
        return entity instanceof EntityLivingBase
            && !(entity instanceof EntityPlayer)
            && !(entity instanceof EntityShulker)
            && (LogisticsConfig.SEAT_HOSTILE_MOBS || !(entity instanceof IMob));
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
    }
}
