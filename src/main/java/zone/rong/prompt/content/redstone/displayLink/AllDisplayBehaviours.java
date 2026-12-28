/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink;

import zone.rong.prompt.content.redstone.displayLink.source.ComputerDisplaySource;
import zone.rong.prompt.content.redstone.displayLink.target.LecternDisplayTarget;
import zone.rong.prompt.content.redstone.displayLink.source.BoilerDisplaySource;
import java.util.List;
import net.minecraft.tileentity.TileEntity;
import zone.rong.prompt.content.redstone.displayLink.source.AccumulatedItemCountDisplaySource;
import zone.rong.prompt.content.redstone.displayLink.source.CurrentFloorDisplaySource;
import zone.rong.prompt.content.redstone.displayLink.source.DeathCounterDisplaySource;
import zone.rong.prompt.content.redstone.displayLink.source.EnchantPowerDisplaySource;
import zone.rong.prompt.content.redstone.displayLink.source.EntityNameDisplaySource;
import zone.rong.prompt.content.redstone.displayLink.source.FillLevelDisplaySource;
import zone.rong.prompt.content.redstone.displayLink.source.FluidAmountDisplaySource;
import zone.rong.prompt.content.redstone.displayLink.source.FluidListDisplaySource;
import zone.rong.prompt.content.redstone.displayLink.source.GaugeStatusDisplaySource;
import zone.rong.prompt.content.redstone.displayLink.source.ItemCountDisplaySource;
import zone.rong.prompt.content.redstone.displayLink.source.ItemListDisplaySource;
import zone.rong.prompt.content.redstone.displayLink.source.ItemNameDisplaySource;
import zone.rong.prompt.content.redstone.displayLink.source.ItemThroughputDisplaySource;
import zone.rong.prompt.content.redstone.displayLink.source.KineticSpeedDisplaySource;
import zone.rong.prompt.content.redstone.displayLink.source.KineticStressDisplaySource;
import zone.rong.prompt.content.redstone.displayLink.source.NixieTubeDisplaySource;
import zone.rong.prompt.content.redstone.displayLink.source.ObservedTrainNameDisplaySource;
import zone.rong.prompt.content.redstone.displayLink.source.PackageAddressDisplaySource;
import zone.rong.prompt.content.redstone.displayLink.source.RedstonePowerDisplaySource;
import zone.rong.prompt.content.redstone.displayLink.source.ScoreboardDisplaySource;
import zone.rong.prompt.content.redstone.displayLink.source.StationSummaryDisplaySource;
import zone.rong.prompt.content.redstone.displayLink.source.StopWatchDisplaySource;
import zone.rong.prompt.content.redstone.displayLink.source.TimeOfDayDisplaySource;
import zone.rong.prompt.content.redstone.displayLink.source.TrainStatusDisplaySource;
import zone.rong.prompt.content.redstone.displayLink.target.DisplayBoardTarget;
import zone.rong.prompt.content.redstone.displayLink.target.NixieTubeDisplayTarget;
import zone.rong.prompt.content.redstone.displayLink.target.SignDisplayTarget;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplaySource;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTarget;

public final class AllDisplayBehaviours {

    /** Redstone power reads any block, so it comes last and the screen offers the rest first. */
    public static final List<DisplaySource> SOURCES = List.of(
        new ItemCountDisplaySource(),
        new PackageAddressDisplaySource(),
        new FluidAmountDisplaySource(),
        new ItemListDisplaySource(),
        new FluidListDisplaySource(),
        new FillLevelDisplaySource(),
        new NixieTubeDisplaySource(),
        new CurrentFloorDisplaySource(),
        new TimeOfDayDisplaySource(),
        new StopWatchDisplaySource(),
        new KineticSpeedDisplaySource(),
        new KineticStressDisplaySource(),
        new ItemNameDisplaySource(),
        new BoilerDisplaySource(),
        new AccumulatedItemCountDisplaySource(),
        new ItemThroughputDisplaySource(),
        new GaugeStatusDisplaySource(),
        new StationSummaryDisplaySource(),
        new TrainStatusDisplaySource(),
        new ObservedTrainNameDisplaySource(),
        new EntityNameDisplaySource(),
        new ScoreboardDisplaySource(),
        new DeathCounterDisplaySource(),
        new EnchantPowerDisplaySource(),
        new ComputerDisplaySource(),
        new RedstonePowerDisplaySource());

    public static final List<DisplayTarget> TARGETS = List.of(
        new NixieTubeDisplayTarget(),
        new DisplayBoardTarget(),
        new SignDisplayTarget(),
        new LecternDisplayTarget());

    private AllDisplayBehaviours() {}

    public static List<DisplaySource> sourcesFor(DisplayLinkContext context) {
        return SOURCES.stream().filter(source -> source.isValidFor(context)).toList();
    }

    public static DisplayTarget targetFor(TileEntity blockEntity) {
        for (DisplayTarget target : TARGETS) {
            if (target.isValidFor(blockEntity)) {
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
