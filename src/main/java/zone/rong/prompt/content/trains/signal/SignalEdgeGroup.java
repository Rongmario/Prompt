/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.signal;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import zone.rong.prompt.content.trains.entity.Train;

/**
 * One signal block: the stretch of track between signal boundaries, and whoever is in it.
 *
 * <p>The trains set is rebuilt every tick from the trains themselves, so a group only ever reports
 * what is on it right now. A reservation holds the group for a train that is about to enter, which
 * is what stops two trains claiming the same stretch in the same tick.
 *
 * <p>Create also gives each group a colour, for the debug overlay and the signal's own display.
 * Prompt has neither, so colours are not ported.
 */
public class SignalEdgeGroup {

    public final UUID id;

    public final Set<Train> trains = new HashSet<>();
    public @Nullable SignalBoundary reserved;

    /** The groups on the other side of each boundary, which is what a chain signal would read. */
    public final Set<UUID> adjacent = new HashSet<>();

    /** Groups whose track crosses this one's, filled in again every tick. */
    public final Set<SignalEdgeGroup> crossing = new HashSet<>();

    public boolean fallbackGroup;

    public SignalEdgeGroup(UUID id) {
        this.id = id;
    }

    public SignalEdgeGroup asFallback() {
        this.fallbackGroup = true;
        return this;
    }

    public boolean isOccupiedUnless(Train train) {
        return this.heldAgainst(train)
            || this.crossing.stream().anyMatch(other -> other.heldAgainst(train));
    }

    private boolean heldAgainst(Train train) {
        return this.reserved != null || this.trains.size() > 1
            || !this.trains.isEmpty() && !this.trains.contains(train);
    }

    public boolean isOccupiedUnless(SignalBoundary boundary) {
        return this.heldAgainst(boundary)
            || this.crossing.stream().anyMatch(other -> other.heldAgainst(boundary));
    }

    private boolean heldAgainst(SignalBoundary boundary) {
        return !this.trains.isEmpty() || this.reserved != null && this.reserved != boundary;
    }

    public void putAdjacent(UUID adjacent) {
        this.adjacent.add(adjacent);
    }

    public void removeAdjacent(UUID adjacent) {
        this.adjacent.remove(adjacent);
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setUniqueId("Id", this.id);
        tag.setBoolean("Fallback", this.fallbackGroup);
        return tag;
    }

    public static SignalEdgeGroup read(NBTTagCompound tag) {
        SignalEdgeGroup group = new SignalEdgeGroup(tag.getUniqueId("Id"));
        group.fallbackGroup = tag.getBoolean("Fallback");
        return group;
    }
}
