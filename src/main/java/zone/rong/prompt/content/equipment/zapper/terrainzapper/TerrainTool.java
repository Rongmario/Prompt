/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.zapper.terrainzapper;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** What the worldshaper does to the blocks of its brush. */
public enum TerrainTool {

    FILL, PLACE, REPLACE, CLEAR, FLATTEN, OVERLAY;

    public boolean needsBlock() {
        return this != CLEAR && this != FLATTEN;
    }

    /** @param data what the picked block held, for the few blocks whose data is copied */
    public void apply(World world, List<BlockPos> positions, EnumFacing face, IBlockState state,
                      @Nullable NBTTagCompound data) {
        if (this == FLATTEN) {
            FlattenTool.apply(world, positions, face);
            return;
        }
        for (BlockPos pos : positions) {
            BlockPos at = pos;
            switch (this) {
                case CLEAR -> {
                    world.setBlockState(at, Blocks.AIR.getDefaultState(), 3);
                    continue;
                }
                case FILL -> {
                    if (!replaceable(world, at)) {
                        continue;
                    }
                }
                case REPLACE -> {
                    if (replaceable(world, at)) {
                        continue;
                    }
                }
                case OVERLAY -> {
                    at = at.up();
                    if (replaceable(world, pos) || world.getBlockState(pos) == state
                        || !replaceable(world, at)) {
                        continue;
                    }
                }
                default -> { }
            }
            world.setBlockState(at, state, 3);
            TileEntity placed = data == null ? null : world.getTileEntity(at);
            if (placed != null) {
                NBTTagCompound copy = data.copy();
                copy.setInteger("x", at.getX());
                copy.setInteger("y", at.getY());
                copy.setInteger("z", at.getZ());
                placed.readFromNBT(copy);
                placed.markDirty();
                world.notifyBlockUpdate(at, state, state, 3);
            }
        }
    }

    private static boolean replaceable(World world, BlockPos pos) {
        return world.getBlockState(pos).getBlock().isReplaceable(world, pos);
    }
}
