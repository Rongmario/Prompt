/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.entity;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.AllContraptionTypes;
import zone.rong.prompt.api.contraption.ContraptionType;
import zone.rong.prompt.content.contraptions.AssemblyException;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.contraptions.StructureBlockInfo;
import zone.rong.prompt.content.trains.bogey.AbstractBogeyBlock;
import zone.rong.prompt.foundation.utility.PromptLang;

/**
 * One carriage of a train: the blocks standing on a bogey, or spanning two of them.
 *
 * <p>Assembly counts the bogeys it captures, because that count is what tells the train how the
 * carriage rides. One bogey carries the carriage on a pivot, two carry it between them, and three
 * is not a carriage at all.
 */
public class CarriageContraption extends Contraption {

    private @Nullable EnumFacing assemblyDirection;

    /** Assembly only. The second bogey is where the carriage's trailing point sits. */
    private int bogeys;
    private @Nullable BlockPos secondBogeyPos;

    public CarriageContraption() {}

    public CarriageContraption(EnumFacing assemblyDirection) {
        this.assemblyDirection = assemblyDirection;
    }

    @Override
    public ContraptionType getType() {
        return AllContraptionTypes.CARRIAGE;
    }

    @Override
    public boolean assemble(World world, BlockPos pos) throws AssemblyException {
        if (!this.searchMovedStructure(world, pos, null)) {
            return false;
        }
        if (this.blocks.size() <= 1 || this.bogeys == 0) {
            return false;
        }
        if (this.bogeys > 2) {
            throw new AssemblyException(
                PromptLang.translateDirect("train_assembly.too_many_bogeys", this.bogeys));
        }
        return true;
    }

    @Override
    protected StructureBlockInfo capture(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof AbstractBogeyBlock) {
            this.bogeys++;
            if (this.bogeys == 2) {
                this.secondBogeyPos = pos;
            }
        }
        return super.capture(world, pos);
    }

    /** The carriage holds no anchor of its own: the train moves it, so nothing is pinned. */
    @Override
    protected boolean isAnchoringBlockAt(BlockPos pos) {
        return false;
    }

    @Override
    public boolean canBeStabilized(EnumFacing facing, BlockPos localPos) {
        return false;
    }

    public @Nullable EnumFacing getAssemblyDirection() {
        return this.assemblyDirection;
    }

    public @Nullable BlockPos getSecondBogeyPos() {
        return this.secondBogeyPos;
    }

    @Override
    public NBTTagCompound writeNBT(NBTTagCompound tag, boolean spawnPacket) {
        NBTTagCompound written = super.writeNBT(tag, spawnPacket);
        if (this.assemblyDirection != null) {
            written.setInteger("AssemblyDirection", this.assemblyDirection.getIndex());
        }
        return written;
    }

    @Override
    public void readNBT(World world, NBTTagCompound tag, boolean spawnPacket) {
        this.assemblyDirection = tag.hasKey("AssemblyDirection")
            ? EnumFacing.byIndex(tag.getInteger("AssemblyDirection")) : null;
        super.readNBT(world, tag, spawnPacket);
    }
}
