/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.api.contraption;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.minecraft.util.ResourceLocation;
import zone.rong.prompt.content.contraptions.Contraption;

/**
 * What kind of contraption a saved one is, so reading it back builds the right subclass.
 *
 * <p>Upstream registers these in a datapack registry so other mods can tag them. Nothing here has
 * tags yet and the only consumer is the NBT round trip, so this is a plain map.
 */
public final class ContraptionType {

    private static final Map<ResourceLocation, ContraptionType> TYPES = new HashMap<>();

    private final ResourceLocation id;
    private final Supplier<? extends Contraption> factory;

    private ContraptionType(ResourceLocation id, Supplier<? extends Contraption> factory) {
        this.id = id;
        this.factory = factory;
    }

    public static ContraptionType register(ResourceLocation id,
                                           Supplier<? extends Contraption> factory) {
        ContraptionType type = new ContraptionType(id, factory);
        if (TYPES.putIfAbsent(id, type) != null) {
            throw new IllegalStateException("Duplicate contraption type " + id);
        }
        return type;
    }

    public static @Nullable ContraptionType get(String id) {
        return TYPES.get(new ResourceLocation(id));
    }

    public ResourceLocation id() {
        return this.id;
    }

    public Contraption create() {
        return this.factory.get();
    }

    @Override
    public String toString() {
        return this.id.toString();
    }
}
