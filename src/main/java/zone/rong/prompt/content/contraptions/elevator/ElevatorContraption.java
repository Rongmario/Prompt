/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.elevator;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.NBTTagList;
import zone.rong.prompt.content.contraptions.actors.contraptionControls.ElevatorFloorSelection;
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

    /** The floors as riders see them, bottom to top. */
    private List<Floor> floors = List.of();

    private int floorsVersion = -1;
    private int clientYTarget;

    public record Floor(int y, String shortName, String longName) {}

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
            throw new AssemblyException("no_contacts");
        }
        if (this.contacts > 1) {
            throw new AssemblyException("too_many_contacts");
        }
        ElevatorColumn column = ElevatorColumn.get(world, this.getGlobalColumn());
        if (column != null && column.isActive()) {
            throw new AssemblyException("column_conflict");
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

    public void call(World world, int contactY) {
        ElevatorColumn column = ElevatorColumn.get(world, this.getGlobalColumn());
        if (column == null || this.isTargetUnreachable(contactY)) {
            return;
        }
        BlockPos pos = column.contactAt(contactY);
        if (column.getContacts().contains(pos)
            && world.getBlockState(pos).getBlock() instanceof ElevatorContactBlock contact) {
            contact.callToContact(column, world, pos);
        }
    }

    public List<Floor> getFloors() {
        return this.floors;
    }

    /** The floor list, if the column's has changed since it was last asked for, else null. */
    public @Nullable List<Floor> updateFloors(World world) {
        ElevatorColumn column = ElevatorColumn.get(world, this.getGlobalColumn());
        if (column == null || column.getNamesVersion() == this.floorsVersion) {
            return null;
        }
        this.floorsVersion = column.getNamesVersion();
        this.floors = column.compileFloors();
        return this.floors;
    }

    public void setFloors(List<Floor> floors) {
        this.floors = floors;
        this.syncControlDisplays();
    }

    public int getClientYTarget() {
        return this.clientYTarget;
    }

    public void setClientYTarget(int clientYTarget) {
        if (this.clientYTarget != clientYTarget) {
            this.clientYTarget = clientYTarget;
            this.syncControlDisplays();
        }
    }

    /** Turns every console in the cabin to the floor being travelled to. */
    private void syncControlDisplays() {
        for (int i = 0; i < this.floors.size(); i++) {
            if (this.floors.get(i).y() != this.clientYTarget) {
                continue;
            }
            for (Actor actor : this.getActors()) {
                if (actor.context != null
                    && actor.context.temporaryData instanceof ElevatorFloorSelection selection) {
                    selection.currentIndex = i;
                }
            }
        }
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
        if (spawnPacket) {
            NBTTagList floorList = new NBTTagList();
            for (Floor floor : this.floors) {
                NBTTagCompound entry = new NBTTagCompound();
                entry.setInteger("Y", floor.y());
                entry.setString("Short", floor.shortName());
                entry.setString("Long", floor.longName());
                floorList.appendTag(entry);
            }
            written.setTag("Floors", floorList);
        }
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

        List<Floor> read = new ArrayList<>();
        NBTTagList floorList = tag.getTagList("Floors", 10);
        for (int i = 0; i < floorList.tagCount(); i++) {
            NBTTagCompound entry = floorList.getCompoundTagAt(i);
            read.add(new Floor(entry.getInteger("Y"), entry.getString("Short"), entry.getString("Long")));
        }
        this.floors = read;
    }
}
