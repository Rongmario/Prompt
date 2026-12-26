/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.diodes;

/**
 * Turns a held signal into one pulse, after the interval has passed.
 */
public class PulseRepeaterBlockEntity extends BrassDiodeBlockEntity {

    @Override
    protected void updateState(boolean powered, boolean powering, boolean atMax, boolean atMin) {
        if (atMin && !powered) {
            return;
        }
        int interval = this.getMaxState();
        if (this.state > interval + 1) {
            if (!powered && !powering) {
                this.state = 0;
            }
            return;
        }
        this.state++;
        if (this.world.isRemote) {
            return;
        }
        if (this.state == interval - 1 && !powering
            || this.state == interval + 1 && powering) {
            this.world.setBlockState(this.pos,
                this.getBlockState().cycleProperty(BrassDiodeBlock.POWERING), 3);
        }
    }
}
