/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.link;

import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.infrastructure.config.LogisticsConfig;

/**
 * Every live link in a world, grouped by the pair of items it is tuned to. A transmitter's
 * strength is handed to every receiver on the same pair within range.
 */
public final class RedstoneLinkNetworkHandler {

    private static final Map<Integer, Map<FrequencyPair, Set<IRedstoneLinkable>>> NETWORKS =
        new HashMap<>();

    private RedstoneLinkNetworkHandler() {}

    public static void onUnloadWorld(World world) {
        NETWORKS.remove(world.provider.getDimension());
    }

    public static void addToNetwork(World world, IRedstoneLinkable link) {
        networkOf(world, link.getNetworkKey()).add(link);
        updateNetworkOf(world, link);
    }

    public static void removeFromNetwork(World world, IRedstoneLinkable link) {
        Set<IRedstoneLinkable> network = networkOf(world, link.getNetworkKey());
        network.remove(link);
        if (network.isEmpty()) {
            networksIn(world).remove(link.getNetworkKey());
            return;
        }
        updateNetworkOf(world, link);
    }

    public static void updateNetworkOf(World world, IRedstoneLinkable actor) {
        Set<IRedstoneLinkable> network = networkOf(world, actor.getNetworkKey());
        int power = 0;
        for (Iterator<IRedstoneLinkable> iterator = network.iterator(); iterator.hasNext();) {
            IRedstoneLinkable other = iterator.next();
            if (!other.isAlive()) {
                iterator.remove();
                continue;
            }
            if (withinRange(actor.getLocation(), other.getLocation())) {
                power = Math.max(other.getTransmittedStrength(), power);
            }
        }
        for (IRedstoneLinkable other : network) {
            if (other.isListening() && withinRange(actor.getLocation(), other.getLocation())) {
                other.setReceivedStrength(power);
            }
        }
    }

    public static Set<IRedstoneLinkable> getNetworkOf(World world, IRedstoneLinkable actor) {
        return networkOf(world, actor.getNetworkKey());
    }

    /** Whether anything loaded, in any dimension, is sending on this frequency. */
    public static boolean hasAnyLoadedPower(FrequencyPair key) {
        for (Map<FrequencyPair, Set<IRedstoneLinkable>> networks : NETWORKS.values()) {
            for (IRedstoneLinkable link : networks.getOrDefault(key, Set.of())) {
                if (link.isAlive() && link.getTransmittedStrength() > 0) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean withinRange(BlockPos from, BlockPos to) {
        return from.distanceSq(to) < (double) LogisticsConfig.LINK_RANGE * LogisticsConfig.LINK_RANGE;
    }

    private static Set<IRedstoneLinkable> networkOf(World world, FrequencyPair key) {
        return networksIn(world).computeIfAbsent(key, $ -> new LinkedHashSet<>());
    }

    private static Map<FrequencyPair, Set<IRedstoneLinkable>> networksIn(World world) {
        return NETWORKS.computeIfAbsent(world.provider.getDimension(), $ -> new HashMap<>());
    }

    /**
     * One slot of a link's frequency. Dyed leather keeps its colour apart, and wear and stack size
     * are left out.
     */
    public record Frequency(Item item, int metadata, int color) {

        public static final Frequency EMPTY = new Frequency(null, 0, -1);

        public static Frequency of(ItemStack stack) {
            if (stack.isEmpty()) {
                return EMPTY;
            }
            Item item = stack.getItem();
            return new Frequency(item, item.isDamageable() ? 0 : stack.getMetadata(),
                item instanceof ItemArmor armor && armor.hasColor(stack)
                    ? armor.getColor(stack) : -1);
        }
    }

    public record FrequencyPair(Frequency first, Frequency second) {}
}
