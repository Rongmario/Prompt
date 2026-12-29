/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.common.property.IExtendedBlockState;
import org.jetbrains.annotations.Nullable;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.backport.block.Surroundings;
import zone.rong.prompt.backport.render.PartialModel;
import zone.rong.prompt.content.decoration.girder.BracketedBlockEntityBehaviour;
import zone.rong.prompt.content.fluids.FluidPropagator;
import zone.rong.prompt.content.fluids.FluidTransportBehaviour;
import zone.rong.prompt.content.fluids.pipes.EncasedFluidPipeBlock;
import zone.rong.prompt.content.fluids.pipes.FluidPipeBlock;
import zone.rong.prompt.content.fluids.pipes.GlassFluidPipeBlock;
import zone.rong.prompt.content.fluids.pipes.SmartFluidPipeBlock;
import zone.rong.prompt.content.fluids.pump.PumpBlock;
import zone.rong.prompt.content.fluids.valve.FluidValveBlock;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * Adds to a pipe's model what depends on its neighbours: the rim where it meets a machine or an open
 * end, the drain against a tank, the collar between two pipes and the casing of a busy junction.
 */
public class PipeAttachmentModel extends BakedModelWrapper<IBakedModel> {

    private enum Attachment {
        NONE(),
        CONNECTION(AllPartialModels.PIPE_CONNECTION),
        DETAILED_CONNECTION(AllPartialModels.PIPE_RIM_CONNECTOR),
        RIM(AllPartialModels.PIPE_RIM_CONNECTOR, AllPartialModels.PIPE_RIM),
        PARTIAL_RIM(AllPartialModels.PIPE_RIM),
        DRAIN(AllPartialModels.PIPE_RIM_CONNECTOR, AllPartialModels.PIPE_DRAIN),
        PARTIAL_DRAIN(AllPartialModels.PIPE_DRAIN);

        private final List<Map<EnumFacing, PartialModel>> parts;

        @SafeVarargs
        Attachment(Map<EnumFacing, PartialModel>... parts) {
            this.parts = List.of(parts);
        }

        /** The same end where the pipe's own model already reaches the face. */
        private Attachment withoutCollar() {
            return this == RIM ? PARTIAL_RIM : this == DRAIN ? PARTIAL_DRAIN : this;
        }
    }

    public PipeAttachmentModel(IBakedModel base) {
        super(base);
    }

    /** Wraps every placed variant of every block that carries fluid. */
    static void wrap(ModelBakeEvent event) {
        List<Block> pipes = List.of(AllBlocks.FLUID_PIPE.get(), AllBlocks.ENCASED_FLUID_PIPE.get(),
            AllBlocks.GLASS_FLUID_PIPE.get(), AllBlocks.SMART_FLUID_PIPE.get(), AllBlocks.FLUID_VALVE.get(),
            AllBlocks.MECHANICAL_PUMP.get());
        for (ModelResourceLocation location : new ArrayList<>(event.getModelRegistry().getKeys())) {
            if (!Prompt.ID.equals(location.getNamespace()) || "inventory".equals(location.getVariant())
                || !pipes.contains(Block.REGISTRY.getObject(
                    new ResourceLocation(Prompt.ID, location.getPath())))) {
                continue;
            }
            IBakedModel baked = event.getModelRegistry().getObject(location);
            if (baked != null) {
                event.getModelRegistry().putObject(location, new PipeAttachmentModel(baked));
            }
        }
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable IBlockState state, @Nullable EnumFacing side, long rand) {
        List<BakedQuad> quads = this.originalModel.getQuads(state, side, rand);
        if (!(state instanceof IExtendedBlockState extended)
            || extended.getValue(Surroundings.PROPERTY) == null) {
            return quads;
        }
        Surroundings around = extended.getValue(Surroundings.PROPERTY);
        IBlockState listed = extended.getClean();
        FluidTransportBehaviour pipe = BlockEntityBehaviour.get(around.world(), around.pos(),
            FluidTransportBehaviour.TYPE);
        if (pipe == null) {
            return quads;
        }

        List<BakedQuad> result = new ArrayList<>(quads);
        for (EnumFacing face : EnumFacing.VALUES) {
            for (Map<EnumFacing, PartialModel> part : attachment(around.world(), around.pos(), listed, face, pipe).parts) {
                result.addAll(part.get(face).get().getQuads(null, side, rand));
            }
        }
        if (listed.getBlock() instanceof FluidPipeBlock && junction(listed)) {
            result.addAll(AllPartialModels.FLUID_PIPE_CASING.get().getQuads(null, side, rand));
        }
        BracketedBlockEntityBehaviour bracketed =
            BlockEntityBehaviour.get(around.world(), around.pos(), BracketedBlockEntityBehaviour.TYPE);
        if (bracketed != null && bracketed.getBracket() != null) {
            IBlockState bracket = bracketed.getBracket();
            result.addAll(Minecraft.getMinecraft().getBlockRendererDispatcher().getModelForState(bracket)
                .getQuads(bracket, side, rand));
        }
        return result;
    }

