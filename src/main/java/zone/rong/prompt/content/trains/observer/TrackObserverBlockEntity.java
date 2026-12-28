/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.observer;

import zone.rong.prompt.content.trains.entity.Train;
import zone.rong.prompt.content.trains.GlobalRailwayManager;
import java.util.UUID;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueBoxTransform;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import zone.rong.prompt.content.trains.graph.EdgePointType;
import zone.rong.prompt.content.trains.track.TrackTargetingBehaviour;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/** Drives the observer block's redstone output from the edge point on the track. */
public class TrackObserverBlockEntity extends SmartBlockEntity {

    /** Kept so the train can still be named once it has passed. */
    private @Nullable UUID passingTrain;

    public TrackTargetingBehaviour<TrackObserver> edgePoint;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        this.edgePoint = new TrackTargetingBehaviour<>(this, EdgePointType.OBSERVER);
        behaviours.add(this.edgePoint);
        behaviours.add(this.filtering = new FilteringBehaviour(this,
            new ValueBoxTransform.Sided(8, 8, 15.5D) {
                @Override
                public boolean isSideActive(IBlockState state, EnumFacing side) {
                    return side == EnumFacing.UP;
                }
            }));
    }

    private FilteringBehaviour filtering;

    public @Nullable TrackObserver getObserver() {
        return this.edgePoint.getEdgePoint();
    }

    private void tellComputers(TrackObserver observer, boolean passing) {
        if (passing) {
            this.passingTrain = observer.getCurrentTrain();
        }
        Train train = this.passingTrain == null ? null
            : GlobalRailwayManager.get().getTrain(this.passingTrain);
        if (train != null) {
            this.computer.queue(passing ? "train_passing" : "train_passed", train.name);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.world.isRemote) {
            return;
        }

        TrackObserver observer = this.getObserver();
        if (observer != null) {
            observer.setFilter(this.filtering.getFilter());
        }
        boolean powered = observer != null && observer.isActivated();
        if (this.isBlockPowered() == powered) {
            return;
        }
        if (observer != null) {
            this.tellComputers(observer, powered);
        }

        IBlockState state = this.getBlockState();
        if (state.getBlock() instanceof TrackObserverBlock) {
            this.world.setBlockState(this.pos,
                state.withProperty(TrackObserverBlock.POWERED, powered), 3);
        }
    }

    public boolean isBlockPowered() {
        IBlockState state = this.getBlockState();
        return state.getBlock() instanceof TrackObserverBlock
            && state.getValue(TrackObserverBlock.POWERED);
    }

    /** The marker sits on the track, which may be some way off. */
    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }
}
