/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.smartObserver;

import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.content.redstone.displayLink.DisplayLinkBlock;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.inventory.InvManipulationBehaviour;
import zone.rong.prompt.foundation.item.ExtractionCountMode;
import zone.rong.prompt.foundation.utility.BlockFace;

/**
 * What the observer watches. Each tick it tests the block it faces, and then that block's
 * inventory, against the filter, and pulses for a few ticks when either matches.
 */
public class SmartObserverBlockEntity extends SmartBlockEntity {

    private static final int DEFAULT_DELAY = 6;

    private FilteringBehaviour filtering;

    private InvManipulationBehaviour observedInventory;

    private int turnOffTicks;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(this.filtering = new FilteringBehaviour(this));
        behaviours.add(this.observedInventory = InvManipulationBehaviour.forExtraction(this,
            (world, pos, state) -> new BlockFace(pos,
                SmartObserverBlock.getTargetDirection(state))));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.world.isRemote) {
            return;
        }
        IBlockState state = this.getBlockState();
        if (this.turnOffTicks > 0) {
            this.turnOffTicks--;
            if (this.turnOffTicks == 0) {
                this.world.scheduleUpdate(this.pos, state.getBlock(), 1);
            }
        }

        BlockPos targetPos = this.pos.offset(SmartObserverBlock.getTargetDirection(state));
        IBlockState target = this.world.getBlockState(targetPos);

        if (!this.filtering.isEmpty()) {
            ItemStack asStack = target.getBlock().getItem(this.world, targetPos, target);
            if (asStack.isEmpty()) {
                // A mob spawner names no item of its own, though it has one.
                asStack = new ItemStack(target.getBlock());
            }
            if (!asStack.isEmpty() && this.filtering.test(asStack)) {
                this.activate(3);
                return;
            }
        }

        if (this.observedInventory.hasInventory()
            && !this.observedInventory.simulate()
                .extract(ExtractionCountMode.UPTO, 1).isEmpty()) {
            this.activate(DEFAULT_DELAY);
        }
    }

    private void activate(int ticks) {
        IBlockState state = this.getBlockState();
        this.turnOffTicks = ticks;
        DisplayLinkBlock.notifyGatherers(this.world, this.pos);
        if (!state.getValue(SmartObserverBlock.POWERED)) {
            this.world.setBlockState(this.pos,
                state.withProperty(SmartObserverBlock.POWERED, true), 2);
            this.world.notifyNeighborsOfStateChange(this.pos, state.getBlock(), false);
        }
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setInteger("TurnOffTicks", this.turnOffTicks);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.turnOffTicks = tag.getInteger("TurnOffTicks");
    }
}
