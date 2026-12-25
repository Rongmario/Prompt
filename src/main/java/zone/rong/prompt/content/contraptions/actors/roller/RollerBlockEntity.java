/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.actors.roller;

import java.util.List;

import net.minecraft.util.math.AxisAlignedBB;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * Holds the wheel's animation speed. Upstream also holds a pave material and a rolling mode, both
 * set through the value box UI and read by the paving behaviour. Neither is ported, so neither is
 * stored.
 */
public class RollerBlockEntity extends SmartBlockEntity {

    private float animatedSpeed;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    public float getAnimatedSpeed() {
        return this.animatedSpeed;
    }

    public void setAnimatedSpeed(float speed) {
        this.animatedSpeed = speed;
    }

    /**
     * The wheel hangs a block past the casing.
     */
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(this.pos).grow(1.5D);
    }
}
