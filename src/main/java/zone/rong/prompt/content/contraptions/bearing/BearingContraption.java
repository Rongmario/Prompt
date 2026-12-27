/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.bearing;

import zone.rong.prompt.AllOreDictionary;
import net.minecraft.nbt.NBTUtil;
import zone.rong.prompt.AllBlocks;
import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.AllContraptionTypes;
import zone.rong.prompt.api.contraption.ContraptionType;
import zone.rong.prompt.content.contraptions.AssemblyException;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.contraptions.StructureBlockInfo;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/**
 * What a bearing turns. The anchor is the block in front of the bearing, so the structure spins
 * about the bearing's own centre rather than about itself.
 *
 * <p>Sails are counted as the structure is captured, because a windmill's generated speed is a
 * function of how many it has. Create reads a block tag for that; there are no tags here, so the
 * sail blocks and plain wool are named directly.
 */
public class BearingContraption extends Contraption {

    private int sailBlocks;
    private @Nullable EnumFacing facing;
    private boolean windmill;

    public BearingContraption() {}

    public BearingContraption(boolean windmill, EnumFacing facing) {
        this.windmill = windmill;
        this.facing = facing;
    }

    @Override
    public ContraptionType getType() {
        return AllContraptionTypes.BEARING;
    }

    public int getSailBlocks() {
        return this.sailBlocks;
    }

    public EnumFacing getFacing() {
        return this.facing;
    }

    @Override
    public boolean assemble(World world, BlockPos pos) throws AssemblyException {
        if (!this.searchMovedStructure(world, pos.offset(this.facing), null)) {
            return false;
        }
        this.startMoving(world);
        this.expandBoundsAroundAxis(this.facing.getAxis());
        if (this.windmill && this.sailBlocks < KineticsConfig.MINIMUM_WINDMILL_SAILS) {
            throw AssemblyException.notEnoughSails(this.sailBlocks);
        }
        return !this.blocks.isEmpty();
    }

    /** The bearing itself sits behind the anchor and stays in the world. */
    @Override
    protected boolean isAnchoringBlockAt(BlockPos pos) {
        return pos.equals(this.anchor.offset(this.facing.getOpposite()));
    }

    @Override
    protected void addBlock(BlockPos pos, StructureBlockInfo captured) {
        if (!this.blocks.containsKey(this.toLocalPos(pos)) && isSail(captured)) {
            this.sailBlocks++;
        }
        super.addBlock(pos, captured);
    }

    /**
     * A bearing on the same axis as this one is pointing holds its own structure level, since it
     * turns against this structure's rotation exactly. The bearing driving this one is excluded.
     */
    @Override
    public boolean canBeStabilized(EnumFacing facing, BlockPos localPos) {
        if (facing.getOpposite() == this.facing && BlockPos.ORIGIN.equals(localPos)) {
            return false;
        }
        return facing.getAxis() == this.facing.getAxis();
    }

    /** A copycat panel counts as whatever it wears. */
    private static boolean isSail(StructureBlockInfo captured) {
        IBlockState state = captured.state();
        if (state.getBlock() == AllBlocks.COPYCAT_PANEL.get() && captured.nbt() != null) {
            state = NBTUtil.readBlockState(captured.nbt().getCompoundTag("Material"));
        }
        return state.getBlock() instanceof SailBlock || state.getBlock() == Blocks.WOOL
            || AllOreDictionary.WINDMILL_SAILS.matches(state);
    }

    @Override
    public NBTTagCompound writeNBT(NBTTagCompound tag, boolean spawnPacket) {
        NBTTagCompound written = super.writeNBT(tag, spawnPacket);
        written.setInteger("Sails", this.sailBlocks);
        written.setInteger("Facing", this.facing.getIndex());
        return written;
    }

    @Override
    public void readNBT(World world, NBTTagCompound tag, boolean spawnPacket) {
        this.sailBlocks = tag.getInteger("Sails");
        this.facing = EnumFacing.byIndex(tag.getInteger("Facing"));
        super.readNBT(world, tag, spawnPacket);
    }
}
