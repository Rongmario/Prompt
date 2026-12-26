/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.bell;

import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Ringing it shows where monsters could spawn within ten blocks. */
public class HauntedBellBlockEntity extends AbstractBellBlockEntity {

    public static final int DISTANCE = 10;

    /** How far into one ring the bell can start another. */
    public static final int RECHARGE_TICKS = 65;

    @Override
    public boolean ring(World world, BlockPos pos, EnumFacing direction) {
        if (this.isRinging && this.ringingTicks < RECHARGE_TICKS) {
            return false;
        }
        if (!world.isRemote) {
            HauntedBellPulser.pulse(world, pos, DISTANCE);
        }
        return super.ring(world, pos, direction);
    }
}
