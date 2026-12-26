/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.util.List;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.logistics.funnel.FunnelBlock;
import zone.rong.prompt.content.redstone.smartObserver.SmartObserverBlock;
import zone.rong.prompt.content.redstone.thresholdSwitch.ThresholdSwitchBlock;
import zone.rong.prompt.content.redstone.thresholdSwitch.ThresholdSwitchBlockEntity;
import zone.rong.prompt.selfcheck.WorldCheck;

/** Readers of tanks, and machines that wait for an inventory to change. */
public class InventoryCheck implements WorldCheck {

    @Override
    public void build(WorldServer world, BlockPos plot) {
        // A funnel on a vault, pulling upwards.
        world.setBlockState(plot.add(2, 1, 2), AllBlocks.ITEM_VAULT.getDefaultState());
        world.setBlockState(plot.add(2, 2, 2), AllBlocks.BRASS_FUNNEL.getDefaultState()
            .withProperty(FunnelBlock.FACING, EnumFacing.UP)
            .withProperty(FunnelBlock.EXTRACTING, true));

        world.setBlockState(plot.add(6, 1, 2), AllBlocks.FLUID_TANK.getDefaultState());
        world.setBlockState(plot.add(7, 1, 2), AllBlocks.THRESHOLD_SWITCH.getDefaultState()
            .withProperty(ThresholdSwitchBlock.FACING, EnumFacing.WEST));
        world.setBlockState(plot.add(5, 1, 2), AllBlocks.CONTENT_OBSERVER.getDefaultState()
            .withProperty(SmartObserverBlock.FACING, EnumFacing.EAST));
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        BlockPos funnel = plot.add(2, 2, 2);
        IItemHandler vault = world.getTileEntity(funnel.down())
            .getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null);
        TileEntity extractor = world.getTileEntity(funnel);
        // With nothing to take, the funnel stops looking until the vault changes.
        tick(extractor, 20);
        ItemHandlerHelper.insertItemStacked(vault, new ItemStack(Blocks.DIRT), false);
        tick(extractor, 20);
        if (!vault.getStackInSlot(0).isEmpty()) {
            failures.add("a funnel did not wake when its vault was filled");
        }

        TileEntity threshold = world.getTileEntity(plot.add(7, 1, 2));
        NBTTagCompound tag = threshold.writeToNBT(new NBTTagCompound());
        tag.setInteger("OnAboveAmount", 4000);
        tag.setInteger("OffBelowAmount", 2000);
        threshold.readFromNBT(tag);
        ThresholdSwitchBlockEntity detector = (ThresholdSwitchBlockEntity) threshold;
        TileEntity tank = world.getTileEntity(plot.add(6, 1, 2));

        tank.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null)
            .fill(new FluidStack(FluidRegistry.WATER, 3000), true);
        tick(detector, 80);
        boolean early = detector.isPowered();
        tank.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null)
            .fill(new FluidStack(FluidRegistry.WATER, 1000), true);
        tick(detector, 80);
        // The output follows two ticks behind, on the block's own update.
        BlockPos at = plot.add(7, 1, 2);
        world.getBlockState(at).getBlock().updateTick(world, at, world.getBlockState(at), world.rand);
        if (early || !detector.isPowered()) {
            failures.add("a threshold switch set to 4 buckets read " + detector.getStockLevel()
                + " of " + detector.getMaxLevel() + ", powered early " + early);
        }

        BlockPos observer = plot.add(5, 1, 2);
        tick(world.getTileEntity(observer), 5);
        if (!world.getBlockState(observer)
            .getActualState(world, observer).getValue(SmartObserverBlock.POWERED)) {
            failures.add("a smart observer did not see the water in a tank");
        }
    }

    private static void tick(TileEntity blockEntity, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            ((ITickable) blockEntity).update();
        }
    }
}
