/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.entity;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.common.DimensionManager;

/**
 * Tells a train's owner why it is not doing what it was told. Each complaint is said once, until
 * the matching recovery clears it. The last three wait for an owner who is not online.
 */
public class TrainStatus {

    private static final int MAX_QUEUED = 3;

    private final Train train;

    private final Deque<List<ITextComponent>> queued = new ArrayDeque<>();

    private boolean navigation;
    private boolean track;
    private boolean conductor;

    public TrainStatus(Train train) {
        this.train = train;
    }

    public boolean lacksConductor() {
        return this.conductor;
    }

    public boolean lostItsWay() {
        return this.navigation;
    }

    public void foundConductor() {
        if (this.conductor) {
            this.queue(List.of(line(TextFormatting.GREEN, "found_driver")));
            this.conductor = false;
        }
    }

    public void missingConductor() {
        this.conductorProblem("missing_driver");
    }

    public void missingCorrectConductor() {
        this.conductorProblem("opposite_driver");
    }

    private void conductorProblem(String key) {
        if (!this.conductor) {
            this.complain(key);
            this.conductor = true;
        }
    }

    public void manualControls() {
        this.queue(List.of(line(TextFormatting.GREEN, "paused_for_manual")));
    }

    public void failedNavigation() {
        // A missing driver has its own message, and no route is looked for without one.
        if (!this.navigation && !this.conductor) {
            this.complain("no_path");
            this.navigation = true;
        }
    }

    /** No station anywhere matches the schedule's filter, which is a mistake not a jam. */
    public void failedNavigationNoTarget(String filter) {
        if (!this.navigation) {
            this.complain("no_match", filter);
            this.navigation = true;
        }
    }

    public void failedPackageNoTarget(String address) {
        if (!this.navigation) {
            this.complain("no_package_target", address);
            this.navigation = true;
        }
    }

    public void successfulNavigation() {
        if (this.navigation) {
            this.queue(List.of(line(TextFormatting.GREEN, "navigation_success")));
            this.navigation = false;
        }
    }

    public void failedMigration() {
        this.trackProblem("track_missing");
    }

    public void highStress() {
        this.trackProblem("coupling_stress");
    }

    public void endOfTrack() {
        this.trackProblem("end_of_track");
    }

    private void trackProblem(String key) {
        if (!this.track) {
            this.complain(key);
            this.track = true;
        }
    }

    public void successfulMigration() {
        if (this.track) {
            this.queue(List.of(line(TextFormatting.GREEN, "back_on_track")));
            this.track = false;
        }
    }

    /** The train moves again, which its owner can see without being told. */
    public void trackOK() {
        this.track = false;
    }

    /** Says where as well, once for each dimension the train is in. */
    public void crash() {
        Map<Integer, BlockPos> places = new LinkedHashMap<>();
        for (Carriage carriage : this.train.carriages) {
            if (carriage.positionAnchor != null) {
                places.putIfAbsent(carriage.getDimension(), new BlockPos(carriage.positionAnchor));
            }
        }

        List<ITextComponent> lines = new ArrayList<>();
        lines.add(line(TextFormatting.RED, "collision"));
        places.forEach((dimension, pos) -> lines.add(line(TextFormatting.RED, "collision.where",
            DimensionManager.getProviderType(dimension).getName(),
            pos.getX() + ", " + pos.getY() + ", " + pos.getZ())));
        this.queue(lines);
    }

    public void newSchedule() {
        this.navigation = false;
    }

    public void tick(World world) {
        if (this.queued.isEmpty()) {
            return;
        }
        EntityPlayer owner = this.train.getOwner(world);
        if (owner == null) {
            return;
        }
        ITextComponent header = new TextComponentTranslation("prompt.train.status",
            new TextComponentTranslation("prompt.train.unnamed"));
        owner.sendStatusMessage(header.setStyle(new Style().setColor(TextFormatting.GOLD)), false);
        this.queued.forEach(lines -> lines.forEach(line -> owner.sendStatusMessage(line, false)));
        this.queued.clear();
    }

    private void complain(String key, Object... args) {
        this.queue(List.of(line(TextFormatting.RED, key, args)));
    }

    private void queue(List<ITextComponent> lines) {
        this.queued.add(lines);
        if (this.queued.size() > MAX_QUEUED) {
            this.queued.remove();
        }
    }

    private static ITextComponent line(TextFormatting color, String key, Object... args) {
        ITextComponent text = new TextComponentTranslation("prompt.train.status." + key, args);
        return new TextComponentString(" - ")
            .setStyle(new Style().setColor(TextFormatting.GRAY))
            .appendSibling(text.setStyle(new Style().setColor(color)));
    }
}
