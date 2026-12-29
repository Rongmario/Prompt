/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.source;

import java.util.List;
import zone.rong.prompt.content.kinetics.gauge.SpeedGaugeBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayOption;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTargetStats;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.SingleLineDisplaySource;
import zone.rong.prompt.foundation.utility.PromptLang;

public class KineticSpeedDisplaySource extends SingleLineDisplaySource {

    public KineticSpeedDisplaySource() {
        super("kinetic_speed");
    }

    @Override
    public boolean isValidFor(DisplayLinkContext context) {
        return context.getSourceBlockEntity() instanceof SpeedGaugeBlockEntity;
    }

    @Override
    protected List<DisplayOption> extraOptions() {
        return List.of(new DisplayOption("Directional", "display_source.kinetic_speed",
            "display_source.kinetic_speed.absolute", "display_source.kinetic_speed.directional"));
    }

    @Override
    protected String flapCycle(DisplayLinkContext context) {
        return "numeric";
    }

    @Override
    protected String provideLine(DisplayLinkContext context, DisplayTargetStats stats) {
        if (!(context.getSourceBlockEntity() instanceof SpeedGaugeBlockEntity gauge)) {
            return "0";
        }
        float speed = context.config().getInteger("Directional") == 0
            ? Math.abs(gauge.getSpeed()) : gauge.getSpeed();
        return PromptLang.number(speed).string() + " RPM";
    }
}
