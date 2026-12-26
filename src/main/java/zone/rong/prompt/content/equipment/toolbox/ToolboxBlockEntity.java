/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.toolbox;

import net.minecraft.world.World;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.SoundCategory;
import net.minecraft.init.SoundEvents;
import net.minecraft.block.state.IBlockState;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * Holds the eight compartments and keeps the players who borrowed from them stocked.
 */
public class ToolboxBlockEntity extends SmartBlockEntity {

    public final LerpedFloat lid = LerpedFloat.linear().startWithValue(0);

    public final ToolboxInventory inventory = new ToolboxInventory(this);

    /** Compartment to the players drawing from it, and which hotbar slot each one uses. */
    private final Map<Integer, WeakHashMap<EntityPlayer, Integer>> connectedPlayers = new HashMap<>();

    private UUID uniqueId = UUID.randomUUID();

    private int openCount;

    private String customName;

    public ToolboxBlockEntity() {
        this.setLazyTickRate(10);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    @Override
    public void initialize() {
        super.initialize();
        ToolboxHandler.onLoad(this);
    }

    @Override
    public void unload() {
        super.unload();
        ToolboxHandler.onUnload(this);
    }

    public UUID getUniqueId() {
        return this.uniqueId;
    }

    public void setUniqueId(UUID uniqueId) {
        this.uniqueId = uniqueId;
    }

    @Nullable
    public String getCustomName() {
        return this.customName;
    }

    public void setCustomName(String customName) {
        this.customName = customName;
        this.markDirty();
    }

    /** Whether there are neither items nor filters to keep. */
    boolean isBlank() {
        for (int slot = 0; slot < this.inventory.getSlots(); slot++) {
            if (!this.inventory.getStackInSlot(slot).isEmpty()) {
                return false;
            }
        }
        return this.inventory.filters.stream().allMatch(ItemStack::isEmpty);
    }

    public EnumDyeColor getColor() {
        return this.getBlockState().getBlock() instanceof ToolboxBlock toolbox
            ? toolbox.getColor() : EnumDyeColor.BROWN;
    }

    public void onOpened() {
        this.openCount++;
        this.sendData();
    }

    public void onClosed() {
        this.openCount = Math.max(0, this.openCount - 1);
        this.sendData();
    }

    public boolean isOpen() {
        return this.openCount > 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.world.isRemote) {
            this.tickPlayers();
        }
        if (this.world.isRemote) {
            this.tickAudio();
        }
        this.lid.chase(this.openCount > 0 ? 1 : 0, 0.2D, LerpedFloat.Chaser.LINEAR);
        this.lid.tickChaser();
    }

