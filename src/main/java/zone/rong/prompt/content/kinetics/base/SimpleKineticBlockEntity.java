/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.base;

import java.util.List;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.AxisAlignedBB;
import zone.rong.prompt.content.contraptions.StructureTransform;
import zone.rong.prompt.content.contraptions.TransformableBlockEntity;
import zone.rong.prompt.content.decoration.girder.BracketedBlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * The block entity for a component that only passes rotation along and holds nothing else.
 */
public class SimpleKineticBlockEntity extends KineticBlockEntity implements TransformableBlockEntity {

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        behaviours.add(new BracketedBlockEntityBehaviour(this));
    }

    @Override
    public void transform(TileEntity blockEntity, StructureTransform transform) {
        this.getBehaviour(BracketedBlockEntityBehaviour.TYPE).transform(transform);
    }

    /** A large cogwheel reaches half a block past its own. */
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(this.pos).grow(1.0D);
    }

    @Override
    protected boolean isNoisy() {
        return false;
    }
}
