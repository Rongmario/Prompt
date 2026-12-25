/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.gauge;

import zone.rong.prompt.content.kinetics.base.IRotate.StressImpact;
import zone.rong.prompt.foundation.utility.ColorHelper;

/**
 * The stressometer. Its dial reads how much of the network's capacity is in use, and the needle
 * pins past the top once the network is overstressed.
 */
public class StressGaugeBlockEntity extends GaugeBlockEntity {

    @Override
    public void updateFromNetwork(float maxStress, float currentStress, int networkSize) {
        super.updateFromNetwork(maxStress, currentStress, networkSize);
        if (!StressImpact.isEnabled()) {
            this.dialTarget = 0;
        } else if (this.isOverStressed()) {
            this.dialTarget = 1.125F;
        } else {
            this.dialTarget = maxStress == 0 ? 0 : currentStress / maxStress;
        }
        if (this.dialTarget > 0) {
            this.colour = colourFor(this.dialTarget);
        }
        this.sendData();
        this.markDirty();
    }

    @Override
    public void onSpeedChanged(float previousSpeed) {
        super.onSpeedChanged(previousSpeed);
        if (this.getSpeed() == 0) {
            this.dialTarget = 0;
            this.markDirty();
            return;
        }
        this.updateFromNetwork(this.getCapacity(), this.getStress(),
            this.getOrCreateNetwork().getSize());
    }

    /** Green through yellow to red, the way Create's dial reads. */
    private static int colourFor(float fill) {
        if (fill < 0.5F) {
            return ColorHelper.mix(0x00FF00, 0xFFFF00, fill * 2);
        }
        if (fill < 1) {
            return ColorHelper.mix(0xFFFF00, 0xFF0000, fill * 2 - 1);
        }
        return 0xFF0000;
    }
}
