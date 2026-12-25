/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.gantry;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.AllContraptionTypes;
import zone.rong.prompt.api.contraption.ContraptionType;
import zone.rong.prompt.content.contraptions.AssemblyException;
import zone.rong.prompt.content.contraptions.TranslatingContraption;

/**
 * What a gantry carriage carries. The carriage hangs off the side of its shaft, so the structure's
 * anchor is the carriage itself and the shaft behind it is what holds it in place.
 */
public class GantryContraption extends TranslatingContraption {

    private @Nullable EnumFacing facing;

    public GantryContraption() {}

    public GantryContraption(EnumFacing facing) {
        this.facing = facing;
    }

    @Override
    public ContraptionType getType() {
        return AllContraptionTypes.GANTRY;
    }

    public @Nullable EnumFacing getFacing() {
        return this.facing;
    }

    @Override
    public boolean assemble(World world, BlockPos pos) throws AssemblyException {
        if (!this.searchMovedStructure(world, pos, null)) {
            return false;
        }
        this.startMoving(world);
        return true;
    }

    /** The shaft the carriage is mounted on is what stays behind, not the carriage. */
    @Override
    protected boolean isAnchoringBlockAt(BlockPos pos) {
        return this.facing != null && super.isAnchoringBlockAt(pos.offset(this.facing));
    }

    @Override
    public NBTTagCompound writeNBT(NBTTagCompound tag, boolean spawnPacket) {
        NBTTagCompound written = super.writeNBT(tag, spawnPacket);
        if (this.facing != null) {
            written.setInteger("Facing", this.facing.getIndex());
        }
        return written;
    }

    @Override
    public void readNBT(World world, NBTTagCompound tag, boolean spawnPacket) {
        this.facing = EnumFacing.byIndex(tag.getInteger("Facing"));
        super.readNBT(world, tag, spawnPacket);
    }
}