    /**
     * Tops up every borrowed hotbar slot to half a stack and takes back what the player gathered
     * beyond it, as long as they stay in range.
     */
    /** The drawers slide out as the lid opens and knock shut behind it. */
    private void tickAudio() {
        boolean open = this.openCount > 0;
        if (this.lid.settled()) {
            if (open && this.lid.getChaseTarget() == 0) {
                this.sound(SoundEvents.BLOCK_IRON_DOOR_OPEN, 0.25F, 1.2F);
                this.sound(SoundEvents.BLOCK_CHEST_OPEN, 0.1F, 1.1F);
            } else if (!open && this.lid.getChaseTarget() == 1) {
                this.sound(SoundEvents.BLOCK_CHEST_CLOSE, 0.1F, 1.1F);
            }
        } else if (!open && this.lid.getChaseTarget() == 0 && this.lid.getValue(0) > 1 / 16.0F
            && this.lid.getValue(1) < 1 / 16.0F) {
            this.sound(SoundEvents.BLOCK_IRON_DOOR_CLOSE, 0.25F, 1.2F);
        }
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        this.world.playSound(this.pos.getX() + 0.5, this.pos.getY() + 0.5, this.pos.getZ() + 0.5,
            sound, SoundCategory.BLOCKS, volume,
            this.world.rand.nextFloat() * 0.1F + pitch, true);
    }

    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState,
                                 IBlockState newState) {
        return !(oldState.getBlock() instanceof ToolboxBlock
            && newState.getBlock() instanceof ToolboxBlock);
    }

    private void tickPlayers() {
        for (Iterator<Map.Entry<Integer, WeakHashMap<EntityPlayer, Integer>>> compartments =
             this.connectedPlayers.entrySet().iterator(); compartments.hasNext();) {
            Map.Entry<Integer, WeakHashMap<EntityPlayer, Integer>> entry = compartments.next();
            int compartment = entry.getKey();
            ItemStack filter = this.inventory.filters.get(compartment);
            boolean emptied = filter.isEmpty();

            for (Iterator<Map.Entry<EntityPlayer, Integer>> players =
                 entry.getValue().entrySet().iterator(); players.hasNext();) {
                Map.Entry<EntityPlayer, Integer> player = players.next();
                EntityPlayer owner = player.getKey();
                int hotbarSlot = player.getValue();

                if (owner.isDead) {
                    players.remove();
                    continue;
                }
                if (!emptied && !ToolboxHandler.withinRange(owner, this)) {
                    continue;
                }

                ItemStack held = owner.inventory.getStackInSlot(hotbarSlot);
                if (emptied || (!held.isEmpty()
                    && !ToolboxInventory.canItemsShareCompartment(held, filter))) {
                    ToolboxHandler.data(owner).removeTag(String.valueOf(hotbarSlot));
                    players.remove();
                    continue;
                }

                if (this.isOpenFor(owner) && this.wouldBalance(compartment, filter, held)) {
                    players.remove();
                    ToolboxHandler.unequip(owner, hotbarSlot,
                        held.getCount() > borrowedCount(filter));
                    continue;
                }
                this.balance(owner, hotbarSlot, compartment, filter, held);
            }

            if (entry.getValue().isEmpty()) {
                compartments.remove();
            }
        }
    }

    /** Whoever moves borrowed items about in the window has ended the loan. */
    private boolean isOpenFor(EntityPlayer player) {
        return player.openContainer instanceof ToolboxContainer container
            && container.toolbox == this;
    }

    private boolean wouldBalance(int compartment, ItemStack filter, ItemStack held) {
        int surplus = held.getCount() - borrowedCount(filter);
        return surplus < 0
            ? !this.inventory.takeFromCompartment(-surplus, compartment, true).isEmpty()
            : surplus > 0 && this.inventory.distributeToCompartment(
                ItemHandlerHelper.copyStackWithSize(held, surplus), compartment, true)
                .getCount() < surplus;
    }

    private static int borrowedCount(ItemStack filter) {
        return (filter.getMaxStackSize() + 1) / 2;
    }

    private void balance(EntityPlayer owner, int hotbarSlot, int compartment, ItemStack filter,
                         ItemStack held) {
        int target = borrowedCount(filter);
        int count = held.getCount();

        if (count < target) {
            ItemStack drawn = this.inventory.takeFromCompartment(target - count, compartment, false);
            if (!drawn.isEmpty()) {
                ItemStack replacement = (held.isEmpty() ? drawn : held).copy();
                replacement.setCount(count + drawn.getCount());
                owner.inventory.setInventorySlotContents(hotbarSlot, replacement);
            }
            return;
        }

        if (count > target) {
            ItemStack surplus = held.copy();
            surplus.setCount(count - target);
            ItemStack left = this.inventory.distributeToCompartment(surplus, compartment, false);
            ItemStack kept = held.copy();
            kept.setCount(target + left.getCount());
            owner.inventory.setInventorySlotContents(hotbarSlot, kept);
        }
    }

    public void connectPlayer(int compartment, EntityPlayer player, int hotbarSlot) {
        if (this.world.isRemote) {
            return;
        }
        WeakHashMap<EntityPlayer, Integer> players = this.connectedPlayers
            .computeIfAbsent(compartment, slot -> new WeakHashMap<>());
        Integer earlier = players.get(player);
        if (earlier != null && earlier != hotbarSlot) {
            ToolboxHandler.unequip(player, earlier, false);
        }
        players.put(player, hotbarSlot);
    }

    public void removePlayer(int compartment, EntityPlayer player) {
        WeakHashMap<EntityPlayer, Integer> players = this.connectedPlayers.get(compartment);
        if (players != null) {
            players.remove(player);
        }
    }

    /**
     * Takes back what is on loan to players in range, for a toolbox about to be broken. A player
     * who logged out or respawned leaves a dead entity behind, and its items are saved elsewhere.
     */
    public void unequipTracked() {
        // Unequipping takes the player out of the map it came from.
        for (WeakHashMap<EntityPlayer, Integer> players : this.connectedPlayers.values()) {
            new HashMap<>(players).forEach((player, hotbarSlot) -> {
                if (!player.isDead) {
                    ToolboxHandler.unequip(player, hotbarSlot, false);
                }
            });
        }
        this.connectedPlayers.clear();
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        NBTTagCompound result = super.write(tag, clientPacket);
        result.setTag("Inventory", this.inventory.serializeNBT());
        result.setUniqueId("UniqueId", this.uniqueId);
        if (this.customName != null) {
            result.setString("CustomName", this.customName);
        }
        if (clientPacket) {
            result.setInteger("OpenCount", this.openCount);
        }
        return result;
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.inventory.deserializeNBT(tag.getCompoundTag("Inventory"));
        if (tag.hasUniqueId("UniqueId")) {
            this.uniqueId = tag.getUniqueId("UniqueId");
        }
        this.customName = tag.hasKey("CustomName") ? tag.getString("CustomName") : null;
        if (clientPacket) {
            this.openCount = tag.getInteger("OpenCount");
        }
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing) {
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY
            || super.hasCapability(capability, facing);
    }

    @Nullable
    @Override
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(this.inventory);
        }
        return super.getCapability(capability, facing);
    }
}
