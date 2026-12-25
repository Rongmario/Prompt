/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.source;

import java.util.Collections;
import java.util.List;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplaySource;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTargetStats;

/**
 * The world's time of day, rounded down to five minutes.
 *
 * <p>Create reads this off a cuckoo clock. Prompt's clock offers no source, so the link reads the
 * world itself.
 */
public class TimeOfDayDisplaySource extends DisplaySource {

    public TimeOfDayDisplaySource() {
        super("time_of_day");
    }

    @Override
    public boolean isValidFor(DisplayLinkContext context) {
        return true;
    }

    @Override
    public int getPassiveRefreshTicks() {
        return 20;
    }

    @Override
    public List<String> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
        int dayTime = (int) (context.world().getWorldTime() % 24000);
        int hours = (dayTime / 1000 + 6) % 24;
        int minutes = (dayTime % 1000) * 60 / 1000 / 5 * 5;
        return Collections.singletonList(
            (hours < 10 ? "0" : "") + hours + ":" + (minutes < 10 ? "0" : "") + minutes);
    }
}
