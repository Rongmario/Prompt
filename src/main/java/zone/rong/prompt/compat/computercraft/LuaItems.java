/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.computercraft;

import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;

import dan200.computercraft.api.lua.LuaException;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.oredict.OreDictionary;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.box.PackageItem;

/** Items as ComputerCraft's own peripherals describe them on 1.12, and the reverse. */
final class LuaItems {

    private LuaItems() {}

    static Map<String, Object> basic(ItemStack stack, int count) {
        Map<String, Object> details = new HashMap<>();
        details.put("name", stack.getItem().getRegistryName().toString());
        details.put("damage", stack.getItemDamage());
        details.put("count", count);
        return details;
    }

    static Map<String, Object> detail(ItemStack stack, int count) {
        Map<String, Object> details = basic(stack, count);
        if (stack.isEmpty()) {
            return details;
        }
        details.put("displayName", stack.getDisplayName());
        details.put("maxCount", stack.getMaxStackSize());
        details.put("maxDamage", stack.getMaxDamage());
        Map<String, Boolean> ores = new HashMap<>();
        for (int ore : OreDictionary.getOreIDs(stack)) {
            ores.put(OreDictionary.getOreName(ore), true);
        }
        details.put("ores", ores);
        if (PackageItem.isPackage(stack)) {
            details.put("package", new PackageLuaObject(null, stack));
        }
        return details;
    }

    /** The occupied slots, numbered from one. */
    static Map<Integer, Object> list(IItemHandler inventory) {
        Map<Integer, Object> slots = new HashMap<>();
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                slots.put(slot + 1, basic(stack, stack.getCount()));
            }
        }
        return slots;
    }

    static @Nullable Map<String, Object> detail(IItemHandler inventory, int slot) throws LuaException {
        ItemStack stack = inventory.getStackInSlot(check(slot, inventory.getSlots()));
        return stack.isEmpty() ? null : detail(stack, stack.getCount());
    }

    /** A slot given from one, as an index. */
    static int check(int slot, int size) throws LuaException {
        if (slot < 1 || slot > size) {
            throw new LuaException("Slot " + slot + " out of range, available slots between 1 and " + size);
        }
        return slot - 1;
    }

    static Item item(String name) {
        Item item = Item.getByNameOrId(name);
        return item == null ? Items.AIR : item;
    }

    /** An item named alone, or in a table with a damage value and a count. */
    static BigItemStack parse(@Nullable Object value) throws LuaException {
        if (value instanceof String name) {
            return new BigItemStack(new ItemStack(item(name)), 1);
        }
        if (value instanceof Map<?, ?> table) {
            String name = table.get("name") instanceof String text ? text : "minecraft:air";
            int count = table.get("count") instanceof Number number ? number.intValue() : 1;
            int damage = table.get("damage") instanceof Number number ? number.intValue() : 0;
            if (count > 256) {
                throw new LuaException("Count for item " + name + " exceeds 256");
            }
            return new BigItemStack(new ItemStack(item(name), 1, damage), count);
        }
        if (value == null) {
            return new BigItemStack(ItemStack.EMPTY, 1);
        }
        throw new LuaException("Table, string or nil expected for each item entry");
    }
}
