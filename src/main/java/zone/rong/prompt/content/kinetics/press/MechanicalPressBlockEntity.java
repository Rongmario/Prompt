/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.press;

import java.util.List;


import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.AxisAlignedBB;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.content.kinetics.press.PressingBehaviour.PressingBehaviourSpecifics;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

public class MechanicalPressBlockEntity extends KineticBlockEntity implements PressingBehaviourSpecifics {

    public PressingBehaviour pressingBehaviour;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        this.pressingBehaviour = new PressingBehaviour(this);
        behaviours.add(this.pressingBehaviour);
    }

    public PressingBehaviour getPressingBehaviour() {
        return this.pressingBehaviour;
    }

    /**
     * The head reaches a block and a half below, which is past what a single block's box covers.
     */
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(this.pos).expand(0, -1.5D, 0).expand(0, 1.0D, 0);
    }

    @Override
    public boolean tryProcessInWorld(EntityItem itemEntity, boolean simulate) {
        ItemStack item = itemEntity.getItem();
        ItemStack result = PressingRecipes.find(item);
        if (result == null) {
            return false;
        }
        if (simulate) {
            return true;
        }

        this.pressingBehaviour.particleItems.add(item.copy());

        if (this.canProcessInBulk() || item.getCount() == 1) {
            result.setCount(result.getCount() * item.getCount());
            itemEntity.setItem(result);
            return true;
        }

        item.shrink(1);
        EntityItem created = new EntityItem(this.world, itemEntity.posX, itemEntity.posY, itemEntity.posZ, result);
        created.setDefaultPickupDelay();
        created.motionX = (this.world.rand.nextDouble() - 0.5D) * 0.1D;
        created.motionY = this.world.rand.nextDouble() * 0.1D;
        created.motionZ = (this.world.rand.nextDouble() - 0.5D) * 0.1D;
        this.world.spawnEntity(created);
        return true;
    }

    @Override
    public void onPressingCompleted() {}

    @Override
    public boolean canProcessInBulk() {
        return false;
    }

    @Override
    public int getParticleAmount() {
        return 15;
    }

    @Override
    public float getKineticSpeed() {
        return this.getSpeed();
    }
}
