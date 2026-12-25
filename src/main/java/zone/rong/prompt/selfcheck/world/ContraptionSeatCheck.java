/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;

import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.contraptions.AssemblyException;
import zone.rong.prompt.content.contraptions.ControlledContraptionEntity;
import zone.rong.prompt.content.contraptions.actors.seat.SeatBlock;
import zone.rong.prompt.content.contraptions.actors.seat.SeatEntity;
import zone.rong.prompt.content.contraptions.bearing.BearingContraption;
import zone.rong.prompt.content.contraptions.glue.SuperGlueEntity;
import zone.rong.prompt.foundation.utility.VecHelper;
import zone.rong.prompt.selfcheck.WorldCheck;

/** Riders stay in their seats through assembly, a turn and disassembly. */
public class ContraptionSeatCheck implements WorldCheck {

    @Override
    public void build(WorldServer world, BlockPos plot) {}

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        BlockPos middle = plot.add(8, 40, 8);
        BlockPos[] seats = { middle.north(), middle.east(), middle.south(), middle.west() };
        world.setBlockState(middle, Blocks.PLANKS.getDefaultState());
        for (BlockPos seat : seats) {
            world.setBlockState(seat, AllBlocks.seat(EnumDyeColor.RED).getDefaultState());
        }
        world.spawnEntity(new SuperGlueEntity(world,
            new AxisAlignedBB(middle.north().west()).union(new AxisAlignedBB(middle.south().east()))));

        EntityPlayer player = world.playerEntities.get(0);
        Vec3d home = player.getPositionVector();
        Entity[] riders = { player, villager(world, seats[1]), villager(world, seats[2]) };
        for (int index = 0; index < riders.length; index++) {
            SeatBlock.sitDown(world, seats[index], riders[index]);
        }

        BearingContraption contraption = new BearingContraption(false, EnumFacing.UP);
        try {
            contraption.assemble(world, middle.down());
        } catch (AssemblyException e) {
            throw new IllegalStateException(e);
        }
        contraption.removeBlocksFromWorld(world, BlockPos.ORIGIN);
        ControlledContraptionEntity entity = new ControlledContraptionEntity(world);
        entity.setContraption(contraption);
        BlockPos anchor = contraption.anchor;
        entity.setPosition(anchor.getX(), anchor.getY(), anchor.getZ());
        entity.setRotationAxis(EnumFacing.Axis.Y);
        entity.onUpdate();
        // The seats left behind notice they are empty on their next tick.
        world.getEntitiesWithinAABB(SeatEntity.class, new AxisAlignedBB(middle).grow(1))
            .forEach(SeatEntity::onUpdate);

        entity.setAngle(90);
        for (int index = 0; index < riders.length; index++) {
            BlockPos local = seats[index].subtract(anchor);
            Entity rider = riders[index];
            if (rider.getRidingEntity() != entity || !local.equals(contraption.getSeatOf(rider.getUniqueID()))) {
                failures.add("rider " + index + " was not carried off in its seat");
                continue;
            }
            entity.updatePassenger(rider);
            Vec3d seat = entity.toGlobalVector(VecHelper.getCenterOf(local), 1.0F);
            if (Math.abs(rider.posX - seat.x) + Math.abs(rider.posZ - seat.z) > 0.01) {
                failures.add("rider " + index + " did not turn with its seat");
            }
        }

        // The player gets up and takes the empty seat.
        player.dismountRidingEntity();
        player.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        BlockPos empty = seats[3].subtract(anchor);
        if (!entity.handlePlayerInteraction(player, EnumHand.MAIN_HAND, empty)
            || !empty.equals(contraption.getSeatOf(player.getUniqueID()))) {
            failures.add("a click did not move the player to the empty seat");
        }

        entity.disassemble();
        for (Entity rider : riders) {
            if (!(rider.getRidingEntity() instanceof SeatEntity seat)
                || !(world.getBlockState(new BlockPos(seat)).getBlock() instanceof SeatBlock)) {
                failures.add("a rider was not seated again after disassembly");
            }
            if (rider != player) {
                rider.setDead();
            }
        }
        player.dismountRidingEntity();
        player.setPositionAndUpdate(home.x, home.y, home.z);
    }

    private static EntityVillager villager(WorldServer world, BlockPos pos) {
        EntityVillager villager = new EntityVillager(world);
        villager.setPosition(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        villager.setNoAI(true);
        world.spawnEntity(villager);
        return villager;
    }
}
