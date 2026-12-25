/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.bearing;

import java.util.HashSet;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.AllContraptionTypes;
import zone.rong.prompt.api.contraption.ContraptionType;
import zone.rong.prompt.content.contraptions.AssemblyException;
import zone.rong.prompt.content.contraptions.Contraption;

/**
 * One hand of a clock.
 *
 * <p>A clockwork bearing assembles two of these at once. The hour hand takes everything it can
 * reach from the bearing, and the minute hand then starts one block past where the hour hand ended
 * and takes what is left, which is how a clock face ends up with two arms turning at two speeds.
 */
public class ClockworkContraption extends Contraption {

    /** How far along the bearing's facing a hand can start, in blocks. */
    private static final int MAX_ARM_LENGTH = 16;

    private EnumFacing facing = EnumFacing.NORTH;

    public HandType handType = HandType.HOUR;

    /** How many blocks past the bearing this hand starts. Zero for the hour hand. */
    public int offset;

    private final Set<BlockPos> ignored = new HashSet<>();

    /**
     * Assembles both hands, or returns null when the hour hand found nothing.
     *
     * @return the hour hand, and the minute hand when there is room for one
     */
    public static @Nullable Hands assembleClockworkAt(World world, BlockPos pos,
                                                      EnumFacing direction)
        throws AssemblyException {
        ClockworkContraption hourHand = new ClockworkContraption();
        hourHand.facing = direction;
        hourHand.handType = HandType.HOUR;
        if (!hourHand.assemble(world, pos)) {
            return null;
        }

        int hourArmLength = 0;
        for (int index = 0; index < MAX_ARM_LENGTH; index++) {
            if (!hourHand.getBlocks().containsKey(BlockPos.ORIGIN.offset(direction, index))) {
                hourArmLength = index;
                break;
            }
        }

        ClockworkContraption minuteHand = null;
        if (hourArmLength > 0) {
            minuteHand = new ClockworkContraption();
            minuteHand.facing = direction;
            minuteHand.handType = HandType.MINUTE;
            minuteHand.offset = hourArmLength;
            minuteHand.ignore(hourHand.getBlocks().keySet(), hourHand.anchor);
            if (!minuteHand.assemble(world, pos)) {
                return null;
            }
            if (minuteHand.getBlocks().isEmpty()) {
                minuteHand = null;
            }
        }

        hourHand.startMoving(world);
        hourHand.expandBoundsAroundAxis(direction.getAxis());
        if (minuteHand != null) {
            minuteHand.startMoving(world);
            minuteHand.expandBoundsAroundAxis(direction.getAxis());
        }
        return new Hands(hourHand, minuteHand);
    }

    private void ignore(Set<BlockPos> blocks, BlockPos anchor) {
        for (BlockPos localPos : blocks) {
            this.ignored.add(anchor.add(localPos));
        }
    }

    @Override
    public ContraptionType getType() {
        return AllContraptionTypes.CLOCKWORK;
    }

    @Override
    public boolean assemble(World world, BlockPos pos) throws AssemblyException {
        return this.searchMovedStructure(world, pos, this.facing);
    }

    /** A hand starts past its own offset, not at the bearing. */
    @Override
    public boolean searchMovedStructure(World world, BlockPos pos, @Nullable EnumFacing direction)
        throws AssemblyException {
        return super.searchMovedStructure(world, pos.offset(this.facing, this.offset + 1), null);
    }

    @Override
    protected boolean shouldIgnore(BlockPos pos) {
        return this.ignored.contains(pos);
    }

    @Override
    protected boolean isAnchoringBlockAt(BlockPos pos) {
        return pos.equals(this.anchor.offset(this.facing.getOpposite(), this.offset + 1));
    }

    /** A bearing on a hand holds its own structure level, except where the hand is attached. */
    @Override
    public boolean canBeStabilized(EnumFacing facing, BlockPos localPos) {
        if (BlockPos.ORIGIN.equals(localPos) || BlockPos.ORIGIN.equals(localPos.offset(facing))) {
            return false;
        }
        return facing.getAxis() == this.facing.getAxis();
    }

    @Override
    public NBTTagCompound writeNBT(NBTTagCompound tag, boolean spawnPacket) {
        NBTTagCompound written = super.writeNBT(tag, spawnPacket);
        written.setInteger("Facing", this.facing.getIndex());
        written.setInteger("Offset", this.offset);
        written.setInteger("HandType", this.handType.ordinal());
        return written;
    }

    @Override
    public void readNBT(World world, NBTTagCompound tag, boolean spawnPacket) {
        this.facing = EnumFacing.byIndex(tag.getInteger("Facing"));
        this.offset = tag.getInteger("Offset");
        this.handType = HandType.values()[tag.getInteger("HandType")];
        super.readNBT(world, tag, spawnPacket);
    }

    public enum HandType {
        HOUR, MINUTE
    }

    public record Hands(ClockworkContraption hourHand, @Nullable ClockworkContraption minuteHand) {}
}
