/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.foundation.damageTypes;

import javax.annotation.Nullable;
import net.minecraft.entity.Entity;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSourceIndirect;

/**
 * Create's damage types. Each name is the one Create's language file has a death message under, as
 * {@code death.attack.<name>} and, for a victim somebody else had hurt, {@code .player}.
 */
public final class CreateDamageSources {

    public static final DamageSource CRUSH =
        new DamageSource("create.crush").setDamageBypassesArmor().setDifficultyScaled();

    public static final DamageSource DRILL =
        new DamageSource("create.mechanical_drill").setDamageBypassesArmor();

    public static final DamageSource SAW =
        new DamageSource("create.mechanical_saw").setDamageBypassesArmor();

    public static final DamageSource FAN_LAVA =
        new DamageSource("create.fan_lava").setDamageBypassesArmor().setFireDamage();

    private CreateDamageSources() {}

    public static DamageSource potatoCannon(Entity projectile, @Nullable Entity shooter) {
        return new EntityDamageSourceIndirect("create.potato_cannon", projectile, shooter);
    }
}
