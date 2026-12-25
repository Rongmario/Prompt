/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.util.List;

import net.minecraft.block.BlockJukebox;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.kinetics.crafter.ConnectedInput;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.content.kinetics.belt.item.BeltConnectorItem;
import zone.rong.prompt.content.kinetics.mechanicalArm.ArmBlockEntity;
import zone.rong.prompt.content.kinetics.mechanicalArm.ArmInteractionPoint;
import zone.rong.prompt.content.kinetics.motor.CreativeMotorBlockEntity;
import zone.rong.prompt.content.processing.burner.BlazeBurnerBlock;
import zone.rong.prompt.content.processing.burner.BlazeBurnerBlockEntity;
import zone.rong.prompt.content.processing.burner.HeatLevel;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.selfcheck.WorldCheck;

/** A mechanical arm at each kind of target, and its ways of choosing among them. */
public final class ArmCheck implements WorldCheck {

    @Override
    public void build(WorldServer world, BlockPos plot) {
        // Coal from a depot into a burner.
        BlockPos burning = drive(world, plot.add(3, 1, 3));
        world.setBlockState(burning.add(2, 0, 1), AllBlocks.BLAZE_BURNER.getDefaultState()
            .withProperty(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.SMOULDERING));
        depot(world, burning.add(1, 0, 2), new ItemStack(Items.COAL));
        arm(world, burning, burning.add(1, 0, 2), burning.add(2, 0, 1));

        // A record from a depot into a jukebox.
        BlockPos playing = drive(world, plot.add(9, 1, 3));
        world.setBlockState(playing.add(2, 0, 1), Blocks.JUKEBOX.getDefaultState());
        depot(world, playing.add(1, 0, 2), new ItemStack(Items.RECORD_CAT));
        arm(world, playing, playing.add(1, 0, 2), playing.add(2, 0, 1));

        // Three swords to two chests, in turn and then first come first served.
        for (BlockPos sharing : new BlockPos[] {plot.add(3, 1, 10), plot.add(12, 1, 10)}) {
            BlockPos at = drive(world, sharing);
            BlockPos from = at.add(1, 0, 2);
            world.setBlockState(from, Blocks.CHEST.getDefaultState());
            for (int slot = 0; slot < 3; slot++) {
                chest(world, from).setInventorySlotContents(slot, new ItemStack(Items.IRON_SWORD));
            }
            BlockPos first = at.add(3, 0, 0);
            BlockPos second = at.add(1, 0, -2);
            world.setBlockState(first, Blocks.CHEST.getDefaultState());
            world.setBlockState(second, Blocks.CHEST.getDefaultState());
            ((ArmBlockEntity) world.getTileEntity(place(world, at)))
                .setPoints(List.of(from, first, second), List.of(false, true, true));
        }
        ((ArmBlockEntity) world.getTileEntity(plot.add(13, 1, 10))).selectionModeBehaviour()
            .setValue(ArmBlockEntity.SelectionMode.PREFER_FIRST.ordinal());

        BlockPos belt = plot.add(3, 0, 16);
        for (BlockPos end : new BlockPos[] {belt, belt.east(2)}) {
            world.setBlockState(end, AllBlocks.SHAFT.getDefaultState()
                .withProperty(RotatedPillarKineticBlock.AXIS, EnumFacing.Axis.Z));
        }
        BeltConnectorItem.createBelts(world, belt, belt.east(2));

        IBlockState crafter = AllBlocks.MECHANICAL_CRAFTER.getDefaultState()
            .withProperty(HorizontalKineticBlock.HORIZONTAL_FACING, EnumFacing.SOUTH);
        world.setBlockState(plot.add(10, 1, 16), crafter);
        for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 3; y++) {
                world.setBlockState(plot.add(16 + x, 1 + y, 16), crafter);
            }
        }
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        for (BlockPos arm : new BlockPos[] {plot.add(4, 1, 3), plot.add(10, 1, 3), plot.add(4, 1, 10),
            plot.add(13, 1, 10)}) {
            for (int tick = 0; tick < 600; tick++) {
                ((SmartBlockEntity) world.getTileEntity(arm)).update();
            }
        }

        if (((BlazeBurnerBlockEntity) world.getTileEntity(plot.add(6, 1, 4))).getRemainingBurnTime() <= 0) {
            failures.add("an arm did not feed coal to a blaze burner");
        }
        if (!world.getBlockState(plot.add(12, 1, 4)).getValue(BlockJukebox.HAS_RECORD)) {
            failures.add("an arm did not put a record in a jukebox");
        } else if (((ArmBlockEntity) world.getTileEntity(plot.add(10, 1, 3))).phase
            != ArmBlockEntity.Phase.DANCING) {
            failures.add("an arm does not dance to the jukebox it works with");
        }
        expect(failures, "in turn", 2, 1, world, plot.add(4, 1, 10));
        expect(failures, "preferring the first", 3, 0, world, plot.add(13, 1, 10));

        ArmInteractionPoint segment = new ArmInteractionPoint(plot.add(4, 0, 16));
        if (!segment.isValid(world)
            || !segment.insert(world, new ItemStack(Items.APPLE), false).isEmpty()) {
            failures.add("an arm cannot put an item on a belt segment");
        }

        BlockPos grid = plot.add(16, 1, 16);
        for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 3; y++) {
                BlockPos at = grid.add(x, y, 0);
                if (x > 0) {
                    ConnectedInput.toggleConnection(world, at.west(), at);
                } else if (y > 0) {
                    ConnectedInput.toggleConnection(world, at.down(), at);
                }
            }
        }
        IItemHandler joined = world.getTileEntity(grid.add(2, 1, 0))
            .getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null);
        if (joined.getSlots() != 9 || !ItemHandlerHelper
            .insertItem(joined, new ItemStack(Items.IRON_INGOT, 9), true).isEmpty()) {
            failures.add("nine joined crafters offer " + joined.getSlots() + " slots");
        }
        ConnectedInput.toggleConnection(world, grid, grid.east());
        ConnectedInput.toggleConnection(world, grid.up(), grid.add(1, 1, 0));
        ConnectedInput.toggleConnection(world, grid.up(2), grid.add(1, 2, 0));
        int parted = world.getTileEntity(grid)
            .getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null).getSlots();
        if (parted == 9) {
            failures.add("joined crafters cannot be parted");
        }

        ArmInteractionPoint crafter = new ArmInteractionPoint(plot.add(10, 1, 16));
        if (!crafter.insert(world, new ItemStack(Items.APPLE), false).isEmpty()
            || crafter.extract(world, 0, 1, true).isEmpty()) {
            failures.add("an arm cannot fill a crafter and take from it again");
        }
    }

    private static void expect(List<String> failures, String how, int first, int second,
                               WorldServer world, BlockPos arm) {
        int gotFirst = count(world, arm.add(3, 0, 0), Items.IRON_SWORD);
        int gotSecond = count(world, arm.add(1, 0, -2), Items.IRON_SWORD);
        if (gotFirst != first || gotSecond != second) {
            failures.add("an arm " + how + " shared three swords " + gotFirst + " and " + gotSecond);
        }
    }

    private static int count(WorldServer world, BlockPos pos, Item item) {
        TileEntityChest chest = chest(world, pos);
        int count = 0;
        for (int slot = 0; slot < chest.getSizeInventory(); slot++) {
            ItemStack stack = chest.getStackInSlot(slot);
            count += stack.getItem() == item ? stack.getCount() : 0;
        }
        return count;
    }

    private static TileEntityChest chest(WorldServer world, BlockPos pos) {
        return (TileEntityChest) world.getTileEntity(pos);
    }

    /** A turning cog, and where an arm meshing with it stands. */
    private static BlockPos drive(WorldServer world, BlockPos cog) {
        world.setBlockState(cog.down(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.UP));
        ((CreativeMotorBlockEntity) world.getTileEntity(cog.down())).setGeneratedSpeed(32);
        world.setBlockState(cog, AllBlocks.COGWHEEL.getDefaultState()
            .withProperty(RotatedPillarKineticBlock.AXIS, EnumFacing.Axis.Y));
        return cog.east();
    }

    private static BlockPos place(WorldServer world, BlockPos pos) {
        world.setBlockState(pos, AllBlocks.MECHANICAL_ARM.getDefaultState());
        return pos;
    }

    private static void arm(WorldServer world, BlockPos pos, BlockPos from, BlockPos to) {
        ((ArmBlockEntity) world.getTileEntity(place(world, pos)))
            .setPoints(List.of(from, to), List.of(false, true));
    }

    private static void depot(WorldServer world, BlockPos pos, ItemStack stack) {
        world.setBlockState(pos, AllBlocks.DEPOT.get().getDefaultState());
        new ArmInteractionPoint(pos).insert(world, stack, false);
    }
}
