/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.registrate;

import java.util.function.Function;

import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import zone.rong.prompt.backport.entity.EntityTypeInfo;

/**
 * Builds an entity type.
 *
 * <p>Modern Minecraft's {@code EntityType.Builder} carries size, which 1.12.2 reads off the entity
 * instance instead, so only the tracker settings are here. The defaults match what Forge's
 * {@code EntityEntryBuilder} uses when you say nothing.
 */
public final class EntityBuilder<T extends Entity>
    extends Builder<EntityTypeInfo<T>, EntityBuilder<T>> {

    private final Class<T> type;
    private final Function<World, T> factory;

    private int trackingRange = 64;
    private int updateFrequency = 3;
    private boolean velocityUpdates = true;

    EntityBuilder(Registrate registrate, String name, Class<T> type, Function<World, T> factory) {
        super(registrate, name);
        this.type = type;
        this.factory = factory;
    }

    /**
     * @param trackingRange   how far away a client is still sent updates, in blocks
     * @param updateFrequency ticks between updates
     * @param velocityUpdates whether motion is synced as well as position
     */
    public EntityBuilder<T> tracker(int trackingRange, int updateFrequency,
                                    boolean velocityUpdates) {
        this.trackingRange = trackingRange;
        this.updateFrequency = updateFrequency;
        this.velocityUpdates = velocityUpdates;
        return this;
    }

    public EntityEntry<T> register() {
        return this.registrate.acceptEntity(this, new EntityTypeInfo<>(this.id(), this.type,
            this.factory, this.trackingRange, this.updateFrequency, this.velocityUpdates));
    }

    @Override
    protected EntityBuilder<T> self() {
        return this;
    }
}
