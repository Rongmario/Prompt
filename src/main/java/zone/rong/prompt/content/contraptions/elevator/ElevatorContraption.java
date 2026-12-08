/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions.elevator;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.AllContraptionTypes;
import zone.rong.prompt.api.contraption.ContraptionType;
import zone.rong.prompt.content.contraptions.AssemblyException;
import zone.rong.prompt.content.contraptions.StructureBlockInfo;
import zone.rong.prompt.content.contraptions.elevator.ElevatorColumn.ColumnCoords;
import zone.rong.prompt.content.contraptions.pulley.PulleyContraption;
import zone.rong.prompt.content.redstone.contact.RedstoneContactBlock;

/**
 * An elevator platform. A pulley structure that carries exactly one sideways redstone contact, and
 * that contact is what ties the platform to a column of floors.
 *
 * <p>Exactly one, because the contact decides which column the platform belongs to. Two would make
 * that ambiguous, and none would leave the platform with no floors to stop at.
 */
public class ElevatorContraption extends PulleyContraption {

    public boolean arrived;

    private @Nullable ColumnCoords column;
    private int contactYOffset;

    /** The reach of the pulley's rope, so a floor outside it is never aimed for. */
    private int maxContactY;
    private int minContactY;

    private int contacts;

    public ElevatorContraption() {}

    public ElevatorContraption(int initialOffset) {
        super(initialOffset);
    }

    @Override
    public ContraptionType getType() {
        return AllContraptionTypes.ELEVATOR;
    }

    /** Null only on a save whose contact was lost, which leaves the platform with no floors. */
    public @Nullable ColumnCoords getGlobalColumn() {
        return this.column == null ? null : this.column.relative(this.anchor);
    }

    public int getContactYOffset() {
        return this.contactYOffset;
    }

    public void setContactRange(int maxContactY, int minContactY) {
        this.maxContactY = maxContactY;
        this.minContactY = minContactY;
    }

    @Override
    public boolean assemble(World world, BlockPos pos) throws AssemblyException {
        if (!this.searchMovedStructure(world, pos, null) || this.blocks.isEmpty()) {
            return false;
        }
        if (this.contacts == 0) {
            throw new AssemblyException("No elevator contact on the platform");
        }
        if (this.contacts > 1) {
            throw new AssemblyException("More than one elevator contact on the platform");
        }
        ElevatorColumn column = ElevatorColumn.get(world, this.getGlobalColumn());
        if (column != null && column.isActive()) {
            throw new AssemblyException("Another elevator already runs in this column");
        }
        this.startMoving(world);
        return true;
    }

    /** A sideways contact on the platform is what names the column, so capture latches onto it. */
    @Override
    protected StructureBlockInfo capture(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (!RedstoneContactBlock.isContact(state)) {
            return super.capture(world, pos);
        }
        EnumFacing facing = RedstoneContactBlock.facingOf(state);
        if (facing.getAxis() == EnumFacing.Axis.Y) {
            return super.capture(world, pos);
        }

        this.contacts++;
        BlockPos local = this.toLocalPos(pos.offset(facing));
        this.column = new ColumnCoords(local.getX(), local.getZ(), facing.getOpposite());
        this.contactYOffset = local.getY();

        return super.capture(world, pos);
    }

    /** Null while no floor has been called, or while the one called is out of the rope's reach. */
    public @Nullable Integer getCurrentTargetY(World world) {
        ElevatorColumn column = ElevatorColumn.get(world, this.getGlobalColumn());
        if (column == null || !column.isTargetAvailable()) {
            return null;
        }
        int target = column.getTargetedYLevel();
        return this.isTargetUnreachable(target) ? null : target;
    }

    public boolean isTargetUnreachable(int contactY) {
        return contactY < this.minContactY || contactY > this.maxContactY;
    }

    /** Tells the floor the platform just reached to power itself. */
    public void triggerFloor(World world, BlockPos contactPos) {
        if (world.getTileEntity(contactPos) instanceof ElevatorContactBlockEntity contact) {
            contact.activate();
        }
    }

    @Override
    public NBTTagCompound writeNBT(NBTTagCompound tag, boolean spawnPacket) {
        NBTTagCompound written = super.writeNBT(tag, spawnPacket);
        written.setBoolean("Arrived", this.arrived);
        if (this.column != null) {
            written.setTag("Column", this.column.write());
        }
        written.setInteger("ContactY", this.contactYOffset);
        written.setInteger("MaxContactY", this.maxContactY);
        written.setInteger("MinContactY", this.minContactY);
        return written;
    }

    @Override
    public void readNBT(World world, NBTTagCompound tag, boolean spawnPacket) {
        this.arrived = tag.getBoolean("Arrived");
        this.column = tag.hasKey("Column") ? ColumnCoords.read(tag.getCompoundTag("Column")) : null;
        this.contactYOffset = tag.getInteger("ContactY");
        this.maxContactY = tag.getInteger("MaxContactY");
        this.minContactY = tag.getInteger("MinContactY");
        super.readNBT(world, tag, spawnPacket);
    }
}
