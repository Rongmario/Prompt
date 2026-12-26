/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import zone.rong.prompt.content.equipment.toolbox.ToolboxDisposeAllPacket;
import zone.rong.prompt.content.equipment.toolbox.ToolboxContainer;
import net.minecraft.util.EnumHand;
import net.minecraft.entity.player.EntityPlayer;
import com.mojang.authlib.GameProfile;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.contraptions.AssemblyException;
import zone.rong.prompt.content.contraptions.StructureTransform;
import zone.rong.prompt.content.contraptions.bearing.BearingContraption;
import zone.rong.prompt.content.contraptions.gantry.GantryCarriageBlock;
import zone.rong.prompt.content.equipment.toolbox.ToolboxBlockEntity;
import zone.rong.prompt.content.equipment.toolbox.ToolboxEquipPacket;
import zone.rong.prompt.content.equipment.toolbox.ToolboxHandler;
import zone.rong.prompt.content.kinetics.base.DirectionalAxisKineticBlock;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.content.kinetics.gantry.GantryShaftBlock;
import zone.rong.prompt.content.logistics.box.PackageEntity;
import zone.rong.prompt.content.logistics.box.PackageItem;
import zone.rong.prompt.content.logistics.funnel.AbstractFunnelBlock;
import zone.rong.prompt.content.logistics.funnel.BeltFunnelBlock;
import zone.rong.prompt.content.logistics.funnel.FunnelBlock;
import zone.rong.prompt.content.logistics.packager.PackagerBlock;
import zone.rong.prompt.content.logistics.packager.PackagerBlockEntity;
import zone.rong.prompt.content.redstone.link.RedstoneLinkBlock;
import zone.rong.prompt.content.redstone.link.RedstoneLinkBlockEntity;
import zone.rong.prompt.content.redstone.link.RedstoneLinkNetworkHandler;
import zone.rong.prompt.content.trains.GlobalRailwayManager;
import zone.rong.prompt.content.trains.graph.EdgePointType;
import zone.rong.prompt.content.trains.signal.SignalBlockEntity;
import zone.rong.prompt.content.trains.signal.SignalBoundary;
import zone.rong.prompt.content.trains.track.TrackBlock;
import zone.rong.prompt.content.trains.track.TrackPropagator;
import zone.rong.prompt.content.trains.track.TrackShape;
import zone.rong.prompt.content.logistics.packagePort.postbox.PostboxBlockEntity;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BehaviourType;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.inventory.InvManipulationBehaviour;
import zone.rong.prompt.selfcheck.WorldCheck;

/**
 * What a block entity does when its block breaks, turns, moves on a contraption or unloads, and
 * when the block beside it changes.
 */
public final class BlockEntityLifecycleCheck implements WorldCheck {

    private static final int TRACK_LENGTH = 20;

    @Override
    public void build(WorldServer world, BlockPos plot) {
        IBlockState track = AllBlocks.TRACK.getDefaultState().withProperty(TrackBlock.SHAPE, TrackShape.ZO);
        for (int z = 0; z < TRACK_LENGTH; z++) {
            world.setBlockState(rail(plot, z), track);
        }
        TrackPropagator.onRailAdded(world, rail(plot, 0), track);
        world.setBlockState(rail(plot, 10).east(), AllBlocks.TRACK_SIGNAL.getDefaultState());

        BlockPos motor = plot.add(1, 0, 1);
        world.setBlockState(motor, motor());
        world.setBlockState(motor.east(), shaft(EnumFacing.Axis.X));

        BlockPos gantry = plot.add(1, 1, 4);
        world.setBlockState(gantry, motor());
        world.setBlockState(gantry.east(), AllBlocks.GANTRY_SHAFT.getDefaultState()
            .withProperty(GantryShaftBlock.FACING, EnumFacing.EAST));
        world.setBlockState(gantry.east().up(), carriage());
        world.setBlockState(gantry.east().up().south(), shaft(EnumFacing.Axis.Z));

        world.setBlockState(plot.add(1, 0, 8), AllBlocks.REDSTONE_LINK.getDefaultState()
            .withProperty(RedstoneLinkBlock.FACING, EnumFacing.UP));
        world.setBlockState(plot.add(4, 0, 8), AllBlocks.REDSTONE_LINK.getDefaultState()
            .withProperty(RedstoneLinkBlock.FACING, EnumFacing.UP)
            .withProperty(RedstoneLinkBlock.RECEIVER, true));
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        this.checkBreaking(world, plot, failures);
        this.checkSignal(world, plot, failures);
        this.checkPickup(world, plot.add(1, 0, 16), failures);
        this.checkNeighbours(world, plot, failures);
        this.checkLinkUnload(world, plot.add(1, 0, 8), plot.add(4, 0, 8), failures);
        this.checkToolbox(world, plot.add(8, 0, 8), failures);
        this.checkTurnedShaft(world, plot.add(1, 0, 1), failures);
        this.checkGantry(world, plot.add(1, 1, 4), failures);
        this.checkPackager(world, plot.add(8, 0, 1), failures);
        this.checkUnpacking(world, plot.add(8, 0, 4), failures);
    }

