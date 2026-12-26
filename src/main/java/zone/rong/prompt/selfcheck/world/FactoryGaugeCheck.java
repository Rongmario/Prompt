/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelConnection;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelPosition;
import zone.rong.prompt.content.redstone.link.RedstoneLinkBlock;
import zone.rong.prompt.content.redstone.link.RedstoneLinkBlockEntity;
import java.util.List;
import java.util.UUID;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelBehaviour;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelBlock;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import zone.rong.prompt.content.logistics.factoryBoard.PanelSlot;
import zone.rong.prompt.content.logistics.packager.PackagerBlock;
import zone.rong.prompt.content.logistics.packagerLink.PackagerLinkBlock;
import zone.rong.prompt.content.logistics.packagerLink.PackagerLinkBlockEntity;
import zone.rong.prompt.selfcheck.WorldCheck;

/**
 * A gauge with several panels on a packager, ordering from a chest elsewhere on the network, and
 * one off any packager that only watches. Nothing carries the boxes, so each stays on its way.
 */
public final class FactoryGaugeCheck implements WorldCheck {

    private final UUID network = UUID.randomUUID();

    private final UUID recipeNetwork = UUID.randomUUID();

    @Override
    public void build(WorldServer world, BlockPos plot) {
        BlockPos source = plot.add(2, 1, 2);
        world.setBlockState(source, Blocks.CHEST.getDefaultState());
        world.setBlockState(source.up(), AllBlocks.PACKAGER.getDefaultState()
            .withProperty(PackagerBlock.FACING, EnumFacing.UP));
        world.setBlockState(source.up(2), AllBlocks.STOCK_LINK.getDefaultState()
            .withProperty(PackagerLinkBlock.FACING, EnumFacing.DOWN));
        ((PackagerLinkBlockEntity) world.getTileEntity(source.up(2))).behaviour
            .setFrequency(this.network);
        items(world, source).insertItem(0, new ItemStack(Items.IRON_INGOT, 64), false);
        items(world, source).insertItem(1, new ItemStack(Items.GOLD_INGOT, 5), false);

        BlockPos stocked = plot.add(6, 1, 2);
        world.setBlockState(stocked, Blocks.CHEST.getDefaultState());
        world.setBlockState(stocked.up(), AllBlocks.PACKAGER.getDefaultState()
            .withProperty(PackagerBlock.FACING, EnumFacing.UP));
        items(world, stocked).insertItem(0, new ItemStack(Items.IRON_INGOT, 2), false);
        world.setBlockState(stocked.up(2), AllBlocks.FACTORY_GAUGE.getDefaultState()
            .withProperty(FactoryPanelBlock.FACING, EnumFacing.DOWN));
        FactoryPanelBlockEntity restocker =
            (FactoryPanelBlockEntity) world.getTileEntity(stocked.up(2));
        this.set(restocker, PanelSlot.BOTTOM_LEFT, new ItemStack(Items.IRON_INGOT), 32);
        this.set(restocker, PanelSlot.TOP_RIGHT, new ItemStack(Items.GOLD_INGOT), 8);
        this.set(restocker, PanelSlot.TOP_LEFT, new ItemStack(Items.DIAMOND), 1);

        BlockPos watcher = plot.add(10, 1, 2);
        world.setBlockState(watcher.down(), Blocks.STONE.getDefaultState());
        world.setBlockState(watcher, AllBlocks.FACTORY_GAUGE.getDefaultState()
            .withProperty(FactoryPanelBlock.FACING, EnumFacing.DOWN));
        this.set((FactoryPanelBlockEntity) world.getTileEntity(watcher), PanelSlot.BOTTOM_RIGHT,
            new ItemStack(Items.GOLD_INGOT), 4);

        this.buildRecipe(world, plot);
    }

