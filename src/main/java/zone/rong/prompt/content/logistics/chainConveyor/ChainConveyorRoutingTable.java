/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.chainConveyor;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.content.logistics.box.PackageItem;

/**
 * Which chain to leave a wheel by for each address. Wheels tell their neighbours what they can
 * reach, and an entry that stops being told decays.
 */
public class ChainConveyorRoutingTable {

    private static final int ENTRY_TIMEOUT = 100;

    private static final int PORT_ENTRY_TIMEOUT = 20;

    private final List<Entry> entriesByDistance = new ArrayList<>();

    int lastUpdate;

    boolean changed;

    void tick() {
        this.entriesByDistance.forEach(entry -> entry.timeout--);
        this.changed |= this.entriesByDistance.removeIf(entry -> entry.timeout <= 0);
        this.lastUpdate++;
    }

    boolean shouldAdvertise() {
        return this.changed || this.lastUpdate > ENTRY_TIMEOUT - 20;
    }

    /** A port on this wheel, or on the chain leaving it by {@code connection}. */
    public void receivePortInfo(String filter, BlockPos connection) {
        this.insert(new Entry(filter, "*".equals(filter) ? 1000 : 0, connection,
            PORT_ENTRY_TIMEOUT, true));
    }

    public void removePort(String filter) {
        this.entriesByDistance.removeIf(entry -> entry.endOfRoute && entry.port.equals(filter));
        this.changed = true;
    }

    /** The chain towards the box's address, or the origin to stay on the wheel. */
    public BlockPos getExitFor(ItemStack box) {
        for (Entry entry : this.entriesByDistance) {
            if (PackageItem.matchAddress(box, entry.port)) {
                return entry.nextConnection;
            }
        }
        return BlockPos.ORIGIN;
    }

    void advertiseTo(BlockPos connection, ChainConveyorRoutingTable other) {
        BlockPos back = BlockPos.ORIGIN.subtract(connection);
        for (Entry entry : this.entriesByDistance) {
            if (entry.endOfRoute || !connection.equals(entry.nextConnection)) {
                other.insert(new Entry(entry.port, entry.distance + 1, back, ENTRY_TIMEOUT, false));
            }
        }
        other.entriesByDistance.removeIf(entry -> entry.timeout < ENTRY_TIMEOUT
            && !entry.endOfRoute && back.equals(entry.nextConnection));
    }

    /**
     * Keeps the shortest route to each port. A longer or different route is ignored, so the old one
     * has to decay before it is replaced.
     */
    private void insert(Entry added) {
        int index = 0;
        for (int i = 0; i < this.entriesByDistance.size(); i++) {
            Entry entry = this.entriesByDistance.get(i);
            if (entry.distance > added.distance) {
                break;
            }
            if (entry.port.equals(added.port)) {
                if (entry.distance == added.distance
                    && entry.nextConnection.equals(added.nextConnection)) {
                    entry.timeout = ENTRY_TIMEOUT;
                }
                return;
            }
            index = i + 1;
        }
        this.entriesByDistance.add(index, added);
        this.changed = true;
    }

    private static final class Entry {

        private final String port;

        private final int distance;

        private final BlockPos nextConnection;

        private final boolean endOfRoute;

        private int timeout;

        private Entry(String port, int distance, BlockPos nextConnection, int timeout,
                      boolean endOfRoute) {
            this.port = port;
            this.distance = distance;
            this.nextConnection = nextConnection;
            this.timeout = timeout;
            this.endOfRoute = endOfRoute;
        }
    }
}
