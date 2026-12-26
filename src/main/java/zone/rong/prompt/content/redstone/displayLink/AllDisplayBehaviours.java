/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink;

import zone.rong.prompt.content.redstone.displayLink.source.PackageAddressDisplaySource;
import zone.rong.prompt.content.redstone.displayLink.source.GaugeStatusDisplaySource;
import zone.rong.prompt.content.redstone.displayLink.source.CurrentFloorDisplaySource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import zone.rong.prompt.content.redstone.displayLink.source.FillLevelDisplaySource;
import zone.rong.prompt.content.redstone.displayLink.source.ItemCountDisplaySource;
import zone.rong.prompt.content.redstone.displayLink.source.NixieTubeDisplaySource;
import zone.rong.prompt.content.redstone.displayLink.source.RedstonePowerDisplaySource;
import zone.rong.prompt.content.redstone.displayLink.source.TimeOfDayDisplaySource;
import zone.rong.prompt.content.redstone.displayLink.target.DisplayBoardTarget;
import zone.rong.prompt.content.redstone.displayLink.target.NixieTubeDisplayTarget;
import zone.rong.prompt.content.redstone.displayLink.target.SignDisplayTarget;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplaySource;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTarget;

/**
 * Every source a display link can read and every target it can write to.
 *
 * <p>Create registers these per block through a registry so other mods can add their own. One
 * list each is enough here, since a source says for itself what it can read.
 */
public final class AllDisplayBehaviours {

    /** The specific sources come before the catch-all ones, so cycling finds them first. */
    public static final List<DisplaySource> SOURCES = Arrays.asList(
        new ItemCountDisplaySource(),
        new PackageAddressDisplaySource(),
        new FillLevelDisplaySource(),
        new NixieTubeDisplaySource(),
        new CurrentFloorDisplaySource(),
        new RedstonePowerDisplaySource(),
        new TimeOfDayDisplaySource(),
        new GaugeStatusDisplaySource());

    public static final List<DisplayTarget> TARGETS = Arrays.asList(
        new NixieTubeDisplayTarget(),
        new DisplayBoardTarget(),
        new SignDisplayTarget());

    private AllDisplayBehaviours() {}

    public static List<DisplaySource> sourcesFor(DisplayLinkContext context) {
        List<DisplaySource> valid = new ArrayList<>();
        for (DisplaySource source : SOURCES) {
            if (source.isValidFor(context)) {
                valid.add(source);
            }
        }
        return valid;
    }

    public static DisplayTarget targetFor(DisplayLinkContext context) {
        for (DisplayTarget target : TARGETS) {
            if (target.isValidFor(context)) {
                return target;
            }
        }
        return null;
    }

    public static DisplaySource sourceByName(String name) {
        for (DisplaySource source : SOURCES) {
            if (source.getName().equals(name)) {
                return source;
            }
        }
        return null;
    }
}
