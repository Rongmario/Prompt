/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.foundation.blockEntity.behaviour.filtering;

import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.content.logistics.filter.FilterItem;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BehaviourType;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * One filter slot on a machine. The stack it holds is either the item to match or a filter item
 * carrying a list, and {@link #test} answers both the same way.
 *
 * <p>Create sets the slot through a value box drawn in front of the block. Prompt has no value
 * boxes, so the slot is filled by right-clicking the block with the item to match, and emptied by
 * right-clicking it with an empty hand.
 */
public class FilteringBehaviour extends BlockEntityBehaviour {

    public static final BehaviourType<FilteringBehaviour> TYPE = new BehaviourType<>();

    private ItemStack filter = ItemStack.EMPTY;

    private int count = 64;

    private boolean upTo = true;

    private Predicate<ItemStack> predicate = stack -> true;

    private Consumer<ItemStack> callback = stack -> {};

    private Supplier<Boolean> active = () -> true;

    public FilteringBehaviour(SmartBlockEntity blockEntity) {
        super(blockEntity);
    }

    public FilteringBehaviour withCallback(Consumer<ItemStack> callback) {
        this.callback = callback;
        return this;
    }

    public FilteringBehaviour withPredicate(Predicate<ItemStack> predicate) {
        this.predicate = predicate;
        return this;
    }

    public FilteringBehaviour onlyActiveWhen(Supplier<Boolean> condition) {
        this.active = condition;
        return this;
    }

    public ItemStack getFilter() {
        return this.filter;
    }

    public boolean isEmpty() {
        return this.filter.isEmpty();
    }

    public boolean isActive() {
        return this.active.get();
    }

    public int getAmount() {
        return this.count;
    }

    public boolean isUpTo() {
        return this.upTo;
    }

    public boolean setFilter(ItemStack stack) {
        ItemStack applied = stack.copy();
        if (!applied.isEmpty()) {
            if (!this.predicate.test(applied)) {
                return false;
            }
            applied.setCount(1);
        }
        this.filter = applied;
        if (!this.upTo && !applied.isEmpty()) {
            this.count = Math.min(this.count, applied.getMaxStackSize());
        }
        this.callback.accept(applied);
        this.blockEntity.markDirty();
        this.blockEntity.sendData();
        return true;
    }

    public boolean test(ItemStack stack) {
        if (!this.isActive() || this.filter.isEmpty()) {
            return true;
        }
        if (FilterItem.isFilter(this.filter)) {
            return FilterItem.test(this.filter, stack);
        }
        return ItemHandlerHelper.canItemStacksStack(this.filter, stack)
            || this.filter.getItem() == stack.getItem()
            && this.filter.getMetadata() == stack.getMetadata();
    }

    /**
     * Returns true when the click was consumed, so the block can stop handling it.
     */
    public boolean handleInteraction(EntityPlayer player, EnumHand hand) {
        ItemStack held = player.getHeldItem(hand);
        if (held.getItem() == zone.rong.prompt.AllItems.WRENCH.get()) {
            return false;
        }
        if (this.getWorld().isRemote) {
            return true;
        }

        // A filter item in the slot is the player's, so it goes back when it is swapped out.
        if (FilterItem.isFilter(this.filter) && !player.isCreative()) {
            ItemHandlerHelper.giveItemToPlayer(player, this.filter.copy());
        }
        if (!this.setFilter(held)) {
            return true;
        }
        if (FilterItem.isFilter(held) && !player.isCreative()) {
            held.shrink(1);
        }
        this.getWorld().playSound(null, this.getPos(), SoundEvents.ENTITY_ITEMFRAME_ADD_ITEM,
            SoundCategory.BLOCKS, 0.25F, 0.1F);
        return true;
    }

    @Override
    public void destroy() {
        if (FilterItem.isFilter(this.filter)) {
            Vec3d pos = VecHelper.getCenterOf(this.getPos());
            this.getWorld().spawnEntity(
                new EntityItem(this.getWorld(), pos.x, pos.y, pos.z, this.filter.copy()));
        }
        super.destroy();
    }

    @Override
    public void write(NBTTagCompound tag, boolean clientPacket) {
        tag.setTag("Filter", this.filter.writeToNBT(new NBTTagCompound()));
        tag.setInteger("FilterAmount", this.count);
        tag.setBoolean("UpTo", this.upTo);
    }

    @Override
    public void read(NBTTagCompound tag, boolean clientPacket) {
        this.filter = new ItemStack(tag.getCompoundTag("Filter"));
        this.count = tag.getInteger("FilterAmount");
        this.upTo = tag.getBoolean("UpTo");
        if (this.count == 0) {
            this.upTo = true;
            this.count = this.filter.isEmpty() ? 64 : this.filter.getMaxStackSize();
        }
    }

    @Override
    public BehaviourType<?> getType() {
        return TYPE;
    }
}
