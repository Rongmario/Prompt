/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.behaviour;

import net.minecraft.block.Block;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.api.behaviour.MovementBehaviour;
import zone.rong.prompt.content.contraptions.elevator.ElevatorContraption;
import zone.rong.prompt.content.equipment.bell.AbstractBellBlock;

/** Bells ring as their structure sets off, turns round and stops. */
public class BellMovementBehaviour implements MovementBehaviour {

    @Override
    public void tick(MovementContext context) {
        // An elevator's bell rings on arrival only.
        if (context.contraption instanceof ElevatorContraption elevator && !elevator.arrived) {
            context.temporaryData = Boolean.TRUE;
        } else if (context.temporaryData == Boolean.TRUE) {
            this.playSound(context);
            context.temporaryData = null;
        }
    }

    @Override
    public void onSpeedChanged(MovementContext context, Vec3d oldMotion, Vec3d motion) {
        if (!(context.contraption instanceof ElevatorContraption)
            && (oldMotion.dotProduct(motion) <= 0 && context.relativeMotion.length() != 0
                || context.firstMovement)) {
            this.playSound(context);
        }
    }

    @Override
    public void stopMoving(MovementContext context) {
        if (context.position != null && this.isActive(context)) {
            this.playSound(context);
        }
    }

    protected void playSound(MovementContext context) {
        BlockPos pos = new BlockPos(context.position);
        Block block = context.state.getBlock();
        if (block instanceof AbstractBellBlock bell) {
            bell.playSound(context.world, pos);
        } else {
            AllSoundEvents.DESK_BELL_USE.playOnServer(context.world, pos);
        }
    }
}
