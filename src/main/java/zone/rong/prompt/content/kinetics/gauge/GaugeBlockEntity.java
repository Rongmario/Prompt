/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.gauge;

import net.minecraft.util.text.ITextComponent;
import zone.rong.prompt.foundation.utility.PromptLang;
import java.util.List;
import net.minecraft.nbt.NBTTagCompound;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * A gauge. The dial chases what it is measuring, and overshoots a little when the needle is pinned.
 */
public abstract class GaugeBlockEntity extends KineticBlockEntity {

    public float dialTarget;

    public float dialState;

    public float prevDialState;

    public int colour;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
    }

    @Override
    public void tick() {
        super.tick();
        this.prevDialState = this.dialState;
        this.dialState += (this.dialTarget - this.dialState) * 0.125F;
        if (this.dialState > 1 && this.world.rand.nextFloat() < 0.5F) {
            this.dialState -= (this.dialState - 1) * this.world.rand.nextFloat();
        }
    }

    public float getDialState(float partialTicks) {
        return this.prevDialState + (this.dialState - this.prevDialState) * partialTicks;
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setFloat("Value", this.dialTarget);
        tag.setInteger("Colour", this.colour);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.dialTarget = tag.getFloat("Value");
        this.colour = tag.getInteger("Colour");
    }

    @Override
    public boolean addToGoggleTooltip(List<ITextComponent> tooltip, boolean sneaking) {
        PromptLang.translate("gui.gauge.info_header").forGoggles(tooltip);
        return true;
    }
}
