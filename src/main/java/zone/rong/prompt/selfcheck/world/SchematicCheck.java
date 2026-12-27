/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import zone.rong.prompt.infrastructure.config.SchematicsConfig;
import zone.rong.prompt.content.schematics.SchematicTableBlockEntity;
import zone.rong.prompt.content.schematics.SchematicItem;
import zone.rong.prompt.content.schematics.SchematicFiles;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.AllBlocks;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.item.ItemStack;
import java.util.Arrays;
import java.nio.file.Files;
import java.io.IOException;
import java.io.File;
import java.io.ByteArrayOutputStream;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLever;
import net.minecraft.block.BlockLog;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockStoneSlab;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTException;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;

import zone.rong.prompt.content.schematics.Schematic;
import zone.rong.prompt.selfcheck.WorldCheck;

/** Saved structures, read from both versions' block names. */
public final class SchematicCheck implements WorldCheck {

    @Override
    public void build(WorldServer world, BlockPos plot) {}

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        readUpload(world, plot.up(), failures);
        Schematic modern = schematic("{DataVersion:3955,size:[5,1,1],palette:["
            + "{Name:'minecraft:spruce_log',Properties:{axis:'z'}},"
            + "{Name:'minecraft:cobblestone_slab',Properties:{type:'top'}},"
            + "{Name:'minecraft:lever',Properties:{face:'floor',facing:'east',powered:'true'}},"
            + "{Name:'create:shaft',Properties:{axis:'x'}},"
            + "{Name:'minecraft:sculk'}],"
            + "blocks:[{pos:[0,0,0],state:0},{pos:[1,0,0],state:1},{pos:[2,0,0],state:2},"
            + "{pos:[3,0,0],state:3},{pos:[4,0,0],state:4}]}");
        if (!modern.unknown().equals(java.util.Set.of("minecraft:sculk")) || modern.blocks().size() != 4) {
            failures.add("a modern structure read " + modern.blocks().size() + " blocks and missed "
                + modern.unknown());
            return;
        }
        expect(failures, modern, 0, Blocks.LOG.getStateFromMeta(1)
            .withProperty(BlockLog.LOG_AXIS, BlockLog.EnumAxis.Z));
        expect(failures, modern, 1, Blocks.STONE_SLAB.getDefaultState()
            .withProperty(BlockStoneSlab.VARIANT, BlockStoneSlab.EnumType.COBBLESTONE)
            .withProperty(BlockSlab.HALF, BlockSlab.EnumBlockHalf.TOP));
        expect(failures, modern, 2, Blocks.LEVER.getDefaultState()
            .withProperty(BlockLever.FACING, BlockLever.EnumOrientation.UP_X)
            .withProperty(BlockLever.POWERED, true));
        if (modern.blocks().get(3).state().getBlock() != Block.getBlockFromName("prompt:shaft")) {
            failures.add("create:shaft read as " + modern.blocks().get(3).state());
        }

        Schematic old = schematic("{DataVersion:1343,size:[1,1,1],palette:[{Name:'minecraft:hopper',"
            + "Properties:{facing:'east',enabled:'true'}}],blocks:[{pos:[0,0,0],state:0,nbt:{x:1}}]}");
        expect(failures, old, 0, Blocks.HOPPER.getDefaultState()
            .withProperty(net.minecraft.block.BlockHopper.FACING, EnumFacing.EAST));
        if (old.blocks().get(0).nbt() == null) {
            failures.add("a 1.12.2 structure lost its block entity data");
        }
    }

    /** A table takes a file in pieces, stores it as sent and writes it onto the paper. */
    private static void readUpload(WorldServer world, BlockPos pos, List<String> failures) {
        world.setBlockState(pos, AllBlocks.SCHEMATIC_TABLE.getDefaultState());
        SchematicTableBlockEntity table = (SchematicTableBlockEntity) world.getTileEntity(pos);
        FakePlayer player = FakePlayerFactory.getMinecraft(world);
        table.inventory.setStackInSlot(0, new ItemStack(AllItems.EMPTY_SCHEMATIC.get()));
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            CompressedStreamTools.writeCompressed(JsonToNBT.getTagFromJson(
                "{DataVersion:1343,size:[2,1,1],palette:[{Name:\"minecraft:stone\"}],"
                    + "blocks:[{pos:[0,0,0],state:0}]}"), bytes);
            byte[] file = bytes.toByteArray();

            table.receive(player, "../escape.nbt", file.length, 0, file);
            table.receive(player, "big.nbt", SchematicsConfig.MAX_TOTAL_SCHEMATIC_SIZE * 1024 + 1, 0, file);
            if (!table.inventory.getStackInSlot(1).isEmpty()) {
                failures.add("a table accepted a file it should refuse");
            }
            table.receive(player, "hut.nbt", file.length, 0, Arrays.copyOfRange(file, 0, 10));
            table.receive(player, "hut.nbt", file.length, 10, Arrays.copyOfRange(file, 10, file.length));

            ItemStack written = table.inventory.getStackInSlot(1);
            File stored = new File(SchematicFiles.uploads(world.getMinecraftServer(), player.getName()), "hut.nbt");
            if (!SchematicItem.fileName(written).equals("hut.nbt")
                || !SchematicItem.bounds(written).equals(new BlockPos(2, 1, 1))
                || !table.inventory.getStackInSlot(0).isEmpty()
                || !Arrays.equals(Files.readAllBytes(stored.toPath()), file)
                || SchematicItem.load(world.getMinecraftServer(), written).blocks().size() != 1) {
                failures.add("an uploaded schematic came out as " + written.getTagCompound());
            }
            Files.delete(stored.toPath());
        } catch (IOException | NBTException e) {
            throw new IllegalStateException(e);
        }
        table.inventory.setStackInSlot(1, ItemStack.EMPTY);
        world.setBlockToAir(pos);
    }

    private static Schematic schematic(String json) {
        try {
            return Schematic.read(JsonToNBT.getTagFromJson(json.replace('\'', '"')));
        } catch (NBTException e) {
            throw new IllegalArgumentException(e);
        }
    }

    private static void expect(List<String> failures, Schematic schematic, int index, IBlockState expected) {
        if (schematic.blocks().get(index).state() != expected) {
            failures.add("a structure's block read as " + schematic.blocks().get(index).state()
                + ", expected " + expected);
        }
    }
}
