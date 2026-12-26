/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.pulley;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.AllContraptionTypes;
import zone.rong.prompt.api.contraption.ContraptionType;
import zone.rong.prompt.content.contraptions.AssemblyException;
import zone.rong.prompt.content.contraptions.TranslatingContraption;

/**
 * What a rope pulley carries: whatever was resting on the magnet.
 *
 * <p>The rope above the magnet is not part of the structure. Those blocks are the pulley's own
 * and are taken out of the world when it assembles, so the column between the pulley and the
 * magnet is excluded by {@link #isAnchoringBlockAt}.
 */
public class PulleyContraption extends TranslatingContraption {

    private int initialOffset;

    public PulleyContraption() {}

    public PulleyContraption(int initialOffset) {
        this.initialOffset = initialOffset;
    }

    @Override
    public ContraptionType getType() {
        return AllContraptionTypes.PULLEY;
    }

    public int getInitialOffset() {
        return this.initialOffset;
    }

    @Override
    public boolean assemble(World world, BlockPos pos) throws AssemblyException {
        if (!this.searchMovedStructure(world, pos, null)) {
            return false;
        }
        this.startMoving(world);
        return true;
    }

    @Override
    protected boolean isAnchoringBlockAt(BlockPos pos) {
        if (pos.getX() != this.anchor.getX() || pos.getZ() != this.anchor.getZ()) {
            return false;
        }
        int y = pos.getY();
        return y > this.anchor.getY() && y <= this.anchor.getY() + this.initialOffset + 1;
    }

    /** Another pulley level with this structure's own holds the platform too, and follows it. */
    @Override
    protected boolean isAnchoringBlockAt(World world, BlockPos pos) {
        if (super.isAnchoringBlockAt(world, pos)) {
            return true;
        }
        int pulleyY = this.anchor.getY() + this.initialOffset + 1;
        return pos.getY() == pulleyY && world.getBlockState(pos).getBlock() == world.getBlockState(
            new BlockPos(this.anchor.getX(), pulleyY, this.anchor.getZ())).getBlock();
    }

    @Override
    public NBTTagCompound writeNBT(NBTTagCompound tag, boolean spawnPacket) {
        NBTTagCompound written = super.writeNBT(tag, spawnPacket);
        written.setInteger("InitialOffset", this.initialOffset);
        return written;
    }

    @Override
    public void readNBT(World world, NBTTagCompound tag, boolean spawnPacket) {
        super.readNBT(world, tag, spawnPacket);
        this.initialOffset = tag.getInteger("InitialOffset");
    }
}
