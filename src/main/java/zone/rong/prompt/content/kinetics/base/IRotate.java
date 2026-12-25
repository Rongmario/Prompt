/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.base;

import java.util.Locale;
import net.minecraft.util.text.TextFormatting;
import zone.rong.prompt.foundation.item.TooltipHelper;
import zone.rong.prompt.foundation.utility.LangBuilder;
import zone.rong.prompt.foundation.utility.PromptLang;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/**
 * A block that takes part in a kinetic network.
 *
 * <p>Two questions define a component's place in the network. Which axis it turns about, and
 * whether it exposes a shaft towards a given face. Everything the propagator does follows from
 * those two answers.
 */
public interface IRotate {

    boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing face);

    EnumFacing.Axis getRotationAxis(IBlockState state);

    default SpeedLevel getMinimumRequiredSpeedLevel() {
        return SpeedLevel.NONE;
    }

    default boolean hideStressImpact() {
        return false;
    }

    enum SpeedLevel {

        NONE(TextFormatting.DARK_GRAY, 0x000000, 0),
        SLOW(TextFormatting.GREEN, 0x22FF22, 10),
        MEDIUM(TextFormatting.AQUA, 0x0084FF, 20),
        FAST(TextFormatting.LIGHT_PURPLE, 0xFF55FF, 30);

        private final TextFormatting textColor;

        private final int color;
        private final int particleSpeed;

        SpeedLevel(TextFormatting textColor, int color, int particleSpeed) {
            this.textColor = textColor;
            this.color = color;
            this.particleSpeed = particleSpeed;
        }

        public static SpeedLevel of(float speed) {
            float absolute = Math.abs(speed);
            if (absolute >= KineticsConfig.FAST_SPEED) {
                return FAST;
            }
            if (absolute >= KineticsConfig.MEDIUM_SPEED) {
                return MEDIUM;
            }
            return absolute >= 1 ? SLOW : NONE;
        }

        /** The speed with its name and a bar, struck through while the network is overstressed. */
        public static LangBuilder getFormattedSpeedText(float speed, boolean overstressed) {
            SpeedLevel level = of(speed);
            LangBuilder builder = PromptLang.text(TooltipHelper.makeProgressBar(3, level.ordinal()))
                .translate("tooltip.speedRequirement." + level.name().toLowerCase(Locale.ROOT))
                .space()
                .text("(")
                .add(PromptLang.number(Math.abs(speed)))
                .space()
                .translate("generic.unit.rpm")
                .text(")")
                .space();
            if (overstressed) {
                return builder.style(TextFormatting.DARK_GRAY).style(TextFormatting.STRIKETHROUGH);
            }
            return builder.style(level.textColor);
        }

        public int getColor() {
            return this.color;
        }

        public int getParticleSpeed() {
            return this.particleSpeed;
        }

        public float getSpeedValue() {
            return switch (this) {
                case FAST -> KineticsConfig.FAST_SPEED;
                case MEDIUM -> KineticsConfig.MEDIUM_SPEED;
                case SLOW -> 1.0F;
                case NONE -> 0.0F;
            };
        }
    }

    enum StressImpact {

        LOW(TextFormatting.YELLOW, TextFormatting.GREEN),
        MEDIUM(TextFormatting.GOLD, TextFormatting.YELLOW),
        HIGH(TextFormatting.RED, TextFormatting.GOLD),
        OVERSTRESSED(TextFormatting.RED, TextFormatting.RED);

        private final TextFormatting absoluteColor;
        private final TextFormatting relativeColor;

        StressImpact(TextFormatting absoluteColor, TextFormatting relativeColor) {
            this.absoluteColor = absoluteColor;
            this.relativeColor = relativeColor;
        }

        public TextFormatting getAbsoluteColor() {
            return this.absoluteColor;
        }

        public TextFormatting getRelativeColor() {
            return this.relativeColor;
        }

        public static LangBuilder getFormattedStressText(double stressPercent) {
            StressImpact level = of(stressPercent);
            return PromptLang.text(TooltipHelper.makeProgressBar(3, Math.min(level.ordinal() + 1, 3)))
                .translate("tooltip.stressImpact." + level.name().toLowerCase(Locale.ROOT))
                .text(" (" + (int) (stressPercent * 100) + "%) ")
                .style(level.relativeColor);
        }

        public static StressImpact of(double stressPercent) {
            if (stressPercent > 1) {
                return OVERSTRESSED;
            }
            if (stressPercent > 0.75D) {
                return HIGH;
            }
            return stressPercent > 0.5D ? MEDIUM : LOW;
        }

        public static boolean isEnabled() {
            return !KineticsConfig.DISABLE_STRESS;
        }
    }
}
