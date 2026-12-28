/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.audio.MovingSound;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.content.kinetics.steamWhistle.WhistleBlock;

/**
 * The held note of one whistle. It fades once the whistle stops keeping it alive.
 */
@SideOnly(Side.CLIENT)
public class WhistleSoundInstance extends MovingSound {

    private final WhistleBlock.WhistleSize size;
    private int keepAlive = 2;

    public WhistleSoundInstance(WhistleBlock.WhistleSize size, BlockPos pos) {
        super((switch (size) {
            case SMALL -> AllSoundEvents.WHISTLE_HIGH;
            case MEDIUM -> AllSoundEvents.WHISTLE_MEDIUM;
            case LARGE -> AllSoundEvents.WHISTLE_LOW;
        }).getMainEvent(), SoundCategory.RECORDS);
        this.size = size;
        this.repeat = true;
        this.repeatDelay = 0;
        this.volume = 0.05F;
        this.xPosF = pos.getX() + 0.5F;
        this.yPosF = pos.getY() + 0.5F;
        this.zPosF = pos.getZ() + 0.5F;
    }

    public WhistleBlock.WhistleSize size() {
        return this.size;
    }

    public void keepAlive(float pitch) {
        this.keepAlive = 2;
        this.pitch = pitch;
    }

    public void fadeOut() {
        this.keepAlive = 0;
    }

    @Override
    public void update() {
        if (this.keepAlive > 0) {
            this.keepAlive--;
            this.volume = Math.min(1, this.volume + 0.25F);
            return;
        }
        this.volume = Math.max(0, this.volume - 0.25F);
        if (this.volume == 0) {
            this.donePlaying = true;
        }
    }
}
