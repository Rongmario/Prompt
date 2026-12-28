/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.client.connected.CTType;
import zone.rong.prompt.content.kinetics.base.IRotate.SpeedLevel;
import zone.rong.prompt.content.kinetics.base.IRotate.StressImpact;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.content.kinetics.gearbox.GearboxBlockEntity;
import zone.rong.prompt.foundation.utility.AxisHelper;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/**
 * Covers the parts of kinetics that need neither a world nor a GL context.
 *
 * <p>{@code RotationPropagator} and {@code KineticNetwork} are not here, because every path
 * through them reads block states and block entities out of a world. Stubbing one would be a
 * bigger piece of work than the port, so those are verified in game.
 */
public final class KineticsSelfCheck {

    private KineticsSelfCheck() {}

    public static void main(String[] args) {
        if (!assertsEnabled()) {
            throw new IllegalStateException("Run with -ea, the checks are assertions");
        }
        axes();
        directionConversion();
        speedLevels();
        stressImpact();
        gearbox();
        connectedTiles();
        System.out.println("  ok Kinetics");
        System.out.println("content self-checks passed");
    }

    private static void axes() {
        BlockPos pos = new BlockPos(3, -5, 7);
        assert AxisHelper.choose(EnumFacing.Axis.X, pos) == 3;
        assert AxisHelper.choose(EnumFacing.Axis.Y, pos) == -5;
        assert AxisHelper.choose(EnumFacing.Axis.Z, pos) == 7;
        assert AxisHelper.manhattan(pos) == 15;
        assert AxisHelper.lengthSquared(pos) == 9 + 25 + 49;

        // A diagonal in one plane, which is how small cogwheels mesh. Two non-zero components.
        assert AxisHelper.lengthSquared(new BlockPos(1, 0, 1)) == 2;
        assert AxisHelper.lengthSquared(new BlockPos(1, 1, 1)) == 3 : "not a planar diagonal";

        assert AxisHelper.AXES.length == 3;
        assert AxisHelper.DIRECTIONS.length == 6;
    }

    /**
     * The sign is what decides which way a network turns, so getting it backwards reverses every
     * machine downstream of a motor.
     */
    private static void directionConversion() {
        assert KineticBlockEntity.convertToDirection(32.0F, EnumFacing.UP) == 32.0F;
        assert KineticBlockEntity.convertToDirection(32.0F, EnumFacing.DOWN) == -32.0F;
        assert KineticBlockEntity.convertToDirection(32.0F, EnumFacing.SOUTH) == 32.0F;
        assert KineticBlockEntity.convertToDirection(32.0F, EnumFacing.NORTH) == -32.0F;
        assert KineticBlockEntity.convertToDirection(32.0F, EnumFacing.EAST) == 32.0F;
        assert KineticBlockEntity.convertToDirection(32.0F, EnumFacing.WEST) == -32.0F;

        // Create's own conversions, which the renderer and belts both depend on.
        assert Math.abs(KineticBlockEntity.convertToAngular(10.0F) - 3.0F) < 1.0E-5F;
        assert Math.abs(KineticBlockEntity.convertToLinear(512.0F) - 1.0F) < 1.0E-5F;
    }

    private static void speedLevels() {
        assert SpeedLevel.of(0.0F) == SpeedLevel.NONE;
        assert SpeedLevel.of(0.5F) == SpeedLevel.NONE;
        assert SpeedLevel.of(1.0F) == SpeedLevel.SLOW;
        assert SpeedLevel.of(KineticsConfig.MEDIUM_SPEED) == SpeedLevel.MEDIUM;
        assert SpeedLevel.of(KineticsConfig.FAST_SPEED) == SpeedLevel.FAST;
        // Direction does not change how fast something is.
        assert SpeedLevel.of(-KineticsConfig.FAST_SPEED) == SpeedLevel.FAST;

        assert SpeedLevel.NONE.getSpeedValue() == 0.0F;
        assert SpeedLevel.SLOW.getSpeedValue() == 1.0F;
        assert SpeedLevel.MEDIUM.getSpeedValue() == KineticsConfig.MEDIUM_SPEED;
    }

