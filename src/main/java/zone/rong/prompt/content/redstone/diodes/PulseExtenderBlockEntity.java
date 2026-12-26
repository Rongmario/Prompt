/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.diodes;

/**
 * Holds a signal on for the interval after its input stops.
 */
public class PulseExtenderBlockEntity extends BrassDiodeBlockEntity {

    @Override
    protected void updateState(boolean powered, boolean powering, boolean atMax, boolean atMin) {
        if (atMin && !powered) {
            return;
        }
        if (atMin || powered) {
            if (!this.world.isRemote) {
                this.world.setBlockState(this.pos,
                    this.getBlockState().withProperty(BrassDiodeBlock.POWERING, true), 3);
            }
            this.state = this.getMaxState();
            return;
        }
        if (this.state == 1) {
            if (powering && !this.world.isRemote) {
                this.world.setBlockState(this.pos,
                    this.getBlockState().withProperty(BrassDiodeBlock.POWERING, false), 3);
            }
            if (!powered) {
                this.state = 0;
            }
            return;
        }
        if (!powered) {
            this.state--;
        }
    }
}
