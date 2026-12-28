/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.entity.Entity;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.MathHelper;

/** The rush of air heard while a fan is pushing the camera along, fading in and out. */
public final class AirCurrentSounds {

    private static Rush rush;
    private static boolean pushed;

    private AirCurrentSounds() {}

    public static void push(Entity entity) {
        if (entity != Minecraft.getMinecraft().getRenderViewEntity()) {
            return;
        }
        pushed = true;
        double speed = Math.sqrt(entity.motionX * entity.motionX + entity.motionY * entity.motionY
            + entity.motionZ * entity.motionZ);
        if (rush == null || rush.isDonePlaying()) {
            rush = new Rush();
            Minecraft.getMinecraft().getSoundHandler().playSound(rush);
        }
        rush.blow((float) MathHelper.clamp(speed * 0.5D, 0.5D, 2.0D));
    }

    static void tick() {
        if (!pushed && rush != null) {
            rush.fade();
        }
        pushed = false;
    }

    private static final class Rush extends MovingSound {

        private Rush() {
            super(SoundEvents.ITEM_ELYTRA_FLYING, SoundCategory.BLOCKS);
            this.volume = 0.01F;
            this.repeat = true;
            this.repeatDelay = 0;
            this.attenuationType = AttenuationType.NONE;
        }

        private void blow(float pitch) {
            this.pitch = pitch;
            this.volume = Math.min(0.5F, this.volume + 0.05F);
        }

        private void fade() {
            this.volume = Math.max(0, this.volume - 0.05F);
            this.donePlaying = this.volume == 0;
        }

        @Override
        public void update() {
            Entity camera = Minecraft.getMinecraft().getRenderViewEntity();
            if (camera != null) {
                this.xPosF = (float) camera.posX;
                this.yPosF = (float) camera.posY;
                this.zPosF = (float) camera.posZ;
            }
        }
    }
}
