/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.damageTypes;

import net.minecraft.util.EntityDamageSource;
import javax.annotation.Nullable;
import net.minecraft.entity.Entity;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSourceIndirect;

/**
 * Create's damage types. Each name is the one Create's language file has a death message under, as
 * {@code death.attack.<name>} and, for a victim somebody else had hurt, {@code .player}.
 */
public final class PromptDamageSources {

    public static final DamageSource CRUSH =
        new DamageSource("prompt.crush").setDamageBypassesArmor().setDifficultyScaled();

    public static final DamageSource ROLLER =
        new DamageSource("prompt.mechanical_roller").setDamageBypassesArmor();

    public static final DamageSource DRILL =
        new DamageSource("prompt.mechanical_drill").setDamageBypassesArmor();

    public static final DamageSource SAW =
        new DamageSource("prompt.mechanical_saw").setDamageBypassesArmor();

    public static final DamageSource FAN_LAVA =
        new DamageSource("prompt.fan_lava").setDamageBypassesArmor().setFireDamage();

    public static final DamageSource FAN_FIRE =
        new DamageSource("prompt.fan_fire").setDamageBypassesArmor().setFireDamage();

    private PromptDamageSources() {}

    public static DamageSource runOver(Entity train) {
        return new EntityDamageSource("prompt.run_over", train);
    }

    public static DamageSource potatoCannon(Entity projectile, @Nullable Entity shooter) {
        return new EntityDamageSourceIndirect("prompt.potato_cannon", projectile, shooter);
    }
}
