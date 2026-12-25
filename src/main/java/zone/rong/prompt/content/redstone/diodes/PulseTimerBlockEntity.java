/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.diodes;

/**
 * Pulses once every interval for as long as it is left alone, and stops while it is powered.
 */
public class PulseTimerBlockEntity extends BrassDiodeBlockEntity {

    @Override
    protected int defaultValue() {
        return 20;
    }

    public PulseTimerBlockEntity() {
        this.maxState = 20;
    }

    @Override
    protected void updateState(boolean powered, boolean powering, boolean atMax, boolean atMin) {
        if (powered || this.state >= this.maxState - 1) {
            this.state = 0;
        } else {
            this.state++;
        }
        if (this.world.isRemote) {
            return;
        }
        boolean shouldPower = !powered && (this.maxState == 2 ? this.state == 0 : this.state <= 1);
        if (this.getBlockState().getValue(BrassDiodeBlock.POWERING) != shouldPower) {
            this.world.setBlockState(this.pos,
                this.getBlockState().withProperty(BrassDiodeBlock.POWERING, shouldPower), 3);
        }
    }
}
