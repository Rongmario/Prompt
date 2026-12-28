/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.crusher;

import java.util.List;

import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.utility.AxisHelper;

public class CrushingWheelBlockEntity extends KineticBlockEntity {

    public CrushingWheelBlockEntity() {
        this.setLazyTickRate(20);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        this.registerAwardables(behaviours, AllAdvancements.CRUSHING_WHEEL, AllAdvancements.CRUSHER_MAXED);
    }

    @Override
    public void onSpeedChanged(float previousSpeed) {
        super.onSpeedChanged(previousSpeed);
        this.fixControllers();
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        this.fixControllers();
    }

    /**
     * Re-decides every neighbouring gap. Runs on a speed change and once a second, because a
     * controller's validity depends on the other wheel's speed as well as this one's.
     */
    public void fixControllers() {
        if (!(this.getBlockState().getBlock() instanceof CrushingWheelBlock wheel)) {
            return;
        }
        for (EnumFacing side : AxisHelper.DIRECTIONS) {
            wheel.updateControllers(this.getBlockState(), this.world, this.pos, side);
        }
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(this.pos).grow(1.0D);
    }
}
