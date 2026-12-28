/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.entity;

import zone.rong.prompt.content.processing.burner.BlazeBurnerBlock;
import zone.rong.prompt.content.processing.burner.HeatLevel;
import zone.rong.prompt.content.contraptions.actors.controls.ControlsBlock;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTBase;
import java.util.Map;
import java.util.HashMap;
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

    public final ArrivalSoundQueue soundQueue = new ArrivalSoundQueue();

    /** Bits saying which way along the train someone or something can drive. */
    public static final int FORWARD = 1;
    public static final int BACKWARD = 2;

    private int controls;
    private int blockConductors;
    private final Map<BlockPos, Integer> conductorSeats = new HashMap<>();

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
        this.findControls();
        return true;
    }

    private void findControls() throws AssemblyException {
        EnumFacing.Axis axis = this.assemblyDirection.getAxis();
        for (Map.Entry<BlockPos, StructureBlockInfo> block : this.blocks.entrySet()) {
            IBlockState state = block.getValue().state();
            if (state.getBlock() instanceof ControlsBlock) {
                EnumFacing facing = state.getValue(ControlsBlock.FACING);
                if (facing.getAxis() != axis) {
                    throw new AssemblyException(
                        PromptLang.translateDirect("train_assembly.sideways_controls"));
                }
                this.controls |= facing == this.assemblyDirection ? FORWARD : BACKWARD;
            }
            if (state.getBlock() instanceof BlazeBurnerBlock
                && state.getValue(BlazeBurnerBlock.HEAT_LEVEL)
                != HeatLevel.NONE) {
                this.blockConductors |= this.controlledSides(block.getKey());
            }
        }
        for (BlockPos seat : this.getSeats()) {
            int sides = this.controlledSides(seat);
            if (sides != 0) {
                this.conductorSeats.put(seat, sides);
            }
        }
    }

    /** Which ways a driver at {@code pos} has controls in front of them. */
    private int controlledSides(BlockPos pos) {
        int sides = 0;
        for (EnumFacing direction : new EnumFacing[] {
            this.assemblyDirection, this.assemblyDirection.getOpposite() }) {
            StructureBlockInfo info = this.blocks.get(pos.offset(direction));
            if (info != null && info.state().getBlock() instanceof ControlsBlock
                && info.state().getValue(ControlsBlock.FACING) == direction.getOpposite()) {
                sides |= direction == this.assemblyDirection ? BACKWARD : FORWARD;
            }
        }
        return sides;
    }

    /** The sides this carriage has controls for. */
    public int getControls() {
        return this.controls;
    }

    /** The sides a blaze burner can drive, which needs nobody aboard. */
    public int getBlockConductors() {
        return this.blockConductors;
    }

    public int getConductorSides(BlockPos seat) {
        return this.conductorSeats.getOrDefault(seat, 0);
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
        if (ArrivalSoundQueue.isPlayable(state) && this.assemblyDirection != null) {
            BlockPos local = this.toLocalPos(pos);
            this.soundQueue.add(local.getX() * this.assemblyDirection.getXOffset()
                + local.getZ() * this.assemblyDirection.getZOffset(), local);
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
        written.setInteger("Controls", this.controls);
        written.setInteger("BlockConductors", this.blockConductors);
        NBTTagList seats = new NBTTagList();
        this.conductorSeats.forEach((pos, sides) -> {
            NBTTagCompound entry = NBTUtil.createPosTag(pos);
            entry.setInteger("Sides", sides);
            seats.appendTag(entry);
        });
        written.setTag("ConductorSeats", seats);
        written.setTag("SoundQueue", this.soundQueue.write());
        return written;
    }

    @Override
    public void readNBT(World world, NBTTagCompound tag, boolean spawnPacket) {
        this.assemblyDirection = tag.hasKey("AssemblyDirection")
            ? EnumFacing.byIndex(tag.getInteger("AssemblyDirection")) : null;
        this.controls = tag.getInteger("Controls");
        this.blockConductors = tag.getInteger("BlockConductors");
        this.conductorSeats.clear();
        for (NBTBase seat : tag.getTagList("ConductorSeats", 10)) {
            NBTTagCompound entry = (NBTTagCompound) seat;
            this.conductorSeats.put(NBTUtil.getPosFromTag(entry), entry.getInteger("Sides"));
        }
        this.soundQueue.read(tag.getCompoundTag("SoundQueue"));
        super.readNBT(world, tag, spawnPacket);
    }
}
