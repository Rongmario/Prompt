/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.api.contraption;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

import zone.rong.prompt.content.contraptions.StructureBlockInfo;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/** How far a contraption may take a block. */
public enum ContraptionMovementSetting {

    MOVABLE,
    /** Moves, but a minecart contraption holding it cannot be picked up. */
    NO_PICKUP,
    UNMOVABLE;

    private static final Map<Block, Supplier<ContraptionMovementSetting>> REGISTRY = new HashMap<>();

    /** Kept out of static initialisation, because the config names this enum before blocks exist. */
    public static void registerDefaults() {
        register(Blocks.MOB_SPAWNER, () -> KineticsConfig.SPAWNER_MOVEMENT);
        register(Blocks.OBSIDIAN, () -> KineticsConfig.OBSIDIAN_MOVEMENT);
    }

    public static void register(Block block, Supplier<ContraptionMovementSetting> setting) {
        REGISTRY.put(block, setting);
    }

    public static ContraptionMovementSetting get(Block block) {
        if (block instanceof Provider provider) {
            return provider.getContraptionMovementSetting();
        }
        Supplier<ContraptionMovementSetting> setting = REGISTRY.get(block);
        return setting == null ? MOVABLE : setting.get();
    }

    public static boolean isNoPickup(Collection<StructureBlockInfo> blocks) {
        return blocks.stream().anyMatch(info -> get(info.state().getBlock()) == NO_PICKUP);
    }

    /** A block that answers for itself instead of through the registry. */
    public interface Provider {

        ContraptionMovementSetting getContraptionMovementSetting();
    }
}
