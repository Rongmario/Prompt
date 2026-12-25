/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.infrastructure.config;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.ObjDoubleConsumer;

import net.minecraft.block.Block;
import net.minecraftforge.common.config.Configuration;
import zone.rong.prompt.api.stress.BlockStressValues;

/** What each of Prompt's own blocks adds to a network. The blocks declare their defaults. */
public final class StressConfig {

    private static final String IMPACT = "kinetics.stressValues.impact";
    private static final String CAPACITY = "kinetics.stressValues.capacity";

    private static final Map<Block, Double> DEFAULT_IMPACTS = new LinkedHashMap<>();
    private static final Map<Block, Double> DEFAULT_CAPACITIES = new LinkedHashMap<>();

    private StressConfig() {}

    public static void setDefaultImpact(Block block, double impact) {
        DEFAULT_IMPACTS.put(block, impact);
    }

    public static void setDefaultCapacity(Block block, double capacity) {
        DEFAULT_CAPACITIES.put(block, capacity);
    }

    static void load(Configuration config) {
        config.setCategoryComment(IMPACT, "[in Stress Units] Configure the individual stress impact of "
            + "mechanical blocks. Note that this cost is doubled for every speed increase it receives.");
        config.setCategoryComment(CAPACITY,
            "[in Stress Units] Configure how much stress a source can accommodate for.");
        load(config, IMPACT, DEFAULT_IMPACTS, BlockStressValues::setImpact);
        load(config, CAPACITY, DEFAULT_CAPACITIES, BlockStressValues::setCapacity);
    }

    private static void load(Configuration config, String category, Map<Block, Double> defaults,
                             ObjDoubleConsumer<Block> values) {
        defaults.forEach((block, value) -> values.accept(block,
            config.get(category, block.getRegistryName().getPath(), value).getDouble(value)));
    }
}
