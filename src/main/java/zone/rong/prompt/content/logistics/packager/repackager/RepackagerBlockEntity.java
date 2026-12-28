/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */


package zone.rong.prompt.content.logistics.packager.repackager;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.box.PackageItem;
import zone.rong.prompt.content.logistics.crate.BottomlessItemHandler;
import zone.rong.prompt.content.logistics.packager.InventorySummary;
import zone.rong.prompt.content.logistics.packager.PackagerBlockEntity;
import zone.rong.prompt.content.logistics.packager.PackagerItemHandler;
import zone.rong.prompt.content.logistics.packager.PackagingRequest;
import zone.rong.prompt.content.logistics.packagerLink.PackagerLinkBlockEntity;

/**
 * The repackager. Boxes fed to it wait in the inventory behind it until every box of their order is
 * there, and are then packed again together.
 */
public class RepackagerBlockEntity extends PackagerBlockEntity {

    private final PackageRepackageHelper helper = new PackageRepackageHelper();

    @Override
    public boolean unwrapBox(ItemStack box, boolean simulate) {
        IItemHandler target = this.getTargetHandler();
        if (this.animationTicks > 0 || target == null || target instanceof PackagerItemHandler) {
            return false;
        }
        boolean fits = target instanceof BottomlessItemHandler;
        for (int slot = 0; slot < target.getSlots() && !fits; slot++) {
            fits = target.insertItem(slot, box.copy(), simulate).isEmpty();
        }
        if (fits && !simulate) {
            this.previouslyUnwrapped = box.copy();
            this.animationInward = true;
            this.animationTicks = CYCLE;
            this.markDirty();
            this.sendData();
        }
        return fits;
    }

    @Override
    public @Nullable PackagerLinkBlockEntity getLink() {
        return null;
    }

    @Override
    public void attemptToSend(@Nullable List<PackagingRequest> queuedRequests) {
        if (!this.heldBox.isEmpty() || this.animationTicks != 0 || this.buttonCooldown > 0
            || !this.queuedExitingPackages.isEmpty()) {
            return;
        }
        IItemHandler target = this.getTargetHandler();
        if (target == null || target instanceof PackagerItemHandler) {
            return;
        }
        this.repackage(target);
        if (!this.heldBox.isEmpty()) {
            this.updateSignAddress();
            if (!this.signBasedAddress.isEmpty()) {
                PackageItem.addAddress(this.heldBox, this.signBasedAddress);
            }
        }
    }

    private void repackage(IItemHandler target) {
        this.helper.clear();
        int completed = -1;
        for (int slot = 0; slot < target.getSlots() && completed == -1; slot++) {
            ItemStack box = target.extractItem(slot, 1, true);
            if (box.isEmpty() || !PackageItem.isPackage(box)) {
                continue;
            }
            // A box made by hand or by a pulse belongs to no order and goes straight through
            if (PackageItem.getOrderId(box) == -1) {
                target.extractItem(slot, 1, false);
                this.send(box.copy());
                return;
            }
            completed = this.helper.addPackageFragment(box);
        }
        if (completed == -1) {
            return;
        }
        List<BigItemStack> boxes = this.helper.repack(completed, this.world.rand);
        for (int slot = 0; slot < target.getSlots(); slot++) {
            ItemStack box = target.extractItem(slot, 1, true);
            if (PackageItem.isPackage(box) && PackageItem.getOrderId(box) == completed) {
                target.extractItem(slot, 1, false);
            }
        }
        boxes.forEach(box -> this.computer.queue("package_repackaged", box.stack, box.count));
        this.queuedExitingPackages.addAll(boxes);
        this.markDirty();
        this.sendData();
    }

    private void send(ItemStack box) {
        this.heldBox = box;
        this.animationInward = false;
        this.animationTicks = CYCLE;
        this.markDirty();
        this.sendData();
    }

    /** Nothing behind a repackager is stock that a network may order from. */
    @Override
    public InventorySummary getAvailableItems() {
        return new InventorySummary();
    }
}
