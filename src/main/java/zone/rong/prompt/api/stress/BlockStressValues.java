/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.api.stress;

import java.util.Map;

import it.unimi.dsi.fastutil.objects.Reference2DoubleOpenHashMap;
import net.minecraft.block.Block;

/**
 * How much stress a block applies, and how much capacity it provides.
 *
 * <p>Both are per unit of speed. A network is overstressed when the stress its members apply
 * exceeds the capacity its sources provide, which is what stops one water wheel driving a factory.
 */
public final class BlockStressValues {

    private static final Map<Block, Double> IMPACTS = new Reference2DoubleOpenHashMap<>();
    private static final Map<Block, Double> CAPACITIES = new Reference2DoubleOpenHashMap<>();

    private BlockStressValues() {}

    public static void setImpact(Block block, double impact) {
        IMPACTS.put(block, impact);
    }

    public static void setCapacity(Block block, double capacity) {
        CAPACITIES.put(block, capacity);
    }

    public static double getImpact(Block block) {
        return IMPACTS.getOrDefault(block, 0.0D);
    }

    public static double getCapacity(Block block) {
        return CAPACITIES.getOrDefault(block, 0.0D);
    }

    public static boolean hasImpact(Block block) {
        return IMPACTS.containsKey(block);
    }
}