    private static Attachment attachment(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing side,
                                         FluidTransportBehaviour pipe) {
        BlockPos offset = pos.offset(side);
        IBlockState other = world.getBlockState(offset).getActualState(world, offset);
        Block block = state.getBlock();

        Attachment attachment = Attachment.RIM;
        if (!pipe.canHaveFlowToward(state, side) || other.getBlock() instanceof PumpBlock
            && other.getValue(DirectionalKineticBlock.FACING) == side.getOpposite()) {
            attachment = Attachment.NONE;
        } else if (!(other.getBlock() instanceof EncasedFluidPipeBlock
            && other.getValue(FluidPipeBlock.propertyOf(side.getOpposite())))
            && other.getBlock() != AllBlocks.HOSE_PULLEY.get()
            && FluidPropagator.hasFluidCapability(world, offset, side.getOpposite())) {
            attachment = Attachment.DRAIN;
        }

        if (block instanceof PumpBlock) {
            return attachment == Attachment.RIM ? Attachment.NONE : attachment;
        }
        if (block instanceof FluidPipeBlock || block instanceof EncasedFluidPipeBlock) {
            return pipeEnd(world, pos, offset, state, other, side, attachment);
        }

        // Glass pipes, smart pipes and valves run along one axis.
        if (attachment == Attachment.RIM) {
            if (block instanceof FluidValveBlock) {
                return Attachment.NONE;
            }
            if (!(block instanceof GlassFluidPipeBlock) && other.getBlock() instanceof GlassFluidPipeBlock) {
                return Attachment.PARTIAL_RIM;
            }
            if (other.getBlock() instanceof FluidPipeBlock) {
                return Attachment.NONE;
            }
        }
        EnumFacing.Axis axis = axisOf(state);
        if (axis != null && axis == axisOf(other)
            || other.getBlock() instanceof FluidValveBlock && FluidValveBlock.getPipeAxis(other) == side.getAxis()) {
            return Attachment.NONE;
        }
        return attachment.withoutCollar();
    }

    private static Attachment pipeEnd(IBlockAccess world, BlockPos pos, BlockPos offset, IBlockState state,
                                      IBlockState other, EnumFacing side, Attachment attachment) {
        if (state.getBlock() instanceof EncasedFluidPipeBlock && attachment != Attachment.DRAIN) {
            return Attachment.NONE;
        }
        if (attachment == Attachment.RIM) {
            Block neighbour = other.getBlock();
            if (!(neighbour instanceof FluidPipeBlock || neighbour instanceof EncasedFluidPipeBlock
                || neighbour instanceof GlassFluidPipeBlock)) {
                FluidTransportBehaviour next = BlockEntityBehaviour.get(world, offset, FluidTransportBehaviour.TYPE);
                if (next != null && next.canHaveFlowToward(other, side.getOpposite())) {
                    return Attachment.DETAILED_CONNECTION;
                }
            }
            // Two plain pipes that reach each other share a collar in place of rims.
            if (neighbour instanceof FluidPipeBlock && FluidPipeBlock.canConnectTo(world, pos, side)) {
                return FluidPropagator.getStraightPipeAxis(openSides(state)) == side.getAxis()
                    ? Attachment.CONNECTION : Attachment.DETAILED_CONNECTION;
            }
        }
        if (attachment == Attachment.NONE && state.getBlock() instanceof FluidPipeBlock
            && state.getValue(FluidPipeBlock.propertyOf(side))) {
            return Attachment.DETAILED_CONNECTION;
        }
        return attachment;
    }

    private static EnumFacing.@Nullable Axis axisOf(IBlockState state) {
        Block block = state.getBlock();
        return block instanceof GlassFluidPipeBlock ? state.getValue(GlassFluidPipeBlock.AXIS)
            : block instanceof SmartFluidPipeBlock ? SmartFluidPipeBlock.getPipeAxis(state)
            : block instanceof FluidValveBlock ? FluidValveBlock.getPipeAxis(state) : null;
    }

    private static int openSides(IBlockState state) {
        int open = 0;
        for (EnumFacing side : EnumFacing.VALUES) {
            if (state.getValue(FluidPipeBlock.propertyOf(side))) {
                open |= 1 << side.getIndex();
            }
        }
        return open;
    }

    /** Whether three or more arms meet in one plane, which the pipe wears a casing over. */
    private static boolean junction(IBlockState state) {
        for (EnumFacing.Axis axis : EnumFacing.Axis.values()) {
            int arms = 0;
            for (EnumFacing side : EnumFacing.VALUES) {
                if (side.getAxis() != axis && state.getValue(FluidPipeBlock.propertyOf(side))) {
                    arms++;
                }
            }
            if (arms > 2) {
                return true;
            }
        }
        return false;
    }
}
