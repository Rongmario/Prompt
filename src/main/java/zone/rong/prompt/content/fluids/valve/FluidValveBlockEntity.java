/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.fluids.valve;

import net.minecraft.block.state.IBlockState;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;

/**
 * A fluid valve. Turning its shaft one way opens it, the other way shuts it.
 */
public class FluidValveBlockEntity extends KineticBlockEntity {

    @Override
    public void onSpeedChanged(float previousSpeed) {
        super.onSpeedChanged(previousSpeed);
        if (this.world == null || this.world.isRemote) {
            return;
        }
        float speed = this.getSpeed();
        if (speed == 0) {
            return;
        }
        IBlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof FluidValveBlock)) {
            return;
        }
        boolean open = speed > 0;
        if (state.getValue(FluidValveBlock.ENABLED) != open) {
            this.world.setBlockState(this.pos,
                state.withProperty(FluidValveBlock.ENABLED, open), 3);
        }
    }
}
