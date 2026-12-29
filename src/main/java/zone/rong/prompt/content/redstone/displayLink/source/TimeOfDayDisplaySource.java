/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.source;

import java.util.List;
import net.minecraft.world.World;
import zone.rong.prompt.content.kinetics.clock.CuckooClockBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayOption;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTargetStats;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.SingleLineDisplaySource;

public class TimeOfDayDisplaySource extends SingleLineDisplaySource {

    public TimeOfDayDisplaySource() {
        super("time_of_day");
    }

    @Override
    public boolean isValidFor(DisplayLinkContext context) {
        return context.getSourceBlockEntity() instanceof CuckooClockBlockEntity;
    }

    @Override
    public int getPassiveRefreshTicks() {
        return 20;
    }

    @Override
    protected List<DisplayOption> extraOptions() {
        return List.of(new DisplayOption("Cycle", "display_source.time.format",
            "display_source.time.12_hour", "display_source.time.24_hour"));
    }

    @Override
    protected String flapCycle(DisplayLinkContext context) {
        return "instant";
    }

    @Override
    protected String provideLine(DisplayLinkContext context, DisplayTargetStats stats) {
        if (!(context.getSourceBlockEntity() instanceof CuckooClockBlockEntity clock)
            || clock.getSpeed() == 0) {
            return "--:--";
        }
        World world = context.world();
        boolean halfDay = context.config().getInteger("Cycle") == 0;
        int dayTime = (int) (world.getWorldTime() % 24000);
        int hours = (dayTime / 1000 + 6) % 24;
        int minutes = (dayTime % 1000) * 60 / 1000 / 5 * 5;
        String suffix = halfDay ? " " + text(hours > 11 ? "time.pm" : "time.am") : "";
        if (halfDay) {
            hours = hours % 12 == 0 ? 12 : hours % 12;
        }
        // Where the sky has no sun the clock spins nonsense.
        if (!world.provider.isSurfaceWorld()) {
            hours = world.rand.nextInt(70) + 24;
            minutes = world.rand.nextInt(40) + 60;
        }
        return String.format("%2d:%02d", hours, minutes) + suffix;
    }
}
