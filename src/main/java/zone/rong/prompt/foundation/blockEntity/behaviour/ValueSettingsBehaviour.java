/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity.behaviour;

import net.minecraft.nbt.NBTTagCompound;
import zone.rong.prompt.content.equipment.clipboard.ClipboardCloneable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;

/** A behaviour set through a value box on the face of its block. */
public interface ValueSettingsBehaviour extends ClipboardCloneable {

    ValueBoxTransform getSlotPositioning();

    boolean isActive();

    ValueSettingsBoard createBoard();

    void setValueSettings(EntityPlayer player, ValueSettings settings, boolean ctrlDown);

    ValueSettings getValueSettings();

    /** Whether holding the box opens the board. A click always goes to {@link #onShortInteract}. */
    default boolean acceptsValueSettings() {
        return true;
    }

    /** A player turned away clicks through to the block. */
    default boolean mayInteract(EntityPlayer player) {
        return true;
    }

    default void onShortInteract(EntityPlayer player, EnumHand hand, EnumFacing side) {}

    /** Called on the client only. Returns true to keep the click from reaching the server. */
    default boolean clientShortInteract(EntityPlayer player, EnumHand hand) {
        return false;
    }

    default boolean onlyVisibleWithWrench() {
        return false;
    }

    /** Items that act on the block rather than on the box. */
    default boolean bypassesInput(ItemStack held) {
        return false;
    }

    /** Tells apart the settings of one block entity. */
    default int netId() {
        return 0;
    }

    /** @param hit in world space */
    default boolean testHit(BlockEntityBehaviour self, Vec3d hit, EnumFacing side) {
        return this.getSlotPositioning().testHit(self.blockEntity.getBlockState(), side,
            hit.subtract(new Vec3d(self.getPos())));
    }

    default void playFeedbackSound(BlockEntityBehaviour self) {
        self.getWorld().playSound(null, self.getPos(), SoundEvents.ENTITY_ITEMFRAME_ADD_ITEM,
            SoundCategory.BLOCKS, 0.25F, 2.0F);
        self.getWorld().playSound(null, self.getPos(), SoundEvents.BLOCK_NOTE_XYLOPHONE,
            SoundCategory.BLOCKS, 0.03F, 1.125F);
    }

    @Override
    default String getClipboardKey() {
        return "Settings";
    }

    @Override
    default boolean writeToClipboard(NBTTagCompound tag, EnumFacing side) {
        if (!this.isActive() || !this.acceptsValueSettings()) {
            return false;
        }
        ValueSettings settings = this.getValueSettings();
        tag.setInteger("Value", settings.value());
        tag.setInteger("Row", settings.row());
        return true;
    }

    @Override
    default boolean readFromClipboard(NBTTagCompound tag, EntityPlayer player, EnumFacing side,
                                      boolean simulate) {
        if (!this.isActive() || !this.acceptsValueSettings() || !this.mayInteract(player)
            || !tag.hasKey("Value")) {
            return false;
        }
        if (!simulate) {
            this.setValueSettings(player,
                new ValueSettings(tag.getInteger("Row"), tag.getInteger("Value")), false);
        }
        return true;
    }
}
