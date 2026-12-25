/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.entity;

import java.util.function.Function;

import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

/**
 * Modern Minecraft's {@code EntityType}: a registered entity kind you can build one of.
 *
 * <p>Named for what it is rather than {@code EntityType}, because Forge 1.12.2 already has an
 * {@code EntityEntry} in the same role and a second {@code EntityType} in scope reads as a
 * mistake. Create calls {@code AllEntityTypes.SUPER_GLUE.create(level)}, which this answers.
 */
public final class EntityTypeInfo<T extends Entity> {

    private final ResourceLocation id;
    private final Class<T> type;
    private final Function<World, T> factory;
    private final int trackingRange;
    private final int updateFrequency;
    private final boolean velocityUpdates;

    public EntityTypeInfo(ResourceLocation id, Class<T> type, Function<World, T> factory,
                          int trackingRange, int updateFrequency, boolean velocityUpdates) {
        this.id = id;
        this.type = type;
        this.factory = factory;
        this.trackingRange = trackingRange;
        this.updateFrequency = updateFrequency;
        this.velocityUpdates = velocityUpdates;
    }

    public ResourceLocation id() {
        return this.id;
    }

    public Class<T> type() {
        return this.type;
    }

    public Function<World, T> factory() {
        return this.factory;
    }

    public int trackingRange() {
        return this.trackingRange;
    }

    public int updateFrequency() {
        return this.updateFrequency;
    }

    public boolean velocityUpdates() {
        return this.velocityUpdates;
    }

    public T create(World world) {
        return this.factory.apply(world);
    }
}
