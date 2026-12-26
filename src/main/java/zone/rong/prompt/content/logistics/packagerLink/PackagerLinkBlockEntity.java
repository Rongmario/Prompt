/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.packagerLink;

import zone.rong.prompt.content.redstone.displayLink.LinkBulb;
import zone.rong.prompt.backport.animation.LerpedFloat;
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
public class PackagerLinkBlockEntity extends SmartBlockEntity implements LinkBulb {

    public LogisticallyLinkedBehaviour behaviour;

    /** Client only. The bulb lights for a moment when the link is used. */
    private final LerpedFloat glow = LerpedFloat.linear().startWithValue(0);

    public PackagerLinkBlockEntity() {
        this.setLazyTickRate(10);
        this.glow.chase(0, 0.5F, LerpedFloat.Chaser.EXP);
    }

    @Override
    public float getGlow(float partialTicks) {
        return this.glow.getValue(partialTicks);
    }

    @Override
    public EnumFacing bulbFacing() {
        IBlockState state = this.getBlockState();
        return state.getBlock() instanceof PackagerLinkBlock
            ? state.getValue(PackagerLinkBlock.FACING).getOpposite() : null;
    }

    public void pulse() {
        this.glow.setValue(2);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.world.isRemote) {
            this.glow.tickChaser();
        }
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
