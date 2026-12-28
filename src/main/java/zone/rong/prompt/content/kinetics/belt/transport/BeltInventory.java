/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.belt.transport;

import zone.rong.prompt.foundation.utility.ServerSpeedProvider;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.function.Function;

import javax.annotation.Nullable;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;
import zone.rong.prompt.content.kinetics.belt.BeltBlock;
import zone.rong.prompt.content.kinetics.belt.BeltBlockEntity;
import zone.rong.prompt.content.kinetics.belt.BeltHelper;
import zone.rong.prompt.content.kinetics.belt.BeltSlope;
import zone.rong.prompt.content.kinetics.belt.behaviour.BeltProcessingBehaviour;
import zone.rong.prompt.content.kinetics.belt.behaviour.BeltProcessingBehaviour.ProcessingResult;
import zone.rong.prompt.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import zone.rong.prompt.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import zone.rong.prompt.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * The items riding one belt run. Only the run's controller holds one.
 *
 * <p>The list is kept sorted along the belt, furthest first, so an item only has to look at the
 * one ahead of it to keep its spacing. That ordering flips when the belt reverses, which is why
 * {@code beltMovementPositive} is tracked rather than read from the speed each time.
 *
 * <p>Insertions and removals are queued and applied at the start of the next tick, because the
 * walk below holds an iterator over the list.
 */
public class BeltInventory {

    /** How far apart two items ride, in blocks. */
    private static final float SPACING = 1.0F;

    final BeltBlockEntity belt;
    private final List<TransportedItemStack> items = new LinkedList<>();
    private final List<TransportedItemStack> toInsert = new LinkedList<>();
    final List<TransportedItemStack> toRemove = new LinkedList<>();

    boolean beltMovementPositive;

    public BeltInventory(BeltBlockEntity belt) {
        this.belt = belt;
    }

    public void tick() {
        if (!this.toInsert.isEmpty() || !this.toRemove.isEmpty()) {
            this.toInsert.forEach(this::insert);
            this.toInsert.clear();
            this.items.removeAll(this.toRemove);
            this.toRemove.clear();
            this.belt.notifyUpdate();
        }

        if (this.belt.getSpeed() == 0) {
            return;
        }

        if (this.beltMovementPositive != this.belt.getDirectionAwareBeltMovementSpeed() > 0) {
            this.beltMovementPositive = !this.beltMovementPositive;
            Collections.reverse(this.items);
            this.belt.notifyUpdate();
        }

        float beltSpeed = this.belt.getDirectionAwareBeltMovementSpeed();
        EnumFacing movementFacing = this.belt.getMovementFacing();
        World world = this.belt.getWorld();
        boolean onClient = world.isRemote;
        boolean horizontal = BeltBlock.getSlope(this.belt.getBlockState()) == BeltSlope.HORIZONTAL;

        Ending ending = Ending.UNRESOLVED;
        TransportedItemStack stackInFront = null;
        TransportedItemStack currentItem = null;
        Iterator<TransportedItemStack> iterator = this.items.iterator();

        while (iterator.hasNext()) {
            stackInFront = currentItem;
            currentItem = iterator.next();
            currentItem.prevBeltPosition = currentItem.beltPosition;
            currentItem.prevSideOffset = currentItem.sideOffset;

            if (currentItem.stack.isEmpty()) {
                iterator.remove();
                currentItem = null;
                continue;
            }

            if (onClient && currentItem.locked) {
                continue;
            }
            if (currentItem.lockedExternally) {
                currentItem.lockedExternally = false;
                continue;
            }

            float movement = onClient ? beltSpeed * ServerSpeedProvider.get() : beltSpeed;
            boolean noMovement = false;
            float currentPos = currentItem.beltPosition;

            if (stackInFront != null) {
                float diff = stackInFront.beltPosition - currentPos;
                if (Math.abs(diff) <= SPACING) {
                    noMovement = true;
                }
                movement = this.beltMovementPositive
                    ? Math.min(movement, diff - SPACING)
                    : Math.max(movement, diff + SPACING);
            }

            float diffToEnd = this.beltMovementPositive ? this.belt.beltLength - currentPos : -currentPos;
            if (Math.abs(diffToEnd) < Math.abs(movement) + 1) {
                if (ending == Ending.UNRESOLVED) {
                    ending = this.resolveEnding();
                }
                diffToEnd += this.beltMovementPositive ? -ending.margin : ending.margin;
            }
            float limitedMovement = this.beltMovementPositive
                ? Math.min(movement, diffToEnd)
                : Math.max(movement, diffToEnd);

            float nextOffset = currentPos + limitedMovement;

            if (!onClient && horizontal) {
                ItemStack before = currentItem.stack;
                if (this.processAndCheckIfRemoved(currentItem, nextOffset, noMovement)) {
                    iterator.remove();
                    this.belt.notifyUpdate();
                    continue;
                }
                if (before != currentItem.stack) {
                    this.belt.notifyUpdate();
                }
                if (currentItem.locked) {
                    continue;
                }
            }

            if (BeltFunnelInteractionHandler.checkForFunnels(this, currentItem, nextOffset)) {
                continue;
            }
            if (BeltCrusherInteractionHandler.checkForCrushers(this, currentItem, nextOffset)) {
                continue;
            }
            if (BeltTunnelInteractionHandler.flapTunnelsAndCheckIfStuck(this, currentItem,
                nextOffset)) {
                continue;
            }

            if (noMovement) {
                continue;
            }

            currentItem.beltPosition += limitedMovement;
            float diffToMiddle = currentItem.getTargetSideOffset() - currentItem.sideOffset;
            currentItem.sideOffset += MathHelper.clamp(diffToMiddle * Math.abs(limitedMovement) * 6.0F,
                -Math.abs(diffToMiddle), Math.abs(diffToMiddle));

            // Still travelling, so the end of the run does not come into it yet.
            if (limitedMovement == movement || onClient) {
                continue;
            }

            if (ending == Ending.BLOCKED) {
                continue;
            }

            if (ending == Ending.INSERT) {
                BlockPos nextPosition = BeltHelper.getPositionForOffset(this.belt,
                    this.beltMovementPositive ? this.belt.beltLength : -1);
                DirectBeltInputBehaviour input =
                    BlockEntityBehaviour.get(world, nextPosition, DirectBeltInputBehaviour.TYPE);
                if (input == null || !input.canInsertFromSide(movementFacing)) {
                    continue;
                }

                ItemStack remainder = input.handleInsertion(currentItem, movementFacing, false);
                if (ItemStack.areItemStacksEqual(remainder, currentItem.stack)) {
                    continue;
                }

                currentItem.stack = remainder;
                if (remainder.isEmpty()) {
                    iterator.remove();
                }
                this.belt.notifyUpdate();
                continue;
            }

            this.eject(currentItem);
            iterator.remove();
            this.belt.notifyUpdate();
        }
    }

