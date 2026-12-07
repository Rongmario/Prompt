/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt;

import java.util.function.Supplier;

import net.minecraft.util.ResourceLocation;
import zone.rong.prompt.api.contraption.ContraptionType;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.contraptions.bearing.BearingContraption;
import zone.rong.prompt.content.contraptions.piston.PistonContraption;
import zone.rong.prompt.content.contraptions.pulley.PulleyContraption;

/**
 * Every kind of contraption Prompt can read back out of NBT. Mirrors Create's
 * {@code AllContraptionTypes}.
 */
public final class AllContraptionTypes {

    public static final ContraptionType PISTON = register("piston", PistonContraption::new);
    public static final ContraptionType PULLEY = register("pulley", PulleyContraption::new);
    public static final ContraptionType BEARING = register("bearing", BearingContraption::new);

    private AllContraptionTypes() {}

    private static ContraptionType register(String name, Supplier<? extends Contraption> factory) {
        return ContraptionType.register(new ResourceLocation(Prompt.NAMESPACE, name), factory);
    }
}
