/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity.behaviour.scrollValue;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;

import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueBoxTransform;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueSettings;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueSettingsBoard;

/** A value with a turning direction, set as a size on the clockwise or counter clockwise row. */
public class SignedScrollValueBehaviour extends ScrollValueBehaviour {

    private static final List<String> DIRECTIONS = List.of("\u27f3", "\u27f2");

    private final int milestone;
    private final String unit;

    public SignedScrollValueBehaviour(String label, SmartBlockEntity blockEntity,
                                      ValueBoxTransform slot, int max, int initial, int milestone,
                                      String unit) {
        super(label, blockEntity, slot);
        this.milestone = milestone;
        this.unit = unit;
        this.between(-max, max);
        this.value = initial;
        this.withFormatter(value -> Math.abs(value) + unit);
    }

    /** Takes the value from the key a block entity saved it under before it had this box. */
    public void readFormerKey(NBTTagCompound tag, String key) {
        if (!tag.hasKey("ScrollValue") && tag.hasKey(key)) {
            this.value = tag.getInteger(key);
        }
    }

    @Override
    public void read(NBTTagCompound tag, boolean clientPacket) {
        if (tag.hasKey("ScrollValue")) {
            super.read(tag, clientPacket);
        }
    }

    @Override
    public ValueSettingsBoard createBoard() {
        return new ValueSettingsBoard(this.getLabel(), this.getMax(), this.milestone, DIRECTIONS,
            settings -> Math.max(1, settings.value()) + this.unit + " " + DIRECTIONS.get(settings.row()));
    }

    @Override
    public void setValueSettings(EntityPlayer player, ValueSettings settings, boolean ctrlDown) {
        if (settings.equals(this.getValueSettings())) {
            return;
        }
        int size = Math.max(1, settings.value());
        this.setValue(settings.row() == 0 ? -size : size);
        this.playFeedbackSound(this);
    }

    @Override
    public ValueSettings getValueSettings() {
        return new ValueSettings(this.value < 0 ? 0 : 1, Math.abs(this.value));
    }
}
