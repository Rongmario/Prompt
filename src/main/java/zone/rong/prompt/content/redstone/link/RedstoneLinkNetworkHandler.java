/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.redstone.link;

import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Every live link in a world, grouped by the pair of items it is tuned to. A transmitter's
 * strength is handed to every receiver on the same pair within range.
 */
public final class RedstoneLinkNetworkHandler {

    /** How far apart two links on the same frequency may be, in blocks. */
    public static final int LINK_RANGE = 128;

    private static final Map<Integer, Map<FrequencyPair, Set<RedstoneLinkBlockEntity>>> NETWORKS =
        new HashMap<>();

    private RedstoneLinkNetworkHandler() {}

    public static void onUnloadWorld(World world) {
        NETWORKS.remove(world.provider.getDimension());
    }

    public static void addToNetwork(World world, RedstoneLinkBlockEntity link) {
        networkOf(world, link.getNetworkKey()).add(link);
        updateNetworkOf(world, link);
    }

    public static void removeFromNetwork(World world, RedstoneLinkBlockEntity link) {
        Set<RedstoneLinkBlockEntity> network = networkOf(world, link.getNetworkKey());
        network.remove(link);
        if (network.isEmpty()) {
            networksIn(world).remove(link.getNetworkKey());
            return;
        }
        updateNetworkOf(world, link);
    }

    public static void updateNetworkOf(World world, RedstoneLinkBlockEntity actor) {
        Set<RedstoneLinkBlockEntity> network = networkOf(world, actor.getNetworkKey());
        int power = 0;
        for (Iterator<RedstoneLinkBlockEntity> iterator = network.iterator();
             iterator.hasNext();) {
            RedstoneLinkBlockEntity other = iterator.next();
            if (other.isInvalid()) {
                iterator.remove();
                continue;
            }
            if (withinRange(actor.getPos(), other.getPos())) {
                power = Math.max(other.getTransmittedStrength(), power);
            }
        }
        for (RedstoneLinkBlockEntity other : network) {
            if (!other.isTransmitter() && withinRange(actor.getPos(), other.getPos())) {
                other.setReceivedStrength(power);
            }
        }
    }

    private static boolean withinRange(BlockPos from, BlockPos to) {
        return from.distanceSq(to) <= LINK_RANGE * LINK_RANGE;
    }

    private static Set<RedstoneLinkBlockEntity> networkOf(World world, FrequencyPair key) {
        return networksIn(world).computeIfAbsent(key, $ -> new LinkedHashSet<>());
    }

    private static Map<FrequencyPair, Set<RedstoneLinkBlockEntity>> networksIn(World world) {
        return NETWORKS.computeIfAbsent(world.provider.getDimension(), $ -> new HashMap<>());
    }

    /** One slot of a link's frequency: the item it is tuned to, ignoring stack size. */
    public record Frequency(Item item, int metadata) {

        public static final Frequency EMPTY = new Frequency(null, 0);

        public static Frequency of(ItemStack stack) {
            return stack.isEmpty() ? EMPTY : new Frequency(stack.getItem(), stack.getMetadata());
        }
    }

    public record FrequencyPair(Frequency first, Frequency second) {}
}