    private void checkBreaking(WorldServer world, BlockPos plot, List<String> failures) {
        BlockPos depot = plot.add(13, 0, 1);
        world.setBlockState(depot, AllBlocks.DEPOT.getDefaultState());
        handler(world, depot).insertItem(0, new ItemStack(Items.DIAMOND, 5), false);
        world.setBlockToAir(depot);
        expect(failures, "diamonds from a broken depot", 5, takeDrops(world, depot, Items.DIAMOND));

        BlockPos funnel = plot.add(13, 1, 4);
        world.setBlockState(funnel, AllBlocks.BRASS_FUNNEL.getDefaultState()
            .withProperty(FunnelBlock.FACING, EnumFacing.EAST));
        filter(world, funnel).setFilter(new ItemStack(AllItems.FILTER.get()));

        // Something to set items down on turns a wall funnel into a belt funnel, and losing it
        // turns the belt funnel back.
        world.setBlockState(funnel.down(), AllBlocks.DEPOT.getDefaultState());
        if (!(world.getBlockState(funnel).getBlock() instanceof BeltFunnelBlock)) {
            failures.add("a wall funnel above a depot did not become a belt funnel");
        }
        expect(failures, "filters in the belt funnel", 1, filter(world, funnel).getFilter().getCount());
        world.setBlockToAir(funnel.down());
        expect(failures, "filters in the funnel turned back", 1,
            filter(world, funnel).getFilter().getCount());
        expect(failures, "filters dropped by a funnel changing shape", 0,
            takeDrops(world, funnel, AllItems.FILTER.get()));
        world.setBlockToAir(funnel);
        expect(failures, "filters from a broken funnel", 1,
            takeDrops(world, funnel, AllItems.FILTER.get()));

        // These drop from breakBlock already, so the hook must not make it two.
        BlockPos packager = plot.add(13, 0, 7);
        world.setBlockState(packager, AllBlocks.PACKAGER.getDefaultState());
        ((PackagerBlockEntity) world.getTileEntity(packager)).heldBox =
            box(new ItemStack(Items.DIAMOND));
        Item boxItem = ((PackagerBlockEntity) world.getTileEntity(packager)).heldBox.getItem();
        world.setBlockToAir(packager);
        expect(failures, "boxes from a broken packager", 1, takeDrops(world, packager, boxItem));
    }

    private void checkSignal(WorldServer world, BlockPos plot, List<String> failures) {
        BlockPos pos = rail(plot, 10).east();
        SignalBoundary boundary =
            ((SignalBlockEntity) world.getTileEntity(pos)).edgePoint.getEdgePoint();
        if (boundary == null) {
            failures.add("the signal never reached the track graph");
        } else {
            world.setBlockToAir(pos);
            if (GlobalRailwayManager.get().getTrackNetworks().stream()
                .anyMatch(graph -> graph.getPoint(EdgePointType.SIGNAL, boundary.getId()) != null)) {
                failures.add("a broken signal stayed in the track graph");
            }
        }
        for (int z = 0; z < TRACK_LENGTH; z++) {
            world.setBlockToAir(rail(plot, z));
        }
    }

