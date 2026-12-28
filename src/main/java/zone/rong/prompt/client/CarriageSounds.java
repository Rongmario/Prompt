/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.entity.Entity;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jspecify.annotations.Nullable;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.content.trains.entity.ArrivalSoundQueue;
import zone.rong.prompt.content.trains.entity.CarriageContraption;
import zone.rong.prompt.content.trains.entity.CarriageContraptionEntity;

/**
 * The rumble, wheels, steam and horn of one train. The loaded carriage nearest the front keeps the
 * sounds and places them on whichever carriage is closest to the listener.
 */
@SideOnly(Side.CLIENT)
public class CarriageSounds {

    /** Ticks of horn left, by train. */
    private static final Map<UUID, Integer> HONKS = new HashMap<>();

    private final CarriageContraptionEntity entity;

    private final LerpedFloat distanceFactor = LerpedFloat.linear();
    private final LerpedFloat speedFactor = LerpedFloat.linear();
    private final LerpedFloat approachFactor = LerpedFloat.linear();
    private final LerpedFloat seatCrossfade = LerpedFloat.linear();

    private @Nullable Loop rumble;
    private @Nullable Loop wheels;
    private @Nullable Loop wheelsInside;
    private @Nullable Loop horn;

    private @Nullable Vec3d lastPosition;
    private boolean arrived = true;
    private float steamToRelease;
    private int tick;

    public CarriageSounds(CarriageContraptionEntity entity) {
        this.entity = entity;
    }

    public static void honk(UUID train, boolean honk) {
        int left = HONKS.getOrDefault(train, 0);
        if (honk) {
            HONKS.put(train, left == 0 ? 20 : 13);
        } else if (left > 0) {
            HONKS.put(train, left > 5 ? 6 : 0);
        }
    }

    public void tick() {
        Entity camera = Minecraft.getMinecraft().getRenderViewEntity();
        UUID train = this.entity.trainId;
        if (camera == null || train == null) {
            return;
        }
        List<CarriageContraptionEntity> carriages = carriagesOf(this.entity.world, train);
        if (carriages.isEmpty() || carriages.getFirst() != this.entity) {
            this.stop();
            return;
        }
        this.tick++;

        World world = this.entity.world;
        Vec3d eye = camera.getPositionEyes(1);
        Vec3d location = nearest(this.entity.getEntityBoundingBox(), eye);
        for (CarriageContraptionEntity carriage : carriages) {
            Vec3d other = nearest(carriage.getEntityBoundingBox(), eye);
            if (other.squareDistanceTo(eye) < location.squareDistanceTo(eye)) {
                location = other;
            }
        }
        float distance = (float) location.distanceTo(eye);

        Vec3d position = this.entity.getPositionVector();
        Vec3d motion = this.lastPosition == null ? Vec3d.ZERO : position.subtract(this.lastPosition);
        this.lastPosition = position;
        Vec3d relative = motion.subtract(camera.posX - camera.prevPosX, camera.posY - camera.prevPosY,
            camera.posZ - camera.prevPosZ);

        double speed = motion.length();
        if (this.arrived && speed > 0.01) {
            this.arrived = false;
            this.steamToRelease /= 2;
        }
        this.steamToRelease = (float) Math.min(this.steamToRelease + Math.min(0.5, speed / 10), 10);

        double approach = location.subtract(eye).normalize().dotProduct(relative.normalize());
        this.speedFactor.chase(speed, 0.25, LerpedFloat.Chaser.exp(0.05));
        this.distanceFactor.chase(MathHelper.clampedLerp(100, 0, (distance - 3) / 64.0), 0.25,
            LerpedFloat.Chaser.exp(50));
        this.approachFactor.chase(MathHelper.clampedLerp(50, 200, 0.5 * (approach + 1)), 0.25,
            LerpedFloat.Chaser.exp(10));
        this.seatCrossfade.chase(camera.getRidingEntity() instanceof CarriageContraptionEntity ? 1 : 0, 0.1,
            LerpedFloat.Chaser.EXP);
        this.speedFactor.tickChaser();
        this.distanceFactor.tickChaser();
        this.approachFactor.tickChaser();
        this.seatCrossfade.tickChaser();

        float volume = Math.min(Math.min(this.speedFactor.getValue(), this.distanceFactor.getValue() / 100),
            this.approachFactor.getValue() / 300 + 0.0125F);
        float inside = this.seatCrossfade.getValue();
        BlockPos at = new BlockPos(location);

        float steam = volume * (1 - inside * 0.35F) * 0.75F;
        if ((3 + this.tick) % 4 == 0) {
            AllSoundEvents.STEAM.playAt(world, at, steam * ((this.tick + 7) % 8 == 0 ? 0.75F : 0.45F), 1.17F, false);
        }
        if (this.tick % 16 == 0) {
            AllSoundEvents.STEAM.playAt(world, at, steam * 1.5F, 0.8F, false);
        }
        if (!this.arrived && this.speedFactor.getValue() < 0.002F && this.steamToRelease > 1) {
            this.arrived = true;
            float release = this.steamToRelease / 10;
            world.playSound(location.x, location.y, location.z, SoundEvents.BLOCK_LAVA_EXTINGUISH,
                SoundCategory.NEUTRAL, 0.25F * release, 0.78F, false);
            world.playSound(location.x, location.y, location.z, SoundEvents.BLOCK_WOODEN_TRAPDOOR_CLOSE,
                SoundCategory.NEUTRAL, 0.2F * release, 1.5F, false);
            AllSoundEvents.STEAM.playAt(world, at, 0.75F * release, 0.5F, false);
        }

        float pitch = MathHelper.clamp(this.speedFactor.getValue() * 2 + 0.25F, 0.75F, 1.95F)
            - this.entity.getEntityId() * 10 % 13 / 36F;
        volume = Math.min(volume, this.distanceFactor.getValue() / 1000);
        float wheelVolume = Math.min(volume, Math.max((this.speedFactor.getValue() - 0.25F) / 4 + 0.01F, 0));

        this.rumble = this.keep(this.rumble, AllSoundEvents.TRAIN.getMainEvent(), 128);
        this.wheels = this.keep(this.wheels, AllSoundEvents.TRAIN2.getMainEvent(), 128);
        this.wheelsInside = this.keep(this.wheelsInside, AllSoundEvents.TRAIN3.getMainEvent(), 16);
        this.rumble.set(location, distance, (1 - inside * 0.65F) * volume / 2, pitch * 1.5F);
        this.wheels.set(location, distance, wheelVolume * (1 - inside) * 1.5F, 1);
        this.wheelsInside.set(location, distance, wheelVolume * inside, 1);

        this.tickHorn(train, carriages, location, distance);
    }

