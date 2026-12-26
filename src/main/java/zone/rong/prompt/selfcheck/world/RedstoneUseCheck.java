/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.util.List;
import java.util.Random;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.items.CapabilityItemHandler;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.redstone.DirectedDirectionalBlock;
import zone.rong.prompt.content.redstone.DirectedDirectionalBlock.Target;
import zone.rong.prompt.content.redstone.diodes.BrassDiodeBlockEntity;
import zone.rong.prompt.content.redstone.smartObserver.SmartObserverBlock;
import zone.rong.prompt.content.redstone.smartObserver.SmartObserverBlockEntity;
import zone.rong.prompt.content.redstone.thresholdSwitch.ThresholdSwitchBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueSettings;
import zone.rong.prompt.selfcheck.WorldCheck;

/** Diode intervals, switch thresholds and what a content observer can see. */
public class RedstoneUseCheck implements WorldCheck {

    @Override
    public void build(WorldServer world, BlockPos plot) {
        world.setBlockState(plot.add(2, 0, 2), Blocks.STONE.getDefaultState());
        world.setBlockState(plot.add(2, 1, 2), AllBlocks.PULSE_REPEATER.getDefaultState());

        world.setBlockState(plot.add(6, 1, 2), Blocks.CHEST.getDefaultState());
        world.setBlockState(plot.add(6, 2, 2), AllBlocks.THRESHOLD_SWITCH.getDefaultState()
            .withProperty(DirectedDirectionalBlock.TARGET, Target.FLOOR));

        BlockPos depot = plot.add(10, 1, 2);
        world.setBlockState(depot, AllBlocks.DEPOT.getDefaultState());
        world.getTileEntity(depot)
            .getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null)
            .insertItem(0, new ItemStack(Items.IRON_INGOT), false);
        world.setBlockState(depot.up(), AllBlocks.CONTENT_OBSERVER.getDefaultState()
            .withProperty(DirectedDirectionalBlock.TARGET, Target.FLOOR));
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        BrassDiodeBlockEntity diode =
            (BrassDiodeBlockEntity) world.getTileEntity(plot.add(2, 1, 2));
        diode.getInterval().setValueSettings(FakePlayerFactory.getMinecraft(world),
            new ValueSettings(1, 30), false);
        if (diode.getMaxState() != 600) {
            failures.add("30 seconds on a repeater became " + diode.getMaxState() + " ticks");
        }
        NBTTagCompound old = diode.writeToNBT(new NBTTagCompound());
        old.removeTag("ScrollValue");
        old.setInteger("MaxState", 40);
        diode.readFromNBT(old);
        if (diode.getMaxState() != 40) {
            failures.add("a repeater from an older world read " + diode.getMaxState());
        }

        BlockPos at = plot.add(6, 2, 2);
        ThresholdSwitchBlockEntity detector = (ThresholdSwitchBlockEntity) world.getTileEntity(at);
        TileEntityChest chest = (TileEntityChest) world.getTileEntity(at.down());
        detector.configure(64, 128, false, false);
        chest.setInventorySlotContents(0, new ItemStack(Blocks.COBBLESTONE, 64));
        chest.setInventorySlotContents(1, new ItemStack(Blocks.COBBLESTONE, 63));
        boolean under = settle(world, at, detector);
        chest.setInventorySlotContents(2, new ItemStack(Blocks.COBBLESTONE, 1));
        boolean over = settle(world, at, detector);
        detector.configure(64, 128, true, false);
        boolean inverted = settle(world, at, detector);
        if (under || !over || inverted) {
            failures.add("a switch at 128 and 64 gave " + under + " " + over + " " + inverted);
        }
        if (detector.getDisplayLevel() != 1) {
            failures.add("a switch bar stood at " + detector.getDisplayLevel() + " for 128 items");
        }

        IBlockState base = AllBlocks.THRESHOLD_SWITCH.getDefaultState();
        for (Target target : Target.values()) {
            for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL) {
                IBlockState state = base.withProperty(DirectedDirectionalBlock.FACING, facing)
                    .withProperty(DirectedDirectionalBlock.TARGET, target);
                if (base.getBlock().getStateFromMeta(base.getBlock().getMetaFromState(state)) != state) {
                    failures.add("a switch lost " + target + " " + facing + " in metadata");
                }
            }
        }

        BlockPos observer = plot.add(10, 2, 2);
        TileEntity watching = world.getTileEntity(observer);
        ((SmartObserverBlockEntity) watching).tick();
        if (!((SmartObserverBlockEntity) watching).isPowered()
            || !world.getBlockState(observer).getActualState(world, observer)
                .getValue(SmartObserverBlock.POWERED)) {
            failures.add("a content observer did not see an item on a depot");
        }
    }

    private static boolean settle(WorldServer world, BlockPos at, ThresholdSwitchBlockEntity detector) {
        detector.updateCurrentLevel();
        world.getBlockState(at).getBlock().updateTick(world, at, world.getBlockState(at), new Random());
        return detector.isPowered();
    }
}
