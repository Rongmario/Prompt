/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.flywheel;

import net.minecraft.util.math.AxisAlignedBB;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;

/**
 * A flywheel. The wheel eases towards the speed of its shaft, so it takes time to spin up and to
 * run down.
 */
public class FlywheelBlockEntity extends KineticBlockEntity {

    private final LerpedFloat visualSpeed = LerpedFloat.linear()
        .chase(0, 1 / 64.0F, LerpedFloat.Chaser.EXP);

    private float angle;

    @Override
    public void tick() {
        super.tick();
        if (!this.world.isRemote) {
            return;
        }
        this.visualSpeed.updateChaseTarget(this.getSpeed());
        this.visualSpeed.tickChaser();
        this.angle = (this.angle + convertToAngular(this.visualSpeed.getValue())) % 360;
    }

    public float getAngle(float partialTick) {
        return this.angle + convertToAngular(this.visualSpeed.getValue(partialTick)) * partialTick;
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(this.pos).grow(2.0D);
    }
}
