/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.bearing;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.AllContraptionTypes;
import zone.rong.prompt.api.contraption.ContraptionType;
import zone.rong.prompt.content.contraptions.AssemblyException;
import zone.rong.prompt.content.contraptions.Contraption;

/**
 * What a bearing riding another contraption holds level.
 *
 * <p>This is a contraption on top of a contraption: the parent carries it as a passenger, and its
 * own yaw is the opposite of the parent's, so whatever is bolted to it never turns.
 */
public class StabilizedContraption extends Contraption {

    private EnumFacing facing = EnumFacing.UP;

    public StabilizedContraption() {}

    public StabilizedContraption(EnumFacing facing) {
        this.facing = facing;
    }

    public EnumFacing getFacing() {
        return this.facing;
    }

    @Override
    public ContraptionType getType() {
        return AllContraptionTypes.STABILIZED;
    }

    @Override
    public boolean assemble(World world, BlockPos pos) throws AssemblyException {
        if (!this.searchMovedStructure(world, pos.offset(this.facing), null)) {
            return false;
        }
        this.startMoving(world);
        return !this.blocks.isEmpty();
    }

    /** The bearing is part of the parent, so nothing here is pinned to the world. */
    @Override
    protected boolean isAnchoringBlockAt(BlockPos pos) {
        return false;
    }

    /** A stabilized structure cannot carry another one, which would have no end. */
    @Override
    public boolean canBeStabilized(EnumFacing facing, BlockPos localPos) {
        return false;
    }

    @Override
    public NBTTagCompound writeNBT(NBTTagCompound tag, boolean spawnPacket) {
        NBTTagCompound written = super.writeNBT(tag, spawnPacket);
        written.setInteger("Facing", this.facing.getIndex());
        return written;
    }

    @Override
    public void readNBT(World world, NBTTagCompound tag, boolean spawnPacket) {
        this.facing = EnumFacing.byIndex(tag.getInteger("Facing"));
        super.readNBT(world, tag, spawnPacket);
    }
}
