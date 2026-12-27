/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity.behaviour.scrollValue;

import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.MathHelper;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BehaviourType;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueBoxTransform;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueSettings;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueSettingsBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueSettingsBoard;

import java.util.List;

/** A number set on the face of a machine. */
public class ScrollValueBehaviour extends BlockEntityBehaviour implements ValueSettingsBehaviour {

    public static final BehaviourType<ScrollValueBehaviour> TYPE = new BehaviourType<>();

    private final ValueBoxTransform slot;
    private final String label;
    private int min;
    private int max = 1;
    protected int value;
    private IntConsumer callback = value -> {};
    private IntFunction<String> formatter = Integer::toString;
    private BooleanSupplier active = () -> true;
    private boolean needsWrench;

    public ScrollValueBehaviour(String label, SmartBlockEntity blockEntity, ValueBoxTransform slot) {
        super(blockEntity);
        this.label = label;
        this.slot = slot;
    }

    public ScrollValueBehaviour withCallback(IntConsumer callback) {
        this.callback = callback;
        return this;
    }

    public ScrollValueBehaviour between(int min, int max) {
        this.min = min;
        this.max = max;
        return this;
    }

    public ScrollValueBehaviour withFormatter(IntFunction<String> formatter) {
        this.formatter = formatter;
        return this;
    }

    public ScrollValueBehaviour onlyActiveWhen(BooleanSupplier condition) {
        this.active = condition;
        return this;
    }

    public ScrollValueBehaviour requiresWrench() {
        this.needsWrench = true;
        return this;
    }

    public void setValue(int value) {
        int clamped = MathHelper.clamp(value, this.min, this.max);
        if (clamped == this.value) {
            return;
        }
        this.value = clamped;
        this.callback.accept(clamped);
        this.blockEntity.markDirty();
        this.blockEntity.sendData();
    }

    public int getValue() {
        return this.value;
    }

    public String formatValue() {
        return this.formatter.apply(this.value);
    }

    public String getLabel() {
        return this.label;
    }

    public int getMax() {
        return this.max;
    }

    @Override
    public void write(NBTTagCompound tag, boolean clientPacket) {
        tag.setInteger("ScrollValue", this.value);
    }

    @Override
    public void writeSafe(NBTTagCompound tag) {
        this.write(tag, false);
    }

    @Override
    public void read(NBTTagCompound tag, boolean clientPacket) {
        this.value = tag.getInteger("ScrollValue");
    }

    @Override
    public BehaviourType<?> getType() {
        return TYPE;
    }

    @Override
    public ValueBoxTransform getSlotPositioning() {
        return this.slot;
    }

    @Override
    public boolean isActive() {
        return this.active.getAsBoolean();
    }

    @Override
    public boolean onlyVisibleWithWrench() {
        return this.needsWrench;
    }

    @Override
    public ValueSettingsBoard createBoard() {
        return new ValueSettingsBoard(this.label, this.max, 10,
            List.of("Value"),
            settings -> this.formatter.apply(settings.value()));
    }

    @Override
    public void setValueSettings(EntityPlayer player, ValueSettings settings, boolean ctrlDown) {
        if (settings.equals(this.getValueSettings())) {
            return;
        }
        this.setValue(settings.value());
        this.playFeedbackSound(this);
    }

    @Override
    public ValueSettings getValueSettings() {
        return new ValueSettings(0, this.value);
    }
}
