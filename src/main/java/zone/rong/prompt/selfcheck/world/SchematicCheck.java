/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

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
