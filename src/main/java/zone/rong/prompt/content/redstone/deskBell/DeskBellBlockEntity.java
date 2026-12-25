/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.deskBell;

import java.util.List;
import net.minecraft.nbt.NBTTagCompound;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.content.redstone.deskBell.DeskBellBlock;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

public class DeskBellBlockEntity extends SmartBlockEntity {

    /** How long the bell holds its signal, in ticks. */
    private static final int PRESS_TICKS = 20;

    public final LerpedFloat animation = LerpedFloat.linear().startWithValue(0);

    public float animationOffset;

    private boolean ding;

    private int blockStateTimer;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    @Override
    public void tick() {
        super.tick();
        this.animation.tickChaser();
        if (this.world.isRemote || this.blockStateTimer == 0) {
            return;
        }
        this.blockStateTimer--;
        if (this.blockStateTimer > 0) {
            return;
        }
        if (this.getBlockState().getValue(DeskBellBlock.POWERED)) {
            ((DeskBellBlock) this.getBlockState().getBlock())
                .unPress(this.getBlockState(), this.world, this.pos);
        }
    }

    public void ding() {
        if (!this.world.isRemote) {
            this.blockStateTimer = PRESS_TICKS;
            this.ding = true;
            this.sendData();
            return;
        }
        this.animationOffset = this.world.rand.nextFloat() * 2 * (float) Math.PI;
        this.animation.startWithValue(1).chase(0, 0.05, LerpedFloat.Chaser.LINEAR);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        if (clientPacket && this.ding) {
            tag.setBoolean("Ding", true);
        }
        this.ding = false;
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        if (clientPacket && tag.hasKey("Ding")) {
            this.ding();
        }
    }
}