    private void checkPickup(WorldServer world, BlockPos pos, List<String> failures) {
        world.setBlockState(pos, AllBlocks.ITEM_DRAIN.getDefaultState());
        handler(world, pos).insertItem(0, new ItemStack(Items.IRON_INGOT), false);
        this.checkPickup(world, pos, "item drain", Items.IRON_INGOT, 1, failures);

        ItemStack box = box(new ItemStack(Items.DIAMOND, 7));
        BlockPos postbox = pos.east(4);
        world.setBlockState(postbox, AllBlocks.postbox(EnumDyeColor.WHITE).getDefaultState());
        ((PostboxBlockEntity) world.getTileEntity(postbox)).inventory.setStackInSlot(0, box);
        this.checkPickup(world, postbox, "postbox", box.getItem(), 1, failures);

        BlockPos arm = pos.east(12);
        world.setBlockState(arm, AllBlocks.MECHANICAL_ARM.getDefaultState());
        TileEntity armEntity = world.getTileEntity(arm);
        NBTTagCompound tag = armEntity.writeToNBT(new NBTTagCompound());
        tag.setTag("HeldItem", new ItemStack(Items.EMERALD, 3).writeToNBT(new NBTTagCompound()));
        armEntity.readFromNBT(tag);
        this.checkPickup(world, arm, "mechanical arm", Items.EMERALD, 3, failures);
    }

    /** Lifts one block onto a contraption, sets it back and breaks it, counting at every step. */
    private void checkPickup(WorldServer world, BlockPos pos, String what, Item item, int held,
                             List<String> failures) {
        BearingContraption contraption = new BearingContraption(false, EnumFacing.UP);
        try {
            if (!contraption.assemble(world, pos.down())) {
                failures.add("the " + what + " would not assemble");
                return;
            }
        } catch (AssemblyException e) {
            throw new IllegalStateException(e);
        }
        contraption.removeBlocksFromWorld(world, BlockPos.ORIGIN);
        if (!world.isAirBlock(pos)) {
            failures.add("the contraption left the " + what + " behind");
        }
        expect(failures, "items dropped by a lifted " + what, 0, takeDrops(world, pos, item));
        contraption.addBlocksToWorld(world,
            new StructureTransform(contraption.anchor, 0, 0, 0));
        world.setBlockToAir(pos);
        expect(failures, "items from the broken " + what, held, takeDrops(world, pos, item));
    }

    private void checkNeighbours(WorldServer world, BlockPos plot, List<String> failures) {
        BlockPos funnel = plot.add(17, 0, 1);
        world.setBlockState(funnel, AllBlocks.BRASS_FUNNEL.getDefaultState()
            .withProperty(FunnelBlock.FACING, EnumFacing.EAST));
        this.checkNeighbour(world, funnel, "funnel", InvManipulationBehaviour.TYPE, failures);

        ItemStack inserted = new ItemStack(Blocks.COBBLESTONE, 3);
        ItemStack left = AbstractFunnelBlock.tryInsert(world, funnel, inserted.copy(), false);
        expect(failures, "cobblestone the funnel put in the new chest", 3 - left.getCount(),
            count(handler(world, funnel.west()), Item.getItemFromBlock(Blocks.COBBLESTONE)));
        world.setBlockToAir(funnel.west());
        takeDrops(world, funnel.west(), inserted.getItem());
        expect(failures, "cobblestone turned away with the chest gone", 3,
            AbstractFunnelBlock.tryInsert(world, funnel, inserted.copy(), false).getCount());

        BlockPos packager = plot.add(17, 0, 5);
        world.setBlockState(packager, AllBlocks.PACKAGER.getDefaultState());
        this.checkNeighbour(world, packager, "packager", InvManipulationBehaviour.TYPE, failures);

        BlockPos observer = plot.add(17, 0, 9);
        world.setBlockState(observer, AllBlocks.CONTENT_OBSERVER.getDefaultState());
        this.checkNeighbour(world, observer, "observer", InvManipulationBehaviour.EXTRACT, failures);
    }

