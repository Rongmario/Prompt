/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt;

import zone.rong.prompt.content.schematics.SchematicItem;
import zone.rong.prompt.content.legacy.ShadowSteelItem;
import zone.rong.prompt.content.legacy.RefinedRadianceItem;
import zone.rong.prompt.content.logistics.tableCloth.ShoppingListItem;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemFood;
import java.util.ArrayList;
import java.util.List;
import zone.rong.prompt.backport.item.BaseItem;
import zone.rong.prompt.content.fluids.bucket.FluidBucketItem;
import zone.rong.prompt.backport.registrate.ItemEntry;
import zone.rong.prompt.content.logistics.box.PackageItem;
import zone.rong.prompt.content.logistics.box.PackageStyles;
import zone.rong.prompt.content.logistics.box.PackageStyles.PackageStyle;
import zone.rong.prompt.content.contraptions.glue.SuperGlueItem;
import zone.rong.prompt.content.equipment.BuildersTeaItem;
import zone.rong.prompt.content.equipment.TreeFertilizerItem;
import zone.rong.prompt.content.equipment.extendoGrip.ExtendoGripItem;
import zone.rong.prompt.content.redstone.link.controller.LinkedControllerItem;
import zone.rong.prompt.content.equipment.goggles.GogglesItem;
import zone.rong.prompt.content.equipment.armor.AllArmorMaterials;
import zone.rong.prompt.content.kinetics.gearbox.VerticalGearboxItem;
import zone.rong.prompt.content.legacy.ChromaticCompoundItem;
import zone.rong.prompt.content.logistics.filter.FilterItem;
import zone.rong.prompt.content.materials.ExperienceNuggetItem;
import zone.rong.prompt.content.processing.recipe.SequencedAssemblyItem;
import net.minecraft.inventory.EntityEquipmentSlot;
import zone.rong.prompt.content.equipment.armor.CardboardArmorItem;
import zone.rong.prompt.content.processing.burner.EmptyBlazeBurnerItem;
import zone.rong.prompt.content.equipment.blueprint.BlueprintItem;
import zone.rong.prompt.content.equipment.tool.CardboardSwordItem;
import zone.rong.prompt.content.equipment.zapper.terrainzapper.WorldshaperItem;
import zone.rong.prompt.content.equipment.armor.BacktankItem;
import zone.rong.prompt.content.equipment.armor.DivingBootsItem;
import zone.rong.prompt.content.equipment.armor.DivingHelmetItem;
import zone.rong.prompt.content.equipment.potatoCannon.PotatoCannonItem;
import zone.rong.prompt.content.equipment.sandPaper.SandPaperItem;
import zone.rong.prompt.content.equipment.symmetryWand.SymmetryWandItem;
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

    /** One item per cardboard size, all sharing the package behaviour. */
    public static final List<ItemEntry<PackageItem>> PACKAGES = registerPackages();

    private static List<ItemEntry<PackageItem>> registerPackages() {
        List<ItemEntry<PackageItem>> entries = new ArrayList<>();
        for (PackageStyle style : PackageStyles.STYLES) {
            entries.add(Prompt.REGISTRATE
                .item(style.getItemName(), properties -> new PackageItem(style))
                .onRegister(item -> item.setCreativeTab(Prompt.TAB))
                .register());
        }
        for (String name : PackageStyles.RARE_NAMES) {
            entries.add(Prompt.REGISTRATE
                .item("rare_" + name + "_package",
                    properties -> new PackageItem(PackageStyles.RARE_STYLE, true))
                .onRegister(item -> item.setCreativeTab(Prompt.TAB))
                .register());
        }
        return entries;
    }

    public static final ItemEntry<LinkedControllerItem> LINKED_CONTROLLER = Prompt.REGISTRATE
        .item("linked_controller", properties -> new LinkedControllerItem())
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


    public static final ItemEntry<SandPaperItem> SAND_PAPER = Prompt.REGISTRATE
        .item("sand_paper", properties -> new SandPaperItem())
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<SandPaperItem> RED_SAND_PAPER = Prompt.REGISTRATE
        .item("red_sand_paper", properties -> new SandPaperItem())
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<PotatoCannonItem> POTATO_CANNON = Prompt.REGISTRATE
        .item("potato_cannon", properties -> new PotatoCannonItem())
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<BacktankItem> COPPER_BACKTANK = Prompt.REGISTRATE
        .item("copper_backtank", properties -> new BacktankItem(AllArmorMaterials.COPPER, false))
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<BacktankItem> NETHERITE_BACKTANK = Prompt.REGISTRATE
        .item("netherite_backtank", properties -> new BacktankItem(AllArmorMaterials.NETHERITE, true))
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<DivingHelmetItem> COPPER_DIVING_HELMET = Prompt.REGISTRATE
        .item("copper_diving_helmet",
            properties -> new DivingHelmetItem(AllArmorMaterials.COPPER, false))
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<DivingHelmetItem> NETHERITE_DIVING_HELMET = Prompt.REGISTRATE
        .item("netherite_diving_helmet",
            properties -> new DivingHelmetItem(AllArmorMaterials.NETHERITE, true))
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<DivingBootsItem> COPPER_DIVING_BOOTS = Prompt.REGISTRATE
        .item("copper_diving_boots", properties -> new DivingBootsItem(AllArmorMaterials.COPPER))
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<DivingBootsItem> NETHERITE_DIVING_BOOTS = Prompt.REGISTRATE
        .item("netherite_diving_boots",
            properties -> new DivingBootsItem(AllArmorMaterials.NETHERITE))
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<SymmetryWandItem> WAND_OF_SYMMETRY = Prompt.REGISTRATE
        .item("wand_of_symmetry", properties -> new SymmetryWandItem())
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<BlueprintItem> CRAFTING_BLUEPRINT = Prompt.REGISTRATE
        .item("crafting_blueprint", properties -> new BlueprintItem())
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<CardboardArmorItem> CARDBOARD_HELMET =
        cardboard("cardboard_helmet", EntityEquipmentSlot.HEAD);

    public static final ItemEntry<CardboardArmorItem> CARDBOARD_CHESTPLATE =
        cardboard("cardboard_chestplate", EntityEquipmentSlot.CHEST);

    public static final ItemEntry<CardboardArmorItem> CARDBOARD_LEGGINGS =
        cardboard("cardboard_leggings", EntityEquipmentSlot.LEGS);

    public static final ItemEntry<CardboardArmorItem> CARDBOARD_BOOTS =
        cardboard("cardboard_boots", EntityEquipmentSlot.FEET);

    public static final ItemEntry<CardboardSwordItem> CARDBOARD_SWORD = Prompt.REGISTRATE
        .item("cardboard_sword", properties -> new CardboardSwordItem())
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<WorldshaperItem> WORLDSHAPER = Prompt.REGISTRATE
        .item("handheld_worldshaper", properties -> new WorldshaperItem())
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<ExperienceNuggetItem> EXPERIENCE_NUGGET = Prompt.REGISTRATE
        .item("experience_nugget", properties -> new ExperienceNuggetItem())
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<ChromaticCompoundItem> CHROMATIC_COMPOUND = Prompt.REGISTRATE
        .item("chromatic_compound", properties -> new ChromaticCompoundItem())
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<VerticalGearboxItem> VERTICAL_GEARBOX = Prompt.REGISTRATE
        .item("vertical_gearbox", properties -> new VerticalGearboxItem())
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<FilterItem> FILTER = Prompt.REGISTRATE
        .item("filter", properties -> new FilterItem(FilterItem.Kind.LIST))
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<FilterItem> ATTRIBUTE_FILTER = Prompt.REGISTRATE
        .item("attribute_filter", properties -> new FilterItem(FilterItem.Kind.ATTRIBUTE))
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<FilterItem> PACKAGE_FILTER = Prompt.REGISTRATE
        .item("package_filter", properties -> new FilterItem(FilterItem.Kind.PACKAGE))
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    // Create's plain ingredients. They carry no behaviour, only a name and a model.

    public static final ItemEntry<Item> CHAIN = ingredient("chain");

    public static final ItemEntry<Item> ANDESITE_ALLOY = ingredient("andesite_alloy");

    public static final ItemEntry<Item> BRASS_HAND = ingredient("brass_hand");

    public static final ItemEntry<Item> BRASS_INGOT = ingredient("brass_ingot");

    public static final ItemEntry<Item> BRASS_NUGGET = ingredient("brass_nugget");

    public static final ItemEntry<Item> BRASS_SHEET = ingredient("brass_sheet");

    public static final ItemEntry<Item> CARDBOARD = ingredient("cardboard");

    public static final ItemEntry<Item> CINDER_FLOUR = ingredient("cinder_flour");

    public static final ItemEntry<Item> COPPER_INGOT = ingredient("copper_ingot");

    public static final ItemEntry<Item> COPPER_NUGGET = ingredient("copper_nugget");

    public static final ItemEntry<Item> COPPER_SHEET = ingredient("copper_sheet");

    public static final ItemEntry<Item> CRAFTER_SLOT_COVER = ingredient("crafter_slot_cover");

    public static final ItemEntry<Item> DOUGH = ingredient("dough");

    public static final ItemEntry<Item> ELECTRON_TUBE = ingredient("electron_tube");

    public static final ItemEntry<Item> GOLDEN_SHEET = ingredient("golden_sheet");

    public static final ItemEntry<SequencedAssemblyItem> INCOMPLETE_PRECISION_MECHANISM =
        assembly("incomplete_precision_mechanism");

    public static final ItemEntry<SequencedAssemblyItem> INCOMPLETE_TRACK = assembly("incomplete_track");

    public static final ItemEntry<Item> IRON_SHEET = ingredient("iron_sheet");

    public static final ItemEntry<Item> POLISHED_ROSE_QUARTZ = ingredient("polished_rose_quartz");

    public static final ItemEntry<Item> POWDERED_OBSIDIAN = ingredient("powdered_obsidian");

    public static final ItemEntry<Item> PRECISION_MECHANISM = ingredient("precision_mechanism");

    public static final ItemEntry<Item> PROPELLER = ingredient("propeller");

    public static final ItemEntry<Item> PULP = ingredient("pulp");

    public static final ItemEntry<Item> RAW_COPPER = ingredient("raw_copper");

    public static final ItemEntry<Item> RAW_ZINC = ingredient("raw_zinc");

    public static final ItemEntry<RefinedRadianceItem> REFINED_RADIANCE = Prompt.REGISTRATE
        .item("refined_radiance", properties -> new RefinedRadianceItem())
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<Item> ROSE_QUARTZ = ingredient("rose_quartz");

    public static final ItemEntry<ShadowSteelItem> SHADOW_STEEL = Prompt.REGISTRATE
        .item("shadow_steel", properties -> new ShadowSteelItem())
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<Item> STURDY_SHEET = ingredient("sturdy_sheet");

    public static final ItemEntry<SequencedAssemblyItem> UNPROCESSED_OBSIDIAN_SHEET =
        assembly("unprocessed_obsidian_sheet");

    public static final ItemEntry<Item> WHEAT_FLOUR = ingredient("wheat_flour");
    public static final ItemEntry<Item> HONEYCOMB = ingredient("honeycomb");

    public static final ItemEntry<Item> WHISK = ingredient("whisk");

    public static final ItemEntry<Item> ZINC_INGOT = ingredient("zinc_ingot");

    public static final ItemEntry<Item> ZINC_NUGGET = ingredient("zinc_nugget");

    public static final ItemEntry<Item> BLAZE_CAKE_BASE = ingredient("blaze_cake_base");

    public static final ItemEntry<Item> BLAZE_CAKE = ingredient("blaze_cake");

    public static final ItemEntry<Item> CREATIVE_BLAZE_CAKE = ingredient("creative_blaze_cake");

    public static final ItemEntry<FluidBucketItem> HONEY_BUCKET = Prompt.REGISTRATE
        .item("honey_bucket", properties -> new FluidBucketItem(AllFluids.HONEY))
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<FluidBucketItem> CHOCOLATE_BUCKET = Prompt.REGISTRATE
        .item("chocolate_bucket", properties -> new FluidBucketItem(AllFluids.CHOCOLATE))
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<SchematicItem> SCHEMATIC = Prompt.REGISTRATE
        .item("schematic", properties -> new SchematicItem())
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<Item> SCHEMATIC_AND_QUILL = Prompt.REGISTRATE
        .item("schematic_and_quill", properties -> new Item().setMaxStackSize(1))
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<ShoppingListItem> SHOPPING_LIST = Prompt.REGISTRATE
        .item("shopping_list", properties -> new ShoppingListItem())
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    /** The burner you carry before a blaze moves in. Placing it leaves an unlit burner. */
    public static final ItemEntry<EmptyBlazeBurnerItem> EMPTY_BLAZE_BURNER = Prompt.REGISTRATE
        .item("empty_blaze_burner", properties -> new EmptyBlazeBurnerItem())
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<ItemBlock> COPPER_BACKTANK_PLACEABLE = Prompt.REGISTRATE
        .item("copper_backtank_placeable",
            properties -> new ItemBlock(AllBlocks.COPPER_BACKTANK.get()))
        .register();

    public static final ItemEntry<ItemBlock> NETHERITE_BACKTANK_PLACEABLE = Prompt.REGISTRATE
        .item("netherite_backtank_placeable",
            properties -> new ItemBlock(AllBlocks.NETHERITE_BACKTANK.get()))
        .register();

    public static final ItemEntry<Item> EMPTY_SCHEMATIC = ingredient("empty_schematic");

    public static final ItemEntry<Item> TRANSMITTER = ingredient("transmitter");

    public static final ItemEntry<Item> CRUSHED_ALUMINUM = ingredient("crushed_raw_aluminum");

    public static final ItemEntry<Item> CRUSHED_COPPER = ingredient("crushed_raw_copper");

    public static final ItemEntry<Item> CRUSHED_GOLD = ingredient("crushed_raw_gold");

    public static final ItemEntry<Item> CRUSHED_IRON = ingredient("crushed_raw_iron");

    public static final ItemEntry<Item> CRUSHED_LEAD = ingredient("crushed_raw_lead");

    public static final ItemEntry<Item> CRUSHED_NICKEL = ingredient("crushed_raw_nickel");

    public static final ItemEntry<Item> CRUSHED_OSMIUM = ingredient("crushed_raw_osmium");

    public static final ItemEntry<Item> CRUSHED_PLATINUM = ingredient("crushed_raw_platinum");

    public static final ItemEntry<Item> CRUSHED_QUICKSILVER = ingredient("crushed_raw_quicksilver");

    public static final ItemEntry<Item> CRUSHED_SILVER = ingredient("crushed_raw_silver");

    public static final ItemEntry<Item> CRUSHED_TIN = ingredient("crushed_raw_tin");

    public static final ItemEntry<Item> CRUSHED_URANIUM = ingredient("crushed_raw_uranium");

    public static final ItemEntry<Item> CRUSHED_ZINC = ingredient("crushed_raw_zinc");

    public static final ItemEntry<ItemFood> BAR_OF_CHOCOLATE = food("bar_of_chocolate", 6, 0.3F);

    public static final ItemEntry<ItemFood> SWEET_ROLL = food("sweet_roll", 6, 0.8F);

    public static final ItemEntry<ItemFood> CHOCOLATE_GLAZED_BERRIES = food("chocolate_glazed_berries", 7, 0.8F);

    public static final ItemEntry<ItemFood> HONEYED_APPLE = food("honeyed_apple", 8, 0.8F);
    private AllItems() {}

    private static ItemEntry<CardboardArmorItem> cardboard(String name,
                                                           EntityEquipmentSlot slot) {
        return Prompt.REGISTRATE
            .item(name, properties -> new CardboardArmorItem(slot))
            .onRegister(item -> item.setCreativeTab(Prompt.TAB))
            .register();
    }

    private static ItemEntry<Item> ingredient(String name) {
        return Prompt.REGISTRATE
            .item(name, properties -> new Item())
            .onRegister(item -> item.setCreativeTab(Prompt.TAB))
            .register();
    }

    /** Left out of the creative tab, as in Create. */
    private static ItemEntry<SequencedAssemblyItem> assembly(String name) {
        return Prompt.REGISTRATE.item(name, properties -> new SequencedAssemblyItem()).register();
    }

    private static ItemEntry<ItemFood> food(String name, int nutrition, float saturation) {
        return Prompt.REGISTRATE
            .item(name, properties -> new ItemFood(nutrition, saturation, false))
            .onRegister(item -> item.setCreativeTab(Prompt.TAB))
            .register();
    }

    private static ItemEntry<MinecartContraptionItem> minecartContraption(String name,
                                                                          EntityMinecart.Type type) {
        return Prompt.REGISTRATE
            .item(name, properties -> new MinecartContraptionItem(type, properties))
            .onRegister(item -> item.setCreativeTab(Prompt.TAB))
            .register();
    }
}
