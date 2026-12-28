/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.gauge;

import java.util.List;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextFormatting;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.content.kinetics.base.IRotate.SpeedLevel;
import zone.rong.prompt.foundation.utility.ColorHelper;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/**
 * The speedometer. Its dial reads the rotation speed against the fastest a shaft runs at.
 */
public class SpeedGaugeBlockEntity extends GaugeBlockEntity {

    @Override
    public void onSpeedChanged(float previousSpeed) {
        super.onSpeedChanged(previousSpeed);
        this.dialTarget = dialTargetFor(this.getSpeed());
        this.colour = ColorHelper.mix(SpeedLevel.of(this.getSpeed()).getColor(), 0xFFFFFF, 0.25F);
        this.computer.queue("speed_change", this.getSpeed());
        this.sendData();
        this.markDirty();
    }

    /** Each speed level has its own stretch of the dial, and the fastest runs past the end of it. */
    public static float dialTargetFor(float speed) {
        float absolute = Math.abs(speed);
        float medium = KineticsConfig.MEDIUM_SPEED;
        float fast = KineticsConfig.FAST_SPEED;
        if (absolute < medium) {
            return absolute / medium * 0.45F;
        }
        if (absolute < fast) {
            return 0.45F + (absolute - medium) / (fast - medium) * 0.3F;
        }
        return 0.75F + (absolute - fast) / (KineticsConfig.MAX_ROTATION_SPEED - fast) * 0.375F;
    }

    @Override
    public boolean addToGoggleTooltip(List<ITextComponent> tooltip, boolean sneaking) {
        super.addToGoggleTooltip(tooltip, sneaking);
        PromptLang.translate("gui.speedometer.title")
            .style(TextFormatting.GRAY)
            .forGoggles(tooltip);
        SpeedLevel.getFormattedSpeedText(this.getTheoreticalSpeed(), this.isOverStressed())
            .forGoggles(tooltip);
        return true;
    }
}