    private static void stressImpact() {
        assert StressImpact.of(0.0D) == StressImpact.LOW;
        assert StressImpact.of(0.5D) == StressImpact.LOW;
        assert StressImpact.of(0.6D) == StressImpact.MEDIUM;
        assert StressImpact.of(0.8D) == StressImpact.HIGH;
        assert StressImpact.of(1.0D) == StressImpact.HIGH : "at capacity is not yet overstressed";
        assert StressImpact.of(1.01D) == StressImpact.OVERSTRESSED;
        assert StressImpact.isEnabled() != KineticsConfig.DISABLE_STRESS;
    }

    /**
     * A gearbox takes rotation in on one face and hands it out on the other three. Getting a sign
     * wrong here reverses one output and leaves the other two right, which is the kind of thing
     * nobody notices until a machine runs backwards.
     */
    /** A corner only shows between two joined sides, which leaves 47 looks and a tile for each. */
    private static void connectedTiles() {
        Set<Integer> looks = new HashSet<>();
        Set<Integer> tiles = new HashSet<>();
        for (int mask = 0; mask < 256; mask++) {
            int joined = mask;
            if ((mask & (CTType.UP | CTType.LEFT)) != (CTType.UP | CTType.LEFT)) {
                joined &= ~CTType.TOP_LEFT;
            }
            if ((mask & (CTType.UP | CTType.RIGHT)) != (CTType.UP | CTType.RIGHT)) {
                joined &= ~CTType.TOP_RIGHT;
            }
            if ((mask & (CTType.DOWN | CTType.LEFT)) != (CTType.DOWN | CTType.LEFT)) {
                joined &= ~CTType.BOTTOM_LEFT;
            }
            if ((mask & (CTType.DOWN | CTType.RIGHT)) != (CTType.DOWN | CTType.RIGHT)) {
                joined &= ~CTType.BOTTOM_RIGHT;
            }
            looks.add(joined);
            tiles.add(CTType.OMNIDIRECTIONAL.index(joined));
        }
        assert looks.size() == 47 && tiles.size() == 47 : looks.size() + " looks, " + tiles.size() + " tiles";
    }

    private static void gearbox() {
        // Driven from the north, upright gearbox.
        assert GearboxBlockEntity.modifierFor(EnumFacing.NORTH, EnumFacing.NORTH) == 1;
        assert GearboxBlockEntity.modifierFor(EnumFacing.NORTH, EnumFacing.SOUTH) == -1;
        assert GearboxBlockEntity.modifierFor(EnumFacing.NORTH, EnumFacing.EAST) == 1;
        assert GearboxBlockEntity.modifierFor(EnumFacing.NORTH, EnumFacing.WEST) == -1;

        // Opposite faces always disagree, since they sit on opposite sides of the central gear.
        for (EnumFacing source : AxisHelper.DIRECTIONS) {
            for (EnumFacing out : AxisHelper.DIRECTIONS) {
                if (out.getAxis() == source.getAxis()) {
                    continue;
                }
                assert GearboxBlockEntity.modifierFor(source, out)
                    == -GearboxBlockEntity.modifierFor(source, out.getOpposite())
                    : "perpendicular outputs on opposite sides have to disagree, " + source + " to " + out;
            }
            // Reading the source's own face back gives the rotation unchanged.
            assert GearboxBlockEntity.modifierFor(source, source) == 1 : source.toString();
            assert GearboxBlockEntity.modifierFor(source, source.getOpposite()) == -1 : source.toString();
        }

        // Swapping which side drives has to give the same ratio, or a network would change speed
        // depending on which end the propagator reached first.
        for (EnumFacing source : AxisHelper.DIRECTIONS) {
            for (EnumFacing out : AxisHelper.DIRECTIONS) {
                assert GearboxBlockEntity.modifierFor(source, out)
                    == GearboxBlockEntity.modifierFor(out, source)
                    : "not symmetrical, " + source + " to " + out;
            }
        }
    }

    @SuppressWarnings("AssertWithSideEffects")
    private static boolean assertsEnabled() {
        boolean enabled = false;
        assert enabled = true;
        return enabled;
    }
}
