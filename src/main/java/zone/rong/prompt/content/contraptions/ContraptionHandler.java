/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Every loaded contraption in a world, and the per-tick sweep over them.
 *
 * <p>Collision cannot run from the entity's own tick. An entity ticks once per world tick in an
 * order the world decides, and a structure has to be in its final position for the tick before
 * anything is pushed out of it, or an entity is resolved against where the structure was. So the
 * structures move on their own tick and everything collides afterwards.
 *
 * <p>The references are weak, because this is a cache of what the world already owns. A contraption
 * that is unloaded or removed must not be kept alive by being listed here.
 */
public final class ContraptionHandler {

    private static final Map<World, Map<Integer, WeakReference<AbstractContraptionEntity>>> LOADED =
        new WeakHashMap<>();

    private static final Map<World, List<AbstractContraptionEntity>> QUEUED = new WeakHashMap<>();

    private ContraptionHandler() {}

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            tick(event.world);
        }
    }

    /** A contraption entity is picked up wherever it comes from: spawned, loaded or read in. */
    @SubscribeEvent
    public static void onEntityJoinWorld(EntityJoinWorldEvent event) {
        Entity entity = event.getEntity();
        if (entity instanceof AbstractContraptionEntity contraptionEntity) {
            queued(event.getWorld()).add(contraptionEntity);
        }
    }

    public static void tick(World world) {
        Map<Integer, WeakReference<AbstractContraptionEntity>> loaded = loaded(world);
        List<AbstractContraptionEntity> queued = queued(world);

        for (AbstractContraptionEntity contraptionEntity : queued) {
            loaded.put(contraptionEntity.getEntityId(), new WeakReference<>(contraptionEntity));
        }
        queued.clear();

        Collection<WeakReference<AbstractContraptionEntity>> entities = loaded.values();
        for (Iterator<WeakReference<AbstractContraptionEntity>> iterator = entities.iterator();
             iterator.hasNext();) {
            AbstractContraptionEntity contraptionEntity = iterator.next().get();
            if (contraptionEntity == null || contraptionEntity.isDead) {
                iterator.remove();
                continue;
            }
            ContraptionCollider.collideEntities(contraptionEntity);
        }
    }

    /** Every contraption currently loaded in the world, for a client that has to find one. */
    public static Collection<WeakReference<AbstractContraptionEntity>> loadedIn(World world) {
        return loaded(world).values();
    }

    private static Map<Integer, WeakReference<AbstractContraptionEntity>> loaded(World world) {
        return LOADED.computeIfAbsent(world, key -> new HashMap<>());
    }

    private static List<AbstractContraptionEntity> queued(World world) {
        return QUEUED.computeIfAbsent(world, key -> new ArrayList<>());
    }
}
