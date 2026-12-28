/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.belt;

import zone.rong.prompt.AllBlocks;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.block.Block;
import zone.rong.prompt.foundation.blockEntity.behaviour.inventory.VersionedInventoryTrackerBehaviour;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.entity.Entity;
import zone.rong.prompt.content.kinetics.belt.transport.BeltMovementHandler;
import zone.rong.prompt.content.kinetics.belt.transport.BeltMovementHandler.TransportedEntityInfo;
import java.util.List;
import java.util.function.Function;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3i;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;
import zone.rong.prompt.content.kinetics.base.IRotate;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import zone.rong.prompt.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import zone.rong.prompt.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import zone.rong.prompt.content.kinetics.belt.transport.BeltInventory;
import zone.rong.prompt.content.kinetics.belt.transport.ItemHandlerBeltSegment;
import zone.rong.prompt.content.kinetics.belt.transport.TransportedItemStack;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * One block of a belt run.
 *
 * <p>A run has one controller, the segment at its start. Every other segment points at it and
 * knows its own index, which is how a position along the run is addressed. The controller owns the
 * inventory and ticks it, so items are moved once per run rather than once per block.
 *
 * <p>The whole run turns at one speed. Create gets that from {@link #propagateRotationTo}
 * answering with a ratio of 1 for any belt sharing a controller, rather than from any geometry.
 */
public class BeltBlockEntity extends KineticBlockEntity {

    public enum CasingType {
        NONE, ANDESITE, BRASS
    }

    public CasingType casing = CasingType.NONE;

    /** Whether a block standing on a cased belt calls for the cover over it. */
    public boolean covered;

    public @Nullable EnumDyeColor color;

    /** For the inventory behind a funnel that last refused what rides this belt. */
    public VersionedInventoryTrackerBehaviour versions;

    public int beltLength;
    public int index;

    protected BlockPos controller;
    protected BeltInventory inventory;
    protected IItemHandler itemHandler;

    /** On the controller, the entities the run is carrying. */
    private final Map<Entity, TransportedEntityInfo> passengers = new HashMap<>();

    /** What this segment was, once it breaks. The world has already put something else there. */
    IBlockState brokenState;

    public BeltBlockEntity() {
        this.controller = BlockPos.ORIGIN;
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(this.versions = new VersionedInventoryTrackerBehaviour(this));
        behaviours.add(new DirectBeltInputBehaviour(this)
            .onlyInsertWhen(this::canInsertFrom)
            .setInsertionHandler(this::tryInsertingFromSide)
            .considerOccupiedWhen(this::isOccupied));
        behaviours.add(new TransportedItemStackHandlerBehaviour(this, this::applyToAllItems));
    }

    private void applyToAllItems(float maxDistanceFromCenter,
                                 Function<TransportedItemStack, TransportedResult> processFunction) {
        BeltBlockEntity controllerBE = this.getControllerBE();
        if (controllerBE != null && controllerBE.getInventory() != null) {
            controllerBE.getInventory()
                .applyToEachWithin(this.index + 0.5F, maxDistanceFromCenter, processFunction);
        }
    }

    /** Items thrown off a breaking run still have to be placed along it. */
    @Override
    public IBlockState getBlockState() {
        return this.brokenState != null ? this.brokenState : super.getBlockState();
    }

    @Override
    public void tick() {
        if (this.beltLength == 0) {
            BeltBlock.initBelt(this.world, this.pos);
        }

        super.tick();

        if (!BeltBlock.isBelt(this.getBlockState())) {
            return;
        }
        this.initializeItemHandler();

        if (!this.isController()) {
            return;
        }
        this.getInventory().tick();
        this.moveEntities();
    }

    private void moveEntities() {
        if (this.getSpeed() == 0) {
            return;
        }
        int grace = BeltBlock.getSlope(this.getBlockState()) == BeltSlope.HORIZONTAL ? 1 : 3;
        this.passengers.entrySet().removeIf(passenger -> {
            Entity entity = passenger.getKey();
            TransportedEntityInfo info = passenger.getValue();
            if (!BeltMovementHandler.canBeTransported(entity)
                || info.getTicksSinceLastCollision() > grace) {
                return true;
            }
            info.tick();
            BeltMovementHandler.transportEntity(this, entity, info);
            return false;
        });
    }

    boolean isCarrying(Entity entity) {
        return this.passengers.containsKey(entity);
    }

    void carry(Entity entity, BlockPos pos, IBlockState state) {
        TransportedEntityInfo info = this.passengers.get(entity);
        if (info == null) {
            this.passengers.put(entity, new TransportedEntityInfo(pos, state));
            entity.onGround = true;
        } else if (info.getTicksSinceLastCollision() != 0 || pos.equals(new BlockPos(entity))) {
            info.refresh(pos, state);
        }
    }

    /** Leaves the segment without a run, to be walked again. */
    void dismantle() {
        this.beltLength = 0;
        this.controller = null;
        this.inventory = null;
        this.itemHandler = null;
    }

    /**
     * Only the controller pays, so a long run costs what one belt costs.
     */
    @Override
    public float calculateStressApplied() {
        return this.isController() ? super.calculateStressApplied() : 0;
    }

    @Override
    public void destroy() {
        super.destroy();
        if (this.isController()) {
            this.getInventory().ejectAll();
        }
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        if (this.controller != null) {
            tag.setLong("Controller", this.controller.toLong());
        }
        tag.setBoolean("IsController", this.isController());
        tag.setInteger("Length", this.beltLength);
        tag.setInteger("Index", this.index);
        this.writeLook(tag);
        if (this.isController()) {
            tag.setTag("Inventory", this.getInventory().write());
        }
        return super.write(tag, clientPacket);
    }

    /** A schematic carries what the belt wears, not what rides it. */
    @Override
    public void writeSafe(NBTTagCompound tag) {
        super.writeSafe(tag);
        this.writeLook(tag);
    }

    private void writeLook(NBTTagCompound tag) {
        tag.setString("Casing", this.casing.name());
        tag.setBoolean("Covered", this.covered);
        if (this.color != null) {
            tag.setInteger("Dye", this.color.getMetadata());
        }
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);

        if (tag.getBoolean("IsController")) {
            this.controller = this.pos;
        }
        this.casing = tag.hasKey("Casing") ? CasingType.valueOf(tag.getString("Casing")) : CasingType.NONE;
        this.covered = tag.getBoolean("Covered");
        this.color = tag.hasKey("Dye") ? EnumDyeColor.byMetadata(tag.getInteger("Dye")) : null;

        if (!this.wasMoved) {
            if (!this.isController()) {
                this.controller = tag.hasKey("Controller") ? BlockPos.fromLong(tag.getLong("Controller")) : null;
            }
            this.index = tag.getInteger("Index");
            this.beltLength = tag.getInteger("Length");
        }

        if (this.isController()) {
            this.getInventory().read(tag.getCompoundTag("Inventory"));
        }
    }

    @Override
    public void clearKineticInformation() {
        super.clearKineticInformation();
        this.beltLength = 0;
        this.index = 0;
        this.controller = null;
        this.itemHandler = null;
    }

    /**
     * The handler is one slot onto this segment, backed by the whole run's inventory, so it cannot
     * exist until the run knows its controller.
     */
    protected void initializeItemHandler() {
        if (this.world.isRemote || this.itemHandler != null) {
            return;
        }
        if (this.beltLength == 0 || this.controller == null || !this.world.isBlockLoaded(this.controller)) {
            return;
        }
        BeltBlockEntity controllerBE = BeltHelper.getSegmentBE(this.world, this.controller);
        if (controllerBE == null || controllerBE.getInventory() == null) {
            return;
        }
        this.itemHandler = new ItemHandlerBeltSegment(controllerBE.getInventory(), this.index);
    }

    @Override
    public boolean hasCapability(net.minecraftforge.common.capabilities.Capability<?> capability,
                                 @Nullable EnumFacing facing) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return BeltBlock.canTransportObjects(this.getBlockState()) && this.itemHandler != null;
        }
        return super.hasCapability(capability, facing);
    }

    @Override
    public <T> T getCapability(net.minecraftforge.common.capabilities.Capability<T> capability,
                               @Nullable EnumFacing facing) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY
            && BeltBlock.canTransportObjects(this.getBlockState()) && this.itemHandler != null) {
            return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(this.itemHandler);
        }
        return super.getCapability(capability, facing);
    }

    private boolean canInsertFrom(EnumFacing side) {
        if (this.getSpeed() == 0 || !BeltBlock.canTransportObjects(this.getBlockState())) {
            return false;
        }
        return this.getMovementFacing() != side.getOpposite();
    }

    private boolean isOccupied(EnumFacing side) {
        BeltBlockEntity controllerBE = this.getControllerBE();
        if (controllerBE == null || controllerBE.getInventory() == null) {
            return true;
        }
        if (this.getSpeed() == 0 || this.getMovementFacing() == side.getOpposite()) {
            return true;
        }
        return !controllerBE.getInventory().canInsertAtFromSide(this.index, side);
    }

    /**
     * An item handed to this segment from a neighbour. Coming in from the side it lands off centre
     * and drifts in, coming in from behind it lands just before this segment so the hand over looks
     * continuous.
     */
    private ItemStack tryInsertingFromSide(TransportedItemStack transported, EnumFacing side, boolean simulate) {
        ItemStack inserted = transported.stack;
        if (!BeltBlock.canTransportObjects(this.getBlockState())) {
            return inserted;
        }
        BeltBlockEntity controllerBE = this.getControllerBE();
        if (controllerBE == null || controllerBE.getInventory() == null) {
            return inserted;
        }
        if (this.isOccupied(side)) {
            return inserted;
        }
        if (simulate) {
            return ItemStack.EMPTY;
        }

        transported = transported.copy();
        transported.beltPosition =
            this.index + 0.5F - Math.signum(this.getDirectionAwareBeltMovementSpeed()) / 16.0F;

        EnumFacing movementFacing = this.getMovementFacing();
        if (!side.getAxis().isVertical()) {
            if (movementFacing != side) {
                transported.sideOffset = side.getAxisDirection().getOffset() * 0.675F;
                if (side.getAxis() == EnumFacing.Axis.X) {
                    transported.sideOffset *= -1;
                }
            } else {
                float extraOffset = transported.prevBeltPosition != 0
                    && BeltHelper.getSegmentBE(this.world, this.pos.offset(movementFacing.getOpposite())) != null
                        ? 0.26F : 0;
                transported.beltPosition = this.getDirectionAwareBeltMovementSpeed() > 0
                    ? this.index - extraOffset
                    : this.index + 1 + extraOffset;
            }
        }

        transported.prevSideOffset = transported.sideOffset;
        transported.insertedAt = this.index;
        transported.insertedFrom = side;
        transported.prevBeltPosition = transported.beltPosition;

        controllerBE.getInventory().addItem(transported);
        controllerBE.markDirty();
        controllerBE.sendData();
        return ItemStack.EMPTY;
    }

    public @Nullable BlockPos getControllerPos() {
        return this.controller;
    }

    public BeltBlockEntity getControllerBE() {
        if (this.controller == null || !this.world.isBlockLoaded(this.controller)) {
            return null;
        }
        return BeltHelper.getSegmentBE(this.world, this.controller);
    }

    public void setController(BlockPos controller) {
        this.controller = controller;
    }

    public BlockPos getController() {
        return this.controller == null ? this.pos : this.controller;
    }

    public boolean isController() {
        return this.controller != null && this.pos.equals(this.controller);
    }

    /**
     * The run's items, which only the controller holds. A segment asks its controller for them.
     */
    public @Nullable BeltInventory getInventory() {
        if (!this.isController()) {
            BeltBlockEntity controllerBE = this.getControllerBE();
            return controllerBE == null ? null : controllerBE.getInventory();
        }
        if (this.inventory == null) {
            this.inventory = new BeltInventory(this);
        }
        return this.inventory;
    }

    /**
     * Create's own scale. A belt surface moves one block every 480 units of rotation speed.
     */
    public float getBeltMovementSpeed() {
        return this.getSpeed() / 480.0F;
    }

    public float getDirectionAwareBeltMovementSpeed() {
        EnumFacing facing = this.getBeltFacing();
        int offset = facing.getAxisDirection().getOffset();
        if (facing.getAxis() == EnumFacing.Axis.X) {
            offset *= -1;
        }
        return this.getBeltMovementSpeed() * offset;
    }

    /** Dyes the whole run, or washes it with no colour. Says whether that changed anything. */
    public boolean applyColor(@Nullable EnumDyeColor dye) {
        if (this.color == dye) {
            return false;
        }
        if (this.world.isRemote) {
            return true;
        }
        for (BlockPos segment : BeltBlock.getBeltChain(this.world, this.getController())) {
            BeltBlockEntity belt = BeltHelper.getSegmentBE(this.world, segment);
            if (belt != null) {
                belt.color = dye;
                belt.markDirty();
                belt.sendData();
            }
        }
        return true;
    }

    public void setCasingType(CasingType type) {
        if (this.casing == type || this.world.isRemote) {
            return;
        }
        if (this.casing != CasingType.NONE) {
            Block worn = this.casing == CasingType.ANDESITE
                ? AllBlocks.ANDESITE_CASING.get() : AllBlocks.BRASS_CASING.get();
            this.world.playEvent(2001, this.pos, Block.getStateId(worn.getDefaultState()));
        }
        this.casing = type;
        this.markDirty();
        this.sendData();
    }

    public void setCovered(boolean covered) {
        if (this.covered != covered) {
            this.covered = covered;
            this.markDirty();
            this.sendData();
        }
    }

    public boolean hasPulley() {
        IBlockState state = this.getBlockState();
        return BeltBlock.isBelt(state) && state.getValue(BeltBlock.PART) != BeltPart.MIDDLE;
    }

    /**
     * Which way the surface carries things, as a unit step. Zero while the run is stopped.
     *
     * @param firstHalf which half of a segment is being asked about, since a sloped run changes
     *                  height halfway across its end blocks
     */
    public Vec3i getMovementDirection(boolean firstHalf) {
        return this.getMovementDirection(firstHalf, false);
    }

    public Vec3i getBeltChainDirection() {
        return this.getMovementDirection(true, true);
    }

    protected Vec3i getMovementDirection(boolean firstHalf, boolean ignoreHalves) {
        if (this.getSpeed() == 0) {
            return BlockPos.ORIGIN;
        }

        IBlockState state = this.getBlockState();
        EnumFacing beltFacing = state.getValue(HorizontalKineticBlock.HORIZONTAL_FACING);
        BeltSlope beltSlope = BeltBlock.getSlope(state);
        BeltPart part = state.getValue(BeltBlock.PART);
        EnumFacing.Axis axis = beltFacing.getAxis();

        EnumFacing movementFacing = EnumFacing.getFacingFromAxis(
            axis == EnumFacing.Axis.X ? EnumFacing.AxisDirection.NEGATIVE : EnumFacing.AxisDirection.POSITIVE,
            axis);
        if (this.getSpeed() < 0) {
            movementFacing = movementFacing.getOpposite();
        }
        Vec3i movement = movementFacing.getDirectionVec();

        boolean slopeBeforeHalf =
            (part == BeltPart.END) == (beltFacing.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE);
        boolean onSlope = beltSlope != BeltSlope.HORIZONTAL
            && (part == BeltPart.MIDDLE || slopeBeforeHalf == firstHalf || ignoreHalves);
        if (!onSlope) {
            return movement;
        }

        boolean movingUp = beltSlope == (movementFacing == beltFacing ? BeltSlope.UPWARD : BeltSlope.DOWNWARD);
        return new Vec3i(movement.getX(), movingUp ? 1 : -1, movement.getZ());
    }

    public EnumFacing getMovementFacing() {
        EnumFacing.Axis axis = this.getBeltFacing().getAxis();
        boolean negative = this.getBeltMovementSpeed() < 0 ^ axis == EnumFacing.Axis.X;
        return EnumFacing.getFacingFromAxis(
            negative ? EnumFacing.AxisDirection.NEGATIVE : EnumFacing.AxisDirection.POSITIVE, axis);
    }

    public EnumFacing getBeltFacing() {
        return this.getBlockState().getValue(HorizontalKineticBlock.HORIZONTAL_FACING);
    }

    /**
     * A sloped run reaches its next segment across a corner, so the propagator has to look there.
     */
    @Override
    protected boolean canPropagateDiagonally(IRotate block, IBlockState state) {
        return BeltBlock.getSlope(state).isDiagonal();
    }

    @Override
    public float propagateRotationTo(KineticBlockEntity target, IBlockState stateFrom, IBlockState stateTo,
                                     BlockPos diff, boolean connectedByAxis, boolean connectedByGears) {
        if (target instanceof BeltBlockEntity belt && !connectedByAxis) {
            return this.getController().equals(belt.getController()) ? 1 : 0;
        }
        return 0;
    }
}
