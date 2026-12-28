/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.steamWhistle;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.ITextComponent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jspecify.annotations.Nullable;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.backport.animation.AnimationTickHolder;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.client.SteamJetParticle;
import zone.rong.prompt.client.WhistleSoundInstance;
import zone.rong.prompt.content.equipment.goggles.IHaveGoggleInformation;
import zone.rong.prompt.content.fluids.tank.FluidTankBlockEntity;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.utility.AngleHelper;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.foundation.utility.VecHelper;

public class WhistleBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {

    /** How far the mouth has risen, from 0 to 1. */
    public final LerpedFloat animation = LerpedFloat.linear();

    private WhistleBlock.WhistleSize size = WhistleBlock.WhistleSize.MEDIUM;
    private int pitch;

    @SideOnly(Side.CLIENT)
    private WhistleSoundInstance sound;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        this.registerAwardables(behaviours, AllAdvancements.STEAM_WHISTLE);
    }

    public WhistleBlock.WhistleSize getSize() {
        return this.size;
    }

    /** Semitones below the highest note of this size. */
    public int getPitch() {
        return this.pitch;
    }

    /** Different for every size and note, for the pipe organ advancement. */
    public int getPitchId() {
        return this.pitch + 100 * this.size.ordinal();
    }

    public void cycleSize() {
        WhistleBlock.WhistleSize[] sizes = WhistleBlock.WhistleSize.values();
        this.size = sizes[(this.size.ordinal() + 1) % sizes.length];
        this.notifyUpdate();
        this.world.notifyNeighborsOfStateChange(this.pos, this.getBlockType(), false);
    }

    public void updatePitch() {
        int next = 0;
        for (var current = this.pos.up(); next <= 24; current = current.up(), next += 2) {
            var state = this.world.getBlockState(current);
            if (!(state.getBlock() instanceof WhistleExtensionBlock)) {
                break;
            }
            if (state.getValue(WhistleExtensionBlock.SHAPE) == WhistleExtensionBlock.Shape.SINGLE) {
                next++;
                break;
            }
        }
        if (this.pitch == next) {
            return;
        }
        this.pitch = next;
        this.notifyUpdate();
        FluidTankBlockEntity tank = this.getTank();
        if (tank != null) {
            tank.getBoiler().checkPipeOrganAdvancement(tank);
        }
    }

    public @Nullable FluidTankBlockEntity getTank() {
        var state = this.getBlockState();
        if (!(state.getBlock() instanceof WhistleBlock)) {
            return null;
        }
        return this.world.getTileEntity(this.pos.offset(WhistleBlock.getAttachedDirection(state)))
            instanceof FluidTankBlockEntity tank ? tank.getControllerBlockEntity() : null;
    }

    private boolean isPowered() {
        var state = this.getBlockState();
        return state.getBlock() instanceof WhistleBlock && state.getValue(WhistleBlock.POWERED);
    }

    public boolean isSounding() {
        FluidTankBlockEntity tank = this.getTank();
        return this.isPowered() && tank != null && tank.getBoiler().isActive() && tank.getBoiler().isHeated();
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.world.isRemote) {
            if (this.isPowered()) {
                this.award(AllAdvancements.STEAM_WHISTLE);
            }
            return;
        }
        boolean sounding = this.isSounding();
        this.animation.chase(sounding ? 1 : 0, sounding ? 0.5 : 0.4,
            sounding ? LerpedFloat.Chaser.EXP : LerpedFloat.Chaser.LINEAR);
        this.animation.tickChaser();
        this.tickAudio(sounding);
    }

    @SideOnly(Side.CLIENT)
    private void tickAudio(boolean sounding) {
        if (!sounding) {
            if (this.sound != null) {
                this.sound.fadeOut();
                this.sound = null;
            }
            return;
        }
        float frequency = (float) Math.pow(2, -this.pitch / 12.0);
        boolean particle = AnimationTickHolder.getTicks() % 8 == 0;
        if (this.sound == null || this.sound.isDonePlaying() || this.sound.size() != this.size) {
            Entity camera = Minecraft.getMinecraft().getRenderViewEntity();
            double distance = camera.getPositionEyes(1).distanceTo(new Vec3d(this.pos).add(0.5, 0.5, 0.5));
            float volume = (float) MathHelper.clamp((64 - distance) / 64, 0, 1);
            this.sound = new WhistleSoundInstance(this.size, this.pos);
            Minecraft.getMinecraft().getSoundHandler().playSound(this.sound);
            AllSoundEvents.WHISTLE_CHIFF.playAt(this.world, this.pos, volume * 0.175F,
                this.size == WhistleBlock.WhistleSize.SMALL ? frequency + 0.75F : frequency, false);
            particle = true;
        }
        this.sound.keepAlive(frequency);
        if (!particle) {
            return;
        }
        var state = this.getBlockState();
        EnumFacing facing = state.getValue(WhistleBlock.FACING);
        double angle = 180 + AngleHelper.horizontalAngle(facing);
        Vec3d sizeOffset = VecHelper.rotate(new Vec3d(0, -0.4, this.size.ordinal() / 16.0), angle,
            EnumFacing.Axis.Y);
        Vec3d offset = VecHelper.rotate(new Vec3d(0, 1, 0.75), angle, EnumFacing.Axis.Y);
        Vec3d at = offset.scale(0.45).add(sizeOffset).add(new Vec3d(this.pos).add(0.5, 0.5, 0.5));
        Vec3d motion = offset.subtract(new Vec3d(facing.getDirectionVec()).scale(0.75));
        SteamJetParticle.spawn(this.world, at, motion);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setInteger("Pitch", this.pitch);
        tag.setInteger("Size", this.size.ordinal());
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        WhistleBlock.WhistleSize previous = this.size;
        this.pitch = tag.getInteger("Pitch");
        this.size = tag.hasKey("Size") ? WhistleBlock.WhistleSize.values()[tag.getInteger("Size")]
            : WhistleBlock.WhistleSize.MEDIUM;
        super.read(tag, clientPacket);
        if (clientPacket && previous != this.size && this.world != null) {
            this.world.markBlockRangeForRenderUpdate(this.pos, this.pos);
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<ITextComponent> tooltip, boolean sneaking) {
        String[] notes = PromptLang.translateDirect("generic.notes").getString().split(";");
        PromptLang.translate("generic.pitch", notes[this.pitch % notes.length]).forGoggles(tooltip);
        return true;
    }
}
