/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.decoration.placard;

import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * A placard. It shows one item in a frame and sends a pulse when that item is put in or taken out.
 */
public class PlacardBlockEntity extends SmartBlockEntity {

    /** How long the pulse lasts, matching Create's own. */
    public static final int PULSE_TICKS = 20;

    private ItemStack heldItem = ItemStack.EMPTY;

    private int poweredTicks;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    public ItemStack getHeldItem() {
        return this.heldItem;
    }

    public void setHeldItem(ItemStack heldItem) {
        this.heldItem = heldItem;
        this.markDirty();
        this.sendData();
    }

    public void pulse() {
        this.poweredTicks = PULSE_TICKS;
        IBlockState state = this.getBlockState();
        if (state.getBlock() instanceof PlacardBlock) {
            this.world.setBlockState(this.pos,
                state.withProperty(PlacardBlock.POWERED, true), 3);
            this.world.notifyNeighborsOfStateChange(this.pos, state.getBlock(), false);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.world.isRemote || this.poweredTicks == 0) {
            return;
        }
        this.poweredTicks--;
        if (this.poweredTicks > 0) {
            return;
        }
        IBlockState state = this.getBlockState();
        if (state.getBlock() instanceof PlacardBlock) {
            this.world.setBlockState(this.pos,
                state.withProperty(PlacardBlock.POWERED, false), 3);
            this.world.notifyNeighborsOfStateChange(this.pos, state.getBlock(), false);
        }
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setTag("HeldItem", this.heldItem.writeToNBT(new NBTTagCompound()));
        tag.setInteger("PoweredTicks", this.poweredTicks);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.heldItem = new ItemStack(tag.getCompoundTag("HeldItem"));
        this.poweredTicks = tag.getInteger("PoweredTicks");
    }
}
