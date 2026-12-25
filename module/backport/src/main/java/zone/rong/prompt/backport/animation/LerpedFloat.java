/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.animation;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.MathHelper;

/**
 * A value that moves towards a target over time, and interpolates between its last two ticks for
 * rendering. Catnip's {@code LerpedFloat}.
 *
 * <p>Two things are separate here. The chase moves the value once per tick, and the interpolation
 * reads it at a fraction of a tick, which is what keeps an animation smooth at any frame rate.
 */
public class LerpedFloat {

    /** What {@code Mth.equal} treats as the same number. */
    private static final float EPSILON = 1.0E-5F;

    protected final Interpolator interpolator;

    protected float previousValue;
    protected float value;

    protected @Nullable Chaser chaseFunction;
    protected float chaseTarget;
    protected float chaseSpeed;
    protected boolean angularChase;

    protected boolean forcedSync;

    public LerpedFloat(Interpolator interpolator) {
        this.interpolator = interpolator;
        this.startWithValue(0);
        this.forcedSync = true;
    }

    public static LerpedFloat linear() {
        return new LerpedFloat((progress, current, target) ->
            (float) (current + (target - current) * progress));
    }

    /**
     * Takes the short way round, so a value crossing 360 does not spin the long way back.
     */
    public static LerpedFloat angular() {
        LerpedFloat lerped = new LerpedFloat((progress, current, target) ->
            (float) (current + shortestAngleDiff((float) current, (float) target) * progress));
        lerped.angularChase = true;
        return lerped;
    }

    public LerpedFloat startWithValue(double value) {
        float at = (float) value;
        this.previousValue = at;
        this.chaseTarget = at;
        this.value = at;
        return this;
    }

    public LerpedFloat chase(double value, double speed, Chaser chaseFunction) {
        this.updateChaseTarget((float) value);
        this.chaseSpeed = (float) speed;
        this.chaseFunction = chaseFunction;
        return this;
    }

    public LerpedFloat chaseTimed(double value, int ticks) {
        return this.chase(value, Math.abs((value - this.value) / ticks), Chaser.LINEAR);
    }

    public void updateChaseTarget(float target) {
        this.chaseTarget = this.angularChase ? this.value + shortestAngleDiff(this.value, target) : target;
    }

    public void tickChaser() {
        this.previousValue = this.value;
        if (this.chaseFunction == null) {
            return;
        }
        if (equal(this.value, this.chaseTarget)) {
            this.value = this.chaseTarget;
            return;
        }
        this.value = this.chaseFunction.chase(this.value, this.chaseSpeed, this.chaseTarget);
    }

    public void setValue(double value) {
        this.previousValue = this.value;
        this.value = (float) value;
    }

    public float getValue() {
        return this.getValue(1.0F);
    }

    public float getValue(float partialTicks) {
        return this.interpolator.interpolate(partialTicks, this.previousValue, this.value);
    }

    public boolean settled() {
        return equal(this.previousValue, this.value)
            && (this.chaseFunction == null || equal(this.value, this.chaseTarget));
    }

    public float getChaseTarget() {
        return this.chaseTarget;
    }

    /**
     * Makes the next write carry the value itself, not just the chase, so a client that has only
     * now loaded the block does not animate up from zero.
     */
    public void forceNextSync() {
        this.forcedSync = true;
    }

    public NBTTagCompound writeNBT() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setFloat("Speed", this.chaseSpeed);
        tag.setFloat("Target", this.chaseTarget);
        tag.setFloat("Value", this.value);
        if (this.forcedSync) {
            tag.setBoolean("Force", true);
        }
        this.forcedSync = false;
        return tag;
    }

    public void readNBT(NBTTagCompound tag, boolean clientPacket) {
        if (!clientPacket || tag.hasKey("Force")) {
            this.startWithValue(tag.getFloat("Value"));
        }
        this.chaseSpeed = tag.getFloat("Speed");
        this.chaseTarget = tag.getFloat("Target");
    }

    private static boolean equal(float first, float second) {
        return Math.abs(second - first) < EPSILON;
    }

    private static float shortestAngleDiff(float from, float to) {
        float diff = (to - from) % 360.0F;
        return 2.0F * diff % 360.0F - diff;
    }

    @FunctionalInterface
    public interface Interpolator {
        float interpolate(double progress, double current, double target);
    }

    /**
     * How the value closes on its target each tick.
     */
    @FunctionalInterface
    public interface Chaser {

        Chaser IDLE = (current, speed, target) -> (float) current;

        /** Covers a fraction of the remaining distance, so it slows as it arrives. */
        Chaser EXP = exp(Double.MAX_VALUE);

        /** Covers a fixed distance, so it arrives at a constant rate. */
        Chaser LINEAR = (current, speed, target) ->
            (float) (current + MathHelper.clamp(target - current, -speed, speed));

        static Chaser exp(double maxEffectiveSpeed) {
            return (current, speed, target) -> (float) (current
                + MathHelper.clamp((target - current) * speed, -maxEffectiveSpeed, maxEffectiveSpeed));
        }

        float chase(double current, double speed, double target);
    }
}
