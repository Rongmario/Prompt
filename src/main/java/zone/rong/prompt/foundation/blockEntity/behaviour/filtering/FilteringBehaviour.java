/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity.behaviour.filtering;

import zone.rong.prompt.foundation.utility.PromptLang;
import net.minecraftforge.fluids.FluidStack;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.List;

import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextComponentTranslation;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueBoxTransform;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueSettings;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueSettingsBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueSettingsBoard;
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
import zone.rong.prompt.content.logistics.filter.FilterItemStack;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BehaviourType;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * One filter slot on a machine. The stack it holds is either the item to match or a filter item
 * carrying a list, and {@link #test} answers both the same way.
 *
 * <p>The slot is a value box on the face of the block. Clicking it sets the filter, and holding it
 * opens a board for the amount. A behaviour with no slot takes a click anywhere on the block.
 */
public class FilteringBehaviour extends BlockEntityBehaviour implements ValueSettingsBehaviour {

    public static final BehaviourType<FilteringBehaviour> TYPE = new BehaviourType<>();

    private FilterItemStack filter = FilterItemStack.EMPTY;

    protected int count = 64;

    protected boolean upTo = true;

    private Predicate<ItemStack> predicate = stack -> true;

    private Consumer<ItemStack> callback = stack -> {};

    private Supplier<Boolean> active = () -> true;
    private Supplier<Boolean> showCount = () -> false;
    private ValueBoxTransform slot;
    private String label = "prompt.logistics.filter";

    public FilteringBehaviour(SmartBlockEntity blockEntity) {
        super(blockEntity);
    }

    public FilteringBehaviour(SmartBlockEntity blockEntity, ValueBoxTransform slot) {
        this(blockEntity);
        this.slot = slot;
    }

    public FilteringBehaviour withLabel(String label) {
        this.label = label;
        return this;
    }

    public FilteringBehaviour forRecipes() {
        this.label = "prompt.logistics.recipe_filter";
        return this;
    }

    public FilteringBehaviour forFluids() {
        this.label = "prompt.logistics.fluid_filter";
        return this;
    }

    public FilteringBehaviour showCountWhen(Supplier<Boolean> condition) {
        this.showCount = condition;
        return this;
    }

    public FilteringBehaviour showCount() {
        return this.showCountWhen(() -> true);
    }

    public String getLabel() {
        return this.label;
    }

    public boolean isCountVisible() {
        return this.showCount.get() && this.getMaxStackSize() > 1;
    }

    public int getMaxStackSize() {
        return this.isEmpty() ? 64 : this.getFilter().getMaxStackSize();
    }

    /** What the box writes over its item, empty when the amount is not offered. */
    public String getCountLabel() {
        if (!this.isCountVisible()) {
            return "";
        }
        return this.upTo && this.count >= this.getMaxStackSize() ? "*" : String.valueOf(this.count);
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
        return this.filter.item();
    }

    /** The filter shown on one face. */
    public ItemStack getFilter(EnumFacing side) {
        return this.getFilter();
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
        this.filter = FilterItemStack.of(applied);
        if (!this.upTo && !applied.isEmpty()) {
            this.count = Math.min(this.count, applied.getMaxStackSize());
        }
        this.callback.accept(applied);
        this.blockEntity.markDirty();
        this.blockEntity.sendData();
        return true;
    }

    public boolean test(ItemStack stack) {
        return !this.isActive() || this.filter.test(stack);
    }

    public boolean test(FluidStack fluid) {
        return !this.isActive() || this.filter.test(fluid, true);
    }

    /**
     * A click on a block whose filter has no slot. Returns true when the click was consumed, so the
     * block can stop handling it.
     */
    public boolean handleInteraction(EntityPlayer player, EnumHand hand) {
        if (this.slot != null || this.bypassesInput(player.getHeldItem(hand))) {
            return false;
        }
        if (!this.getWorld().isRemote) {
            this.onShortInteract(player, hand, EnumFacing.UP);
        }
        return true;
    }

    @Override
    public boolean bypassesInput(ItemStack held) {
        return held.getItem() == AllItems.WRENCH.get();
    }

    @Override
    public void onShortInteract(EntityPlayer player, EnumHand hand, EnumFacing side) {
        ItemStack held = player.getHeldItem(hand);
        if (this.bypassesInput(held)) {
            return;
        }

        FilterItemStack previous = this.filter;
        if (!this.setFilter(held)) {
            player.sendStatusMessage(
                new TextComponentTranslation("prompt.logistics.filter.invalid_item"), true);
            return;
        }
        if (!player.isCreative()) {
            if (FilterItem.isFilter(held)) {
                held.shrink(1);
            }

            // A filter item in the slot is the player's, so it goes back when it is swapped out.
            if (previous.isFilterItem()) {
                ItemHandlerHelper.giveItemToPlayer(player, previous.item().copy());
            }
        }
        this.getWorld().playSound(null, this.getPos(), SoundEvents.ENTITY_ITEMFRAME_ADD_ITEM,
            SoundCategory.BLOCKS, 0.25F, 0.1F);
    }

    @Override
    public String getClipboardKey() {
        return "Filtering";
    }

    @Override
    public boolean writeToClipboard(NBTTagCompound tag, EnumFacing side) {
        if (!this.isActive()) {
            return false;
        }
        ValueSettingsBehaviour.super.writeToClipboard(tag, side);
        tag.setTag("Filter", this.getFilter(side).writeToNBT(new NBTTagCompound()));
        return true;
    }

    /** A copied filter item has to come out of the player's inventory, and the old one goes back. */
    @Override
    public boolean readFromClipboard(NBTTagCompound tag, EntityPlayer player, EnumFacing side,
                                     boolean simulate) {
        if (!this.isActive() || !this.mayInteract(player)) {
            return false;
        }
        boolean settings = ValueSettingsBehaviour.super.readFromClipboard(tag, player, side,
            simulate);
        if (!tag.hasKey("Filter")) {
            return settings;
        }
        if (simulate) {
            return true;
        }
        ItemStack copied = new ItemStack(tag.getCompoundTag("Filter"));
        ItemStack previous = !player.isCreative() && FilterItem.isFilter(this.getFilter())
            ? this.getFilter().copy() : ItemStack.EMPTY;
        int payment = -1;
        if (!player.isCreative() && FilterItem.isFilter(copied)
            && previous.getItem() != copied.getItem()) {
            payment = this.findFilterItem(player, copied);
            if (payment < 0) {
                PromptLang.translate("logistics.filter.requires_item_in_inventory",
                        copied.getDisplayName())
                    .sendStatus(player);
                return false;
            }
        }
        if (!this.setFilter(copied)) {
            return false;
        }
        if (payment >= 0) {
            player.inventory.decrStackSize(payment, 1);
        }
        if (!previous.isEmpty() && previous.getItem() != copied.getItem()) {
            ItemHandlerHelper.giveItemToPlayer(player, previous);
        }
        return true;
    }

    /** A plain filter of the right kind before a configured one, or -1. */
    private int findFilterItem(EntityPlayer player, ItemStack wanted) {
        int configured = -1;
        for (int slot = 0; slot < player.inventory.getSizeInventory(); slot++) {
            ItemStack stack = player.inventory.getStackInSlot(slot);
            if (stack.getItem() != wanted.getItem()) {
                continue;
            }
            if (!stack.hasTagCompound()) {
                return slot;
            }
            configured = slot;
        }
        return configured;
    }

    @Override
    public ValueBoxTransform getSlotPositioning() {
        return this.slot;
    }

    @Override
    public boolean acceptsValueSettings() {
        return this.isCountVisible();
    }

    @Override
    public ValueSettingsBoard createBoard() {
        int max = this.getMaxStackSize();
        return new ValueSettingsBoard("prompt.logistics.filter.extracted_amount", max, 16,
            List.of("prompt.logistics.filter.up_to", "prompt.logistics.filter.exactly"),
            settings -> settings.row() == 0 && settings.value() == max
                ? "prompt.logistics.filter.any_amount_short"
                : (settings.row() == 0 ? "\u2264" : "=") + Math.max(1, settings.value()));
    }

    @Override
    public void setValueSettings(EntityPlayer player, ValueSettings settings, boolean ctrlDown) {
        if (this.getValueSettings().equals(settings)) {
            return;
        }
        this.count = MathHelper.clamp(settings.value(), 1, this.getMaxStackSize());
        this.upTo = settings.row() == 0;
        this.blockEntity.markDirty();
        this.blockEntity.sendData();
        this.playFeedbackSound(this);
    }

    @Override
    public ValueSettings getValueSettings() {
        return new ValueSettings(this.upTo ? 0 : 1,
            Math.min(this.count, this.getMaxStackSize()));
    }

    @Override
    public int netId() {
        return 1;
    }

    @Override
    public void destroy() {
        if (this.filter.isFilterItem()) {
            Vec3d pos = VecHelper.getCenterOf(this.getPos());
            this.getWorld().spawnEntity(
                new EntityItem(this.getWorld(), pos.x, pos.y, pos.z, this.getFilter().copy()));
        }
        super.destroy();
    }

    @Override
    public void write(NBTTagCompound tag, boolean clientPacket) {
        tag.setTag("Filter", this.getFilter().writeToNBT(new NBTTagCompound()));
        tag.setInteger("FilterAmount", this.count);
        tag.setBoolean("UpTo", this.upTo);
    }

    @Override
    public void read(NBTTagCompound tag, boolean clientPacket) {
        this.filter = FilterItemStack.of(new ItemStack(tag.getCompoundTag("Filter")));
        this.count = tag.getInteger("FilterAmount");
        this.upTo = tag.getBoolean("UpTo");
        if (this.count == 0) {
            this.upTo = true;
            this.count = this.filter.isEmpty() ? 64 : this.getFilter().getMaxStackSize();
        }
    }

    @Override
    public BehaviourType<?> getType() {
        return TYPE;
    }
}
