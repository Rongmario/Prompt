/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt;

import net.minecraft.entity.item.EntityMinecart;
import zone.rong.prompt.backport.registrate.ItemEntry;
import zone.rong.prompt.content.contraptions.glue.SuperGlueItem;
import zone.rong.prompt.content.equipment.BuildersTeaItem;
import zone.rong.prompt.content.equipment.TreeFertilizerItem;
import zone.rong.prompt.content.equipment.extendoGrip.ExtendoGripItem;
import zone.rong.prompt.content.equipment.goggles.GogglesItem;
import zone.rong.prompt.content.equipment.wrench.WrenchItem;
import zone.rong.prompt.content.contraptions.minecart.MinecartCouplingItem;
import zone.rong.prompt.content.contraptions.mounted.MinecartContraptionItem;
import zone.rong.prompt.content.kinetics.belt.item.BeltConnectorItem;
import zone.rong.prompt.content.trains.schedule.ScheduleItem;

/**
 * Every item Prompt registers that is not a block's own. Mirrors Create's {@code AllItems}.
 */
public final class AllItems {

    public static final ItemEntry<BeltConnectorItem> BELT_CONNECTOR = Prompt.REGISTRATE
        .item("belt_connector", BeltConnectorItem::new)
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<WrenchItem> WRENCH = Prompt.REGISTRATE
        .item("wrench", properties -> new WrenchItem())
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<GogglesItem> GOGGLES = Prompt.REGISTRATE
        .item("goggles", properties -> new GogglesItem())
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<ExtendoGripItem> EXTENDO_GRIP = Prompt.REGISTRATE
        .item("extendo_grip", properties -> new ExtendoGripItem())
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<TreeFertilizerItem> TREE_FERTILIZER = Prompt.REGISTRATE
        .item("tree_fertilizer", properties -> new TreeFertilizerItem())
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<BuildersTeaItem> BUILDERS_TEA = Prompt.REGISTRATE
        .item("builders_tea", properties -> new BuildersTeaItem())
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<SuperGlueItem> SUPER_GLUE = Prompt.REGISTRATE
        .item("super_glue", SuperGlueItem::new)
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<MinecartCouplingItem> MINECART_COUPLING = Prompt.REGISTRATE
        .item("minecart_coupling", MinecartCouplingItem::new)
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<ScheduleItem> SCHEDULE = Prompt.REGISTRATE
        .item("schedule", properties -> new ScheduleItem())
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<MinecartContraptionItem> MINECART_CONTRAPTION =
        minecartContraption("minecart_contraption", EntityMinecart.Type.RIDEABLE);

    public static final ItemEntry<MinecartContraptionItem> FURNACE_MINECART_CONTRAPTION =
        minecartContraption("furnace_minecart_contraption", EntityMinecart.Type.FURNACE);

    public static final ItemEntry<MinecartContraptionItem> CHEST_MINECART_CONTRAPTION =
        minecartContraption("chest_minecart_contraption", EntityMinecart.Type.CHEST);

    private AllItems() {}

    private static ItemEntry<MinecartContraptionItem> minecartContraption(String name,
                                                                          EntityMinecart.Type type) {
        return Prompt.REGISTRATE
            .item(name, properties -> new MinecartContraptionItem(type, properties))
            .onRegister(item -> item.setCreativeTab(Prompt.TAB))
            .register();
    }
}
