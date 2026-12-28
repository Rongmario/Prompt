/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.computercraft;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import javax.annotation.Nullable;

import dan200.computercraft.api.lua.LuaException;
import net.minecraft.item.ItemStack;
import static dan200.computercraft.api.lua.ArgumentHelper.getInt;
import static dan200.computercraft.api.lua.ArgumentHelper.getString;

import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.box.PackageItem;
import zone.rong.prompt.content.logistics.packager.PackagerBlockEntity;
import zone.rong.prompt.content.logistics.stockTicker.PackageOrderWithCrafts;
import zone.rong.prompt.content.logistics.stockTicker.PackageOrderWithCrafts.CraftingEntry;

/** A package, which can be readdressed while the packager that made it still holds it. */
final class PackageLuaObject extends LuaMethods {

    PackageLuaObject(@Nullable PackagerBlockEntity packager, ItemStack box) {
        BooleanSupplier editable =
            () -> packager != null && !packager.heldBox.isEmpty() && packager.heldBox == box;
        this.act("isEditable", arguments -> of(editable.getAsBoolean()));
        this.act("getAddress", arguments -> of(PackageItem.getAddress(box)));
        this.act("setAddress", arguments -> {
            if (!editable.getAsBoolean()) {
                throw new LuaException("Package is not editable");
            }
            PackageItem.clearAddress(box);
            PackageItem.addAddress(box, getString(arguments, 0));
            packager.notifyUpdate();
            return null;
        });
        this.act("list", arguments -> of(LuaItems.list(PackageItem.getContents(box))));
        this.act("getItemDetail", arguments ->
            of(LuaItems.detail(PackageItem.getContents(box), getInt(arguments, 0))));
        this.act("getOrderData", arguments ->
            of(PackageItem.getOrderId(box) == -1 ? null : order(box)));
    }

    private static LuaMethods order(ItemStack box) {
        LuaMethods order = new LuaMethods();
        PackageOrderWithCrafts context = PackageItem.getOrderContext(box);
        order.read("getOrderID", arguments -> of(PackageItem.getOrderId(box)));
        order.read("getIndex", arguments -> of(PackageItem.getFragmentIndex(box) + 1));
        order.read("isFinal", arguments -> of(PackageItem.isFinal(box)));
        order.read("getLinkIndex", arguments -> of(PackageItem.getLinkIndex(box) + 1));
        order.read("isFinalLink", arguments -> of(PackageItem.isFinalLink(box)));
        order.read("list", arguments -> {
            if (context == null) {
                return null;
            }
            Map<Integer, Object> stacks = new HashMap<>();
            for (BigItemStack entry : context.stacks()) {
                stacks.put(stacks.size() + 1, LuaItems.basic(entry.stack, entry.count));
            }
            return of(stacks);
        });
        order.read("getItemDetail", arguments -> {
            int slot = getInt(arguments, 0);
            if (slot < 1) {
                throw new LuaException("Slot out of range (1 or greater)");
            }
            if (context == null || slot > context.stacks().size()) {
                return null;
            }
            BigItemStack entry = context.stacks().get(slot - 1);
            return of(LuaItems.detail(entry.stack, entry.count));
        });
        order.read("getCrafts", arguments -> {
            if (context == null) {
                return null;
            }
            Map<Integer, Object> crafts = new HashMap<>();
            for (CraftingEntry entry : context.crafts()) {
                Map<Integer, String> pattern = new HashMap<>();
                for (int slot = 0; slot < entry.pattern().size(); slot++) {
                    ItemStack stack = entry.pattern().get(slot).stack;
                    if (!stack.isEmpty()) {
                        pattern.put(slot + 1, stack.getItem().getRegistryName().toString());
                    }
                }
                crafts.put(crafts.size() + 1, Map.of("count", entry.count(), "recipe", pattern));
            }
            return of(crafts);
        });
        return order;
    }
}
