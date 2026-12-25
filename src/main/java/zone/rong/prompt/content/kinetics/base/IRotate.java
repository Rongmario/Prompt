/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.base;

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

        NONE(0x000000, 0),
        SLOW(0x22FF22, 10),
        MEDIUM(0x0084FF, 20),
        FAST(0xFF55FF, 30);

        private final int color;
        private final int particleSpeed;

        SpeedLevel(int color, int particleSpeed) {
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

        LOW,
        MEDIUM,
        HIGH,
        OVERSTRESSED;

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
