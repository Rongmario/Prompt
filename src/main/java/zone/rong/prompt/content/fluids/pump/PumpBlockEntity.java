/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.pump;

import zone.rong.prompt.foundation.advancement.AllAdvancements;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;

import zone.rong.prompt.content.fluids.FluidPropagator;
import zone.rong.prompt.content.fluids.FluidTransportBehaviour;
import zone.rong.prompt.content.fluids.PipeConnection;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.utility.BlockFace;
import zone.rong.prompt.infrastructure.config.FluidsConfig;

/**
 * Puts pressure equal to its speed on the pipes within range on both sides, split across branches.
 * It pushes towards its front whichever way the shaft turns.
 */
public class PumpBlockEntity extends KineticBlockEntity {

    private boolean updateFront;
    private boolean updateBack;

    private static final class Node {

        private final int distance;
        /** For each side in use, whether fluid comes in through it. */
        private final Map<EnumFacing, Boolean> sides = new EnumMap<>(EnumFacing.class);

        private Node(int distance) {
            this.distance = distance;
        }
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        this.registerAwardables(behaviours,
            AllAdvancements.WATER_SUPPLY, AllAdvancements.CROSS_STREAMS, AllAdvancements.PUMP);
        behaviours.add(new PumpTransport(this));
    }

    private EnumFacing getFront() {
        IBlockState state = this.getBlockState();
        return state.getBlock() instanceof PumpBlock
            ? state.getValue(PumpBlock.FACING) : EnumFacing.NORTH;
    }

    private boolean isSideAccessible(IBlockState state, EnumFacing side) {
        return state.getBlock() instanceof PumpBlock
            && state.getValue(PumpBlock.FACING).getAxis() == side.getAxis();
    }

    /** The front pushes and the back pulls. */
    private boolean isPullingOnSide(EnumFacing side) {
        return side != this.getFront();
    }

    @Override
    public void tick() {
        super.tick();
        if (this.world.isRemote) {
            return;
        }
        if (this.updateFront) {
            this.updateFront = false;
            this.distributePressure(this.getFront());
        }
        if (this.updateBack) {
            this.updateBack = false;
            this.distributePressure(this.getFront().getOpposite());
        }
    }

    @Override
    public void onSpeedChanged(float previousSpeed) {
        super.onSpeedChanged(previousSpeed);
        if (Math.abs(previousSpeed) != Math.abs(this.getSpeed()) && !this.world.isRemote) {
            this.updatePressureChange();
            if (this.getSpeed() != 0) {
                this.award(AllAdvancements.PUMP);
            }
        }
    }

    private void updatePressureChange() {
        for (EnumFacing side : new EnumFacing[] {this.getFront(), this.getFront().getOpposite()}) {
            BlockPos next = this.pos.offset(side);
            FluidPropagator.propagateChangedPipe(this.world, next, this.world.getBlockState(next));
        }
        FluidTransportBehaviour own = this.getBehaviour(FluidTransportBehaviour.TYPE);
        if (own != null) {
            own.wipePressure();
        }
        this.updateFront = true;
        this.updateBack = true;
    }

    public void updatePipesOnSide(EnumFacing side) {
        if (!this.isSideAccessible(this.getBlockState(), side)) {
            return;
        }
        if (side == this.getFront()) {
            this.updateFront = true;
        } else {
            this.updateBack = true;
        }
        this.getBehaviour(FluidTransportBehaviour.TYPE).wipePressure();
    }