    /** Paper made from iron, with a link wired to the iron panel. */
    private void buildRecipe(WorldServer world, BlockPos plot) {
        BlockPos source = plot.add(18, 1, 2);
        world.setBlockState(source, Blocks.CHEST.getDefaultState());
        world.setBlockState(source.up(), AllBlocks.PACKAGER.getDefaultState()
            .withProperty(PackagerBlock.FACING, EnumFacing.UP));
        world.setBlockState(source.up(2), AllBlocks.STOCK_LINK.getDefaultState()
            .withProperty(PackagerLinkBlock.FACING, EnumFacing.DOWN));
        ((PackagerLinkBlockEntity) world.getTileEntity(source.up(2))).behaviour
            .setFrequency(this.recipeNetwork);
        items(world, source).insertItem(0, new ItemStack(Items.IRON_INGOT, 64), false);

        for (BlockPos pos : List.of(plot.add(14, 1, 2), plot.add(14, 1, 4), plot.add(14, 1, 6),
            plot.add(16, 1, 2))) {
            world.setBlockState(pos.down(), Blocks.STONE.getDefaultState());
        }
        for (BlockPos pos : List.of(plot.add(14, 1, 2), plot.add(14, 1, 4))) {
            world.setBlockState(pos, AllBlocks.FACTORY_GAUGE.getDefaultState()
                .withProperty(FactoryPanelBlock.FACING, EnumFacing.DOWN));
        }
        world.setBlockState(plot.add(16, 1, 2), AllBlocks.REDSTONE_LINK.getDefaultState()
            .withProperty(RedstoneLinkBlock.FACING, EnumFacing.UP));
        // A frequency of its own, so the blank receivers of other plots stay silent
        TileEntity link = world.getTileEntity(plot.add(16, 1, 2));
        NBTTagCompound tuned = link.writeToNBT(new NBTTagCompound());
        tuned.setTag("FrequencyFirst",
            new ItemStack(Items.MAP).writeToNBT(new NBTTagCompound()));
        link.readFromNBT(tuned);

        FactoryPanelBlockEntity paper =
            (FactoryPanelBlockEntity) world.getTileEntity(plot.add(14, 1, 2));
        FactoryPanelBlockEntity iron =
            (FactoryPanelBlockEntity) world.getTileEntity(plot.add(14, 1, 4));
        this.set(paper, PanelSlot.BOTTOM_LEFT, new ItemStack(Items.PAPER), 1,
            this.recipeNetwork);
        this.set(iron, PanelSlot.BOTTOM_LEFT, new ItemStack(Items.IRON_INGOT), 16,
            this.recipeNetwork);

        FactoryPanelBehaviour maker = paper.getPanel(PanelSlot.BOTTOM_LEFT);
        maker.recipeAddress = "paper mill";
        maker.addConnection(iron.getPanel(PanelSlot.BOTTOM_LEFT).position());
        maker.targetedBy.values().forEach(connection -> connection.amount = 3);
        iron.getPanel(PanelSlot.BOTTOM_LEFT).addConnection(
            new FactoryPanelPosition(plot.add(16, 1, 2), PanelSlot.BOTTOM_LEFT));
    }

    private void set(FactoryPanelBlockEntity gauge, PanelSlot slot, ItemStack item, int amount) {
        this.set(gauge, slot, item, amount, this.network);
    }

    private void set(FactoryPanelBlockEntity gauge, PanelSlot slot, ItemStack item, int amount,
                     UUID on) {
        gauge.addPanel(slot, on);
        FactoryPanelBehaviour panel = gauge.getPanel(slot);
        panel.setFilter(item);
        NBTTagCompound saved = gauge.writeToNBT(new NBTTagCompound());
        saved.getCompoundTag(slot.id()).setInteger("FilterAmount", amount);
        gauge.readFromNBT(saved);
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        BlockPos pos = plot.add(6, 3, 2);
        FactoryPanelBlockEntity gauge = (FactoryPanelBlockEntity) world.getTileEntity(pos);
        expect(failures, "gauge on a packager restocks", gauge.restocker, true);
        expect(failures, "iron left after one order",
            count(items(world, plot.add(2, 1, 2)), Items.IRON_INGOT), 34);
        expect(failures, "iron promised",
            gauge.getPanel(PanelSlot.BOTTOM_LEFT).getPromised(), 30);
        expect(failures, "gold ordered short", count(items(world, plot.add(2, 1, 2)),
            Items.GOLD_INGOT), 0);
        expect(failures, "gold promised", gauge.getPanel(PanelSlot.TOP_RIGHT).getPromised(), 5);
        expect(failures, "diamonds promised from an empty network",
            gauge.getPanel(PanelSlot.TOP_LEFT).getPromised(), 0);

        FactoryPanelBlockEntity watcher =
            (FactoryPanelBlockEntity) world.getTileEntity(plot.add(10, 1, 2));
        expect(failures, "gauge off a packager restocks", watcher.restocker, false);
        expect(failures, "gauge off a packager satisfied with network stock short",
            watcher.getPanel(PanelSlot.BOTTOM_RIGHT).satisfied, false);

        for (EnumFacing front : EnumFacing.values()) {
            for (PanelSlot slot : PanelSlot.values()) {
                Vec3d centre = slot.centre(front, 1 / 16.0);
                double along = front.getAxis() == EnumFacing.Axis.X ? centre.x
                    : front.getAxis() == EnumFacing.Axis.Y ? centre.y : centre.z;
                double back = front.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE
                    ? along : 1 - along;
                expect(failures, slot + " facing " + front + " lies on its back face",
                    Math.abs(back - 1 / 16.0) < 0.001, true);
                expect(failures, slot + " facing " + front + " is found again",
                    PanelSlot.at(front, centre), slot);
            }
        }

        this.readRecipe(world, plot, failures);

        NBTTagCompound saved = gauge.writeToNBT(new NBTTagCompound());
        gauge.readFromNBT(saved);
        expect(failures, "panels after saving and loading", gauge.activePanels(), 3);
        expect(failures, "promises after saving and loading",
            gauge.getPanel(PanelSlot.BOTTOM_LEFT).getPromised(), 30);
        gauge.removePanel(PanelSlot.TOP_LEFT);
        expect(failures, "panels after removing one", gauge.activePanels(), 2);
        expect(failures, "amount kept by another panel",
            gauge.getPanel(PanelSlot.BOTTOM_LEFT).getAmount(), 32);
    }

