/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.util.List;

import net.minecraft.block.BlockDoor;
import net.minecraft.item.ItemDoor;
import net.minecraft.block.Block;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.Vec3d;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.items.ItemStackHandler;

import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.api.behaviour.MovementBehaviour;
import zone.rong.prompt.content.contraptions.AssemblyException;
import zone.rong.prompt.content.contraptions.ControlledContraptionEntity;
import zone.rong.prompt.content.contraptions.StructureBlockInfo;
import zone.rong.prompt.content.contraptions.bearing.BearingContraption;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.content.contraptions.glue.SuperGlueEntity;
import zone.rong.prompt.content.logistics.funnel.FunnelBlock;
import zone.rong.prompt.selfcheck.WorldCheck;

/** Funnels, basins, depots and doors doing their work aboard a structure. */
public class MachineMovementCheck implements WorldCheck {

    @Override
    public void build(WorldServer world, BlockPos plot) {}

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        this.checkFunnel(world, plot.add(4, 40, 4), failures);
        this.checkBasin(world, plot.add(4, 46, 4), failures);
        this.checkClicks(world, plot.add(4, 52, 4), failures);
    }

    private void checkFunnel(WorldServer world, BlockPos chest, List<String> failures) {
        world.setBlockState(chest, Blocks.CHEST.getDefaultState());
        world.setBlockState(chest.east(), AllBlocks.ANDESITE_FUNNEL.getDefaultState()
            .withProperty(FunnelBlock.FACING, EnumFacing.EAST));
        ControlledContraptionEntity entity = lift(world, chest, chest.east());

        BlockPos ahead = chest.east(4);
        EntityItem item = new EntityItem(world, ahead.getX() + 0.5, ahead.getY() + 0.25, ahead.getZ() + 0.5,
            new ItemStack(Items.DIAMOND, 3));
        item.setNoGravity(true);
        item.motionX = 0;
        item.motionY = 0;
        item.motionZ = 0;
        world.spawnEntity(item);

        BlockPos anchor = entity.getContraption().anchor;
        for (int tick = 0; tick <= 40; tick++) {
            entity.setPosition(anchor.getX() + tick * 0.1, anchor.getY(), anchor.getZ());
            entity.onUpdate();
        }
        ItemStack stored = entity.getContraption().getStorage().getItems().getStackInSlot(0);
        if (!item.isDead || stored.getCount() != 3) {
            failures.add("a riding funnel picked up " + stored.getCount() + " of the items in its way");
        }
        item.setDead();
        entity.setDead();
    }

    private void checkBasin(WorldServer world, BlockPos pos, List<String> failures) {
        BearingContraption contraption = new BearingContraption(false, EnumFacing.UP);
        NBTTagCompound data = new NBTTagCompound();
        ItemStackHandler held = new ItemStackHandler(9);
        held.setStackInSlot(0, new ItemStack(Items.DIAMOND, 7));
        data.setTag("InputItems", held.serializeNBT());
        MovementContext context = new MovementContext(world,
            new StructureBlockInfo(BlockPos.ORIGIN, AllBlocks.BASIN.getDefaultState(), data), contraption);
        context.position = new Vec3d(pos);
        context.rotation = vec -> vec.scale(-1);
        MovementBehaviour.get(context.state).tick(context);

        int spilled = 0;
        for (EntityItem item : world.getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(pos).grow(1))) {
            spilled += item.getItem().getCount();
            item.setDead();
        }
        held.deserializeNBT(data.getCompoundTag("InputItems"));
        if (spilled != 7 || !held.getStackInSlot(0).isEmpty()) {
            failures.add("a basin turned over spilled " + spilled + " items and kept "
                + held.getStackInSlot(0).getCount());
        }
    }

    private void checkClicks(WorldServer world, BlockPos depot, List<String> failures) {
        BlockPos door = depot.east();
        world.setBlockState(depot, AllBlocks.DEPOT.getDefaultState());
        world.setBlockState(door.down(), Blocks.PLANKS.getDefaultState());
        Item kind = Item.REGISTRY.getObject(new ResourceLocation("prompt", "framed_glass_door"));
        BlockDoor block = (BlockDoor) Block.getBlockFromItem(kind);
        ItemDoor.placeDoor(world, door, EnumFacing.NORTH, block, false);
        ControlledContraptionEntity entity = lift(world, depot, door.down(), door.up());

        FakePlayer player = FakePlayerFactory.getMinecraft(world);
        player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.EMERALD, 5));
        BlockPos anchor = entity.getContraption().anchor;
        entity.setPosition(anchor.getX(), anchor.getY(), anchor.getZ());
        BlockPos depotLocal = depot.subtract(anchor);
        ItemStack lying = entity.handlePlayerInteraction(player, EnumHand.MAIN_HAND, depotLocal)
            ? entity.getContraption().getStorage().getItemsAt(depotLocal).getStackInSlot(0) : ItemStack.EMPTY;
        if (lying.getCount() != 5 || !player.getHeldItemMainhand().isEmpty()) {
            failures.add("a clicked riding depot did not take what was held");
        }

        BlockPos doorLocal = door.subtract(anchor);
        if (!entity.handlePlayerInteraction(player, EnumHand.MAIN_HAND, doorLocal)
            || !entity.getContraption().getBlocks().get(doorLocal).state().getValue(BlockDoor.OPEN)) {
            failures.add("a riding framed glass door did not open");
        }
        player.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        entity.setDead();
    }

    /** Glues the blocks together and takes them up into an entity. */
    static ControlledContraptionEntity lift(WorldServer world, BlockPos first, BlockPos... rest) {
        AxisAlignedBB box = new AxisAlignedBB(first);
        for (BlockPos pos : rest) {
            box = box.union(new AxisAlignedBB(pos));
        }
        world.spawnEntity(new SuperGlueEntity(world, box));
        BearingContraption contraption = new BearingContraption(false, EnumFacing.UP);
        try {
            contraption.assemble(world, first.down());
        } catch (AssemblyException e) {
            throw new IllegalStateException(e);
        }
        contraption.removeBlocksFromWorld(world, BlockPos.ORIGIN);
        ControlledContraptionEntity entity = new ControlledContraptionEntity(world);
        entity.setContraption(contraption);
        return entity;
    }
}
