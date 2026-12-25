/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.packager;

import zone.rong.prompt.foundation.blockEntity.behaviour.inventory.VersionedInventoryTrackerBehaviour;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.BlockShulkerBox;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.text.ITextComponent;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;
import zone.rong.prompt.content.equipment.toolbox.ToolboxBlock;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.box.PackageItem;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.inventory.InvManipulationBehaviour;
import zone.rong.prompt.foundation.utility.BlockFace;

/**
 * The packager. It packs what the inventory behind it holds into a box, and unpacks a box put into
 * it back into that inventory.
 */
public class PackagerBlockEntity extends SmartBlockEntity {

    /** Ticks the lid takes to open and shut again. */
    public static final int CYCLE = 20;

    public ItemStack heldBox = ItemStack.EMPTY;

    public ItemStack previouslyUnwrapped = ItemStack.EMPTY;

    public int animationTicks;

    public boolean animationInward = true;

    public final List<BigItemStack> queuedExitingPackages = new LinkedList<>();

    public final PackagerItemHandler inventory = new PackagerItemHandler(this);

    private InvManipulationBehaviour targetInventory;

    private boolean redstonePowered;

    private int buttonCooldown;

    private String signBasedAddress = "";

    private VersionedInventoryTrackerBehaviour versions;

    /** The last count, which holds until a versioned inventory changes. */
    private @Nullable InventorySummary availableItems;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(this.versions = new VersionedInventoryTrackerBehaviour(this));
        behaviours.add(this.targetInventory = new InvManipulationBehaviour(this,
            (world, pos, state) -> new BlockFace(pos, getFacing(state).getOpposite())));
    }

    private static EnumFacing getFacing(IBlockState state) {
        return state.getBlock() instanceof PackagerBlock
            ? state.getValue(PackagerBlock.FACING) : EnumFacing.UP;
    }

    @Override
    public void tick() {
        super.tick();

        if (this.buttonCooldown > 0) {
            this.buttonCooldown--;
        }

        if (this.animationTicks == 0) {
            this.previouslyUnwrapped = ItemStack.EMPTY;
            if (!this.world.isRemote && !this.queuedExitingPackages.isEmpty()
                && this.heldBox.isEmpty()) {
                BigItemStack entry = this.queuedExitingPackages.get(0);
                this.heldBox = entry.stack.copy();
                if (--entry.count <= 0) {
                    this.queuedExitingPackages.remove(0);
                }
                this.animationInward = false;
                this.animationTicks = CYCLE;
                this.markDirty();
                this.sendData();
            }
            return;
        }

        this.animationTicks--;
        if (this.animationTicks == 0 && !this.world.isRemote) {
            this.markDirty();
        }
    }

    public boolean isAnimationInProgress() {
        return this.animationTicks > 0;
    }

    @Nullable
    public IItemHandler getTargetHandler() {
        return this.targetInventory.getInventory();
    }

    /** What the inventory behind the packager holds, counted per item. */
    public InventorySummary getAvailableItems() {
        IItemHandler current = this.targetInventory.getInventory();
        if (this.availableItems != null && this.versions.stillWaiting(current)) {
            return this.availableItems;
        }
        InventorySummary summary = new InventorySummary();
        this.availableItems = summary;
        this.versions.awaitNewVersion(current);
        IItemHandler target = this.targetInventory.getInventory();
        if (target == null || target instanceof PackagerItemHandler) {
            return summary;
        }
        for (int slot = 0; slot < target.getSlots(); slot++) {
            summary.add(target.getStackInSlot(slot));
        }
        return summary;
    }

    public void onRedstonePowered(boolean powered) {
        if (powered == this.redstonePowered) {
            return;
        }
        this.redstonePowered = powered;
        if (powered) {
            this.activate();
        }
    }

    /** A redstone pulse packs one box from whatever the target inventory holds. */
    public void activate() {
        this.updateSignAddress();
        this.attemptToSend(null);
        if (this.buttonCooldown <= 0) {
            this.buttonCooldown = 40;
        }
    }

    /** Empties a box into the inventory behind the packager. */
    public boolean unwrapBox(ItemStack box, boolean simulate) {
        if (this.animationTicks > 0) {
            return false;
        }
        List<ItemStack> items = PackageItem.getContentsAsList(box);
        if (items.isEmpty()) {
            return true;
        }
        IItemHandler target = this.targetInventory.getInventory();
        if (target == null || target instanceof PackagerItemHandler) {
            return false;
        }
        if (!hasRoomFor(target, items)) {
            return false;
        }
        if (simulate) {
            return true;
        }
        for (ItemStack stack : items) {
            ItemHandlerHelper.insertItemStacked(target, stack.copy(), false);
        }
        this.previouslyUnwrapped = box.copy();
        this.animationInward = true;
        this.animationTicks = CYCLE;
        this.markDirty();
        this.sendData();
        return true;
    }

    /**
     * Whether every stack fits at once. Simulating each stack alone would promise the same free
     * slot to several of them.
     */
    protected static boolean hasRoomFor(IItemHandler target, List<ItemStack> items) {
        List<ItemStack> remaining = new ArrayList<>(items);
        for (int slot = 0; slot < target.getSlots(); slot++) {
            ItemStack inSlot = target.getStackInSlot(slot);
            int count = inSlot.getCount();

            for (int index = 0; index < remaining.size(); index++) {
                ItemStack toInsert = remaining.get(index);
                if (toInsert.isEmpty()
                    || !inSlot.isEmpty() && !ItemHandlerHelper.canItemStacksStack(toInsert, inSlot)) {
                    continue;
                }
                int accepted = toInsert.getCount()
                    - target.insertItem(slot, toInsert.copy(), true).getCount();
                int limit = Math.min(toInsert.getMaxStackSize(), target.getSlotLimit(slot));
                int added = Math.min(accepted, limit - count);
                if (added <= 0) {
                    continue;
                }
                if (inSlot.isEmpty()) {
                    inSlot = toInsert;
                }
                count += added;
                remaining.set(index,
                    ItemHandlerHelper.copyStackWithSize(toInsert, toInsert.getCount() - added));
            }
        }
        return remaining.stream().allMatch(ItemStack::isEmpty);
    }

    /** Create keeps these out of other containers, so each one travels in a box of its own. */
    private static boolean isBulky(ItemStack stack) {
        Block block = Block.getBlockFromItem(stack.getItem());
        return stack.getItem() instanceof PackageItem || block instanceof BlockShulkerBox
            || block instanceof ToolboxBlock;
    }

    /**
     * Packs one box. With no requests it takes whatever it finds; with requests it takes only what
     * they ask for, in order, and addresses the box to the first of them.
     */
    public void attemptToSend(@Nullable List<PackagingRequest> queuedRequests) {
        if (queuedRequests == null
            && (!this.heldBox.isEmpty() || this.animationTicks != 0 || this.buttonCooldown > 0)) {
            return;
        }
        IItemHandler target = this.targetInventory.getInventory();
        if (target == null || target instanceof PackagerItemHandler) {
            return;
        }

        boolean requestQueue = queuedRequests != null;
        PackagingRequest nextRequest = requestQueue && !queuedRequests.isEmpty()
            ? queuedRequests.get(0) : null;
        if (requestQueue && nextRequest == null) {
            return;
        }
        String fixedAddress = nextRequest == null ? null : nextRequest.address;

        ItemStackHandler extracted = new ItemStackHandler(PackageItem.SLOTS);
        ItemStack extractedPackage = ItemStack.EMPTY;
        boolean anyItemPresent = false;

        for (int boxSlot = 0; boxSlot < PackageItem.SLOTS; boxSlot++) {
            for (int slot = 0; slot < target.getSlots(); slot++) {
                int wanted = nextRequest == null ? 64 : Math.min(64, nextRequest.getCount());
                if (wanted <= 0) {
                    break;
                }
                ItemStack simulated = target.extractItem(slot, wanted, true);
                if (simulated.isEmpty()) {
                    continue;
                }
                if (nextRequest != null
                    && !ItemHandlerHelper.canItemStacksStack(simulated, nextRequest.item)) {
                    continue;
                }
                boolean bulky = isBulky(simulated);
                if (bulky && anyItemPresent) {
                    continue;
                }
                int leftovers = ItemHandlerHelper
                    .insertItemStacked(extracted, simulated.copy(), false).getCount();
                int transferred = simulated.getCount() - leftovers;
                if (transferred == 0) {
                    continue;
                }
                anyItemPresent = true;
                target.extractItem(slot, transferred, false);
                if (simulated.getItem() instanceof PackageItem) {
                    extractedPackage = simulated;
                }
                if (nextRequest != null) {
                    nextRequest.subtract(transferred);
                }
                if (nextRequest == null || !nextRequest.isEmpty()) {
                    if (bulky) {
                        boxSlot = PackageItem.SLOTS;
                        break;
                    }
                    continue;
                }
                queuedRequests.remove(0);
                nextRequest = queuedRequests.isEmpty() ? null : queuedRequests.get(0);
                if (bulky || nextRequest == null || !fixedAddress.equals(nextRequest.address)) {
                    boxSlot = PackageItem.SLOTS;
                    break;
                }
            }
        }

        if (!anyItemPresent) {
            if (requestQueue && !queuedRequests.isEmpty()) {
                queuedRequests.remove(0);
            }
            return;
        }

        ItemStack createdBox = extractedPackage.isEmpty()
            ? PackageItem.containing(extracted) : extractedPackage.copy();
        PackageItem.clearAddress(createdBox);
        if (fixedAddress != null) {
            PackageItem.addAddress(createdBox, fixedAddress);
        } else if (!this.signBasedAddress.isEmpty()) {
            PackageItem.addAddress(createdBox, this.signBasedAddress);
        }

        if (!this.heldBox.isEmpty() || this.animationTicks != 0) {
            this.queuedExitingPackages.add(new BigItemStack(createdBox, 1));
            return;
        }

        this.heldBox = createdBox;
        this.animationInward = false;
        this.animationTicks = CYCLE;
        this.markDirty();
        this.sendData();
    }

    /** A sign on any side of the packager addresses the boxes it makes. */
    public void updateSignAddress() {
        this.signBasedAddress = "";
        for (EnumFacing side : EnumFacing.VALUES) {
            String address = this.getSign(side);
            if (address != null && !address.isEmpty()) {
                this.signBasedAddress = address;
            }
        }
    }

    private String getSign(EnumFacing side) {
        TileEntity blockEntity = this.world.getTileEntity(this.pos.offset(side));
        if (!(blockEntity instanceof TileEntitySign sign)) {
            return null;
        }
        StringBuilder address = new StringBuilder();
        for (ITextComponent line : sign.signText) {
            String text = line.getUnformattedText().trim();
            if (!text.isEmpty()) {
                address.append(address.length() == 0 ? "" : " ").append(text);
            }
        }
        return address.toString();
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing) {
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY
            || super.hasCapability(capability, facing);
    }

    @Override
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(this.inventory);
        }
        return super.getCapability(capability, facing);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setTag("Box", this.heldBox.writeToNBT(new NBTTagCompound()));
        tag.setTag("Unwrapped", this.previouslyUnwrapped.writeToNBT(new NBTTagCompound()));
        tag.setInteger("AnimationTicks", this.animationTicks);
        tag.setBoolean("Inward", this.animationInward);
        tag.setBoolean("Powered", this.redstonePowered);
        tag.setString("SignAddress", this.signBasedAddress);
        NBTTagList queued = new NBTTagList();
        for (BigItemStack entry : this.queuedExitingPackages) {
            queued.appendTag(entry.write());
        }
        tag.setTag("QueuedExitingPackages", queued);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.heldBox = new ItemStack(tag.getCompoundTag("Box"));
        this.previouslyUnwrapped = new ItemStack(tag.getCompoundTag("Unwrapped"));
        this.animationTicks = tag.getInteger("AnimationTicks");
        this.animationInward = tag.getBoolean("Inward");
        this.redstonePowered = tag.getBoolean("Powered");
        this.signBasedAddress = tag.getString("SignAddress");
        this.queuedExitingPackages.clear();
        NBTTagList queued = tag.getTagList("QueuedExitingPackages", 10);
        for (int index = 0; index < queued.tagCount(); index++) {
            this.queuedExitingPackages.add(BigItemStack.read(queued.getCompoundTagAt(index)));
        }
    }

    /** Boxes still waiting to come out, for the renderer and for anything asking. */
    public List<BigItemStack> getQueuedExitingPackages() {
        return new ArrayList<>(this.queuedExitingPackages);
    }
}
