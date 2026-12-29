/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.pipes;

import zone.rong.prompt.content.decoration.girder.BracketedBlockEntityBehaviour;
import zone.rong.prompt.content.contraptions.TransformableBlockEntity;
import zone.rong.prompt.content.contraptions.StructureTransform;
import net.minecraft.tileentity.TileEntity;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import java.util.List;
import java.util.function.BiPredicate;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;

import zone.rong.prompt.content.fluids.FluidTransportBehaviour;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/** A pipe along one axis, which its state gives. */
public class StraightPipeBlockEntity extends SmartBlockEntity implements TransformableBlockEntity {

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        this.registerAwardables(behaviours, AllAdvancements.WATER_SUPPLY, AllAdvancements.CROSS_STREAMS);
        behaviours.add(new StraightTransport(this, (state, side) ->
            state.getBlock() instanceof GlassFluidPipeBlock
                && state.getValue(GlassFluidPipeBlock.AXIS) == side.getAxis()));
        behaviours.add(new BracketedBlockEntityBehaviour(this));
    }

    @Override
    public void transform(TileEntity blockEntity, StructureTransform transform) {
        this.getBehaviour(BracketedBlockEntityBehaviour.TYPE).transform(transform);
    }

    public static class StraightTransport extends FluidTransportBehaviour {

        private final BiPredicate<IBlockState, EnumFacing> open;

        public StraightTransport(SmartBlockEntity blockEntity,
                                 BiPredicate<IBlockState, EnumFacing> open) {
            super(blockEntity);
            this.open = open;
        }

        @Override
        public boolean canHaveFlowToward(IBlockState state, EnumFacing side) {
            return this.open.test(state, side);
        }
    }
}
