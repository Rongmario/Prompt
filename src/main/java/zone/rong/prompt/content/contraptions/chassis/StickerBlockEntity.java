/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.chassis;

import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * Holds the sticker's extended flag, since the block state has no room for it, and the head's
 * animation on the way in and out.
 */
public class StickerBlockEntity extends SmartBlockEntity {

    private static final String EXTENDED_KEY = "Extended";

    /** How far the head has travelled, 0 to 1. Client only, driven by {@link #extended}. */
    public final LerpedFloat piston = LerpedFloat.linear();

    private boolean extended;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    @Override
    public void initialize() {
        super.initialize();
        if (this.world != null && this.world.isRemote) {
            this.piston.startWithValue(this.extended ? 1 : 0);
        }
    }

    public boolean isExtended() {
        return this.extended;
    }

    public void setExtended(boolean extended) {
        if (this.extended == extended) {
            return;
        }
        this.extended = extended;
        this.notifyUpdate();
    }

    @Override
    public void tick() {
        super.tick();
        if (this.world != null && this.world.isRemote) {
            this.piston.tickChaser();
        }
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.extended = tag.getBoolean(EXTENDED_KEY);
        if (clientPacket) {
            this.piston.chase(this.extended ? 1 : 0, 0.4D, LerpedFloat.Chaser.LINEAR);
        }
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setBoolean(EXTENDED_KEY, this.extended);
        return super.write(tag, clientPacket);
    }

    /**
     * The head reaches a quarter of a block past the sticker.
     */
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        EnumFacing facing = this.getBlockState().getValue(StickerBlock.FACING);
        return new AxisAlignedBB(this.pos).expand(facing.getXOffset(), facing.getYOffset(),
            facing.getZOffset());
    }
}
