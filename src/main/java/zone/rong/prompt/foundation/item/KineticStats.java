/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.item;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.api.stress.BlockStressValues;
import zone.rong.prompt.content.equipment.goggles.GogglesItem;
import zone.rong.prompt.content.kinetics.base.IRotate;
import zone.rong.prompt.content.kinetics.base.IRotate.StressImpact;
import zone.rong.prompt.content.kinetics.crank.ValveHandleBlock;
import zone.rong.prompt.content.kinetics.steamEngine.SteamEngineBlock;
import zone.rong.prompt.foundation.utility.LangBuilder;
import zone.rong.prompt.foundation.utility.PromptLang;

/** What a machine costs its network or gives it, with the figures for a player in goggles. */
@SideOnly(Side.CLIENT)
public final class KineticStats {

    private static final double MEDIUM_IMPACT = 4;
    private static final double HIGH_IMPACT = 8;
    private static final double MEDIUM_CAPACITY = 256;
    private static final double HIGH_CAPACITY = 1024;

    private record GeneratedRpm(int value, boolean mayGenerateLess) {}

    private static final Map<String, GeneratedRpm> GENERATED = Map.of(
        "creative_motor", new GeneratedRpm(256, true),
        "water_wheel", new GeneratedRpm(8, false),
        "large_water_wheel", new GeneratedRpm(4, false),
        "hand_crank", new GeneratedRpm(32, false),
        "copper_valve_handle", new GeneratedRpm(32, false),
        "steam_engine", new GeneratedRpm(64, true),
        "windmill_bearing", new GeneratedRpm(16, true));

    private KineticStats() {}

    public static List<String> linesFor(Item item, @Nullable EntityPlayer player) {
        List<String> lines = new ArrayList<>();
        if (!(item instanceof ItemBlock itemBlock) || !StressImpact.isEnabled()) {
            return lines;
        }
        Block block = itemBlock.getBlock();
        if (!(block instanceof IRotate || block instanceof SteamEngineBlock)) {
            return lines;
        }
        boolean showImpact = !(block instanceof IRotate rotating && rotating.hideStressImpact());
        if (block instanceof ValveHandleBlock) {
            block = AllBlocks.COPPER_VALVE_HANDLE.get();
        }
        boolean goggles = player != null && GogglesItem.isWearingGoggles(player);
        LangBuilder rpm = PromptLang.translate("generic.unit.rpm");

        double impact = BlockStressValues.getImpact(block);
        if (showImpact && impact > 0) {
            add(lines, PromptLang.translate("tooltip.stressImpact").style(TextFormatting.GRAY));
            StressImpact level = impact >= HIGH_IMPACT ? StressImpact.HIGH
                : impact >= MEDIUM_IMPACT ? StressImpact.MEDIUM : StressImpact.LOW;
            LangBuilder line = PromptLang.builder().add(PromptLang
                .text(TooltipHelper.makeProgressBar(3, level.ordinal() + 1))
                .style(level.getAbsoluteColor()));
            add(lines, goggles ? line.add(PromptLang.number(impact)).text("x ").add(rpm)
                : line.translate("tooltip.stressImpact." + level.name().toLowerCase(Locale.ROOT)));
        }

        double capacity = BlockStressValues.getCapacity(block);
        if (capacity > 0) {
            add(lines, PromptLang.translate("tooltip.capacityProvided").style(TextFormatting.GRAY));
            StressImpact level = capacity >= HIGH_CAPACITY ? StressImpact.HIGH
                : capacity >= MEDIUM_CAPACITY ? StressImpact.MEDIUM : StressImpact.LOW;
            // More capacity is better, so the colours run the other way.
            StressImpact colour = StressImpact.values()[StressImpact.values().length - 2 - level.ordinal()];
            LangBuilder line = PromptLang.builder().add(PromptLang
                .text(TooltipHelper.makeProgressBar(3, level.ordinal() + 1))
                .style(colour.getAbsoluteColor()));
            if (!goggles) {
                add(lines, line.translate(
                    "tooltip.capacityProvided." + level.name().toLowerCase(Locale.ROOT)));
                return lines;
            }
            add(lines, line.add(PromptLang.number(capacity)).text("x ").add(rpm));

            GeneratedRpm generated = GENERATED.get(block.getRegistryName().getPath());
            if (generated != null) {
                LangBuilder amount = PromptLang.number(capacity * generated.value())
                    .add(PromptLang.translate("generic.unit.stress"));
                add(lines, PromptLang.text(" -> ")
                    .add(generated.mayGenerateLess()
                        ? PromptLang.translate("tooltip.up_to", amount) : amount)
                    .style(TextFormatting.DARK_GRAY));
            }
        }
        return lines;
    }

    private static void add(List<String> lines, LangBuilder line) {
        lines.add(line.component().getFormattedText());
    }
}
