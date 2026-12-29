/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.item.EnumDyeColor;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.backport.render.SpriteShift;
import zone.rong.prompt.foundation.utility.DyeNames;

/**
 * Scrolling surfaces, mirroring Create's own {@code AllSpriteShifts}. The offset belt shares the
 * plain belt's scroll frames, which is Create's own choice.
 */
@SideOnly(Side.CLIENT)
public final class AllSpriteShifts {

    /** Every scroll sheet here stacks two copies of its still texture. */
    private static final int FRAMES = 2;

    public static final SpriteShift BELT = shift("belt", "belt_scroll");
    public static final SpriteShift BELT_OFFSET = shift("belt_offset", "belt_scroll");
    public static final SpriteShift BELT_DIAGONAL = shift("belt_diagonal", "belt_diagonal_scroll");

    public static final Map<EnumDyeColor, SpriteShift> DYED_BELTS = dyed("belt", "scroll");
    public static final Map<EnumDyeColor, SpriteShift> DYED_OFFSET_BELTS = dyed("belt_offset", "scroll");
    public static final Map<EnumDyeColor, SpriteShift> DYED_DIAGONAL_BELTS =
        dyed("belt_diagonal", "diagonal_scroll");

    public static final SpriteShift ROPE_PULLEY_COIL =
        shift("rope_pulley_coil", "rope_pulley_coil_scroll");
    public static final SpriteShift HOSE_PULLEY_COIL =
        shift("hose_pulley_coil", "hose_pulley_coil_scroll");
    public static final SpriteShift ELEVATOR_COIL =
        shift("elevator_pulley_coil", "elevator_pulley_coil_scroll");
    public static final SpriteShift ELEVATOR_BELT =
        shift("elevator_pulley_belt", "elevator_pulley_belt_scroll");

    public static final SpriteShift BOGEY_BELT = shift("bogey/belt", "bogey/belt_scroll");

    public static final SpriteShift BURNER_FLAME = flame("blaze_burner_flame_scroll");
    public static final SpriteShift SUPER_BURNER_FLAME = flame("blaze_burner_flame_superheated_scroll");

    private AllSpriteShifts() {}

    public static void invalidateAll() {
        BELT.invalidate();
        BELT_OFFSET.invalidate();
        BELT_DIAGONAL.invalidate();
        BOGEY_BELT.invalidate();
        DYED_BELTS.values().forEach(SpriteShift::invalidate);
        DYED_OFFSET_BELTS.values().forEach(SpriteShift::invalidate);
        DYED_DIAGONAL_BELTS.values().forEach(SpriteShift::invalidate);
        ROPE_PULLEY_COIL.invalidate();
        HOSE_PULLEY_COIL.invalidate();
        ELEVATOR_COIL.invalidate();
        ELEVATOR_BELT.invalidate();
        BURNER_FLAME.invalidate();
        SUPER_BURNER_FLAME.invalidate();
    }

    private static SpriteShift shift(String original, String target) {
        return SpriteShift.of(block(original), block(target), FRAMES);
    }

    private static Map<EnumDyeColor, SpriteShift> dyed(String original, String target) {
        Map<EnumDyeColor, SpriteShift> shifts = new EnumMap<>(EnumDyeColor.class);
        for (EnumDyeColor color : EnumDyeColor.values()) {
            shifts.put(color, shift(original, "belt/" + DyeNames.of(color) + "_" + target));
        }
        return shifts;
    }

    private static SpriteShift flame(String target) {
        return SpriteShift.of(block("blaze_burner_flame"), block(target), 2);
    }

    private static ResourceLocation block(String name) {
        return new ResourceLocation(Prompt.ID, "block/" + name);
    }
}
