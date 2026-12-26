/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.source;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.items.IItemHandler;
import zone.rong.prompt.content.logistics.chainConveyor.ChainConveyorBlockEntity;
import zone.rong.prompt.content.logistics.chainConveyor.ChainConveyorPackage;
import zone.rong.prompt.content.logistics.box.PackageItem;
import zone.rong.prompt.content.redstone.smartObserver.SmartObserverBlock;
import zone.rong.prompt.content.redstone.smartObserver.SmartObserverBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTargetStats;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.SingleLineDisplaySource;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.inventory.InvManipulationBehaviour;

public class PackageAddressDisplaySource extends SingleLineDisplaySource {

    public PackageAddressDisplaySource() {
        super("read_package_address");
    }

    @Override
    public boolean isValidFor(DisplayLinkContext context) {
        return context.getSourceBlockEntity() instanceof SmartObserverBlockEntity;
    }

    @Override
    protected String provideLine(DisplayLinkContext context, DisplayTargetStats stats) {
        if (!(context.getSourceBlockEntity() instanceof SmartObserverBlockEntity observer)) {
            return "";
        }
        InvManipulationBehaviour inventories =
            observer.getBehaviour(InvManipulationBehaviour.EXTRACT);
        FilteringBehaviour filtering = observer.getBehaviour(FilteringBehaviour.TYPE);
        if (inventories != null && inventories.hasInventory()) {
            IItemHandler handler = inventories.getInventory();
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                ItemStack stack = handler.getStackInSlot(slot);
                if (PackageItem.isPackage(stack) && filtering.test(stack)) {
                    return PackageItem.getAddress(stack);
                }
            }
            return "";
        }
        // A wheel holds no inventory, so the boxes circling it are read directly.
        TileEntity watched = observer.getWorld().getTileEntity(observer.getPos()
            .offset(SmartObserverBlock.getTargetDirection(observer.getBlockState())));
        if (watched instanceof ChainConveyorBlockEntity wheel) {
            for (ChainConveyorPackage box : wheel.getLoopingPackages()) {
                if (filtering.test(box.item)) {
                    return PackageItem.getAddress(box.item);
                }
            }
        }
        return "";
    }
}
