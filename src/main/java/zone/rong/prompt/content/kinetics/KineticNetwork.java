/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;

/**
 * One connected set of kinetic components, tracking how much stress its members apply against how
 * much capacity its sources provide.
 *
 * <p>Both numbers scale with speed, so the same mill overstresses a slow network and not a fast
 * one. Members in unloaded chunks are remembered as three totals rather than as objects, which is
 * what lets a network survive being partly unloaded.
 */
public class KineticNetwork {

    public Long id;
    public boolean initialized;
    public final Map<KineticBlockEntity, Float> sources = new HashMap<>();
    public final Map<KineticBlockEntity, Float> members = new HashMap<>();

    private float currentCapacity;
    private float currentStress;
    private float unloadedCapacity;
    private float unloadedStress;
    private int unloadedMembers;

    private static float getStressMultiplierForSpeed(float speed) {
        return Math.abs(speed);
    }

    /**
     * Seeds the unloaded totals from a member that was saved with them, which is how a network
     * reappears with the right numbers before the rest of it loads.
     */
    public void initFromBlockEntity(float maxStress, float currentStress, int members) {
        this.unloadedCapacity = maxStress;
        this.unloadedStress = currentStress;
        this.unloadedMembers = members;
        this.initialized = true;
        this.updateStress();
        this.updateCapacity();
    }

    /**
     * Takes a member over from the unloaded totals without resyncing the whole network.
     */
    public void addSilently(KineticBlockEntity be, float lastCapacity, float lastStress) {
        if (this.members.containsKey(be)) {
            return;
        }
        if (be.isSource()) {
            this.unloadedCapacity -= lastCapacity * getStressMultiplierForSpeed(be.getGeneratedSpeed());
            this.sources.put(be, be.calculateAddedStressCapacity());
        }

        this.unloadedStress -= lastStress * getStressMultiplierForSpeed(be.getTheoreticalSpeed());
        this.members.put(be, be.calculateStressApplied());

        this.unloadedMembers = Math.max(0, this.unloadedMembers - 1);
        this.unloadedCapacity = Math.max(0.0F, this.unloadedCapacity);
        this.unloadedStress = Math.max(0.0F, this.unloadedStress);
    }

    /** Tells a member whose saved capacity is out of date what the network has by now. */
    public void correct(KineticBlockEntity be) {
        if (be.getCapacity() != this.currentCapacity) {
            this.updateFromNetwork(be);
        }
    }

    public void add(KineticBlockEntity be) {
        if (this.members.containsKey(be)) {
            return;
        }
        if (be.isSource()) {
            this.sources.put(be, be.calculateAddedStressCapacity());
        }
        this.members.put(be, be.calculateStressApplied());
        this.updateFromNetwork(be);
        be.networkDirty = true;
    }

    public void updateCapacityFor(KineticBlockEntity be, float capacity) {
        this.sources.put(be, capacity);
        this.updateCapacity();
    }

    public void updateStressFor(KineticBlockEntity be, float stress) {
        this.members.put(be, stress);
        this.updateStress();
    }

    public void remove(KineticBlockEntity be) {
        if (!this.members.containsKey(be)) {
            return;
        }
        if (be.isSource()) {
            this.sources.remove(be);
        }
        this.members.remove(be);
        be.updateFromNetwork(0, 0, 0);

        if (this.members.isEmpty()) {
            TorquePropagator.forget(be.getWorld(), this.id);
            return;
        }

        // One surviving member recomputes the totals on its next tick.
        this.members.keySet().stream().findFirst().ifPresent(member -> member.networkDirty = true);
    }

    public void sync() {
        for (KineticBlockEntity be : this.members.keySet()) {
            this.updateFromNetwork(be);
        }
    }

    public void updateCapacity() {
        float newMaxStress = this.calculateCapacity();
        if (this.currentCapacity != newMaxStress) {
            this.currentCapacity = newMaxStress;
            this.sync();
        }
    }

    public void updateStress() {
        float newStress = this.calculateStress();
        if (this.currentStress != newStress) {
            this.currentStress = newStress;
            this.sync();
        }
    }

    public void updateNetwork() {
        float newStress = this.calculateStress();
        float newMaxStress = this.calculateCapacity();
        if (this.currentStress != newStress || this.currentCapacity != newMaxStress) {
            this.currentStress = newStress;
            this.currentCapacity = newMaxStress;
            this.sync();
        }
    }

    public float calculateCapacity() {
        float presentCapacity = 0;
        for (Iterator<KineticBlockEntity> iterator = this.sources.keySet().iterator(); iterator.hasNext();) {
            KineticBlockEntity be = iterator.next();
            if (be.getWorld().getTileEntity(be.getPos()) != be) {
                iterator.remove();
                continue;
            }
            presentCapacity += this.getActualCapacityOf(be);
        }
        return presentCapacity + this.unloadedCapacity;
    }

    public float calculateStress() {
        float presentStress = 0;
        for (Iterator<KineticBlockEntity> iterator = this.members.keySet().iterator(); iterator.hasNext();) {
            KineticBlockEntity be = iterator.next();
            if (be.getWorld().getTileEntity(be.getPos()) != be) {
                iterator.remove();
                continue;
            }
            presentStress += this.getActualStressOf(be);
        }
        return presentStress + this.unloadedStress;
    }

    public float getActualCapacityOf(KineticBlockEntity be) {
        return this.sources.get(be) * getStressMultiplierForSpeed(be.getGeneratedSpeed());
    }

    public float getActualStressOf(KineticBlockEntity be) {
        return this.members.get(be) * getStressMultiplierForSpeed(be.getTheoreticalSpeed());
    }

    public int getSize() {
        return this.unloadedMembers + this.members.size();
    }

    private void updateFromNetwork(KineticBlockEntity be) {
        be.updateFromNetwork(this.currentCapacity, this.currentStress, this.getSize());
    }
}
