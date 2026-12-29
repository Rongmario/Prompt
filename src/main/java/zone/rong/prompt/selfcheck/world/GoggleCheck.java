/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import zone.rong.prompt.content.logistics.stockTicker.StockTickerBlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import zone.rong.prompt.foundation.item.ItemDescription;
import zone.rong.prompt.foundation.item.KineticStats;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.WorldServer;

import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.equipment.goggles.IHaveGoggleInformation;
import zone.rong.prompt.content.equipment.goggles.IHaveHoveringInformation;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.selfcheck.WorldCheck;

/** What the goggle overlay would say about each block that says something. */
public class GoggleCheck implements WorldCheck {

    @Override
    public void build(WorldServer world, BlockPos plot) {
        BlockPos motor = plot.add(2, 1, 2);
        world.setBlockState(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.EAST));
        world.setBlockState(motor.east(), AllBlocks.SHAFT.getDefaultState()
            .withProperty(RotatedPillarKineticBlock.AXIS, EnumFacing.Axis.X));
        world.setBlockState(plot.add(2, 1, 5), AllBlocks.MECHANICAL_PRESS.getDefaultState());
        world.setBlockState(plot.add(5, 1, 5), AllBlocks.MECHANICAL_ARM.getDefaultState());
        world.setBlockState(plot.add(8, 1, 5), AllBlocks.STRESSOMETER.getDefaultState());
        world.setBlockState(plot.add(11, 1, 5), AllBlocks.SPEEDOMETER.getDefaultState());
        world.setBlockState(plot.add(2, 1, 8), AllBlocks.BASIN.getDefaultState());
        world.setBlockState(plot.add(5, 1, 8), AllBlocks.SPOUT.getDefaultState());
        world.setBlockState(plot.add(8, 1, 8), AllBlocks.ITEM_DRAIN.getDefaultState());
        world.setBlockState(plot.add(11, 1, 8), AllBlocks.FLUID_TANK.getDefaultState());
        world.setBlockState(plot.add(14, 1, 8), AllBlocks.CHUTE.getDefaultState());
        world.setBlockState(plot.add(17, 1, 8), AllBlocks.ANALOG_LEVER.getDefaultState());
        world.setBlockState(plot.add(14, 1, 5), AllBlocks.STOCK_TICKER.getDefaultState());
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        this.expect(world, plot.add(3, 1, 2), 0, failures);
        this.expect(world, plot.add(2, 1, 2), 3, failures);
        this.expect(world, plot.add(2, 1, 5), 3, failures);
        this.expect(world, plot.add(5, 1, 5), 4, failures);
        this.expect(world, plot.add(8, 1, 5), 3, failures);
        this.expect(world, plot.add(11, 1, 5), 3, failures);
        this.expect(world, plot.add(5, 1, 8), 2, failures);
        this.expect(world, plot.add(8, 1, 8), 2, failures);
        this.expect(world, plot.add(11, 1, 8), 2, failures);
        this.expect(world, plot.add(14, 1, 8), 3, failures);
        this.expect(world, plot.add(17, 1, 8), 1, failures);

        ((StockTickerBlockEntity) world.getTileEntity(plot.add(14, 1, 5))).payments
            .setStackInSlot(0, new ItemStack(Items.EMERALD, 3));
        this.expect(world, plot.add(14, 1, 5), 3, failures);

        this.checkItems(failures);

        KineticBlockEntity press = (KineticBlockEntity) world.getTileEntity(plot.add(2, 1, 5));
        press.updateFromNetwork(1, 100, 1);
        List<ITextComponent> warning = new ArrayList<>();
        if (!press.addToTooltip(warning, false) || warning.size() < 2) {
            failures.add("an overstressed press did not warn: " + text(warning));
        }
    }

    private void checkItems(List<String> failures) {
        int described = 0;
        for (Item item : Item.REGISTRY) {
            List<String> lines = new ArrayList<>(ItemDescription.linesFor(item, true, false));
            if (!lines.isEmpty()) {
                described++;
            }
            lines.addAll(ItemDescription.linesFor(item, false, true));
            lines.addAll(KineticStats.linesFor(item, null));
            if (lines.stream().anyMatch(line -> line.contains("prompt.") || line.contains("%"))) {
                failures.add("the tooltip of " + item.getRegistryName() + " read: " + lines);
            }
        }
        if (described < 40) {
            failures.add("only " + described + " items have a description");
        }
        if (KineticStats.linesFor(Item.getItemFromBlock(AllBlocks.MECHANICAL_PRESS.get()), null)
            .size() != 2) {
            failures.add("a mechanical press item does not show its stress impact");
        }
    }

    /** At least as many lines as asked, all of them translated, and none at all for zero. */
    private void expect(WorldServer world, BlockPos pos, int atLeast, List<String> failures) {
        TileEntity blockEntity = world.getTileEntity(pos);
        List<ITextComponent> lines = new ArrayList<>();
        if (blockEntity instanceof IHaveGoggleInformation informer) {
            informer.addToGoggleTooltip(lines, false);
        }
        if (blockEntity instanceof IHaveHoveringInformation informer) {
            // The arm waits for its target list before it believes it has none.
            for (int tick = 0; tick < 20; tick++) {
                ((net.minecraft.util.ITickable) blockEntity).update();
            }
            informer.addToTooltip(lines, false);
        }
        String text = text(lines);
        if (lines.size() < atLeast || atLeast == 0 && !lines.isEmpty() || text.contains("prompt.")) {
            failures.add("goggles on " + world.getBlockState(pos).getBlock().getRegistryName()
                + " read: " + text);
        }
    }

    private static String text(List<ITextComponent> lines) {
        StringBuilder text = new StringBuilder();
        for (ITextComponent line : lines) {
            text.append(line.getUnformattedText().trim()).append(" | ");
        }
        return text.toString();
    }
}