    private void checkNeighbour(WorldServer world, BlockPos pos, String what,
                                BehaviourType<InvManipulationBehaviour> type, List<String> failures) {
        InvManipulationBehaviour behaviour =
            ((SmartBlockEntity) world.getTileEntity(pos)).getBehaviour(type);
        BlockPos chest = behaviour.getTarget().connectedPos();
        world.setBlockState(chest, Blocks.CHEST.getDefaultState());
        tick(world, 8, pos);
        if (!behaviour.hasInventory()) {
            failures.add("the " + what + " never found the chest beside it");
        }
        IItemHandler old = behaviour.getInventory();
        world.setBlockToAir(chest);
        if (behaviour.hasInventory()) {
            failures.add("the " + what + " kept the inventory of a chest that is gone");
        }
        world.setBlockState(chest, Blocks.CHEST.getDefaultState());
        tick(world, 2, pos);
        if (!behaviour.hasInventory() || behaviour.getInventory() == old) {
            failures.add("the " + what + " missed the chest that took the old one's place");
        }
    }

    private void checkLinkUnload(WorldServer world, BlockPos from, BlockPos to, List<String> failures) {
        FakePlayer player = player(world, from);
        RedstoneLinkBlockEntity transmitter = (RedstoneLinkBlockEntity) world.getTileEntity(from);
        RedstoneLinkBlockEntity receiver = (RedstoneLinkBlockEntity) world.getTileEntity(to);
        transmitter.tuneTo(player, new ItemStack(Items.NETHER_STAR), false);
        receiver.tuneTo(player, new ItemStack(Items.NETHER_STAR), false);

        world.setBlockState(from.west(), Blocks.REDSTONE_BLOCK.getDefaultState());
        transmit(world, from);
        expect(failures, "signal from a powered link", 15, receiver.getReceivedSignal());

        transmitter.onChunkUnload();
        if (RedstoneLinkNetworkHandler.getNetworkOf(world, receiver).contains(transmitter)) {
            failures.add("an unloaded link stayed in the network");
        }
        expect(failures, "signal from an unloaded link", 0, receiver.getReceivedSignal());

        NBTTagCompound saved = transmitter.writeToNBT(new NBTTagCompound());
        world.removeTileEntity(from);
        world.setTileEntity(from, TileEntity.create(world, saved));
        tick(world, 1, from);
        expect(failures, "signal from a reloaded link", 15, receiver.getReceivedSignal());

        world.setBlockToAir(from.west());
        transmit(world, from);
        expect(failures, "signal from a reloaded link switched off", 0, receiver.getReceivedSignal());
    }

    /** Emptying the player into it, dragging across it and dyeing it where it stands. */
    private void checkToolboxSwaps(WorldServer world, BlockPos pos, ToolboxBlockEntity toolbox,
                                   EntityPlayer player, List<String> failures) {
        toolbox.inventory.distributeToCompartment(new ItemStack(Items.APPLE), 2, false);
        player.inventory.clear();
        player.inventory.setInventorySlotContents(20, new ItemStack(Items.APPLE, 10));
        player.inventory.setInventorySlotContents(21, new ItemStack(Items.ARROW, 10));
        new ToolboxDisposeAllPacket(pos).handle(player);
        expect(failures, "apples left after emptying into a toolbox", 0,
            player.inventory.getStackInSlot(20).getCount());
        expect(failures, "arrows it had no compartment for", 10,
            player.inventory.getStackInSlot(21).getCount());

        ToolboxContainer menu = new ToolboxContainer(player.inventory, toolbox);
        if (menu.canDragIntoSlot(menu.inventorySlots.get(0))
            || !menu.canDragIntoSlot(menu.inventorySlots.get(toolbox.inventory.getSlots()))) {
            failures.add("a toolbox window lets the wrong slots be dragged over");
        }
        menu.onContainerClosed(player);

        player.setHeldItem(EnumHand.MAIN_HAND,
            new ItemStack(Items.DYE, 1, EnumDyeColor.RED.getDyeDamage()));
        IBlockState state = world.getBlockState(pos);
        state.getBlock().onBlockActivated(world, pos, state, player, EnumHand.MAIN_HAND,
            EnumFacing.UP, 0.5F, 1, 0.5F);
        if (world.getTileEntity(pos) != toolbox || toolbox.getColor() != EnumDyeColor.RED
            || toolbox.inventory.filters.get(2).getItem() != Items.APPLE) {
            failures.add("dyeing a toolbox in the world lost its contents or did not colour it");
        }
        player.inventory.clear();
    }

