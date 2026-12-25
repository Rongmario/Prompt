/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.analogLever;

import net.minecraft.util.text.ITextComponent;
import zone.rong.prompt.content.equipment.goggles.IHaveGoggleInformation;
import zone.rong.prompt.foundation.utility.PromptLang;
import java.util.List;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.MathHelper;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

public class AnalogLeverBlockEntity extends SmartBlockEntity
    implements IHaveGoggleInformation {

    /** Ticks the lever waits after a click before it tells its neighbours. */
    private static final int CHANGE_DELAY = 15;

    private int state;

    private int lastChange;

    public final LerpedFloat clientState = LerpedFloat.linear();

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    public int getState() {
        return this.state;
    }

    public void changeState(boolean down) {
        int previous = this.state;
        this.state = MathHelper.clamp(this.state + (down ? -1 : 1), 0, 15);
        if (previous != this.state) {
            this.lastChange = CHANGE_DELAY;
        }
        this.markDirty();
        this.sendData();
    }

    @Override
    public void tick() {
        super.tick();
        if (this.lastChange > 0) {
            this.lastChange--;
            if (this.lastChange == 0) {
                AnalogLeverBlock.updateNeighbours(this.getBlockState(), this.world, this.pos);
            }
        }
        if (this.world.isRemote) {
            this.clientState.tickChaser();
        }
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setInteger("State", this.state);
        tag.setInteger("ChangeTimer", this.lastChange);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.state = tag.getInteger("State");
        this.lastChange = tag.getInteger("ChangeTimer");
        this.clientState.chase(this.state, 0.2F, LerpedFloat.Chaser.EXP);
    }

    @Override
    public boolean addToGoggleTooltip(List<ITextComponent> tooltip, boolean sneaking) {
        PromptLang.translate("tooltip.analogStrength", this.state).forGoggles(tooltip);
        return true;
    }
}
