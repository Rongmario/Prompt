/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.bogey;

import java.util.List;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import zone.rong.prompt.AllBogeyStyles;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * The style a bogey is drawn in, and how far its wheels have turned.
 *
 * <p>The wheel angle is not saved. A bogey standing in the world turns only while a carriage
 * drives it, and a carriage sets the angle every tick it moves.
 */
public abstract class AbstractBogeyBlockEntity extends SmartBlockEntity {

    public static final String STYLE_KEY = "BogeyStyle";

    private static final String DATA_KEY = "BogeyData";

    private final LerpedFloat wheelAngle = LerpedFloat.angular();

    private NBTTagCompound bogeyData = new NBTTagCompound();

    public abstract BogeyStyle getDefaultStyle();

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    public NBTTagCompound getBogeyData() {
        if (!this.bogeyData.hasKey(STYLE_KEY)) {
            this.bogeyData.setString(STYLE_KEY, this.getDefaultStyle().id.toString());
        }
        return this.bogeyData;
    }

    public void setBogeyData(NBTTagCompound data) {
        this.bogeyData = data;
        this.getBogeyData();
    }

    public void setBogeyStyle(BogeyStyle style) {
        this.getBogeyData().setString(STYLE_KEY, style.id.toString());
        this.notifyUpdate();
    }

    public BogeyStyle getStyle() {
        ResourceLocation id = new ResourceLocation(this.getBogeyData().getString(STYLE_KEY));
        BogeyStyle style = AllBogeyStyles.get(id);
        return style == null ? this.getDefaultStyle() : style;
    }

    public float getWheelAngle(float partialTick) {
        return this.wheelAngle.getValue(partialTick);
    }

    /** For a bogey inside a carriage, which is told its angle rather than working it out. */
    public void setWheelAngle(float angle) {
        this.wheelAngle.setValue(angle);
        this.wheelAngle.setValue(angle);
    }

    /** Turns the wheels by however far the bogey has just travelled. */
    public void animate(double distanceMoved) {
        IBlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof AbstractBogeyBlock bogey)) {
            return;
        }
        double turned = 360 * distanceMoved / (Math.PI * 2 * bogey.getWheelRadius());
        this.wheelAngle.setValue((this.wheelAngle.getValue() - turned) % 360);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.bogeyData = tag.getCompoundTag(DATA_KEY);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setTag(DATA_KEY, this.getBogeyData());
        return super.write(tag, clientPacket);
    }
}
