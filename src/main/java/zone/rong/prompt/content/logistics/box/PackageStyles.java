/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.logistics.box;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import net.minecraft.item.ItemStack;

/**
 * The cardboard box sizes a package comes in.
 *
 * <p>Create also ships ten rare boxes with contributor art on a one in 7500 roll. Prompt keeps the
 * four cardboard ones. See {@code docs/divergences.md}.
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
