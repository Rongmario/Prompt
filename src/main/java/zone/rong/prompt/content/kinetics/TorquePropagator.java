/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.world.World;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;

/**
 * Holds the kinetic networks, one map per world.
 *
 * <p>Networks are keyed by a long a source mints for itself, so a network survives a reload
 * without anything having to serialize the graph.
 */
public final class TorquePropagator {

    private static final Map<World, Map<Long, KineticNetwork>> NETWORKS = new HashMap<>();

    private TorquePropagator() {}

    public static void onLoadWorld(World world) {
        NETWORKS.put(world, new HashMap<>());
    }

    public static void onUnloadWorld(World world) {
        NETWORKS.remove(world);
    }

    public static KineticNetwork getOrCreateNetworkFor(KineticBlockEntity be) {
        Long id = be.network;
        if (id == null) {
            return null;
        }
        return NETWORKS.computeIfAbsent(be.getWorld(), ignored -> new HashMap<>())
            .computeIfAbsent(id, networkId -> {
                KineticNetwork network = new KineticNetwork();
                network.id = networkId;
                return network;
            });
    }

    static void forget(World world, Long id) {
        Map<Long, KineticNetwork> map = NETWORKS.get(world);
        if (map != null) {
            map.remove(id);
        }
    }
}
