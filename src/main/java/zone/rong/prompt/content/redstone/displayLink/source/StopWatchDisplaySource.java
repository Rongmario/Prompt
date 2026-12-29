/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.source;

import zone.rong.prompt.content.kinetics.clock.CuckooClockBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTargetStats;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.SingleLineDisplaySource;

public class StopWatchDisplaySource extends SingleLineDisplaySource {

    public StopWatchDisplaySource() {
        super("stop_watch");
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
    public void onSignalReset(DisplayLinkContext context) {
        context.config().setLong("StartTime", context.world().getTotalWorldTime());
        context.link().markDirty();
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
        if (!context.config().hasKey("StartTime")) {
            this.onSignalReset(context);
        }
        long ticks = context.world().getTotalWorldTime() - context.config().getLong("StartTime");
        long hours = ticks / (20 * 60 * 60);
        long minutes = ticks / (20 * 60) % 60;
        long seconds = ticks / 20 % 60;
        return hours == 0 ? String.format("%2d:%02d", minutes, seconds)
            : String.format("%d:%02d:%02d", hours, minutes, seconds);
    }
}
