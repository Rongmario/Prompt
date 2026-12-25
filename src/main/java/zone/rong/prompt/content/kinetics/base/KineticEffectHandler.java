/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.base;

/**
 * The flash a component gives when its network becomes overstressed or recovers. Client only.
 */
public final class KineticEffectHandler {

    private final KineticBlockEntity blockEntity;

    private int overStressedTime;

    private float overStressedEffect;

    KineticEffectHandler(KineticBlockEntity blockEntity) {
        this.blockEntity = blockEntity;
    }

    void tick() {
        if (this.overStressedTime > 0 && --this.overStressedTime == 0) {
            this.overStressedEffect = this.blockEntity.isOverStressed() ? 1 : -1;
        }
        if (this.overStressedEffect != 0) {
            this.overStressedEffect -= this.overStressedEffect * 0.1F;
            if (Math.abs(this.overStressedEffect) < 1 / 128.0F) {
                this.overStressedEffect = 0;
            }
        }
    }

    void triggerOverStressedEffect() {
        this.overStressedTime = this.overStressedTime == 0 ? 2 : 0;
    }

    /** Fades from 1 after an overstress, and from -1 after a recovery. */
    public float getOverStressedEffect() {
        return this.overStressedEffect;
    }
}
