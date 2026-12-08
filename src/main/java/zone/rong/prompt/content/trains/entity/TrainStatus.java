/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.trains.entity;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;

/**
 * Why a train is not doing what it was told. Each complaint is said once, and the matching
 * recovery clears it, so a stuck train does not repeat itself every tick.
 *
 * <p>Create shows these to whoever is riding the train. Prompt has no seats yet, so they go to the
 * owner when they are online.
 */
public class TrainStatus {

    private final Train train;

    private boolean navigation;
    private boolean track;

    public TrainStatus(Train train) {
        this.train = train;
    }

    public void endOfTrack() {
        if (this.track) {
            return;
        }
        this.say("end_of_track");
        this.track = true;
    }

    public void highStress() {
        if (this.track) {
            return;
        }
        this.say("coupling_stress");
        this.track = true;
    }

    public void trackOK() {
        if (!this.track) {
            return;
        }
        this.say("track_back_on");
        this.track = false;
    }

    public void crash() {
        this.say("crash");
        this.track = true;
    }

    public void failedMigration() {
        if (this.navigation) {
            return;
        }
        this.say("failed_migration");
        this.navigation = true;
    }

    public void successfulMigration() {
        if (!this.navigation) {
            return;
        }
        this.say("recovered");
        this.navigation = false;
    }

    public void failedNavigation() {
        if (this.navigation) {
            return;
        }
        this.say("no_path");
        this.navigation = true;
    }

    public void successfulNavigation() {
        if (!this.navigation) {
            return;
        }
        this.say("navigation_success");
        this.navigation = false;
    }

    /** No station anywhere matches the schedule's filter, which is a mistake not a jam. */
    public void failedNavigationNoTarget(String filter) {
        if (this.navigation) {
            return;
        }
        this.say(new TextComponentTranslation("train.status.no_target", filter));
        this.navigation = true;
    }

    public void newSchedule() {
        this.navigation = false;
        this.say("schedule_added");
    }

    private void say(String key) {
        World world = this.train.world;
        if (world == null || world.isRemote) {
            return;
        }
        this.say(new TextComponentTranslation("train.status." + key));
    }

    private void say(TextComponentTranslation message) {
        World world = this.train.world;
        if (world == null || world.isRemote) {
            return;
        }
        EntityPlayer owner = this.train.getOwner(world);
        if (owner != null) {
            owner.sendStatusMessage(message, false);
        }
    }
}
