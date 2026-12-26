/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.source;

import java.util.List;
import zone.rong.prompt.content.kinetics.gauge.StressGaugeBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayOption;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.PercentOrProgressBarDisplaySource;
import zone.rong.prompt.foundation.utility.PromptLang;

public class KineticStressDisplaySource extends PercentOrProgressBarDisplaySource {

    public KineticStressDisplaySource() {
        super("kinetic_stress");
    }

    @Override
    public boolean isValidFor(DisplayLinkContext context) {
        return context.getSourceBlockEntity() instanceof StressGaugeBlockEntity;
    }

    private static final int BAR = 0;
    private static final int PERCENT = 1;

    @Override
    protected List<DisplayOption> extraOptions() {
        return List.of(new DisplayOption("Mode", "display_source.kinetic_stress.display",
            "display_source.kinetic_stress.progress_bar", "display_source.kinetic_stress.percent",
            "display_source.kinetic_stress.current", "display_source.kinetic_stress.max",
            "display_source.kinetic_stress.remaining"));
    }

    /** A share of the capacity for the first two modes, stress units for the rest. */
    @Override
    protected Float getProgress(DisplayLinkContext context) {
        if (!(context.getSourceBlockEntity() instanceof StressGaugeBlockEntity gauge)) {
            return null;
        }
        float capacity = gauge.getCapacity();
        float stress = gauge.getStress();
        if (capacity == 0) {
            return 0.0F;
        }
        return switch (context.config().getInteger("Mode")) {
            case BAR, PERCENT -> stress / capacity;
            case 2 -> stress;
            case 3 -> capacity;
            default -> capacity - stress;
        };
    }

    @Override
    protected String formatNumeric(DisplayLinkContext context, float value) {
        return context.config().getInteger("Mode") == PERCENT
            ? super.formatNumeric(context, value) : PromptLang.number(value).string() + "su";
    }

    @Override
    protected boolean progressBarActive(DisplayLinkContext context) {
        return context.config().getInteger("Mode") == BAR;
    }
}
