/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.io.File;
import java.util.List;

import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemDoor;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;

import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.kinetics.base.AbstractSimpleShaftBlock;
import zone.rong.prompt.content.kinetics.belt.item.BeltConnectorItem;
import zone.rong.prompt.content.schematics.SchematicExport;
import zone.rong.prompt.content.schematics.SchematicFiles;
import zone.rong.prompt.content.schematics.SchematicItem;
import zone.rong.prompt.content.schematics.cannon.SchematicannonBlockEntity;
import zone.rong.prompt.infrastructure.config.SchematicsConfig;
import zone.rong.prompt.selfcheck.WorldCheck;

/** A cannon builds a saved piece of the world again, belt and all, and pays for it exactly. */
public final class SchematicannonCheck implements WorldCheck {

    private static final String OWNER = "cannoneer";

    @Override
    public void build(WorldServer world, BlockPos plot) {}

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        BlockPos source = plot.up(2);
        BlockPos print = source.south(4);
        BlockPos cannonPos = print.south(4).east(2);
        clear(world, source);
        clear(world, print);

        for (int x = 0; x < 6; x++) {
            world.setBlockState(source.add(x, 0, 0), Blocks.STONE.getDefaultState(), 2);
        }
        BlockPos start = source.up();
        IBlockState shaft = AllBlocks.SHAFT.getDefaultState()
            .withProperty(AbstractSimpleShaftBlock.AXIS, EnumFacing.Axis.Z);
        world.setBlockState(start, shaft, 2);
        world.setBlockState(start.east(3), shaft, 2);
        BeltConnectorItem.createBelts(world, start, start.east(3));
        world.setBlockState(source.add(4, 1, 0), Blocks.TORCH.getDefaultState(), 2);
        ItemDoor.placeDoor(world, source.add(5, 1, 0), EnumFacing.NORTH, Blocks.OAK_DOOR, false);
        IBlockState[] built = snapshot(world, source);

        File file = SchematicExport.save(SchematicFiles.uploads(world.getMinecraftServer(), OWNER), "cannon", world,
            source, new BlockPos(6, 3, 1));
        clear(world, source);
        ItemStack schematic = SchematicItem.create(AllItems.SCHEMATIC.get(), file.getName(), OWNER,
            new BlockPos(6, 3, 1));
        SchematicItem.deploy(schematic, new SchematicItem.Placement(print, Rotation.NONE, Mirror.NONE));

        world.setBlockState(cannonPos, AllBlocks.SCHEMATICANNON.getDefaultState(), 2);
        world.setBlockState(cannonPos.east(), Blocks.CHEST.getDefaultState(), 2);
        SchematicannonBlockEntity cannon = (SchematicannonBlockEntity) world.getTileEntity(cannonPos);
        TileEntityChest chest = (TileEntityChest) world.getTileEntity(cannonPos.east());
        // No torch yet, and one stone more than is needed.
        ItemStack[] stock = { new ItemStack(Blocks.STONE, 7), new ItemStack(AllBlocks.SHAFT.get(), 2),
            AllItems.BELT_CONNECTOR.asStack(), new ItemStack(Items.OAK_DOOR) };
        for (int slot = 0; slot < stock.length; slot++) {
            chest.setInventorySlotContents(slot, stock[slot]);
        }
        cannon.inventory.setStackInSlot(SchematicannonBlockEntity.GUNPOWDER, new ItemStack(Items.GUNPOWDER));
        cannon.inventory.setStackInSlot(SchematicannonBlockEntity.BLUEPRINT, schematic);
        cannon.inventory.setStackInSlot(SchematicannonBlockEntity.BOOK, new ItemStack(Items.BOOK));
        run(cannon, 40);
        if (cannon.checklist.required(Item.getItemFromBlock(Blocks.STONE), 0) != 6
            || cannon.inventory.getStackInSlot(SchematicannonBlockEntity.BOOK_OUT).getItem() != Items.WRITTEN_BOOK) {
            failures.add("the cannon printed no checklist, or one wanting "
                + cannon.checklist.required(Item.getItemFromBlock(Blocks.STONE), 0) + " stone");
        }

        cannon.start();
        run(cannon, 600);
        if (!cannon.statusMsg.equals("missingBlock") || cannon.missingItem == null
            || cannon.missingItem.getItem() != Item.getItemFromBlock(Blocks.TORCH)) {
            failures.add("a cannon without a torch is " + cannon.statusMsg + " missing " + cannon.missingItem);
        }
        cannon.skipMissing = true;
        run(cannon, 600);

        if (!cannon.statusMsg.equals("finished")) {
            failures.add("the cannon did not finish but is " + cannon.statusMsg);
        }
        IBlockState[] printed = snapshot(world, print);
        for (int i = 0; i < built.length; i++) {
            boolean torch = built[i].getBlock() == Blocks.TORCH;
            if (torch ? printed[i].getBlock() != Blocks.AIR : printed[i] != built[i]) {
                failures.add("the cannon printed " + printed[i] + " for " + built[i]);
            }
        }
        int left = 0;
        for (int slot = 0; slot < chest.getSizeInventory(); slot++) {
            left += chest.getStackInSlot(slot).getCount();
        }
        // Six stone, two belt shafts and the door.
        if (left != 1 || cannon.remainingFuel != SchematicsConfig.SHOTS_PER_GUNPOWDER - 9
            || cannon.inventory.getStackInSlot(SchematicannonBlockEntity.BLUEPRINT_OUT).getItem()
            != AllItems.EMPTY_SCHEMATIC.get()) {
            failures.add("after printing, " + left + " items and " + cannon.remainingFuel + " shots are left");
        }

        chest.clear();
        clear(world, print);
        world.setBlockState(cannonPos.east(), Blocks.AIR.getDefaultState(), 2);
        world.setBlockState(cannonPos, Blocks.AIR.getDefaultState(), 2);
        file.delete();
        file.getParentFile().delete();
    }

    private static void run(SchematicannonBlockEntity cannon, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            cannon.tick();
        }
    }

    private static IBlockState[] snapshot(WorldServer world, BlockPos from) {
        IBlockState[] states = new IBlockState[18];
        for (int i = 0; i < states.length; i++) {
            states[i] = world.getBlockState(from.add(i % 6, i / 6, 0));
        }
        return states;
    }

    /** Top down and without updates, so nothing drops for losing what held it. */
    private static void clear(WorldServer world, BlockPos from) {
        for (int y = 2; y >= 0; y--) {
            for (int x = 0; x < 6; x++) {
                world.setBlockState(from.add(x, y, 0), Blocks.AIR.getDefaultState(), 2);
            }
        }
    }
}
