/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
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
        if (this.state > this.maxState + 1) {
            if (!powered && !powering) {
                this.state = 0;
            }
            return;
        }
        this.state++;
        if (this.world.isRemote) {
            return;
        }
        if (this.state == this.maxState - 1 && !powering
            || this.state == this.maxState + 1 && powering) {
            this.world.setBlockState(this.pos,
                this.getBlockState().cycleProperty(BrassDiodeBlock.POWERING), 3);
        }
    }
}
