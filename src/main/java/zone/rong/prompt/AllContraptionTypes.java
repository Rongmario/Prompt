/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt;

import java.util.function.Supplier;

import net.minecraft.util.ResourceLocation;
import zone.rong.prompt.api.contraption.ContraptionType;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.contraptions.bearing.BearingContraption;
import zone.rong.prompt.content.contraptions.bearing.ClockworkContraption;
import zone.rong.prompt.content.contraptions.bearing.StabilizedContraption;
import zone.rong.prompt.content.contraptions.elevator.ElevatorContraption;
import zone.rong.prompt.content.contraptions.gantry.GantryContraption;
import zone.rong.prompt.content.contraptions.mounted.MountedContraption;
import zone.rong.prompt.content.contraptions.piston.PistonContraption;
import zone.rong.prompt.content.trains.entity.CarriageContraption;
import zone.rong.prompt.content.contraptions.pulley.PulleyContraption;

/**
 * Every kind of contraption Prompt can read back out of NBT. Mirrors Create's
 * {@code AllContraptionTypes}.
 */
public final class AllContraptionTypes {

    public static final ContraptionType PISTON = register("piston", PistonContraption::new);
    public static final ContraptionType PULLEY = register("pulley", PulleyContraption::new);
    public static final ContraptionType BEARING = register("bearing", BearingContraption::new);
    public static final ContraptionType STABILIZED =
        register("stabilized", StabilizedContraption::new);
    public static final ContraptionType CLOCKWORK =
        register("clockwork", ClockworkContraption::new);
    public static final ContraptionType MOUNTED = register("mounted", MountedContraption::new);
    public static final ContraptionType GANTRY = register("gantry", GantryContraption::new);
    public static final ContraptionType ELEVATOR =
        register("elevator", ElevatorContraption::new);
    public static final ContraptionType CARRIAGE =
        register("carriage", CarriageContraption::new);

    private AllContraptionTypes() {}

    private static ContraptionType register(String name, Supplier<? extends Contraption> factory) {
        return ContraptionType.register(new ResourceLocation(Prompt.ID, name), factory);
    }
}
