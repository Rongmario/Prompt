/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.bogey;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.util.ResourceLocation;
import zone.rong.prompt.Prompt;

/**
 * The wheel sizes a bogey can come in. A style supplies one block per size it supports, and
 * cycling a bogey walks this list.
 */
public final class BogeySizes {

    private static final Map<ResourceLocation, BogeySize> SIZES = new HashMap<>();
    private static final List<BogeySize> INCREASING = new ArrayList<>();

    public static final BogeySize SMALL = register(new BogeySize(id("small"), 6.5F / 16F));
    public static final BogeySize LARGE = register(new BogeySize(id("large"), 12.5F / 16F));

    private BogeySizes() {}

    public static BogeySize register(BogeySize size) {
        if (SIZES.putIfAbsent(size.id(), size) != null) {
            throw new IllegalArgumentException("Duplicate bogey size " + size.id());
        }
        INCREASING.add(size);
        INCREASING.sort(Comparator.comparing(BogeySize::wheelRadius));
        return size;
    }

    public static Map<ResourceLocation, BogeySize> all() {
        return Collections.unmodifiableMap(SIZES);
    }

    public static List<BogeySize> allSortedIncreasing() {
        return Collections.unmodifiableList(INCREASING);
    }

    private static ResourceLocation id(String name) {
        return new ResourceLocation(Prompt.ID, name);
    }

    public record BogeySize(ResourceLocation id, float wheelRadius) {

        public BogeySize nextBySize() {
            List<BogeySize> sizes = allSortedIncreasing();
            return sizes.get((sizes.indexOf(this) + 1) % sizes.size());
        }
    }
}
