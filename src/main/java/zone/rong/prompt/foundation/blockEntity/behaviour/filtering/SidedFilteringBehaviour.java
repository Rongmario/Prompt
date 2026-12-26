/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity.behaviour.filtering;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;

import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueBoxTransform;

/** A filter of its own on each horizontal side. */
public class SidedFilteringBehaviour extends FilteringBehaviour {

    private final Map<EnumFacing, FilteringBehaviour> filters = new EnumMap<>(EnumFacing.class);

    public SidedFilteringBehaviour(SmartBlockEntity blockEntity, ValueBoxTransform slot) {
        super(blockEntity, slot);
        for (EnumFacing side : EnumFacing.Plane.HORIZONTAL) {
            this.filters.put(side, new FilteringBehaviour(blockEntity));
        }
    }

    /** The behaviour that holds one side's filter. */
    public FilteringBehaviour side(EnumFacing side) {
        return this.filters.get(side);
    }

    @Override
    public ItemStack getFilter(EnumFacing side) {
        FilteringBehaviour filter = this.filters.get(side);
        return filter == null ? ItemStack.EMPTY : filter.getFilter();
    }

    public boolean test(EnumFacing side, ItemStack stack) {
        FilteringBehaviour filter = this.filters.get(side);
        return filter == null || filter.test(stack);
    }

    @Override
    public void onShortInteract(EntityPlayer player, EnumHand hand, EnumFacing side) {
        FilteringBehaviour filter = this.filters.get(side);
        if (filter != null) {
            filter.onShortInteract(player, hand, side);
        }
    }

    @Override
    public boolean writeToClipboard(NBTTagCompound tag, EnumFacing side) {
        FilteringBehaviour filter = this.filters.get(side);
        return filter != null && filter.writeToClipboard(tag, side);
    }

    @Override
    public boolean readFromClipboard(NBTTagCompound tag, EntityPlayer player, EnumFacing side,
                                     boolean simulate) {
        FilteringBehaviour filter = this.filters.get(side);
        return filter != null && filter.readFromClipboard(tag, player, side, simulate);
    }

    @Override
    public void destroy() {
        this.filters.values().forEach(FilteringBehaviour::destroy);
    }

    @Override
    public void write(NBTTagCompound tag, boolean clientPacket) {
        this.filters.forEach((side, filter) -> {
            NBTTagCompound entry = new NBTTagCompound();
            filter.write(entry, clientPacket);
            tag.setTag("Filter_" + side.getName(), entry);
        });
    }

    @Override
    public void read(NBTTagCompound tag, boolean clientPacket) {
        this.filters.forEach((side, filter) ->
            filter.read(tag.getCompoundTag("Filter_" + side.getName()), clientPacket));
    }
}
