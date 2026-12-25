/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.item;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.resources.I18n;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import zone.rong.prompt.Prompt;
import zone.rong.prompt.foundation.utility.FontHelper;

/**
 * The summary and behaviour an item's lang keys describe, shown while shift is held, and its
 * controls, shown while control is held.
 */
@SideOnly(Side.CLIENT)
public final class ItemDescription {

    private ItemDescription() {}

    public static List<String> linesFor(Item item, boolean shift, boolean ctrl) {
        List<String> lines = new ArrayList<>();
        String key = tooltipKey(item);
        if (key == null) {
            return lines;
        }
        boolean description = I18n.hasKey(key + ".summary") || I18n.hasKey(key + ".condition1");
        boolean controls = I18n.hasKey(key + ".control1");
        if (!description && !controls) {
            return lines;
        }

        if (description) {
            lines.add(holdLine("prompt.tooltip.holdForDescription", "prompt.tooltip.keyShift", shift));
        }
        if (controls) {
            lines.add(holdLine("prompt.tooltip.holdForControls", "prompt.tooltip.keyCtrl",
                ctrl && !shift));
        }

        if (shift && description) {
            lines.add("");
            if (I18n.hasKey(key + ".summary")) {
                wrap(lines, I18n.format(key + ".summary"), 0);
                if (I18n.hasKey(key + ".condition1")) {
                    lines.add("");
                }
            }
            pairs(lines, key, ".condition", ".behaviour");
        } else if (ctrl && controls) {
            lines.add("");
            pairs(lines, key, ".control", ".action");
        }
        return lines;
    }

    private static void pairs(List<String> lines, String key, String condition, String result) {
        for (int index = 1; I18n.hasKey(key + condition + index); index++) {
            lines.add(TextFormatting.GRAY + I18n.format(key + condition + index));
            wrap(lines, I18n.format(key + result + index), 1);
        }
    }

    private static void wrap(List<String> lines, String text, int indent) {
        FontHelper.Palette palette = FontHelper.Palette.STANDARD_CREATE;
        for (ITextComponent line : FontHelper.cutTextComponent(text, palette.primary(),
            palette.highlight(), indent)) {
            lines.add(line.getFormattedText());
        }
    }

    /** "Hold [Shift] for Summary", with the key lit while it is down. */
    private static String holdLine(String key, String keyName, boolean held) {
        String[] around = I18n.format(key, "\n").split("\n", 2);
        return TextFormatting.DARK_GRAY + around[0]
            + (held ? TextFormatting.WHITE : TextFormatting.GRAY) + I18n.format(keyName)
            + TextFormatting.DARK_GRAY + (around.length > 1 ? around[1] : "");
    }

    /** The key without its last part, or null for an item that is not Prompt's or has none. */
    private static @Nullable String tooltipKey(Item item) {
        ResourceLocation name = item.getRegistryName();
        if (name == null || !name.getNamespace().equals(Prompt.ID)) {
            return null;
        }
        String path = name.getPath();
        String kind = item instanceof ItemBlock ? "block." : "item.";

        // Colours and pieces of one thing share a description.
        if (path.endsWith("_toolbox")) {
            path = "toolbox";
        } else if (path.endsWith("_seat")) {
            path = "seat";
        } else if (path.endsWith("_postbox")) {
            path = "package_postbox";
        } else if (path.endsWith("_table_cloth")) {
            path = "table_cloth";
        } else if (path.endsWith("cuckoo_clock")) {
            path = "cuckoo_clock";
        } else if (path.startsWith("cardboard_") && !path.equals("cardboard_sword")) {
            path = "cardboard_armor";
            kind = "item.";
        }
        return kind + Prompt.ID + "." + path + ".tooltip";
    }
}
