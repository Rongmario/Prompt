/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.gauge;

/**
 * The stressometer. Its dial reads how much of the network's capacity is in use, and the needle
 * pins past the top once the network is overstressed.
 */
public class StressGaugeBlockEntity extends GaugeBlockEntity {

    @Override
    public void updateFromNetwork(float maxStress, float currentStress, int networkSize) {
        super.updateFromNetwork(maxStress, currentStress, networkSize);
        this.dialTarget = maxStress == 0 ? 0 : currentStress / maxStress;
        if (currentStress > maxStress) {
            this.dialTarget = 1.125F;
        }
        this.colour = colourFor(this.dialTarget);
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
        this.updateFromNetwork(this.getCapacity(), this.getStress(), 1);
    }

    /** Green through yellow to red, the way Create's dial reads. */
    private static int colourFor(float fill) {
        if (fill <= 0) {
            return 0x00FF00;
        }
        if (fill < 0.5F) {
            return mix(0x00FF00, 0xFFFF00, fill * 2);
        }
        if (fill < 1) {
            return mix(0xFFFF00, 0xFF0000, fill * 2 - 1);
        }
        return 0xFF0000;
    }

    private static int mix(int from, int to, float progress) {
        int red = (int) (((from >> 16) & 0xFF) + (((to >> 16) & 0xFF) - ((from >> 16) & 0xFF))
            * progress);
        int green = (int) (((from >> 8) & 0xFF) + (((to >> 8) & 0xFF) - ((from >> 8) & 0xFF))
            * progress);
        int blue = (int) ((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * progress);
        return red << 16 | green << 8 | blue;
    }
}
