/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.entity.Entity;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.backport.animation.AnimationTickHolder;
import zone.rong.prompt.infrastructure.config.ClientConfig;

/**
 * The hum of the machines around the camera. Sources of one kind and pitch share a single sound,
 * placed at their middle and louder the more of them there are.
 */
public final class SoundScapes {

    private static final int MAX_SOURCE_DISTANCE = 16;
    private static final int UPDATE_INTERVAL = 5;
    private static final int SOUND_VOLUME_ARG_MAX = 15;

    public enum AmbienceGroup {
        KINETIC, COG, CRUSHING, MILLING
    }

    private record Key(AmbienceGroup group, int pitchGroup) {}

    private static final Map<Key, Set<BlockPos>> SOURCES = new HashMap<>();
    private static final Map<Key, SoundScape> ACTIVE = new HashMap<>();

    private SoundScapes() {}

    public static void play(AmbienceGroup group, BlockPos pos, float pitch) {
        Entity camera = Minecraft.getMinecraft().getRenderViewEntity();
        if (!ClientConfig.ENABLE_AMBIENT_SOUNDS || camera == null
            || camera.getDistanceSqToCenter(pos) > MAX_SOURCE_DISTANCE * MAX_SOURCE_DISTANCE) {
            return;
        }
        int pitchGroup = pitch < 0.7F ? 0 : pitch < 0.9F ? 1 : pitch < 1.1F ? 2 : pitch < 1.3F ? 3 : 4;
        Key key = new Key(group, pitchGroup);
        SOURCES.computeIfAbsent(key, k -> new HashSet<>()).add(pos);
        ACTIVE.computeIfAbsent(key, k -> new SoundScape(k, pitch));
    }

    static void tick() {
        ACTIVE.values().forEach(SoundScape::tick);
        if (AnimationTickHolder.getTicks() % UPDATE_INTERVAL != 0) {
            return;
        }
        ACTIVE.entrySet().removeIf(entry -> {
            boolean silent = !ClientConfig.ENABLE_AMBIENT_SOUNDS
                || SOURCES.getOrDefault(entry.getKey(), Set.of()).isEmpty();
            if (silent) {
                entry.getValue().remove();
            }
            return silent;
        });
        SOURCES.values().forEach(Set::clear);
    }

    static void invalidateAll() {
        SOURCES.clear();
        ACTIVE.values().forEach(SoundScape::remove);
        ACTIVE.clear();
    }

    private static final class SoundScape {

        private final Key key;
        private final List<Continuous> continuous = new ArrayList<>();
        private final List<Repeating> repeating = new ArrayList<>();
        private Vec3d middle = Vec3d.ZERO;
        private float volume;

        private SoundScape(Key key, float pitch) {
            this.key = key;
            this.locate();
            switch (key.group()) {
                case KINETIC -> this.continuous(SoundEvents.ENTITY_MINECART_INSIDE, pitch, 0.25F);
                case COG -> this.continuous(AllSoundEvents.COGS.getMainEvent(), pitch, 1.5F);
                case CRUSHING, MILLING -> {
                    this.repeating.add(new Repeating(AllSoundEvents.CRUSHING_1.getMainEvent(),
                        pitch * 0.75F, 1.545F, 1));
                    this.repeating.add(new Repeating(AllSoundEvents.CRUSHING_2.getMainEvent(),
                        pitch * 0.75F, 0.425F, 2));
                    if (key.group() == AmbienceGroup.CRUSHING) {
                        this.repeating.add(new Repeating(AllSoundEvents.CRUSHING_3.getMainEvent(),
                            pitch * 1.75F, 2, 2));
                    }
                }
            }
        }

        private void continuous(SoundEvent sound, float pitch, float relativeVolume) {
            Continuous hum = new Continuous(sound, this, pitch, relativeVolume);
            this.continuous.add(hum);
            Minecraft.getMinecraft().getSoundHandler().playSound(hum);
        }

        /** Finds the middle of the sources, and how loud they are together from the camera. */
        private void locate() {
            Set<BlockPos> sources = SOURCES.getOrDefault(this.key, Set.of());
            Entity camera = Minecraft.getMinecraft().getRenderViewEntity();
            if (sources.isEmpty() || camera == null) {
                return;
            }
            Vec3d sum = Vec3d.ZERO;
            for (BlockPos source : sources) {
                sum = sum.add(source.getX() + 0.5D, source.getY() + 0.5D, source.getZ() + 0.5D);
            }
            this.middle = sum.scale(1.0D / sources.size());
            double nearness = 2 - 2 * camera.getPositionVector().distanceTo(this.middle) / MAX_SOURCE_DISTANCE;
            float crowd = Math.max(sources.size() / (SOUND_VOLUME_ARG_MAX * 10.0F), 0.025F);
            this.volume = (float) Math.max(0, Math.min(crowd, ClientConfig.AMBIENT_VOLUME_CAP) * nearness);
        }

        private void tick() {
            // Sources are counted over an interval and read at the end of it.
            if (AnimationTickHolder.getTicks() % UPDATE_INTERVAL == 0) {
                this.locate();
            }
            for (Repeating sound : this.repeating) {
                if (AnimationTickHolder.getTicks() % sound.delay() == 0) {
                    Minecraft.getMinecraft().world.playSound(this.middle.x, this.middle.y, this.middle.z,
                        sound.event(), SoundCategory.AMBIENT, this.volume * sound.relativeVolume(),
                        sound.pitch(), true);
                }
            }
        }

        private void remove() {
            this.continuous.forEach(Continuous::stop);
        }
    }

    private record Repeating(SoundEvent event, float pitch, float relativeVolume, int delay) {}

    private static final class Continuous extends MovingSound {

        private final SoundScape scape;
        private final float relativeVolume;

        private Continuous(SoundEvent event, SoundScape scape, float pitch, float relativeVolume) {
            super(event, SoundCategory.AMBIENT);
            this.scape = scape;
            this.relativeVolume = relativeVolume;
            this.pitch = pitch;
            this.repeat = true;
            this.repeatDelay = 0;
            this.update();
        }

        @Override
        public void update() {
            this.volume = this.scape.volume * this.relativeVolume;
            this.xPosF = (float) this.scape.middle.x;
            this.yPosF = (float) this.scape.middle.y;
            this.zPosF = (float) this.scape.middle.z;
        }

        private void stop() {
            this.donePlaying = true;
        }
    }
}
