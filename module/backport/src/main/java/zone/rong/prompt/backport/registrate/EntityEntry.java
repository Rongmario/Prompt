/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.registrate;

import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import zone.rong.prompt.backport.entity.EntityTypeInfo;

/**
 * A handle on a registered entity type, matching {@link BlockEntry} and {@link BlockEntityEntry}.
 */
public final class EntityEntry<T extends Entity> extends RegistryEntry<EntityTypeInfo<T>> {

    EntityEntry(ResourceLocation id, EntityTypeInfo<T> type) {
        super(id, type);
    }

    public T create(World world) {
        return this.get().create(world);
    }

    public boolean is(Entity entity) {
        return this.get().type().isInstance(entity);
    }
}
