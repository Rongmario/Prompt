/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.schematics;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import zone.rong.level.LightSource;
import zone.rong.level.MapBlockStore;
import zone.rong.level.ReadThrough;
import zone.rong.level.VirtualWorld;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.contraptions.StructureBlockInfo;
import zone.rong.prompt.content.contraptions.StructureTransform;
import zone.rong.prompt.content.schematics.SchematicItem.Placement;

/**
 * A schematic built in memory the way its placement turns it, with its block entities read.
 *
 * @param positions    where the schematic has blocks, in the placement's coordinates
 * @param blockEntities the block entities that could be made for them
 */
public record SchematicWorld(VirtualWorld world, List<BlockPos> positions, List<TileEntity> blockEntities) {

    private static final int FULL_BRIGHT = 0xF000F0;

    public static SchematicWorld build(World real, Schematic schematic, Placement placement) {
        VirtualWorld world = new VirtualWorld(real, new MapBlockStore(), ReadThrough.AIR,
            LightSource.constant(FULL_BRIGHT));
        StructureTransform transform = placement.transform();
        List<BlockPos> positions = new ArrayList<>(schematic.blocks().size());
        for (StructureBlockInfo info : schematic.blocks()) {
            BlockPos pos = placement.toWorld(info.pos());
            world.setBlockState(pos, transform.apply(info.state()), 2);
            positions.add(pos);
        }
        // Block entities are read once every block is down, since some look at their neighbours.
        List<TileEntity> blockEntities = new ArrayList<>();
        for (int i = 0; i < positions.size(); i++) {
            BlockPos pos = positions.get(i);
            IBlockState state = world.getBlockState(pos);
            if (!state.getBlock().hasTileEntity(state)) {
                continue;
            }
            try {
                TileEntity blockEntity = state.getBlock().createTileEntity(real, state);
                if (blockEntity == null) {
                    continue;
                }
                blockEntity.setWorld(world);
                blockEntity.setPos(pos);
                NBTTagCompound nbt = schematic.blocks().get(i).nbt();
                if (nbt != null) {
                    NBTTagCompound tag = nbt.copy();
                    tag.setInteger("x", pos.getX());
                    tag.setInteger("y", pos.getY());
                    tag.setInteger("z", pos.getZ());
                    blockEntity.readFromNBT(tag);
                    transform.apply(blockEntity);
                }
                world.setTileEntity(pos, blockEntity);
                blockEntities.add(blockEntity);
            } catch (RuntimeException e) {
                Prompt.LOGGER.warn("Could not read the block entity of {}", state, e);
            }
        }
        return new SchematicWorld(world, positions, blockEntities);
    }
}