    private void distributePressure(EnumFacing side) {
        if (this.getSpeed() == 0) {
            return;
        }
        BlockFace start = new BlockFace(this.pos, side);
        boolean pull = this.isPullingOnSide(side);
        if (!pull) {
            FluidPropagator.resetAffectedFluidNetworks(this.world, this.pos, side.getOpposite());
        }
        if (this.hasReachedEndpoint(start, pull)) {
            return;
        }

        Map<BlockPos, Node> graph = new HashMap<>();
        Set<BlockFace> targets = new HashSet<>();
        graph.computeIfAbsent(this.pos, $ -> new Node(0)).sides.put(side, pull);
        graph.computeIfAbsent(start.connectedPos(), $ -> new Node(1)).sides.put(side.getOpposite(), !pull);

        Deque<BlockPos> frontier = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();
        frontier.add(start.connectedPos());
        while (!frontier.isEmpty()) {
            BlockPos current = frontier.poll();
            if (!this.world.isBlockLoaded(current) || !visited.add(current)) {
                continue;
            }
            FluidTransportBehaviour pipe = FluidPropagator.getPipe(this.world, current);
            if (pipe == null) {
                continue;
            }
            IBlockState state = this.world.getBlockState(current);
            Node node = graph.get(current);
            for (EnumFacing face : EnumFacing.VALUES) {
                if (!pipe.canHaveFlowToward(state, face)) {
                    continue;
                }
                BlockFace blockFace = new BlockFace(current, face);
                BlockPos next = blockFace.connectedPos();
                if (!this.world.isBlockLoaded(next) || blockFace.equals(start)
                    || blockFace.equals(new BlockFace(start.connectedPos(), side.getOpposite()))) {
                    continue;
                }
                if (this.hasReachedEndpoint(blockFace, pull)) {
                    node.sides.put(face, pull);
                    targets.add(blockFace);
                    continue;
                }
                FluidTransportBehaviour nextPipe = FluidPropagator.getPipe(this.world, next);
                if (nextPipe == null || nextPipe instanceof PumpTransport || visited.contains(next)) {
                    continue;
                }
                node.sides.put(face, pull);
                if (node.distance + 1 >= FluidsConfig.MECHANICAL_PUMP_RANGE) {
                    targets.add(blockFace);
                    continue;
                }
                graph.computeIfAbsent(next, $ -> new Node(node.distance + 1))
                    .sides.put(face.getOpposite(), !pull);
                frontier.add(next);
            }
        }

        // Only the branches that lead somewhere share the pressure.
        Map<Integer, Set<BlockFace>> used = new HashMap<>();
        this.findEndpoints(graph, targets, used, new BlockFace(this.pos, side.getOpposite()), pull);
        float pressure = Math.abs(this.getSpeed());
        for (Set<BlockFace> faces : used.values()) {
            int branches = Math.max(1, faces.size() - 1);
            for (BlockFace face : faces) {
                if (face.pos().equals(this.pos)) {
                    continue;
                }
                FluidTransportBehaviour pipe = FluidPropagator.getPipe(this.world, face.pos());
                if (pipe != null) {
                    pipe.addPressure(face.face(), graph.get(face.pos()).sides.get(face.face()),
                        pressure / branches);
                }
            }
        }
    }

    private boolean findEndpoints(Map<BlockPos, Node> graph, Set<BlockFace> targets,
                                  Map<Integer, Set<BlockFace>> used, BlockFace from, boolean pull) {
        Node node = graph.get(from.pos());
        if (node == null) {
            return false;
        }
        boolean found = false;
        for (Map.Entry<EnumFacing, Boolean> entry : node.sides.entrySet()) {
            EnumFacing side = entry.getKey();
            if (side == from.face()) {
                continue;
            }
            BlockFace face = new BlockFace(from.pos(), side);
            if (!targets.contains(face) && (entry.getValue() != pull || !this.findEndpoints(graph,
                targets, used, new BlockFace(face.connectedPos(), side.getOpposite()), pull))) {
                continue;
            }
            used.computeIfAbsent(node.distance, $ -> new HashSet<>()).add(face);
            found = true;
        }
        if (found) {
            used.computeIfAbsent(node.distance, $ -> new HashSet<>()).add(from);
        }
        return found;
    }

    /** A tank, or a pump pushing the same way, ends the search. */
    private boolean hasReachedEndpoint(BlockFace face, boolean pull) {
        BlockPos next = face.connectedPos();
        IBlockState state = this.world.getBlockState(next);
        EnumFacing side = face.face();
        if (this.world.getTileEntity(next) instanceof PumpBlockEntity pump
            && pump.isSideAccessible(state, side)) {
            return pump.isPullingOnSide(side.getOpposite()) != pull;
        }
        FluidTransportBehaviour pipe = FluidPropagator.getPipe(this.world, next);
        if (pipe != null && pipe.canHaveFlowToward(state, side.getOpposite())) {
            return false;
        }
        return FluidPropagator.hasFluidCapability(this.world, next, side.getOpposite())
            || FluidPropagator.isOpenEnd(this.world, face.pos(), side);
    }

    private final class PumpTransport extends FluidTransportBehaviour {

        private PumpTransport(SmartBlockEntity blockEntity) {
            super(blockEntity);
        }

        @Override
        public void tick() {
            super.tick();
            if (this.interfaces == null) {
                return;
            }
            float speed = Math.abs(PumpBlockEntity.this.getSpeed());
            for (PipeConnection connection : this.interfaces.values()) {
                boolean pull = PumpBlockEntity.this.isPullingOnSide(connection.side);
                connection.setPressure(pull, speed);
                connection.setPressure(!pull, 0);
            }
        }

        @Override
        protected void onRunChanged() {
            PumpBlockEntity.this.updatePressureChange();
        }

        @Override
        public boolean canHaveFlowToward(IBlockState state, EnumFacing side) {
            return PumpBlockEntity.this.isSideAccessible(state, side);
        }
    }
}