    /** Hands the item to the machine two blocks above the belt, or to one it is about to pass. */
    private boolean processAndCheckIfRemoved(TransportedItemStack item, float nextOffset,
                                             boolean noMovement) {
        if (item.locked) {
            int segment = (int) item.beltPosition;
            TransportedItemStackHandlerBehaviour handler = this.getHandlerAt(segment);
            if (handler == null) {
                return false;
            }
            BeltProcessingBehaviour machine = this.getProcessingAt(segment);
            ProcessingResult result =
                machine == null ? ProcessingResult.PASS : machine.handleHeldItem(item, handler);
            if (result == ProcessingResult.PASS) {
                item.locked = false;
                this.belt.notifyUpdate();
            }
            return result == ProcessingResult.REMOVE;
        }

        if (noMovement || item.beltPosition <= 0.5F && !this.beltMovementPositive) {
            return false;
        }

        int step = this.beltMovementPositive ? 1 : -1;
        for (int segment = (int) (item.beltPosition + step * 0.5F);
             this.beltMovementPositive ? segment + 0.5F <= nextOffset : segment + 0.5F >= nextOffset;
             segment += step) {
            BeltProcessingBehaviour machine = this.getProcessingAt(segment);
            TransportedItemStackHandlerBehaviour handler = this.getHandlerAt(segment);
            if (machine == null || handler == null || BeltProcessingBehaviour.isBlocked(
                this.belt.getWorld(), BeltHelper.getPositionForOffset(this.belt, segment))) {
                continue;
            }

            ProcessingResult result = machine.handleReceivedItem(item, handler);
            if (result == ProcessingResult.REMOVE) {
                return true;
            }
            if (result == ProcessingResult.HOLD) {
                item.beltPosition = segment + 0.5F + step / 512.0F;
                item.locked = true;
                this.belt.notifyUpdate();
                return false;
            }
        }
        return false;
    }

    private @Nullable BeltProcessingBehaviour getProcessingAt(int segment) {
        return BlockEntityBehaviour.get(this.belt.getWorld(),
            BeltHelper.getPositionForOffset(this.belt, segment).up(2), BeltProcessingBehaviour.TYPE);
    }

    private @Nullable TransportedItemStackHandlerBehaviour getHandlerAt(int segment) {
        return BlockEntityBehaviour.get(this.belt.getWorld(),
            BeltHelper.getPositionForOffset(this.belt, segment), TransportedItemStackHandlerBehaviour.TYPE);
    }

    public void applyToEachWithin(float position, float maxDistance,
                                  Function<TransportedItemStack, TransportedResult> processFunction) {
        boolean changed = false;
        for (TransportedItemStack item : this.items) {
            if (this.toRemove.contains(item)
                || Math.abs(position - item.beltPosition) >= maxDistance) {
                continue;
            }
            ItemStack before = item.stack.copy();
            TransportedResult result = processFunction.apply(item);
            if (result == null || result.didntChangeFrom(before)) {
                continue;
            }

            changed = true;
            if (result.held() != null) {
                // Just short of the middle, so the machine catches it again.
                result.held().beltPosition =
                    (int) position + 0.5F - (this.beltMovementPositive ? 1 : -1) / 512.0F;
                this.toInsert.add(result.held());
            }
            this.toInsert.addAll(result.outputs());
            this.toRemove.add(item);
        }
        if (changed) {
            this.belt.notifyUpdate();
        }
    }

