/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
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
