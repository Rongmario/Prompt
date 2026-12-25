/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.depot;

import zone.rong.prompt.AllSoundEvents;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;
import zone.rong.prompt.content.kinetics.belt.behaviour.BeltProcessingBehaviour;
import zone.rong.prompt.content.kinetics.belt.behaviour.BeltProcessingBehaviour.ProcessingResult;
import zone.rong.prompt.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import zone.rong.prompt.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import zone.rong.prompt.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import zone.rong.prompt.content.kinetics.belt.transport.TransportedItemStack;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BehaviourType;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.item.ItemHelper;

/**
 * Holds one item in the middle of a block face, the way the depot and the saw's output do. Items
 * arriving from a belt slide to the centre over a few ticks, which is what the renderer reads.
 */
public class DepotBehaviour extends BlockEntityBehaviour {

    public static final BehaviourType<DepotBehaviour> TYPE = new BehaviourType<>();

    TransportedItemStack heldItem;

    List<TransportedItemStack> incoming = new ArrayList<>();

    final ItemStackHandler processingOutputBuffer;

    public final DepotItemHandler itemHandler = new DepotItemHandler(this);

    Supplier<Integer> maxStackSize = () -> this.heldItem != null
        ? this.heldItem.stack.getMaxStackSize() : 64;

    private Supplier<Boolean> canAcceptItems = () -> true;

    private Predicate<ItemStack> acceptedItems = stack -> true;

    private Consumer<ItemStack> onHeldInserted = stack -> {};

    private boolean allowMerge;

    private final TransportedItemStackHandlerBehaviour transportedHandler;

    public DepotBehaviour(SmartBlockEntity blockEntity) {
        super(blockEntity);
        this.processingOutputBuffer = new ItemStackHandler(8) {
            @Override
            protected void onContentsChanged(int slot) {
                blockEntity.markDirty();
                blockEntity.sendData();
            }
        };
        this.transportedHandler =
            new TransportedItemStackHandlerBehaviour(blockEntity, this::applyToAllItems);
    }

    public void enableMerging() {
        this.allowMerge = true;
    }

    public DepotBehaviour withCallback(Consumer<ItemStack> changeListener) {
        this.onHeldInserted = changeListener;
        return this;
    }

    public DepotBehaviour canAcceptWhen(Supplier<Boolean> condition) {
        this.canAcceptItems = condition;
        return this;
    }

    public DepotBehaviour onlyAccepts(Predicate<ItemStack> filter) {
        this.acceptedItems = filter;
        return this;
    }

    public DepotBehaviour withMaxStackSize(Supplier<Integer> maxStackSize) {
        this.maxStackSize = maxStackSize;
        return this;
    }

