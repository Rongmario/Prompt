/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.packagerLink;

import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import zone.rong.prompt.content.logistics.packager.InventorySummary;
import zone.rong.prompt.content.logistics.packager.PackagerBlockEntity;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * A stock link. It puts the packager it is stuck to on a logistics network.
 */
public class PackagerLinkBlockEntity extends SmartBlockEntity {

    public LogisticallyLinkedBehaviour behaviour;

    public PackagerLinkBlockEntity() {
        this.setLazyTickRate(10);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(this.behaviour = new LogisticallyLinkedBehaviour(this, true));
    }

    public PackagerBlockEntity getPackager() {
        IBlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof PackagerLinkBlock)) {
            return null;
        }
        EnumFacing attached = state.getValue(PackagerLinkBlock.FACING);
        TileEntity blockEntity = this.world.getTileEntity(this.pos.offset(attached));
        return blockEntity instanceof PackagerBlockEntity packager ? packager : null;
    }

    public InventorySummary fetchSummaryFromPackager() {
        PackagerBlockEntity packager = this.getPackager();
        return packager == null ? InventorySummary.EMPTY : packager.getAvailableItems();
    }
}
