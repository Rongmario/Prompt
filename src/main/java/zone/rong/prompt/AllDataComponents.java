/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.backport.codec.BackportCodecs;
import zone.rong.prompt.backport.component.DataComponentRegistry;
import zone.rong.prompt.backport.component.DataComponentType;

/**
 * Every value Prompt stores on an item stack. Mirrors Create's own {@code AllDataComponents}.
 */
public final class AllDataComponents {

    /** The shaft a belt connector was first clicked on, while it waits for the second. */
    public static final DataComponentType<BlockPos> BELT_FIRST_SHAFT = register("belt_first_shaft",
        DataComponentType.<BlockPos>builder()
            .persistent(BackportCodecs.BLOCK_POS)
            .networkSynchronized(BackportCodecs.BLOCK_POS_STREAM)
            .build());

    private AllDataComponents() {}

    public static void init() {}

    private static <T> DataComponentType<T> register(String name, DataComponentType<T> type) {
        return DataComponentRegistry.register(new ResourceLocation(Prompt.ID, name), type);
    }
}
