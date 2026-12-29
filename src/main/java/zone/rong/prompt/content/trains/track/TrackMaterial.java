/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.track;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.block.Block;
import net.minecraft.util.ResourceLocation;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.Prompt;

/**
 * What a run of track is made of. A bogey only rides the type it was built for.
 *
 * @param block the track that lays this material, which a broken curve drops
 */
public record TrackMaterial(ResourceLocation id, ResourceLocation type, Supplier<Block> block) {

    public static final ResourceLocation STANDARD = new ResourceLocation(Prompt.ID, "standard");

    private static final Map<ResourceLocation, TrackMaterial> ALL = new HashMap<>();

    public static final TrackMaterial ANDESITE = register(new TrackMaterial(
        new ResourceLocation(Prompt.ID, "andesite"), STANDARD, () -> AllBlocks.TRACK.get()));

    public static TrackMaterial register(TrackMaterial material) {
        ALL.put(material.id(), material);
        return material;
    }

    /** Track whose material has gone, with the mod that added it, counts as andesite. */
    public static TrackMaterial get(String id) {
        return ALL.getOrDefault(new ResourceLocation(id), ANDESITE);
    }
}