    public boolean canInsertAt(int segment) {
        return this.canInsertAtFromSide(segment, EnumFacing.UP);
    }

    public boolean canInsertAtFromSide(int segment, EnumFacing side) {
        float segmentPos = segment;
        if (this.belt.getMovementFacing() == side.getOpposite()) {
            return false;
        }
        if (this.belt.getMovementFacing() != side) {
            segmentPos += 0.5F;
        } else if (!this.beltMovementPositive) {
            segmentPos += 1.0F;
        }

        for (TransportedItemStack stack : this.items) {
            if (this.isBlocking(segment, side, segmentPos, stack)) {
                return false;
            }
        }
        for (TransportedItemStack stack : this.toInsert) {
            if (this.isBlocking(segment, side, segmentPos, stack)) {
                return false;
            }
        }
        return true;
    }

    public void addItem(TransportedItemStack newStack) {
        this.toInsert.add(newStack);
    }

    public @Nullable TransportedItemStack getStackAtOffset(int offset) {
        for (TransportedItemStack stack : this.items) {
            if (this.toRemove.contains(stack)) {
                continue;
            }
            if (stack.beltPosition <= offset + 1 && stack.beltPosition > offset) {
                return stack;
            }
        }
        return null;
    }

    public List<TransportedItemStack> getTransportedItems() {
        return this.items;
    }

    public void read(NBTTagCompound tag) {
        this.items.clear();
        NBTTagList list = tag.getTagList("Items", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            this.items.add(TransportedItemStack.read(list.getCompoundTagAt(i)));
        }
        this.beltMovementPositive = tag.getBoolean("PositiveOrder");
    }

    public NBTTagCompound write() {
        if (!this.toInsert.isEmpty() || !this.toRemove.isEmpty()) {
            this.toInsert.forEach(this::insert);
            this.toInsert.clear();
            this.items.removeAll(this.toRemove);
            this.toRemove.clear();
        }

        NBTTagCompound tag = new NBTTagCompound();
        NBTTagList list = new NBTTagList();
        this.items.forEach(stack -> list.appendTag(stack.serializeNBT()));
        tag.setTag("Items", list);
        tag.setBoolean("PositiveOrder", this.beltMovementPositive);
        return tag;
    }

    public void eject(TransportedItemStack stack) {
        Vec3d outPos = BeltHelper.getVectorForOffset(this.belt, stack.beltPosition);
        float movementSpeed = Math.max(Math.abs(this.belt.getBeltMovementSpeed()), 1 / 8.0F);
        Vec3i chainDirection = this.belt.getBeltChainDirection();
        Vec3d outMotion = new Vec3d(chainDirection.getX(), chainDirection.getY(), chainDirection.getZ())
            .scale(movementSpeed)
            .add(0, 1 / 8.0F, 0);
        outPos = outPos.add(outMotion.normalize().scale(0.001D));

        World world = this.belt.getWorld();
        EntityItem entity =
            new EntityItem(world, outPos.x, outPos.y + 6 / 16.0F, outPos.z, stack.stack);
        entity.motionX = outMotion.x;
        entity.motionY = outMotion.y;
        entity.motionZ = outMotion.z;
        entity.setDefaultPickupDelay();
        entity.velocityChanged = true;
        world.spawnEntity(entity);
    }

    public void ejectAll() {
        this.items.forEach(this::eject);
        this.items.clear();
    }

    private boolean isBlocking(int segment, EnumFacing side, float segmentPos, TransportedItemStack stack) {
        if (stack.insertedAt != segment || stack.insertedFrom != side) {
            return false;
        }
        return this.beltMovementPositive
            ? stack.beltPosition <= segmentPos + 1
            : stack.beltPosition >= segmentPos - 1;
    }

    private void insert(TransportedItemStack newStack) {
        if (this.items.isEmpty()) {
            this.items.add(newStack);
            return;
        }
        int index = 0;
        for (TransportedItemStack stack : this.items) {
            if (stack.compareTo(newStack) > 0 == this.beltMovementPositive) {
                break;
            }
            index++;
        }
        this.items.add(index, newStack);
    }

    /**
     * What happens when an item reaches the end of the run. The margin is how far short of the
     * edge it stops, so an item handed on sits further out than one against a wall.
     */
    private Ending resolveEnding() {
        World world = this.belt.getWorld();
        BlockPos nextPosition = BeltHelper.getPositionForOffset(this.belt,
            this.beltMovementPositive ? this.belt.beltLength : -1);

        if (BlockEntityBehaviour.get(world, nextPosition, DirectBeltInputBehaviour.TYPE) != null) {
            return Ending.INSERT;
        }
        if (world.getBlockState(nextPosition).isSideSolid(world, nextPosition,
            this.belt.getMovementFacing().getOpposite())) {
            return Ending.BLOCKED;
        }
        return Ending.EJECT;
    }

    private enum Ending {
        UNRESOLVED(0), EJECT(0), INSERT(0.25F), BLOCKED(0.45F);

        private final float margin;

        Ending(float margin) {
            this.margin = margin;
        }
    }
}
