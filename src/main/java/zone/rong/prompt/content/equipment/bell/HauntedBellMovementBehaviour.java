/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.bell;

import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.content.contraptions.behaviour.BellMovementBehaviour;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;

/** A haunted bell on a moving structure pulses as it goes. */
public class HauntedBellMovementBehaviour extends BellMovementBehaviour {

    @Override
    public void tick(MovementContext context) {
        if (context.temporaryData instanceof Integer recharge && recharge > 0) {
            context.temporaryData = recharge - 1;
        }
    }

    @Override
    public void visitNewPosition(MovementContext context, BlockPos pos) {
        if (context.world.isRemote
            || context.temporaryData instanceof Integer recharge && recharge > 0) {
            return;
        }
        HauntedBellPulser.pulse(context.world, pos, HauntedBellPulser.DISTANCE);
        context.temporaryData = HauntedBellBlockEntity.RECHARGE_TICKS;
        this.playSound(context);
    }
}