    private void checkToolbox(WorldServer world, BlockPos pos, List<String> failures) {
        world.setBlockState(pos, AllBlocks.toolbox(EnumDyeColor.BLUE).getDefaultState());
        ToolboxBlockEntity toolbox = (ToolboxBlockEntity) world.getTileEntity(pos);
        toolbox.inventory.distributeToCompartment(new ItemStack(Blocks.COBBLESTONE, 64), 0, false);

        FakePlayer player = player(world, pos);
        new ToolboxEquipPacket(pos, 0, 1).handle(player);
        toolbox.tick();
        expect(failures, "cobblestone lent by the toolbox", 32,
            player.inventory.getStackInSlot(1).getCount());

        player.inventory.setInventorySlotContents(1, new ItemStack(Blocks.DIRT, 3));
        toolbox.tick();
        if (ToolboxHandler.data(player).hasKey("1")) {
            failures.add("the toolbox held on to a hotbar slot with another item in it");
        }
        expect(failures, "dirt left in the released slot", 3,
            player.inventory.getStackInSlot(1).getCount());

        new ToolboxEquipPacket(pos, 0, 3).handle(player);
        toolbox.tick();
        toolbox.inventory.clearFilter(0);
        toolbox.tick();
        if (ToolboxHandler.data(player).hasKey("3")) {
            failures.add("the toolbox held on to a slot of an emptied compartment");
        }
        expect(failures, "cobblestone left with the player", 32,
            player.inventory.getStackInSlot(3).getCount());

        new ToolboxEquipPacket(pos, 99, 2).handle(player);
        BlockPos far = pos.add(100000, 0, 0);
        new ToolboxEquipPacket(far, 0, 2).handle(player);
        if (ToolboxHandler.data(player).hasKey("2")) {
            failures.add("the toolbox lent a compartment it does not have");
        }
        if (world.isBlockLoaded(far)) {
            failures.add("a toolbox packet loaded a far away chunk");
        }

        this.checkToolboxSwaps(world, pos, toolbox, player, failures);

        toolbox.onOpened();
        ToolboxBlockEntity reloaded =
            (ToolboxBlockEntity) TileEntity.create(world, toolbox.writeToNBT(new NBTTagCompound()));
        toolbox.onClosed();
        if (reloaded.isOpen()) {
            failures.add("a toolbox saved while open came back open");
        }
    }

    private void checkTurnedShaft(WorldServer world, BlockPos motor, List<String> failures) {
        BlockPos pos = motor.east();
        float speed = speed(world, motor);
        expectSpeed(failures, "the shaft before it turned", speed, speed(world, pos));

        KineticBlockEntity.switchToBlockState(world, pos, shaft(EnumFacing.Axis.Z));
        tick(world, 2, motor, pos);
        expectSpeed(failures, "the shaft turned away", 0, speed(world, pos));
        KineticBlockEntity.switchToBlockState(world, pos, shaft(EnumFacing.Axis.X));
        tick(world, 2, motor, pos);
        expectSpeed(failures, "the shaft turned back", speed, speed(world, pos));

        world.setBlockState(pos, shaft(EnumFacing.Axis.Z));
        tick(world, 2, motor, pos);
        expectSpeed(failures, "the shaft set sideways", 0, speed(world, pos));
        world.setBlockState(pos, shaft(EnumFacing.Axis.X));
        tick(world, 2, motor, pos);
        expectSpeed(failures, "the shaft set back", speed, speed(world, pos));

        world.setBlockState(motor, motor().withProperty(DirectionalKineticBlock.FACING, EnumFacing.SOUTH));
        tick(world, 2, motor, pos);
        expectSpeed(failures, "the shaft its motor turned away from", 0, speed(world, pos));
        world.setBlockState(motor, motor());
        tick(world, 2, motor, pos);
        expectSpeed(failures, "the shaft its motor turned back to", speed, speed(world, pos));
    }

