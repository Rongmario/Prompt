/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.computercraft;

import java.util.HashMap;
import java.util.Map;

import dan200.computercraft.api.lua.LuaException;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTPrimitive;
import net.minecraft.nbt.NBTTagByte;
import net.minecraft.nbt.NBTTagByteArray;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagDouble;
import net.minecraft.nbt.NBTTagInt;
import net.minecraft.nbt.NBTTagIntArray;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;

/**
 * A schedule's NBT as a Lua table and back, with the keys in snake case as Create writes them
 * there. An item's own tag is left as it is, since its keys belong to whoever wrote them.
 */
public final class LuaNbt {

    private LuaNbt() {}

    public static Object toLua(NBTTagCompound tag) {
        return table(tag, false);
    }

    private static Map<Object, Object> table(NBTTagCompound tag, boolean raw) {
        Map<Object, Object> table = new HashMap<>();
        for (String key : tag.getKeySet()) {
            NBTBase value = tag.getTag(key);
            Object lua = value instanceof NBTTagByte number && key.equals("Count")
                ? number.getByte() : value(value, raw || key.equals("tag") && tag.hasKey("id"));
            table.put(raw ? key : snakeCase(key), lua);
        }
        return table;
    }

    private static Object value(NBTBase tag, boolean raw) {
        return switch (tag) {
            case NBTTagByte number -> number.getByte() != 0;
            case NBTPrimitive number -> number.getDouble();
            case NBTTagString string -> string.getString();
            case NBTTagCompound compound -> table(compound, raw);
            case NBTTagList list -> {
                Map<Object, Object> values = new HashMap<>();
                for (int i = 0; i < list.tagCount(); i++) {
                    values.put(i + 1, value(list.get(i), raw));
                }
                yield values;
            }
            case NBTTagByteArray array -> {
                Map<Object, Object> values = new HashMap<>();
                for (byte each : array.getByteArray()) {
                    values.put(values.size() + 1, each);
                }
                yield values;
            }
            case NBTTagIntArray array -> {
                Map<Object, Object> values = new HashMap<>();
                for (int each : array.getIntArray()) {
                    values.put(values.size() + 1, each);
                }
                yield values;
            }
            default -> tag.toString();
        };
    }

    public static NBTTagCompound fromLua(Map<?, ?> table) throws LuaException {
        return compound(table, false);
    }

    private static NBTTagCompound compound(Map<?, ?> table, boolean raw) throws LuaException {
        boolean item = table.containsKey("id") && table.containsKey("count");
        NBTTagCompound compound = new NBTTagCompound();
        for (Map.Entry<?, ?> entry : table.entrySet()) {
            if (!(entry.getKey() instanceof String key) || key.isEmpty()) {
                throw new LuaException("table key is not of type string");
            }
            // An item is read back by the lower case "id" and "tag" it was written with.
            boolean kept = raw || item && (key.equals("id") || key.equals("tag"));
            NBTBase value = key.equals("count") && entry.getValue() instanceof Number number
                ? new NBTTagByte(number.byteValue())
                : tag(entry.getValue(), raw || item && key.equals("tag"));
            compound.setTag(kept ? key : camelCase(key), value);
        }
        return compound;
    }

    private static NBTBase tag(Object value, boolean raw) throws LuaException {
        if (value instanceof Boolean flag) {
            return new NBTTagByte((byte) (flag ? 1 : 0));
        }
        if (value instanceof Number number) {
            return number.intValue() == number.doubleValue()
                ? new NBTTagInt(number.intValue()) : new NBTTagDouble(number.doubleValue());
        }
        if (value instanceof String string) {
            return new NBTTagString(string);
        }
        if (value instanceof Map<?, ?> table) {
            if (!table.containsKey(1.0)) {
                return compound(table, raw);
            }
            NBTTagList list = new NBTTagList();
            for (int i = 1; i <= table.size(); i++) {
                Object each = table.get((double) i);
                if (each != null) {
                    list.appendTag(tag(each, raw));
                }
            }
            return list;
        }
        throw new LuaException("unknown object type " + value.getClass().getName());
    }

    private static String snakeCase(String key) {
        StringBuilder builder = new StringBuilder();
        for (char letter : key.toCharArray()) {
            if (Character.isUpperCase(letter) && !builder.isEmpty()) {
                builder.append('_');
            }
            builder.append(Character.toLowerCase(letter));
        }
        return builder.toString();
    }

    private static String camelCase(String key) {
        StringBuilder builder = new StringBuilder();
        boolean upper = true;
        for (char letter : key.toCharArray()) {
            if (letter == '_') {
                upper = true;
                continue;
            }
            builder.append(upper ? Character.toUpperCase(letter) : Character.toLowerCase(letter));
            upper = false;
        }
        return builder.toString();
    }
}
