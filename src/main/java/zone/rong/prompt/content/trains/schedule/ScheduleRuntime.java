/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.schedule;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import zone.rong.prompt.content.trains.entity.Train;
import zone.rong.prompt.content.trains.graph.DiscoveredPath;
import zone.rong.prompt.content.trains.schedule.condition.ScheduleWaitCondition;

/**
 * Works a schedule for one train.
 *
 * <p>A stop runs in three phases. Before transit the runtime asks the current step for a route and
 * hands it to the navigation. In transit it does nothing but wait for arrival. After transit it
 * ticks the stop's wait conditions, and once they are all met it steps on.
 */
public class ScheduleRuntime {

    private static final int INTERVAL = 40;

    public enum State {
        PRE_TRANSIT, IN_TRANSIT, POST_TRANSIT
    }

    public final Train train;

    public @Nullable Schedule schedule;
    public boolean paused = true;
    public boolean completed;
    public boolean isAutoSchedule;
    public int currentEntry;
    public State state = State.PRE_TRANSIT;

    /** What station boards call the train's current run. */
    public String currentTitle = "";

    /** How far along each column of the current stop is. */
    public final List<Integer> conditionProgress = new ArrayList<>();
    public final List<NBTTagCompound> conditionContext = new ArrayList<>();

    private int cooldown;

    public ScheduleRuntime(Train train) {
        this.train = train;
    }

    public void startCooldown() {
        this.cooldown = INTERVAL;
    }

    public @Nullable Schedule getSchedule() {
        return this.schedule;
    }

    public void tick(World world) {
        if (this.schedule == null || this.paused || this.train.derailed) {
            return;
        }
        if (this.train.navigation.destination != null) {
            return;
        }
        if (this.checkEndOfScheduleReached()) {
            return;
        }
        if (this.cooldown-- > 0) {
            return;
        }
        if (this.state == State.IN_TRANSIT) {
            return;
        }
        if (this.state == State.POST_TRANSIT) {
            this.tickConditions(world);
            return;
        }

        DiscoveredPath next = this.startCurrentInstruction(world);
        if (next == null) {
            return;
        }

        this.train.status.successfulNavigation();
        // Already standing where this stop wanted to go, so it counts as reached at once.
        if (next.destination == this.train.getCurrentStation()) {
            this.state = State.IN_TRANSIT;
            this.destinationReached();
            return;
        }
        if (this.train.navigation.startNavigation(next) != -1) {
            this.state = State.IN_TRANSIT;
        }
    }

    public void destinationReached() {
        if (this.state != State.IN_TRANSIT) {
            return;
        }
        this.state = State.POST_TRANSIT;
        this.conditionProgress.clear();
        this.conditionContext.clear();

        if (this.schedule == null || this.currentEntry >= this.schedule.entries.size()) {
            return;
        }
    }

    public void transitInterrupted() {
        if (this.schedule == null || this.state != State.IN_TRANSIT) {
            return;
        }
        this.state = State.PRE_TRANSIT;
        this.cooldown = 0;
    }

    private void tickConditions(World world) {
        ScheduleEntry entry = this.schedule.entries.get(this.currentEntry);
        if (!entry.instruction.supportsConditions() || entry.columns.isEmpty()) {
            this.nextEntry();
            return;
        }
        while (this.conditionProgress.size() < entry.columns.size()
            || this.conditionContext.size() < entry.columns.size()) {
            this.conditionProgress.add(0);
            this.conditionContext.add(new NBTTagCompound());
        }

        for (int i = 0; i < entry.columns.size(); i++) {
            List<ScheduleWaitCondition> column = entry.columns.get(i);
            int progress = this.conditionProgress.get(i);
            if (progress >= column.size()) {
                this.nextEntry();
                return;
            }
            if (column.get(progress)
                .tickCompletion(world, this.train, this.conditionContext.get(i))) {
                this.conditionContext.set(i, new NBTTagCompound());
                this.conditionProgress.set(i, progress + 1);
            }
        }
    }

