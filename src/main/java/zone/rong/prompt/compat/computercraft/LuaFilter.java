/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.computercraft;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import javax.annotation.Nullable;

import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.lua.LuaException;
import zone.rong.prompt.foundation.utility.Glob;

/**
 * Create's item filters for {@code requestFiltered}. A table matches an item when each of its
 * entries does, and {@code _op} and {@code _mode} change how.
 */
final class LuaFilter {

    private LuaFilter() {}

    static boolean matches(Object wanted, @Nullable Object found) throws LuaException {
        if (Objects.equals(found, wanted)) {
            return true;
        }
        if (wanted instanceof Number number && found instanceof Number other) {
            return number.doubleValue() == other.doubleValue();
        }
        if (!(wanted instanceof Map<?, ?> table)) {
            return false;
        }
        if (table.get("_op") instanceof String operator && table.get("value") != null) {
            return operate(operator, table.get("value"), found);
        }
        return found instanceof Map<?, ?> other && matchTable(new HashMap<>(table), other);
    }

    private static boolean operate(String operator, Object value, @Nullable Object found) throws LuaException {
        switch (operator) {
            case "not" -> {
                return !matches(value, found);
            }
            case "any", "all" -> {
                List<?> values = value instanceof Map<?, ?> map ? asList(map) : null;
                if (values == null) {
                    throw new LuaException(operator + " operator requires a list of values");
                }
                boolean all = operator.equals("all");
                for (Object each : values) {
                    if (matches(each, found) != all) {
                        return !all;
                    }
                }
                return all;
            }
            case "type" -> {
                return switch (String.valueOf(value)) {
                    case "nil" -> found == null;
                    case "number" -> found instanceof Number;
                    case "string" -> found instanceof String;
                    case "boolean" -> found instanceof Boolean;
                    case "table" -> found instanceof Map;
                    case "list" -> found instanceof Map<?, ?> map && asList(map) != null;
                    case "map" -> found instanceof Map<?, ?> map && asList(map) == null;
                    case "object" -> found instanceof ILuaObject;
                    default -> throw new LuaException("Unknown type: " + value);
                };
            }
        }
        if (found instanceof Number number && value instanceof Number limit) {
            double left = number.doubleValue();
            double right = limit.doubleValue();
            return switch (operator) {
                case ">" -> left > right;
                case ">=" -> left >= right;
                case "<" -> left < right;
                case "<=" -> left <= right;
                case "==" -> left == right;
                case "~=" -> left != right;
                default -> throw new LuaException("Unknown operator: " + operator);
            };
        }
        if (found instanceof String text && value instanceof String pattern) {
            return switch (operator) {
                case "glob" -> text.matches(Glob.toRegexPattern(pattern, ""));
                case "regex" -> text.matches(pattern);
                default -> throw new LuaException("Unknown operator: " + operator);
            };
        }
        throw new LuaException("Operator " + operator + " not supported for type "
            + value.getClass().getSimpleName());
    }

    private static boolean matchTable(Map<?, ?> wanted, Map<?, ?> found) throws LuaException {
        String mode = wanted.remove("_mode") instanceof String text ? text.toLowerCase(Locale.ROOT) : "contains";
        if (!mode.equals("exact") && !mode.equals("contains") && !mode.equals("contained")) {
            throw new LuaException("Invalid match mode: " + mode + ", expected 'exact', 'contained' or 'contains'");
        }
        List<?> wantedList = asList(wanted);
        List<?> foundList = asList(found);
        if (wantedList != null && foundList != null) {
            if (mode.equals("exact") && wantedList.size() != foundList.size()) {
                return false;
            }
            // Contained asks the reverse, that everything the item has was asked for.
            boolean reverse = mode.equals("contained");
            List<Object> unused = new ArrayList<>(reverse ? wantedList : foundList);
            for (Object each : reverse ? foundList : wantedList) {
                boolean taken = false;
                for (Iterator<Object> candidates = unused.iterator(); !taken && candidates.hasNext(); ) {
                    Object candidate = candidates.next();
                    if (reverse ? matches(candidate, each) : matches(each, candidate)) {
                        candidates.remove();
                        taken = true;
                    }
                }
                if (!taken) {
                    return false;
                }
            }
            return true;
        }
        if (mode.equals("exact") && !wanted.keySet().equals(found.keySet())) {
            return false;
        }
        for (Object key : mode.equals("contained") ? found.keySet() : wanted.keySet()) {
            if (!wanted.containsKey(key) || !found.containsKey(key) || !matches(wanted.get(key), found.get(key))) {
                return false;
            }
        }
        return true;
    }

    /** The values of a table keyed from one upwards, or null for any other table. */
    private static @Nullable List<Object> asList(Map<?, ?> table) {
        List<Object> values = new ArrayList<>(Collections.nCopies(table.size(), null));
        for (Map.Entry<?, ?> entry : table.entrySet()) {
            if (!(entry.getKey() instanceof Number number)) {
                return null;
            }
            double index = number.doubleValue() - 1;
            if (index != Math.floor(index) || index < 0 || index >= table.size()) {
                return null;
            }
            values.set((int) index, entry.getValue());
        }
        return values;
    }
}
