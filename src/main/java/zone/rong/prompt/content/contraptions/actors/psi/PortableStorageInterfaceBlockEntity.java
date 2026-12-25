/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.actors.psi;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * A portable storage interface. It hands out the storage of whichever contraption is passing in
 * front of it.
 *
 * <p>Create pairs this block with a second one mounted on the contraption, and the two latch onto
 * each other for a moment before any item moves. Prompt reaches straight into the contraption
 * that is in front of the block, so there is nothing to mount and nothing to latch. See
 * {@code docs/divergences.md}.
 */
public class PortableStorageInterfaceBlockEntity extends SmartBlockEntity {

    /** How far in front of the block a contraption counts as connected. */
    private static final double REACH = 1.5D;

    /** Whether this interface hands out fluids rather than items. */
    protected boolean handlesFluids() {
        return false;
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    private @Nullable Contraption findContraption() {
        IBlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof PortableStorageInterfaceBlock)) {
            return null;
        }
        EnumFacing facing = state.getValue(PortableStorageInterfaceBlock.FACING);
        AxisAlignedBB reach = new AxisAlignedBB(this.pos.offset(facing))
            .grow(REACH - 0.5D, REACH - 0.5D, REACH - 0.5D);
        for (AbstractContraptionEntity entity
            : this.world.getEntitiesWithinAABB(AbstractContraptionEntity.class, reach)) {
            Contraption contraption = entity.getContraption();
            if (contraption != null && !contraption.getStorage().isEmpty()) {
                return contraption;
            }
        }
        return null;
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing side) {
        return capability == (this.handlesFluids()
            ? CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY
            : CapabilityItemHandler.ITEM_HANDLER_CAPABILITY)
            && this.findContraption() != null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing side) {
        Contraption contraption = this.findContraption();
        if (contraption == null) {
            return null;
        }
        if (this.handlesFluids() && capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) {
            return (T) contraption.getStorage().getFluids();
        }
        if (!this.handlesFluids() && capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return (T) contraption.getStorage().getItems();
        }
        return null;
    }
}
