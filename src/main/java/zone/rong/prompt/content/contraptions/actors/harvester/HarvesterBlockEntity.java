/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.actors.harvester;

import java.util.List;

import net.minecraft.util.math.AxisAlignedBB;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * Holds nothing but the blade's animation speed, which only a simulation sets. A placed harvester
 * never turns, upstream included.
 */
public class HarvesterBlockEntity extends SmartBlockEntity {

    private float animatedSpeed;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    public float getAnimatedSpeed() {
        return this.animatedSpeed;
    }

    public void setAnimatedSpeed(float speed) {
        this.animatedSpeed = speed;
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(this.pos);
    }
}
