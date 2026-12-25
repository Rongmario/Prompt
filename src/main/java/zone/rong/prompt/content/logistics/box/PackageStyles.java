/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.box;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import net.minecraft.item.ItemStack;

/**
 * The cardboard box sizes a package comes in, and the rare boxes with contributor art.
 *
 * <p>Create rolls a rare box one time in 7500. Prompt registers them but never rolls one. See
 * {@code docs/divergences.md}.
 */
public final class PackageStyles {

    public record PackageStyle(String type, int width, int height, float riggingOffset) {

        public String getItemName() {
            return this.type + "_package_" + this.width + "x" + this.height;
        }

        public String getModelName() {
            return this.type + "_" + this.width + "x" + this.height;
        }

        public String getRiggingModelName() {
            return "rigging_" + this.width + "x" + this.height;
        }
    }

    public static final List<PackageStyle> STYLES = Arrays.asList(
        new PackageStyle("cardboard", 12, 12, 23.0F),
        new PackageStyle("cardboard", 10, 12, 22.0F),
        new PackageStyle("cardboard", 10, 8, 18.0F),
        new PackageStyle("cardboard", 12, 10, 21.0F));

    /** The names on Create's rare boxes. Each uses the twelve by ten shape. */
    public static final List<String> RARE_NAMES = Arrays.asList("creeper", "darcy", "evan", "jinx",
        "kryppers", "simi", "starlotte", "thunder", "up", "vector");

    public static final PackageStyle RARE_STYLE = new PackageStyle("cardboard", 12, 10, 21.0F);

    public static final List<PackageItem> ALL_BOXES = new ArrayList<>();

    private static final Random STYLE_PICKER = new Random();

    private PackageStyles() {}

    public static ItemStack getRandomBox() {
        return new ItemStack(ALL_BOXES.get(STYLE_PICKER.nextInt(ALL_BOXES.size())));
    }

    public static ItemStack getDefaultBox() {
        return new ItemStack(ALL_BOXES.get(0));
    }
}
