/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.packager;

import zone.rong.prompt.foundation.advancement.AllAdvancements;
import net.minecraft.util.math.MathHelper;
import zone.rong.prompt.AllSoundEvents;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import zone.rong.prompt.content.logistics.packagerLink.WiFiEffectPacket;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import zone.rong.prompt.content.logistics.factoryBoard.PanelSlot;
import zone.rong.prompt.api.packager.unpacking.UnpackingHandler;
import zone.rong.prompt.content.logistics.crate.BottomlessItemHandler;
import zone.rong.prompt.content.logistics.packager.unpacking.AllUnpackingHandlers;
import zone.rong.prompt.content.logistics.packagerLink.GlobalLogisticsManager;
import zone.rong.prompt.content.logistics.packagerLink.LogisticsManager;
import zone.rong.prompt.content.logistics.packagerLink.LogisticsNetwork;
import zone.rong.prompt.content.logistics.packagerLink.PackagerLinkBlockEntity;
import zone.rong.prompt.content.logistics.packagerLink.RequestPromiseQueue;
import zone.rong.prompt.content.logistics.stockTicker.PackageOrderWithCrafts;
import zone.rong.prompt.foundation.blockEntity.behaviour.inventory.VersionedInventoryTrackerBehaviour;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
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
import net.minecraft.util.math.BlockPos;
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

    protected int buttonCooldown;

    protected String signBasedAddress = "";

    /** What an attached computer addresses the boxes to, in place of the signs. */
    public @Nullable String computerAddress;

    private VersionedInventoryTrackerBehaviour versions;

    /** The last count, which holds until a versioned inventory changes. */
    private @Nullable InventorySummary availableItems;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        this.registerAwardables(behaviours, AllAdvancements.PACKAGER);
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

        if (this.world.isRemote) {
            this.playAnimationSounds();
        }
        this.animationTicks--;
        if (this.animationTicks == 0 && !this.world.isRemote) {
            this.markDirty();
        }
    }

    private void playAnimationSounds() {
        if (this.animationTicks == CYCLE - (this.animationInward ? 5 : 1)) {
            AllSoundEvents.PACKAGER.playAt(this.world, this.pos, 1, 1, true);
        }
        if (this.animationTicks == (this.animationInward ? 1 : 5)) {
            this.world.playSound(this.pos.getX() + 0.5, this.pos.getY() + 0.5,
                this.pos.getZ() + 0.5, SoundEvents.BLOCK_IRON_TRAPDOOR_CLOSE,
                SoundCategory.BLOCKS, 0.25F, 0.75F, true);
        }
    }

    public boolean isHatchOpen() {
        return this.animationTicks > (this.animationInward ? 1 : 5)
            && this.animationTicks < CYCLE - (this.animationInward ? 5 : 1);
    }

    /** How far out of the hatch the tray stands, in blocks. */
    public float getTrayOffset(float partialTick) {
        float cycle = this.animationTicks - partialTick - (this.animationInward ? 0 : 5);
        float progress = MathHelper.clamp(cycle / (CYCLE - 5) * 2 - 1, -1, 1);
        progress = 1 - progress * progress;
        return progress * progress;
    }

    /** The box on the tray, which is empty for the half of the cycle it spends inside. */
    public ItemStack getRenderedBox() {
        if (this.animationInward) {
            return this.animationTicks <= CYCLE / 2 ? ItemStack.EMPTY : this.previouslyUnwrapped;
        }
        return this.animationTicks >= CYCLE / 2 ? ItemStack.EMPTY : this.heldBox;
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
        IItemHandler target = this.targetInventory.getInventory();
        if (this.availableItems != null && this.versions.stillWaiting(target)) {
            return this.availableItems;
        }
        InventorySummary summary = new InventorySummary();
        if (target instanceof BottomlessItemHandler) {
            summary.add(target.getStackInSlot(0), BigItemStack.INF);
        } else if (target != null && !(target instanceof PackagerItemHandler)) {
            for (int slot = 0; slot < target.getSlots(); slot++) {
                summary.add(target.getStackInSlot(slot));
            }
            this.versions.awaitNewVersion(target);
            this.fulfilPromises(this.availableItems, summary);
        }
        this.availableItems = summary;
        return summary;
    }

    /** Items that appeared since the last count are taken off the promises waiting for them. */
    private void fulfilPromises(@Nullable InventorySummary before, InventorySummary after) {
        if (before == null || after.isEmpty() || this.world.isRemote) {
            return;
        }
        Set<RequestPromiseQueue> queues = new HashSet<>();
        this.collectPromiseQueues(queues);
        if (queues.isEmpty()) {
            return;
        }
        for (BigItemStack entry : after.getStacks()) {
            int arrived = entry.count - before.getCountOf(entry.stack);
            if (arrived > 0) {
                queues.forEach(queue -> queue.itemEnteredSystem(entry.stack, arrived));
            }
        }
    }

    protected void collectPromiseQueues(Set<RequestPromiseQueue> queues) {
        for (EnumFacing side : EnumFacing.VALUES) {
            if (this.world.getTileEntity(this.pos.offset(side))
                instanceof FactoryPanelBlockEntity gauge
                && gauge.getRestockedPackager() == this) {
                for (PanelSlot slot : PanelSlot.values()) {
                    queues.add(gauge.getPanel(slot).restockerPromises);
                }
            }
        }
        PackagerLinkBlockEntity link = this.getLink();
        if (link == null) {
            return;
        }
        LogisticsNetwork network = GlobalLogisticsManager.get(link.behaviour.freqId);
        if (network != null && !network.panelPromises.isEmpty()) {
            queues.add(network.panelPromises);
        }
    }

    /** The stock link stuck to this packager, which takes over from redstone. */
    public @Nullable PackagerLinkBlockEntity getLink() {
        for (EnumFacing side : EnumFacing.VALUES) {
            if (PackagerBlock.isLinkAt(this.world, this.pos, side) && this.world
                .getTileEntity(this.pos.offset(side)) instanceof PackagerLinkBlockEntity link) {
                return link;
            }
        }
        return null;
    }

    public void onRedstonePowered(boolean powered) {
        if (powered == this.redstonePowered) {
            return;
        }
        this.redstonePowered = powered;
        this.markDirty();
        if (powered) {
            this.activate();
        }
    }

    /** A redstone pulse packs one box from whatever the target inventory holds. */
    public void activate() {
        if (this.getLink() != null) {
            return;
        }
        this.updateSignAddress();
        this.attemptToSend(null);
        if (this.buttonCooldown <= 0) {
            this.buttonCooldown = 40;
        }
    }

    /** A packager held powered keeps sending. */
    @Override
    public void lazyTick() {
        super.lazyTick();
        if (this.world.isRemote || !this.redstonePowered || this.getLink() != null) {
            return;
        }
        this.updateSignAddress();
        this.attemptToSend(null);
    }

    /** Empties a box into the block behind the packager. */
    public boolean unwrapBox(ItemStack box, boolean simulate) {
        if (this.animationTicks > 0) {
            return false;
        }
        List<ItemStack> items = PackageItem.getContentsAsList(box);
        if (items.isEmpty()) {
            return true;
        }
        IBlockState state = this.getBlockState();
        EnumFacing facing = getFacing(state);
        BlockPos target = this.pos.offset(facing.getOpposite());
        IBlockState targetState = this.world.getBlockState(target);
        IItemHandler handler = this.targetInventory.getInventory();
        if (handler instanceof PackagerItemHandler) {
            return false;
        }
        if (!UnpackingHandler.REGISTRY
            .getOrDefault(targetState.getBlock(), AllUnpackingHandlers.DEFAULT)
            .unpack(this.world, target, targetState, facing, items,
                PackageItem.getOrderContext(box), simulate)) {
            return false;
        }
        if (!simulate) {
            this.computer.queue("package_received", box);
            this.previouslyUnwrapped = box.copy();
            this.animationInward = true;
            this.animationTicks = CYCLE;
            this.markDirty();
            this.sendData();
        }
        return true;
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
        if (requestQueue && queuedRequests.isEmpty()) {
            return;
        }
        PackagingRequest first = requestQueue ? queuedRequests.get(0) : null;
        PackagingRequest nextRequest = first;
        int fragment = first == null ? 0 : first.packageCounter().getAndIncrement();
        boolean lastFragment = false;
        PackageOrderWithCrafts context = first == null ? null : first.context();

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
                    && !ItemHandlerHelper.canItemStacksStack(simulated, nextRequest.item())) {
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
                lastFragment = true;
                queuedRequests.remove(0);
                nextRequest = queuedRequests.isEmpty() ? null : queuedRequests.get(0);
                if (bulky || nextRequest == null || !first.address().equals(nextRequest.address())
                    || first.orderId() != nextRequest.orderId()) {
                    boxSlot = PackageItem.SLOTS;
                    break;
                }
                // The same box carries on with the next item of the same order
                lastFragment = false;
                nextRequest.packageCounter().setValue(fragment + 1);
                if (nextRequest.context() != null) {
                    context = nextRequest.context();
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
        if (first != null) {
            PackageItem.addAddress(createdBox, first.address());
            PackageItem.setOrder(createdBox, first.orderId(), first.linkIndex(),
                first.finalLink().booleanValue(), fragment, lastFragment, context);
        } else if (!this.signBasedAddress.isEmpty()) {
            PackageItem.addAddress(createdBox, this.signBasedAddress);
        }

        this.computer.queue("package_created", createdBox);

        PackagerLinkBlockEntity link = this.getLink();
        if (link != null && requestQueue) {
            WiFiEffectPacket.send(this.world, link.getPos());
        }
        if (link != null && extractedPackage.isEmpty()) {
            LogisticsManager.deductFromSummary(link.behaviour.freqId,
                PackageItem.getContentsAsList(createdBox));
        }

        if (!this.heldBox.isEmpty() || this.animationTicks != 0) {
            this.queuedExitingPackages.add(new BigItemStack(createdBox, 1));
            return;
        }

        this.heldBox = createdBox;
        this.animationInward = false;
        this.animationTicks = CYCLE;
        this.award(AllAdvancements.PACKAGER);
        this.getAvailableItems();
        this.markDirty();
        this.sendData();
    }

    public String getSignAddress() {
        return this.signBasedAddress;
    }

    /** A sign on any side of the packager addresses the boxes it makes. */
    public void updateSignAddress() {
        if (this.computerAddress != null && this.computer.isAttached()) {
            this.signBasedAddress = this.computerAddress;
            return;
        }
        this.computerAddress = null;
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
        if (this.computerAddress != null) {
            tag.setString("ComputerAddress", this.computerAddress);
        }
        NBTTagList queued = new NBTTagList();
        for (BigItemStack entry : this.queuedExitingPackages) {
            queued.appendTag(entry.write());
        }
        tag.setTag("QueuedExitingPackages", queued);
        if (!clientPacket && this.availableItems != null) {
            tag.setTag("LastSummary", this.availableItems.write());
        }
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
        this.computerAddress = tag.hasKey("ComputerAddress") ? tag.getString("ComputerAddress") : null;
        this.queuedExitingPackages.clear();
        NBTTagList queued = tag.getTagList("QueuedExitingPackages", 10);
        for (int index = 0; index < queued.tagCount(); index++) {
            this.queuedExitingPackages.add(BigItemStack.read(queued.getCompoundTagAt(index)));
        }
        if (!clientPacket && tag.hasKey("LastSummary")) {
            this.availableItems = InventorySummary.read(tag.getTagList("LastSummary", 10));
        }
    }

    /** Boxes still waiting to come out, for the renderer and for anything asking. */
    public List<BigItemStack> getQueuedExitingPackages() {
        return new ArrayList<>(this.queuedExitingPackages);
    }
}
