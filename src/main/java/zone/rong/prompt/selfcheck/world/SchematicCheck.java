/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLever;
import net.minecraft.block.BlockLog;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockStoneSlab;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.api.contraption.MovedBlockTransformerRegistries;
import zone.rong.prompt.content.contraptions.StructureBlockInfo;
import zone.rong.prompt.content.contraptions.StructureTransform;
import zone.rong.prompt.content.contraptions.bearing.BearingContraption;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.content.equipment.clipboard.ClipboardBlock;
import zone.rong.prompt.content.kinetics.deployer.DeployerMovementBehaviour;
import zone.rong.prompt.content.schematics.Schematic;
import zone.rong.prompt.content.schematics.SchematicExport;
import zone.rong.prompt.content.schematics.SchematicFiles;
import zone.rong.prompt.content.schematics.SchematicItem;
import zone.rong.prompt.content.schematics.SchematicPrinter;
import zone.rong.prompt.content.schematics.SchematicTableBlockEntity;
import zone.rong.prompt.infrastructure.config.SchematicsConfig;
import zone.rong.prompt.selfcheck.WorldCheck;

/** Saved structures, read from both versions' block names. */
public final class SchematicCheck implements WorldCheck {

    @Override
    public void build(WorldServer world, BlockPos plot) {}

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        MovedBlockTransformerRegistries.BLOCK_TRANSFORMERS.put(Blocks.SPONGE,
            (state, transform) -> Blocks.GLASS.getDefaultState());
        StructureTransform vertical = new StructureTransform(BlockPos.ORIGIN, 90, 0, 0);
        if (vertical.apply(Blocks.SPONGE.getDefaultState()).getBlock() != Blocks.GLASS) {
            failures.add("a registered transformer was not used");
        }
        MovedBlockTransformerRegistries.BLOCK_TRANSFORMERS.remove(Blocks.SPONGE);
        IBlockState lever = vertical.apply(Blocks.LEVER.getDefaultState()
            .withProperty(BlockLever.FACING, BlockLever.EnumOrientation.UP_X));
        IBlockState clipboard = vertical.apply(AllBlocks.CLIPBOARD.getDefaultState()
            .withProperty(ClipboardBlock.FACE, ClipboardBlock.Face.WALL)
            .withProperty(ClipboardBlock.FACING, EnumFacing.NORTH));
        if (lever.getValue(BlockLever.FACING) != BlockLever.EnumOrientation.SOUTH
            || clipboard.getValue(ClipboardBlock.FACE) != ClipboardBlock.Face.FLOOR
            || clipboard.getValue(ClipboardBlock.FACING) != EnumFacing.SOUTH) {
            failures.add("tipped over, a lever is " + lever + " and a clipboard " + clipboard);
        }
        readUpload(world, plot.up(), failures);
        world.setBlockState(plot.add(4, 0, 4), Blocks.STONE.getDefaultState());
        world.setBlockState(plot.add(4, 0, 5), Blocks.STONE.getDefaultState());
        world.setBlockState(plot.add(4, 0, 6), Blocks.STONE.getDefaultState());
        readPrint(world, plot.add(4, 1, 4), failures);
        readExport(world, plot.add(4, 1, 4), failures);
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

    /** A saved box reads back as what stood there, chests and all, with voids turned to air. */
    private static void readExport(WorldServer world, BlockPos pos, List<String> failures) {
        world.setBlockState(pos, Blocks.STONE.getDefaultState(), 2);
        world.setBlockState(pos.east(), Blocks.CHEST.getDefaultState(), 2);
        world.setBlockState(pos.east(2), Blocks.STRUCTURE_VOID.getDefaultState(), 2);
        File folder = SchematicFiles.uploads(world.getMinecraftServer(), "exporter");
        File file = SchematicExport.save(folder, "a/box", world, pos, new BlockPos(4, 1, 1));
        File again = SchematicExport.save(folder, "a/box", world, pos, new BlockPos(1, 1, 1));
        if (file == null || again == null || !file.getName().equals("a_box.nbt") || !again.getName().equals("a_box_1.nbt")) {
            failures.add("saved schematics got the names " + file + " and " + again);
            return;
        }
        Schematic saved = SchematicFiles.load(file);
        if (saved == null || !saved.size().equals(new BlockPos(4, 1, 1)) || saved.blocks().size() != 3
            || saved.blocks().stream().noneMatch(info -> info.state().getBlock() == Blocks.CHEST && info.nbt() != null)
            || saved.blocks().stream().noneMatch(info -> info.state().getBlock() == Blocks.AIR
                && info.pos().equals(new BlockPos(2, 0, 0)))) {
            failures.add("a saved schematic read back as " + saved);
        }
        file.delete();
        again.delete();
        folder.delete();
        for (int i = 0; i < 3; i++) {
            world.setBlockState(pos.east(i), Blocks.AIR.getDefaultState(), 2);
        }
    }

