/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.clock;

import java.util.List;

import net.minecraft.init.SoundEvents;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.animation.AnimationTickHolder;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * A clock that reads the world's time. A pig looks out of its doors at noon and a creeper at dusk.
 * The mysterious clock explodes instead. Where there is no day, the hands race.
 */
public class CuckooClockBlockEntity extends KineticBlockEntity {

    /** Minecraft's day starts at six in the morning. */
    private static final int DAY_START_HOUR = 6;

    public enum Animation {
        PIG, CREEPER, SURPRISE, NONE
    }

    public final LerpedFloat hourHand = LerpedFloat.angular();
    public final LerpedFloat minuteHand = LerpedFloat.angular();
    public final LerpedFloat animationProgress = LerpedFloat.linear();

    public Animation animationType = Animation.NONE;

    private boolean sendAnimationUpdate;

    private int hours;

    private int minutes;

    public int getHours() {
        return this.hours;
    }

    public int getMinutes() {
        return this.minutes;
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        this.registerAwardables(behaviours, AllAdvancements.CUCKOO_CLOCK);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getSpeed() == 0) {
            return;
        }
        boolean natural = this.world.provider.isSurfaceWorld();
        int dayTime = (int) (this.world.getWorldTime() * (natural ? 1 : 24) % 24000L);
        this.hours = (dayTime / 1000 + DAY_START_HOUR) % 24;
        this.minutes = dayTime % 1000 * 60 / 1000;

        if (this.world.isRemote) {
            this.moveHands();
            if (natural && this.animationType != Animation.NONE) {
                this.playAnimation();
            } else {
                this.playTicking(natural ? 32 : 6);
            }
            return;
        }
        if (!natural) {
            return;
        }
        if (this.animationType == Animation.NONE) {
            if (this.hours == 12 && this.minutes < 5) {
                this.startAnimation(Animation.PIG);
            } else if (this.hours == 18 && this.minutes > 31 && this.minutes < 36) {
                this.startAnimation(Animation.CREEPER);
            }
            return;
        }
        float value = this.animationProgress.getValue();
        this.animationProgress.setValue(value + 1);
        if (value > 100) {
            this.animationType = Animation.NONE;
        }
        if (this.animationType == Animation.SURPRISE && this.animationProgress.getValue() == 50) {
            this.world.destroyBlock(this.pos, false);
            this.world.createExplosion(null, this.pos.getX() + 0.5D, this.pos.getY() + 0.5D,
                this.pos.getZ() + 0.5D, 3, true);
        }
    }

    public void startAnimation(Animation animation) {
        this.animationType = this.getBlockState().getBlock() == AllBlocks.MYSTERIOUS_CUCKOO_CLOCK.get()
            ? Animation.SURPRISE : animation;
        this.animationProgress.startWithValue(0);
        this.sendAnimationUpdate = true;
        this.sendData();
        if (animation == Animation.CREEPER) {
            this.awardIfNear(AllAdvancements.CUCKOO_CLOCK, 32);
        }
    }

    private void moveHands() {
        this.hourHand.chase(360 / 12 * (this.hours % 12), 0.2F, LerpedFloat.Chaser.EXP).tickChaser();
        this.minuteHand.chase(360 / 60 * this.minutes, 0.2F, LerpedFloat.Chaser.EXP).tickChaser();
    }

    private void playTicking(int period) {
        int ticks = AnimationTickHolder.getTicks();
        if (ticks % period == 0) {
            this.play(SoundEvents.BLOCK_NOTE_HAT, 1 / 16.0F, 2.0F);
        } else if (ticks % (period / 2) == 0) {
            this.play(SoundEvents.BLOCK_NOTE_HAT, 1 / 16.0F, 1.5F);
        }
    }

    private void playAnimation() {
        boolean surprise = this.animationType == Animation.SURPRISE;
        float value = this.animationProgress.getValue();
        this.animationProgress.setValue(value + 1);
        if (value > 100) {
            this.animationType = Animation.NONE;
        }

        if (value == 1) {
            this.play(SoundEvents.BLOCK_NOTE_CHIME, 2.0F, 0.5F);
        }
        if (value == 21) {
            this.play(SoundEvents.BLOCK_NOTE_CHIME, 2.0F, 0.793701F);
        }
        if (surprise && value > 30) {
            this.world.spawnParticle(EnumParticleTypes.SMOKE_LARGE, this.pos.getX() + this.world.rand.nextFloat(),
                this.pos.getY() + this.world.rand.nextFloat(), this.pos.getZ() + this.world.rand.nextFloat(), 0, 0, 0);
        }
        if (surprise && value == 40) {
            this.play(SoundEvents.ENTITY_TNT_PRIMED, 1.0F, 1.0F);
        }

        int step = surprise ? 3 : 15;
        for (int phase = 30; phase <= 60; phase += step) {
            if (value == phase - step / 3) {
                this.play(SoundEvents.BLOCK_CHEST_OPEN, 1 / 16.0F, 2.0F);
            }
            if (value == phase) {
                if (this.animationType == Animation.PIG) {
                    this.play(SoundEvents.ENTITY_PIG_AMBIENT, 1 / 4.0F, 1.0F);
                } else {
                    this.play(SoundEvents.ENTITY_CREEPER_HURT, 1 / 4.0F, 3.0F);
                }
            }
            if (value == phase + step / 3) {
                this.play(SoundEvents.BLOCK_CHEST_CLOSE, 1 / 16.0F, 2.0F);
            }
        }
    }

    private void play(SoundEvent sound, float volume, float pitch) {
        this.world.playSound(this.pos.getX() + 0.5D, this.pos.getY() + 0.5D, this.pos.getZ() + 0.5D, sound,
            SoundCategory.BLOCKS, volume, pitch, false);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setInteger("Hours", this.hours);
        tag.setInteger("Minutes", this.minutes);
        if (clientPacket && this.sendAnimationUpdate) {
            tag.setString("Animation", this.animationType.name());
            this.sendAnimationUpdate = false;
        }
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.hours = tag.getInteger("Hours");
        this.minutes = tag.getInteger("Minutes");
        if (clientPacket && tag.hasKey("Animation")) {
            this.animationType = Animation.valueOf(tag.getString("Animation"));
            this.animationProgress.startWithValue(0);
        }
    }
}