    public void addSubBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(new DirectBeltInputBehaviour(this.blockEntity)
            .allowingBeltFunnels()
            .setInsertionHandler(this::tryInsertingFromSide)
            .considerOccupiedWhen(this::isOccupied));
        behaviours.add(this.transportedHandler);
    }

    @Override
    public void tick() {
        super.tick();
        for (Iterator<TransportedItemStack> iterator = this.incoming.iterator();
             iterator.hasNext();) {
            TransportedItemStack arriving = iterator.next();
            if (!this.slide(arriving) || this.getWorld().isRemote) {
                continue;
            }
            if (this.heldItem == null) {
                this.heldItem = arriving;
            } else if (ItemHelper.canItemStackAmountsStack(this.heldItem.stack, arriving.stack)) {
                this.heldItem.stack.grow(arriving.stack.getCount());
            } else {
                Block.spawnAsEntity(this.getWorld(), this.getPos(), arriving.stack);
            }
            iterator.remove();
            this.notifyUpdate();
        }
        if (!this.getWorld().isRemote && this.exportToBeltFunnel()) {
            return;
        }
        if (this.heldItem != null && this.slide(this.heldItem) && !this.getWorld().isRemote) {
            this.process();
        }
    }

    /** Moves one stack into a pulling belt funnel on top, outputs first. */
    private boolean exportToBeltFunnel() {
        DirectBeltInputBehaviour input = this.blockEntity.getBehaviour(DirectBeltInputBehaviour.TYPE);
        for (int slot = 0; slot < this.processingOutputBuffer.getSlots(); slot++) {
            ItemStack stack = this.processingOutputBuffer.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack remainder = input.tryExportingToBeltFunnel(stack, null, false);
            if (remainder == null) {
                return false;
            }
            if (remainder.getCount() != stack.getCount()) {
                this.processingOutputBuffer.setStackInSlot(slot, remainder);
                return true;
            }
        }
        if (this.heldItem == null || this.heldItem.locked) {
            return false;
        }
        ItemStack stack = this.heldItem.stack;
        ItemStack remainder = input.tryExportingToBeltFunnel(stack, null, false);
        if (remainder == null || remainder.getCount() == stack.getCount()) {
            return false;
        }
        if (remainder.isEmpty()) {
            this.heldItem = null;
        } else {
            this.heldItem.stack = remainder;
        }
        this.notifyUpdate();
        return true;
    }

    /** Hands the held item to the machine two blocks above, if one stands there. */
    private void process() {
        BeltProcessingBehaviour machine = BlockEntityBehaviour.get(this.getWorld(),
            this.getPos().up(2), BeltProcessingBehaviour.TYPE);
        boolean wasLocked = this.heldItem.locked;
        if (machine == null
            || !wasLocked && BeltProcessingBehaviour.isBlocked(this.getWorld(), this.getPos())) {
            this.heldItem.locked = false;
            return;
        }

        ItemStack before = this.heldItem.stack;
        ProcessingResult result = wasLocked
            ? machine.handleHeldItem(this.heldItem, this.transportedHandler)
            : machine.handleReceivedItem(this.heldItem, this.transportedHandler);
        if (this.heldItem == null || result == ProcessingResult.REMOVE) {
            this.heldItem = null;
            this.notifyUpdate();
            return;
        }
        this.heldItem.locked = result == ProcessingResult.HOLD;
        if (this.heldItem.locked != wasLocked
            || !ItemStack.areItemStacksEqual(before, this.heldItem.stack)) {
            this.notifyUpdate();
        }
    }

    private void applyToAllItems(float maxDistanceFromCenter,
                                 Function<TransportedItemStack, TransportedResult> processFunction) {
        if (this.heldItem == null || 0.5F - this.heldItem.beltPosition > maxDistanceFromCenter) {
            return;
        }
        ItemStack before = this.heldItem.stack.copy();
        TransportedResult result = processFunction.apply(this.heldItem);
        if (result == null || result.didntChangeFrom(before)) {
            return;
        }

        this.heldItem = null;
        if (result.held() != null) {
            this.setCenteredHeldItem(result.held());
        }
        for (TransportedItemStack added : result.outputs()) {
            if (this.heldItem == null) {
                this.setCenteredHeldItem(added);
                continue;
            }
            ItemStack remainder =
                ItemHandlerHelper.insertItemStacked(this.processingOutputBuffer, added.stack, false);
            if (!remainder.isEmpty()) {
                Block.spawnAsEntity(this.getWorld(), this.getPos().up(), remainder);
            }
        }
        this.notifyUpdate();
    }

    /**
     * Walks an item towards the middle of the block, and says whether it has arrived.
     */
    private boolean slide(TransportedItemStack item) {
        item.prevBeltPosition = item.beltPosition;
        item.prevSideOffset = item.sideOffset;
        float remaining = 0.5F - item.beltPosition;
        if (remaining > 1 / 512.0F) {
            if (remaining > 1 / 32.0F) {
                item.angle++;
            }
            item.beltPosition += remaining / 4.0F;
        }
        return remaining < 1 / 16.0F;
    }

    public ItemStack getHeldItemStack() {
        return this.heldItem == null ? ItemStack.EMPTY : this.heldItem.stack;
    }

    public TransportedItemStack getHeldItem() {
        return this.heldItem;
    }

    public ItemStackHandler getOutputBuffer() {
        return this.processingOutputBuffer;
    }

    public boolean canMergeItems() {
        return this.allowMerge;
    }

    public void setHeldItem(TransportedItemStack heldItem) {
        this.heldItem = heldItem;
    }

    public void removeHeldItem() {
        this.heldItem = null;
    }

    public void setCenteredHeldItem(TransportedItemStack heldItem) {
        this.heldItem = heldItem;
        this.heldItem.beltPosition = 0.5F;
        this.heldItem.prevBeltPosition = 0.5F;
    }

    public boolean isEmpty() {
        return this.heldItem == null && this.isOutputEmpty();
    }

    public boolean isOutputEmpty() {
        for (int slot = 0; slot < this.processingOutputBuffer.getSlots(); slot++) {
            if (!this.processingOutputBuffer.getStackInSlot(slot).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public boolean isItemValid(ItemStack stack) {
        return this.acceptedItems.test(stack);
    }

    public int getPresentStackSize() {
        int total = this.getHeldItemStack().getCount();
        for (int slot = 0; slot < this.processingOutputBuffer.getSlots(); slot++) {
            total += this.processingOutputBuffer.getStackInSlot(slot).getCount();
        }
        return total;
    }

    public int getMaxStackSize() {
        int limit = this.maxStackSize.get();
        return limit == 0 ? 64 : limit;
    }

    public int getRemainingSpace() {
        int present = this.getPresentStackSize();
        for (TransportedItemStack arriving : this.incoming) {
            present += arriving.stack.getCount();
        }
        return Math.min(this.getMaxStackSize(), this.getHeldItemStack().getMaxStackSize()) - present;
    }

    public ItemStack insert(TransportedItemStack inserted, boolean simulate) {
        if (!this.canAcceptItems.get() || !this.acceptedItems.test(inserted.stack)) {
            return inserted.stack;
        }
        if (this.canMergeItems()) {
            return this.insertMerging(inserted, simulate);
        }

        ItemStack returned = ItemStack.EMPTY;
        int maxCount = inserted.stack.getMaxStackSize();
        boolean stackTooLarge = maxCount < inserted.stack.getCount();
        if (stackTooLarge) {
            returned = inserted.stack.copy();
            returned.setCount(inserted.stack.getCount() - maxCount);
        }
        if (simulate) {
            return returned;
        }
        if (this.isEmpty()) {
            (inserted.insertedFrom.getAxis().isHorizontal()
                ? AllSoundEvents.DEPOT_SLIDE : AllSoundEvents.DEPOT_PLOP)
                .playOnServer(this.getWorld(), this.getPos());
        }
        if (stackTooLarge) {
            inserted = inserted.copy();
            inserted.stack.setCount(maxCount);
        }
        this.heldItem = inserted;
        this.onHeldInserted.accept(inserted.stack);
        return returned;
    }

    private ItemStack insertMerging(TransportedItemStack inserted, boolean simulate) {
        int remainingSpace = this.getRemainingSpace();
        ItemStack stack = inserted.stack;
        if (remainingSpace <= 0) {
            return stack;
        }
        if (this.heldItem != null
            && !ItemHelper.canItemStackAmountsStack(this.heldItem.stack, stack)) {
            return stack;
        }
        if (remainingSpace >= stack.getCount()) {
            if (!simulate) {
                if (this.heldItem != null) {
                    this.incoming.add(inserted);
                } else {
                    this.heldItem = inserted;
                }
            }
            return ItemStack.EMPTY;
        }
        ItemStack returned = stack.copy();
        returned.setCount(stack.getCount() - remainingSpace);
        if (!simulate) {
            TransportedItemStack copy = inserted.copy();
            copy.stack.setCount(remainingSpace);
            if (this.heldItem != null) {
                this.incoming.add(copy);
            } else {
                this.heldItem = copy;
            }
        }
        return returned;
    }

    private boolean isOccupied(EnumFacing side) {
        if (!this.canMergeItems() && (!this.getHeldItemStack().isEmpty() || !this.isOutputEmpty())) {
            return true;
        }
        return !this.canAcceptItems.get();
    }

    private ItemStack tryInsertingFromSide(TransportedItemStack transported, EnumFacing side,
                                           boolean simulate) {
        if (this.isOccupied(side)) {
            return transported.stack;
        }
        int size = transported.stack.getCount();
        TransportedItemStack copy = transported.copy();
        copy.beltPosition = side.getAxis().isVertical() ? 0.5F : 0.0F;
        copy.insertedFrom = side;
        copy.prevSideOffset = copy.sideOffset;
        copy.prevBeltPosition = copy.beltPosition;
        ItemStack remainder = this.insert(copy, simulate);
        if (remainder.getCount() != size) {
            this.notifyUpdate();
        }
        return remainder;
    }

    private void notifyUpdate() {
        this.blockEntity.markDirty();
        this.blockEntity.sendData();
    }

    @Override
    public void destroy() {
        super.destroy();
        ItemHelper.dropContents(this.getWorld(), this.getPos(), this.processingOutputBuffer);
        for (TransportedItemStack arriving : this.incoming) {
            Block.spawnAsEntity(this.getWorld(), this.getPos(), arriving.stack);
        }
        if (!this.getHeldItemStack().isEmpty()) {
            Block.spawnAsEntity(this.getWorld(), this.getPos(), this.getHeldItemStack());
        }
    }

    @Override
    public void write(NBTTagCompound tag, boolean clientPacket) {
        if (this.heldItem != null) {
            tag.setTag("HeldItem", this.heldItem.serializeNBT());
        }
        tag.setTag("OutputBuffer", this.processingOutputBuffer.serializeNBT());
        if (this.canMergeItems() && !this.incoming.isEmpty()) {
            NBTTagList list = new NBTTagList();
            for (TransportedItemStack arriving : this.incoming) {
                list.appendTag(arriving.serializeNBT());
            }
            tag.setTag("Incoming", list);
        }
    }

    @Override
    public void read(NBTTagCompound tag, boolean clientPacket) {
        this.heldItem = tag.hasKey("HeldItem")
            ? TransportedItemStack.read(tag.getCompoundTag("HeldItem")) : null;
        this.processingOutputBuffer.deserializeNBT(tag.getCompoundTag("OutputBuffer"));
        if (this.canMergeItems()) {
            this.incoming = new ArrayList<>();
            NBTTagList list = tag.getTagList("Incoming", 10);
            for (int index = 0; index < list.tagCount(); index++) {
                this.incoming.add(TransportedItemStack.read(list.getCompoundTagAt(index)));
            }
        }
    }

    @Override
    public BehaviourType<?> getType() {
        return TYPE;
    }
}
