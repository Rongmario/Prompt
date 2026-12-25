/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity.behaviour.inventory;

import org.jspecify.annotations.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;

import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.utility.BlockFace;

/** Keeps hold of one capability of the block a machine's opening faces. */
public abstract class CapManipulationBehaviourBase<T, B extends CapManipulationBehaviourBase<T, B>>
    extends BlockEntityBehaviour {

    private final InterfaceProvider target;

    protected @Nullable T targetCapability;

    protected boolean simulateNext;

    private boolean findNewNextTick = true;

    protected CapManipulationBehaviourBase(SmartBlockEntity blockEntity, InterfaceProvider target) {
        super(blockEntity);
        this.target = target;
        this.setLazyTickRate(5);
    }

    protected abstract Capability<T> capability();

    /** The next operation only asks what would happen. */
    @SuppressWarnings("unchecked")
    public B simulate() {
        this.simulateNext = true;
        return (B) this;
    }

    public boolean hasInventory() {
        return this.targetCapability != null;
    }

    public @Nullable T getInventory() {
        return this.targetCapability;
    }

    public BlockFace getTarget() {
        return this.target.getTarget(this.getWorld(), this.getPos(),
            this.blockEntity.getBlockState());
    }

    @Override
    public void initialize() {
        super.initialize();
        this.findNewNextTick = true;
    }

    @Override
    public void onNeighborChanged(BlockPos neighborPos) {
        if (this.getTarget().connectedPos().equals(neighborPos)) {
            this.targetCapability = null;
            this.findNewNextTick = true;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.findNewNextTick || this.getWorld().getTotalWorldTime() % 64 == 0) {
            this.findNewNextTick = false;
            this.findNewCapability();
        }
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (this.targetCapability == null) {
            this.findNewCapability();
        }
    }

    public void findNewCapability() {
        BlockFace targetFace = this.getTarget();
        BlockPos pos = targetFace.connectedPos();
        EnumFacing side = targetFace.face().getOpposite();
        this.targetCapability = null;
        if (!this.getWorld().isBlockLoaded(pos)) {
            return;
        }
        TileEntity blockEntity = this.getWorld().getTileEntity(pos);
        if (blockEntity != null && blockEntity.hasCapability(this.capability(), side)) {
            this.targetCapability = blockEntity.getCapability(this.capability(), side);
        }
    }

    /**
     * Which face of the machine acts as the opening, given its state.
     */
    @FunctionalInterface
    public interface InterfaceProvider {

        BlockFace getTarget(World world, BlockPos pos, IBlockState state);
    }
}