    private void readRecipe(WorldServer world, BlockPos plot, List<String> failures) {
        FactoryPanelBlockEntity paper =
            (FactoryPanelBlockEntity) world.getTileEntity(plot.add(14, 1, 2));
        FactoryPanelBlockEntity iron =
            (FactoryPanelBlockEntity) world.getTileEntity(plot.add(14, 1, 4));
        FactoryPanelBehaviour maker = paper.getPanel(PanelSlot.BOTTOM_LEFT);
        FactoryPanelBehaviour input = iron.getPanel(PanelSlot.BOTTOM_LEFT);
        expect(failures, "iron left after one request for paper",
            count(items(world, plot.add(18, 1, 2)), Items.IRON_INGOT), 61);
        expect(failures, "paper promised", maker.getPromised(), 1);
        expect(failures, "link fed by a satisfied panel",
            ((RedstoneLinkBlockEntity) world.getTileEntity(plot.add(16, 1, 2)))
                .getTransmittedStrength(), 15);

        NBTTagCompound saved = paper.writeToNBT(new NBTTagCompound());
        paper.readFromNBT(saved);
        expect(failures, "inputs after saving and loading", maker.targetedBy.size(), 1);
        FactoryPanelConnection arrow = maker.targetedBy.get(input.position());
        expect(failures, "input amount after saving and loading", arrow.amount, 3);
        expect(failures, "steps of the arrow",
            arrow.getPath(world, paper.getBlockState(), maker.position()).size(), 4);

        FactoryPanelPosition moved =
            new FactoryPanelPosition(plot.add(14, 1, 6), PanelSlot.TOP_LEFT);
        expect(failures, "input panel moved", input.moveTo(moved), true);
        expect(failures, "arrow follows the moved panel",
            maker.targetedBy.keySet().iterator().next(), moved);
        FactoryPanelBehaviour arrived = FactoryPanelBehaviour.at(world, moved);
        expect(failures, "item of the moved panel", arrived.getFilter().getItem(),
            Items.IRON_INGOT);
        expect(failures, "links of the moved panel", arrived.targetedByLinks.size(), 1);
        arrived.disconnectAll();
        expect(failures, "inputs after the source disconnects", maker.targetedBy.size(), 0);
    }

    private static int count(IItemHandler items, Item item) {
        int count = 0;
        for (int slot = 0; slot < items.getSlots(); slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            count += stack.getItem() == item ? stack.getCount() : 0;
        }
        return count;
    }

    private static IItemHandler items(WorldServer world, BlockPos pos) {
        return world.getTileEntity(pos)
            .getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, EnumFacing.UP);
    }

    private static void expect(List<String> failures, String what, Object found, Object wanted) {
        if (!found.equals(wanted)) {
            failures.add(what + ": " + found + " instead of " + wanted);
        }
    }
}
