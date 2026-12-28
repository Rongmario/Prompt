/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.base;

import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.foundation.utility.VecHelper;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * The flash and puffs a component gives when its network overstresses or recovers, on the client,
 * and the ring of sparks that shows which way it turns, started on the server.
 */
public final class KineticEffectHandler {

    private final KineticBlockEntity blockEntity;

    private int overStressedTime;

    private float overStressedEffect;

    private int particleCountdown;

    KineticEffectHandler(KineticBlockEntity blockEntity) {
        this.blockEntity = blockEntity;
    }

    void tick() {
        if (!this.blockEntity.getWorld().isRemote) {
            if (this.particleCountdown > 0 && --this.particleCountdown == 0 && this.blockEntity.getSpeed() != 0) {
                PromptNetwork.sendToClientsTracking(this.blockEntity.getWorld(), this.blockEntity.getPos(),
                    new RotationIndicatorPacket(this.blockEntity.getPos()));
            }
            return;
        }

        if (this.overStressedTime > 0 && --this.overStressedTime == 0) {
            if (this.blockEntity.isOverStressed()) {
                this.overStressedEffect = 1;
                this.puff(EnumParticleTypes.SMOKE_NORMAL, 0.2F, 5);
            } else {
                this.overStressedEffect = -1;
                this.puff(EnumParticleTypes.CLOUD, 0.075F, 2);
            }
        }
        if (this.overStressedEffect != 0) {
            this.overStressedEffect -= this.overStressedEffect * 0.1F;
            if (Math.abs(this.overStressedEffect) < 1 / 128.0F) {
                this.overStressedEffect = 0;
            }
        }
    }

    private void puff(EnumParticleTypes type, float maxMotion, int amount) {
        World world = this.blockEntity.getWorld();
        Vec3d center = VecHelper.getCenterOf(this.blockEntity.getPos());
        for (int i = 0; i < amount; i++) {
            Vec3d motion = VecHelper.offsetRandomly(Vec3d.ZERO, world.rand, maxMotion);
            world.spawnParticle(type, center.x, center.y, center.z, motion.x, motion.y, motion.z);
        }
    }

    /** Two ticks later, so the new speed has reached the clients first. */
    void queueRotationIndicators() {
        this.particleCountdown = 2;
    }

    void triggerOverStressedEffect() {
        this.overStressedTime = this.overStressedTime == 0 ? 2 : 0;
    }

    /** Fades from 1 after an overstress, and from -1 after a recovery. */
    public float getOverStressedEffect() {
        return this.overStressedEffect;
    }
}
