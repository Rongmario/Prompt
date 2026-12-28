/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.link;

import net.minecraft.util.EnumFacing;
import zone.rong.prompt.content.equipment.clipboard.ClipboardCloneable;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelSupportBehaviour;
import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.content.redstone.link.RedstoneLinkNetworkHandler.Frequency;
import zone.rong.prompt.content.redstone.link.RedstoneLinkNetworkHandler.FrequencyPair;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.utility.PromptLang;

/**
 * A link's own end of the wireless connection. A transmitter reads the redstone beside it and
 * hands that strength to the network; a receiver takes the strongest strength on the network.
 */
public class RedstoneLinkBlockEntity extends SmartBlockEntity implements IRedstoneLinkable, ClipboardCloneable {

    private ItemStack firstFrequency = ItemStack.EMPTY;

    private ItemStack secondFrequency = ItemStack.EMPTY;

    private int receivedSignal;

    private int transmittedSignal;

    private boolean registered;

    public FactoryPanelSupportBehaviour panelSupport;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        this.panelSupport = new FactoryPanelSupportBehaviour(this, this::isListening,
            () -> this.receivedSignal > 0, () -> {
                if (this.getBlockState().getBlock() instanceof RedstoneLinkBlock link) {
                    link.updateTransmittedSignal(this.getBlockState(), this.world, this.pos);
                }
            });
        behaviours.add(this.panelSupport);
    }

    @Override
    public void initialize() {
        super.initialize();
        if (!this.world.isRemote && !this.registered) {
            this.registered = true;
            RedstoneLinkNetworkHandler.addToNetwork(this.world, this);
        }
    }

    @Override
    public void unload() {
        super.unload();
        if (!this.world.isRemote && this.registered) {
            this.registered = false;
            RedstoneLinkNetworkHandler.removeFromNetwork(this.world, this);
        }
    }

    @Override
    public FrequencyPair getNetworkKey() {
        return new FrequencyPair(Frequency.of(this.firstFrequency),
            Frequency.of(this.secondFrequency));
    }

    @Override
    public BlockPos getLocation() {
        return this.pos;
    }

    @Override
    public boolean isListening() {
        return !this.isTransmitter();
    }

    @Override
    public boolean isAlive() {
        return !this.isInvalid() && !this.isChunkUnloaded() && this.world.isBlockLoaded(this.pos)
            && this.world.getTileEntity(this.pos) == this;
    }

    public boolean isTransmitter() {
        return !this.getBlockState().getValue(RedstoneLinkBlock.RECEIVER);
    }

    @Override
    public int getTransmittedStrength() {
        return this.isTransmitter() ? this.transmittedSignal : 0;
    }

    public int getReceivedSignal() {
        return this.isTransmitter() ? 0 : this.receivedSignal;
    }

    @Override
    public void setReceivedStrength(int power) {
        if (this.receivedSignal == power) {
            return;
        }
        this.receivedSignal = power;
        this.panelSupport.notifyPanels();
        this.markDirty();
        this.sendData();
        IBlockState state = this.getBlockState();
        if (state.getBlock() instanceof RedstoneLinkBlock link) {
            link.updateSelfAndAttached(state, this.world, this.pos);
        }
    }

    public boolean isLit() {
        return (this.isTransmitter() ? this.transmittedSignal : this.receivedSignal) > 0;
    }

    public void transmit(int strength) {
        if (this.transmittedSignal == strength) {
            return;
        }
        this.transmittedSignal = strength;
        this.markDirty();
        this.sendData();
        RedstoneLinkNetworkHandler.updateNetworkOf(this.world, this);
    }

    /**
     * Returns true when the click was consumed.
     */
    public boolean tuneTo(EntityPlayer player, ItemStack stack, boolean second) {
        FrequencyPair previous = this.getNetworkKey();
        ItemStack tuned = ItemStack.EMPTY;
        if (!stack.isEmpty()) {
            tuned = stack.copy();
            tuned.setCount(1);
        }
        if (second) {
            this.secondFrequency = tuned;
        } else {
            this.firstFrequency = tuned;
        }
        if (!previous.equals(this.getNetworkKey()) && this.registered) {
            RedstoneLinkNetworkHandler.removeFromNetwork(this.world, this);
            RedstoneLinkNetworkHandler.addToNetwork(this.world, this);
        }
        this.markDirty();
        this.sendData();
        PromptLang.labelled(second ? "logistics.secondFrequency" : "logistics.firstFrequency",
            tuned.isEmpty() ? PromptLang.translate("generic.none") : PromptLang.itemName(tuned)).sendStatus(player);
        return true;
    }

    @Override
    public String getClipboardKey() {
        return "Frequencies";
    }

    @Override
    public boolean writeToClipboard(NBTTagCompound tag, EnumFacing side) {
        tag.setTag("First", this.firstFrequency.writeToNBT(new NBTTagCompound()));
        tag.setTag("Last", this.secondFrequency.writeToNBT(new NBTTagCompound()));
        return true;
    }

    @Override
    public boolean readFromClipboard(NBTTagCompound tag, EntityPlayer player, EnumFacing side,
                                     boolean simulate) {
        if (!tag.hasKey("First") || !tag.hasKey("Last")) {
            return false;
        }
        if (!simulate) {
            this.tuneTo(player, new ItemStack(tag.getCompoundTag("First")), false);
            this.tuneTo(player, new ItemStack(tag.getCompoundTag("Last")), true);
        }
        return true;
    }

    public ItemStack getFirstFrequency() {
        return this.firstFrequency;
    }

    public ItemStack getSecondFrequency() {
        return this.secondFrequency;
    }

    public void onFrequencyModeChanged() {
        this.panelSupport.notifyPanels();
        if (!this.registered) {
            return;
        }
        RedstoneLinkNetworkHandler.removeFromNetwork(this.world, this);
        RedstoneLinkNetworkHandler.addToNetwork(this.world, this);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setTag("FrequencyFirst", this.firstFrequency.writeToNBT(new NBTTagCompound()));
        tag.setTag("FrequencySecond", this.secondFrequency.writeToNBT(new NBTTagCompound()));
        tag.setInteger("Receive", this.receivedSignal);
        tag.setInteger("Transmit", this.transmittedSignal);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        boolean wasLit = clientPacket && this.world != null && this.isLit();
        super.read(tag, clientPacket);
        this.firstFrequency = new ItemStack(tag.getCompoundTag("FrequencyFirst"));
        this.secondFrequency = new ItemStack(tag.getCompoundTag("FrequencySecond"));
        this.receivedSignal = tag.getInteger("Receive");
        this.transmittedSignal = tag.getInteger("Transmit");
        if (clientPacket && wasLit != this.isLit() && this.world != null) {
            this.world.markBlockRangeForRenderUpdate(this.pos, this.pos);
        }
    }
}
