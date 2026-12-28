/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.link.controller;

import zone.rong.prompt.foundation.advancement.AllAdvancements;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import zone.rong.prompt.content.redstone.link.IRedstoneLinkable;
import zone.rong.prompt.content.redstone.link.RedstoneLinkNetworkHandler;
import zone.rong.prompt.content.redstone.link.RedstoneLinkNetworkHandler.FrequencyPair;

/**
 * The keys a player is holding down on a linked controller, each transmitting on the network for
 * as long as the presses keep arriving.
 */
public final class LinkedControllerServerHandler {

    /** Ticks a press stays live after the last packet, so a dropped packet does not stick. */
    private static final int TIMEOUT = 30;

    private static final Map<World, Map<UUID, Collection<ManualFrequencyEntry>>> RECEIVED =
        new WeakHashMap<>();

    private LinkedControllerServerHandler() {}

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !event.world.isRemote) {
            tick(event.world);
        }
    }

    private static void tick(World world) {
        Map<UUID, Collection<ManualFrequencyEntry>> map = RECEIVED.get(world);
        if (map == null) {
            return;
        }
        for (Iterator<Map.Entry<UUID, Collection<ManualFrequencyEntry>>> players =
             map.entrySet().iterator(); players.hasNext();) {
            Collection<ManualFrequencyEntry> entries = players.next().getValue();
            for (Iterator<ManualFrequencyEntry> iterator = entries.iterator();
                 iterator.hasNext();) {
                ManualFrequencyEntry entry = iterator.next();
                entry.decrement();
                if (!entry.isAlive()) {
                    RedstoneLinkNetworkHandler.removeFromNetwork(world, entry);
                    iterator.remove();
                }
            }
            if (entries.isEmpty()) {
                players.remove();
            }
        }
    }

    public static void receivePressed(World world, BlockPos pos, UUID playerId,
                                      List<FrequencyPair> pressed, boolean down) {
        Collection<ManualFrequencyEntry> entries = RECEIVED
            .computeIfAbsent(world, $ -> new HashMap<>())
            .computeIfAbsent(playerId, $ -> new ArrayList<>());

        for (FrequencyPair activated : pressed) {
            ManualFrequencyEntry existing = null;
            for (ManualFrequencyEntry entry : entries) {
                if (entry.getNetworkKey().equals(activated)) {
                    existing = entry;
                    break;
                }
            }
            if (existing != null) {
                if (down) {
                    existing.updatePosition(pos);
                } else {
                    existing.expire();
                }
                continue;
            }
            if (!down) {
                continue;
            }
            ManualFrequencyEntry entry = new ManualFrequencyEntry(pos, activated);
            RedstoneLinkNetworkHandler.addToNetwork(world, entry);
            entries.add(entry);
            if (RedstoneLinkNetworkHandler.getNetworkOf(world, entry).stream()
                .anyMatch(IRedstoneLinkable::isListening)) {
                AllAdvancements.LINKED_CONTROLLER.awardTo(world.getPlayerEntityByUUID(playerId));
            }
        }
    }

    private static final class ManualFrequencyEntry implements IRedstoneLinkable {

        private final FrequencyPair frequency;

        private BlockPos pos;

        private int ticksLeft = TIMEOUT;

        private ManualFrequencyEntry(BlockPos pos, FrequencyPair frequency) {
            this.pos = pos;
            this.frequency = frequency;
        }

        private void updatePosition(BlockPos pos) {
            this.pos = pos;
            this.ticksLeft = TIMEOUT;
        }

        private void decrement() {
            this.ticksLeft--;
        }

        private void expire() {
            this.ticksLeft = 0;
        }

        @Override
        public FrequencyPair getNetworkKey() {
            return this.frequency;
        }

        @Override
        public BlockPos getLocation() {
            return this.pos;
        }

        @Override
        public int getTransmittedStrength() {
            return this.isAlive() ? 15 : 0;
        }

        @Override
        public boolean isListening() {
            return false;
        }

        @Override
        public void setReceivedStrength(int power) {}

        @Override
        public boolean isAlive() {
            return this.ticksLeft > 0;
        }
    }
}