    private void checkGantry(WorldServer world, BlockPos motor, List<String> failures) {
        BlockPos gantry = motor.east();
        BlockPos carriage = gantry.up();
        BlockPos pinion = carriage.south();
        expectSpeed(failures, "the pinion shaft of an unpowered gantry", 0, speed(world, pinion));

        world.setBlockState(gantry.down(), Blocks.REDSTONE_BLOCK.getDefaultState());
        tick(world, 2, motor, gantry, carriage, pinion);
        expectSpeed(failures, "the pinion shaft of a powered gantry", Math.abs(speed(world, motor)),
            Math.abs(speed(world, pinion)));

        world.setBlockToAir(gantry.down());
        tick(world, 2, motor, gantry, carriage, pinion);
        expectSpeed(failures, "the pinion shaft once the gantry lost power", 0, speed(world, pinion));
        expectSpeed(failures, "the gantry shaft itself", speed(world, motor), speed(world, gantry));
    }

    private void checkPackager(WorldServer world, BlockPos pos, List<String> failures) {
        world.setBlockState(pos.west(), Blocks.CHEST.getDefaultState());
        IItemHandler chest = handler(world, pos.west());
        ItemStack box = box(new ItemStack(Items.DIAMOND));
        chest.insertItem(0, new ItemStack(Blocks.COBBLESTONE, 64), false);
        chest.insertItem(1, box.copy(), false);
        chest.insertItem(2, new ItemStack(Blocks.DIRT, 64), false);

        world.setBlockState(pos, AllBlocks.PACKAGER.getDefaultState()
            .withProperty(PackagerBlock.FACING, EnumFacing.EAST));
        PackagerBlockEntity packager = (PackagerBlockEntity) world.getTileEntity(pos);
        tick(world, 8, pos);
        packager.activate();

        ItemStackHandler packed = PackageItem.getContents(packager.heldBox);
        for (Block block : new Block[] { Blocks.COBBLESTONE, Blocks.DIRT }) {
            expect(failures, "items left of 64 " + block.getRegistryName(), 64,
                count(chest, Item.getItemFromBlock(block)) + count(packed, Item.getItemFromBlock(block)));
        }
        expect(failures, "boxes left in the chest", 1, count(chest, box.getItem()));

        packager.heldBox = ItemStack.EMPTY;
        packager.animationTicks = 0;
        tick(world, 41, pos);
        packager.activate();
        expect(failures, "diamonds in the box taken whole", 1,
            count(PackageItem.getContents(packager.heldBox), Items.DIAMOND));
    }

    private void checkUnpacking(WorldServer world, BlockPos pos, List<String> failures) {
        ItemStack mixed = box(new ItemStack(Blocks.DIRT, 64), new ItemStack(Items.DIAMOND, 9));
        ItemStack halves = box(new ItemStack(Blocks.DIRT, 32), new ItemStack(Blocks.DIRT, 32));

        world.setBlockState(pos.west(), Blocks.CHEST.getDefaultState());
        IItemHandler chest = handler(world, pos.west());
        for (int slot = 1; slot < chest.getSlots(); slot++) {
            chest.insertItem(slot, new ItemStack(Blocks.STONE, 64), false);
        }
        world.setBlockState(pos, AllBlocks.PACKAGER.getDefaultState()
            .withProperty(PackagerBlock.FACING, EnumFacing.EAST));
        PackagerBlockEntity packager = (PackagerBlockEntity) world.getTileEntity(pos);
        tick(world, 8, pos);
        this.checkUnpacking(packager, "packager", mixed, halves, failures);
        expect(failures, "dirt unpacked into the chest", 64,
            count(chest, Item.getItemFromBlock(Blocks.DIRT)));
    }