    private void tickHorn(UUID train, List<CarriageContraptionEntity> carriages, Vec3d location, float distance) {
        int left = HONKS.getOrDefault(train, 0) - 1;
        ArrivalSoundQueue.Whistle whistle = left < 0 ? null : firstWhistle(carriages);
        if (whistle == null) {
            HONKS.remove(train);
            if (this.horn != null) {
                this.horn.stop();
                this.horn = null;
            }
            return;
        }
        HONKS.put(train, left);
        float pitch = (float) Math.pow(2, whistle.semitones() / 12.0);
        if (left == 5 || left == 19) {
            (whistle.low() ? AllSoundEvents.WHISTLE_TRAIN_MANUAL_LOW_END : AllSoundEvents.WHISTLE_TRAIN_MANUAL_END)
                .playAt(this.entity.world, new BlockPos(location), left == 5 ? 1 : 0.5F, pitch, false);
        }
        this.horn = this.keep(this.horn, (whistle.low() ? AllSoundEvents.WHISTLE_TRAIN_MANUAL_LOW
            : AllSoundEvents.WHISTLE_TRAIN_MANUAL).getMainEvent(), 64);
        float fadeOut = MathHelper.clamp((3 - left) / 3F, 0, 1);
        float fadeIn = MathHelper.clamp((left - 17) / 3F, 0, 1);
        this.horn.set(location, distance, 1 - fadeOut - fadeIn, pitch);
    }

    /** The loaded carriages of a train, front first. */
    public static List<CarriageContraptionEntity> carriagesOf(World world, UUID train) {
        List<CarriageContraptionEntity> carriages = new ArrayList<>();
        for (Entity other : world.loadedEntityList) {
            if (other instanceof CarriageContraptionEntity carriage && !carriage.isDead
                && train.equals(carriage.trainId)) {
                carriages.add(carriage);
            }
        }
        carriages.sort(Comparator.comparingInt(carriage -> carriage.carriageIndex));
        return carriages;
    }

    /** The whistle that sounds this train's horn, which is the frontmost one. */
    public static ArrivalSoundQueue.@Nullable Whistle firstWhistle(List<CarriageContraptionEntity> carriages) {
        for (CarriageContraptionEntity carriage : carriages) {
            if (carriage.getContraption() instanceof CarriageContraption contraption) {
                ArrivalSoundQueue.Whistle whistle = contraption.soundQueue.firstWhistle(contraption.getBlocks());
                if (whistle != null) {
                    return whistle;
                }
            }
        }
        return null;
    }

    private static Vec3d nearest(AxisAlignedBB box, Vec3d point) {
        return new Vec3d(MathHelper.clamp(point.x, box.minX, box.maxX),
            MathHelper.clamp(point.y, box.minY, box.maxY),
            MathHelper.clamp(point.z, box.minZ, box.maxZ));
    }

    private Loop keep(@Nullable Loop loop, SoundEvent sound, float range) {
        if (loop != null && !loop.isDonePlaying()) {
            return loop;
        }
        Loop started = new Loop(this.entity, sound, range);
        Minecraft.getMinecraft().getSoundHandler().playSound(started);
        return started;
    }

    public void stop() {
        for (Loop loop : new Loop[] {this.rumble, this.wheels, this.wheelsInside, this.horn}) {
            if (loop != null) {
                loop.stop();
            }
        }
        this.rumble = this.wheels = this.wheelsInside = this.horn = null;
        this.lastPosition = null;
    }

    /** A loop that fades over its own range, since 1.12 gives every sound sixteen blocks. */
    private static final class Loop extends MovingSound {

        private final Entity owner;
        private final float range;

        private Loop(Entity owner, SoundEvent sound, float range) {
            super(sound, SoundCategory.NEUTRAL);
            this.owner = owner;
            this.range = range;
            this.repeat = true;
            this.repeatDelay = 0;
            // A sound that starts silent is never played.
            this.volume = 0.0001F;
            this.attenuationType = ISound.AttenuationType.NONE;
            this.xPosF = (float) owner.posX;
            this.yPosF = (float) owner.posY;
            this.zPosF = (float) owner.posZ;
        }

        private void set(Vec3d location, float distance, float volume, float pitch) {
            this.xPosF = (float) location.x;
            this.yPosF = (float) location.y;
            this.zPosF = (float) location.z;
            this.volume = volume * Math.max(0, 1 - distance / this.range);
            this.pitch = pitch;
        }

        private void stop() {
            this.donePlaying = true;
        }

        @Override
        public void update() {
            if (this.owner.isDead || !this.owner.isAddedToWorld()
                || this.owner.world != Minecraft.getMinecraft().world) {
                this.donePlaying = true;
            }
        }
    }
}
