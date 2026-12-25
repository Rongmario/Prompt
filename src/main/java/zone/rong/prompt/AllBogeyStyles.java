/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.util.ResourceLocation;
import zone.rong.prompt.content.trains.bogey.BogeySizes;
import zone.rong.prompt.content.trains.bogey.BogeyStyle;

/**
 * Every bogey style Prompt registers. Mirrors Create's {@code AllBogeyStyles}.
 */
public final class AllBogeyStyles {

    public static final ResourceLocation STANDARD_CYCLE_GROUP = id("standard");

    private static final Map<ResourceLocation, BogeyStyle> STYLES = new HashMap<>();
    private static final Map<ResourceLocation, Map<ResourceLocation, BogeyStyle>> CYCLE_GROUPS =
        new HashMap<>();

    public static final BogeyStyle STANDARD = register(
        new BogeyStyle.Builder(id("standard"), STANDARD_CYCLE_GROUP)
            .displayName("prompt.bogey.style.standard")
            .size(BogeySizes.SMALL, AllBlocks.SMALL_BOGEY::get)
            .size(BogeySizes.LARGE, AllBlocks.LARGE_BOGEY::get)
            .build());

    private AllBogeyStyles() {}

    public static BogeyStyle register(BogeyStyle style) {
        STYLES.put(style.id, style);
        CYCLE_GROUPS.computeIfAbsent(style.cycleGroup, group -> new HashMap<>())
            .put(style.id, style);
        return style;
    }

    public static @Nullable BogeyStyle get(ResourceLocation id) {
        return STYLES.get(id);
    }

    public static Map<ResourceLocation, BogeyStyle> all() {
        return Collections.unmodifiableMap(STYLES);
    }

    public static Map<ResourceLocation, BogeyStyle> cycleGroup(ResourceLocation group) {
        return Collections.unmodifiableMap(CYCLE_GROUPS.getOrDefault(group, Collections.emptyMap()));
    }

    private static ResourceLocation id(String name) {
        return new ResourceLocation(Prompt.ID, name);
    }
}