    /** A turned schematic prints whole, pays for itself and keeps only what is safe. */
    private static void readPrint(WorldServer world, BlockPos pos, List<String> failures) {
        FakePlayer player = FakePlayerFactory.getMinecraft(world);
        try {
            File folder = SchematicFiles.uploads(world.getMinecraftServer(), player.getName());
            Files.createDirectories(folder.toPath());
            File file = new File(folder, "house.nbt");
            try (var out = Files.newOutputStream(file.toPath())) {
                CompressedStreamTools.writeCompressed(JsonToNBT.getTagFromJson(
                    "{DataVersion:1343,size:[3,2,1],palette:["
                        + "{Name:\"minecraft:stone\"},"
                        + "{Name:\"minecraft:wooden_door\",Properties:{facing:\"north\",half:\"lower\"}},"
                        + "{Name:\"minecraft:wooden_door\",Properties:{half:\"upper\"}},"
                        + "{Name:\"minecraft:torch\",Properties:{facing:\"up\"}},"
                        + "{Name:\"minecraft:double_stone_slab\",Properties:{variant:\"stone\"}},"
                        + "{Name:\"minecraft:chest\"}],"
                        + "blocks:[{pos:[0,1,0],state:3},{pos:[0,0,0],state:0},{pos:[1,0,0],state:1},"
                        + "{pos:[1,1,0],state:2},{pos:[2,0,0],state:4},"
                        + "{pos:[2,1,0],state:5,nbt:{id:\"minecraft:chest\",Items:[{Slot:0b,id:\"minecraft:diamond\",Count:64b,Damage:0s}]}}]}"),
                    out);
            }
            ItemStack stack = SchematicItem.create(AllItems.SCHEMATIC.get(), "house.nbt", player.getName(),
                new BlockPos(3, 2, 1));
            SchematicItem.deploy(stack, new SchematicItem.Placement(pos, Rotation.CLOCKWISE_90, Mirror.NONE));
            SchematicPrinter printer = SchematicPrinter.load(world, stack);
            Map<Item, Integer> spent = new HashMap<>();
            for (int i = 0; i < printer.size(); i++) {
                BlockPos target = printer.target(i);
                for (ItemStack item : printer.requirements(target)) {
                    spent.merge(item.getItem(), item.getCount(), Integer::sum);
                }
                printer.place(target);
            }
            Map<Item, Integer> expected = Map.of(Item.getItemFromBlock(Blocks.STONE), 1, Items.OAK_DOOR, 1,
                Item.getItemFromBlock(Blocks.TORCH), 1, Item.getItemFromBlock(Blocks.STONE_SLAB), 2,
                Item.getItemFromBlock(Blocks.CHEST), 1);
            if (!spent.equals(expected)) {
                failures.add("printing a house cost " + spent);
            }
            // Turned a quarter, the row runs along Z.
            if (world.getBlockState(pos).getBlock() != Blocks.STONE
                || world.getBlockState(pos.south()).getBlock() != Blocks.OAK_DOOR
                || world.getBlockState(pos.south().up()).getBlock() != Blocks.OAK_DOOR
                || world.getBlockState(pos.up()).getBlock() != Blocks.TORCH
                || world.getBlockState(pos.south(2)).getBlock() != Blocks.DOUBLE_STONE_SLAB) {
                failures.add("a printed house is wrong: " + world.getBlockState(pos) + " "
                    + world.getBlockState(pos.south()) + " " + world.getBlockState(pos.up()));
            }
            if (world.getTileEntity(pos.south(2).up()) instanceof TileEntityChest chest && !chest.isEmpty()) {
                failures.add("a printed chest came with its contents");
            }
            for (BlockPos printed : new BlockPos[] {pos.up(), pos.south(2).up(), pos.south().up(), pos.south(),
                pos, pos.south(2)}) {
                world.setBlockState(printed, Blocks.AIR.getDefaultState(), 2);
            }
            checkDeployerPrint(world, pos, stack, failures);
            Files.delete(file.toPath());
        } catch (IOException | NBTException e) {
            throw new IllegalStateException(e);
        }
    }

    /** A carried deployer builds from the schematic in its filter, and only with a supply. */
    private static void checkDeployerPrint(WorldServer world, BlockPos pos, ItemStack schematic, List<String> failures) {
        NBTTagCompound data = new NBTTagCompound();
        data.setTag("Filter", schematic.writeToNBT(new NBTTagCompound()));
        StructureBlockInfo deployer = new StructureBlockInfo(BlockPos.ORIGIN, AllBlocks.DEPLOYER.getDefaultState(), data);
        BearingContraption contraption = new BearingContraption();
        DeployerMovementBehaviour behaviour = new DeployerMovementBehaviour();
        behaviour.visitNewPosition(new MovementContext(world, deployer, contraption), pos);
        if (!world.isAirBlock(pos)) {
            failures.add("a deployer printed with nothing to print with");
        }
        NBTTagCompound crate = new NBTTagCompound();
        crate.setTag("Filter", new ItemStack(Blocks.STONE).writeToNBT(new NBTTagCompound()));
        contraption.getBlocks().put(BlockPos.ORIGIN.up(),
            new StructureBlockInfo(BlockPos.ORIGIN.up(), AllBlocks.CREATIVE_CRATE.getDefaultState(), crate));
        behaviour.visitNewPosition(new MovementContext(world, deployer, contraption), pos);
        if (world.getBlockState(pos).getBlock() != Blocks.STONE) {
            failures.add("a supplied deployer did not print: " + world.getBlockState(pos));
        }
        world.setBlockState(pos, Blocks.AIR.getDefaultState(), 2);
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