    private void checkUnpacking(PackagerBlockEntity packager, String what, ItemStack mixed,
                                ItemStack halves, List<String> failures) {
        if (packager.unwrapBox(mixed, false)) {
            failures.add("the " + what + " unpacked two different stacks into one free slot");
        }
        if (!packager.unwrapBox(halves, false)) {
            failures.add("the " + what + " refused two halves of a stack with a slot free");
        }
    }

    private static BlockPos rail(BlockPos plot, int z) {
        return plot.add(21, 0, z);
    }

    private static IBlockState motor() {
        return AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.EAST);
    }

    private static IBlockState shaft(EnumFacing.Axis axis) {
        return AllBlocks.SHAFT.getDefaultState().withProperty(RotatedPillarKineticBlock.AXIS, axis);
    }

    /** A carriage standing on a run along X, so its pinion turns around Z. */
    private static IBlockState carriage() {
        IBlockState state = AllBlocks.GANTRY_CARRIAGE.getDefaultState()
            .withProperty(GantryCarriageBlock.FACING, EnumFacing.UP);
        return AllBlocks.GANTRY_CARRIAGE.get().getRotationAxis(state) == EnumFacing.Axis.Z ? state
            : state.cycleProperty(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE);
    }

    private static FakePlayer player(WorldServer world, BlockPos pos) {
        FakePlayer player = new FakePlayer(world, new GameProfile(UUID.randomUUID(), "[Prompt check]"));
        player.setPosition(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5);
        return player;
    }

    private static ItemStack box(ItemStack... stacks) {
        ItemStackHandler contents = new ItemStackHandler(PackageItem.SLOTS);
        for (int slot = 0; slot < stacks.length; slot++) {
            contents.setStackInSlot(slot, stacks[slot]);
        }
        return PackageItem.containing(contents);
    }

    private static void transmit(WorldServer world, BlockPos pos) {
        AllBlocks.REDSTONE_LINK.get().updateTransmittedSignal(world.getBlockState(pos), world, pos);
    }

    private static FilteringBehaviour filter(WorldServer world, BlockPos pos) {
        return ((SmartBlockEntity) world.getTileEntity(pos)).getBehaviour(FilteringBehaviour.TYPE);
    }

    private static IItemHandler handler(WorldServer world, BlockPos pos) {
        return world.getTileEntity(pos)
            .getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, EnumFacing.NORTH);
    }

    private static void tick(WorldServer world, int times, BlockPos... positions) {
        for (int i = 0; i < times; i++) {
            for (BlockPos pos : positions) {
                if (!(world.getTileEntity(pos) instanceof SmartBlockEntity blockEntity)) {
                    throw new IllegalStateException("nothing ticks at " + pos + ", which holds "
                        + world.getBlockState(pos));
                }
                blockEntity.update();
            }
        }
    }

    private static float speed(WorldServer world, BlockPos pos) {
        return ((KineticBlockEntity) world.getTileEntity(pos)).getSpeed();
    }

    private static int count(IItemHandler inventory, Item item) {
        int count = 0;
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            count += stack.getItem() == item ? stack.getCount() : 0;
        }
        return count;
    }

    /** Counts the matching items and boxes lying around {@code pos} and clears all of them. */
    private static int takeDrops(WorldServer world, BlockPos pos, Item item) {
        int count = 0;
        AxisAlignedBB around = new AxisAlignedBB(pos).grow(1.5);
        for (EntityItem drop : world.getEntitiesWithinAABB(EntityItem.class, around, drop -> !drop.isDead)) {
            count += drop.getItem().getItem() == item ? drop.getItem().getCount() : 0;
            drop.setDead();
        }
        for (PackageEntity box : world.getEntitiesWithinAABB(PackageEntity.class, around, box -> !box.isDead)) {
            count += box.getBox().getItem() == item ? 1 : 0;
            box.setDead();
        }
        return count;
    }

    private static void expect(List<String> failures, String what, int expected, int found) {
        if (expected != found) {
            failures.add(what + ": expected " + expected + ", found " + found);
        }
    }

    private static void expectSpeed(List<String> failures, String what, float expected, float found) {
        if (expected != found) {
            failures.add(what + " turns at " + found + ", expected " + expected);
        }
    }
}