    /** Moves past a step that is done the moment it starts. */
    public void skipEntry() {
        this.state = State.PRE_TRANSIT;
        this.currentEntry++;
    }

    private void nextEntry() {
        this.state = State.PRE_TRANSIT;
        this.currentEntry++;
    }

    private boolean checkEndOfScheduleReached() {
        if (this.schedule == null || this.currentEntry < this.schedule.entries.size()) {
            return false;
        }
        this.currentEntry = 0;
        if (!this.schedule.cyclic) {
            this.paused = true;
            this.completed = true;
        }
        return true;
    }

    public @Nullable DiscoveredPath startCurrentInstruction(World world) {
        if (this.checkEndOfScheduleReached()) {
            return null;
        }
        return this.schedule.entries.get(this.currentEntry).instruction.start(this, world);
    }

    public void setSchedule(Schedule schedule) {
        this.setSchedule(schedule, false);
    }

    /** An automatic schedule comes from a station, and is thrown away rather than handed back. */
    public void setSchedule(Schedule schedule, boolean auto) {
        this.reset();
        this.isAutoSchedule = auto;
        this.schedule = schedule;
        this.currentEntry = schedule.entries.isEmpty() ? 0
            : Math.max(0, Math.min(schedule.savedProgress, schedule.entries.size() - 1));
        this.paused = false;
        this.train.status.newSchedule();
    }

    public void discardSchedule() {
        this.train.navigation.cancelNavigation();
        this.reset();
    }

    /** Takes the schedule off the train and hands back what should be given to the player. */
    public @Nullable Schedule returnSchedule() {
        if (this.schedule == null) {
            return null;
        }
        Schedule returned = this.schedule;
        returned.savedProgress = this.currentEntry;
        boolean auto = this.isAutoSchedule;
        this.discardSchedule();
        return auto ? null : returned;
    }

    private void reset() {
        this.paused = true;
        this.completed = false;
        this.isAutoSchedule = false;
        this.currentEntry = 0;
        this.schedule = null;
        this.state = State.PRE_TRANSIT;
        this.conditionProgress.clear();
        this.conditionContext.clear();
        this.cooldown = 0;
        this.currentTitle = "";
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("CurrentEntry", this.currentEntry);
        tag.setBoolean("Paused", this.paused);
        tag.setBoolean("Completed", this.completed);
        tag.setBoolean("AutoSchedule", this.isAutoSchedule);
        tag.setString("Title", this.currentTitle);
        if (this.schedule != null) {
            tag.setTag("Schedule", this.schedule.write());
        }
        tag.setInteger("State", this.state.ordinal());

        int[] progress = new int[this.conditionProgress.size()];
        for (int i = 0; i < progress.length; i++) {
            progress[i] = this.conditionProgress.get(i);
        }
        tag.setIntArray("ConditionProgress", progress);

        NBTTagList contexts = new NBTTagList();
        for (NBTTagCompound context : this.conditionContext) {
            contexts.appendTag(context.copy());
        }
        tag.setTag("ConditionContext", contexts);
        return tag;
    }

    public void read(NBTTagCompound tag) {
        this.reset();
        this.paused = tag.getBoolean("Paused");
        this.completed = tag.getBoolean("Completed");
        this.isAutoSchedule = tag.getBoolean("AutoSchedule");
        this.currentTitle = tag.getString("Title");
        this.currentEntry = Math.max(0, tag.getInteger("CurrentEntry"));
        if (tag.hasKey("Schedule")) {
            this.schedule = Schedule.fromTag(tag.getCompoundTag("Schedule"));
        }
        this.state = State.values()[Math.min(tag.getInteger("State"), State.values().length - 1)];
        for (int value : tag.getIntArray("ConditionProgress")) {
            this.conditionProgress.add(value);
        }
        NBTTagList contexts = tag.getTagList("ConditionContext", 10);
        for (int i = 0; i < contexts.tagCount(); i++) {
            this.conditionContext.add(contexts.getCompoundTagAt(i));
        }
    }
}
