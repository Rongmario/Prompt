/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.asset;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.cleanroommc.assetmover.api.AssetMoverAPI;
import com.cleanroommc.assetmover.api.AssetRequest;
import com.cleanroommc.assetmover.api.MoveAssetEvent;

import net.minecraft.item.EnumDyeColor;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import zone.rong.prompt.foundation.utility.DyeNames;

/**
 * Pulls Create's assets from Create's own published jar on first launch.
 *
 * <p>Create's assets are All Rights Reserved, so Prompt ships none of them. The source is the jar
 * on Create's Maven rather than a CurseForge file, because the coordinate is stable and the
 * checksum is published.
 *
 * <p>Paths keep Create's namespace, and {@link FetchedAssetPack} serves them under Prompt's. The manifest grows with each content stage rather than listing all 5016 files up front, so an
 * unported block never drags its textures along. Regenerate candidates with
 * {@code tools/asset-manifest.sh}.
 */
public final class PromptAssets {

    public static final String MAVEN = "https://maven.createmod.net";

    public static final String COORDINATE = "com.simibubi.create:create-1.21.1:6.0.11-319";

    public static final String SHA256 = "448747263bd2c4916344916ac73d6ab015e4d9212982b51141471f67ccf5301e";

    private static final List<String> VERBATIM = new ArrayList<>();

    private static final String[] DYE_NAMES = { "white", "orange", "magenta", "light_blue",
        "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown",
        "green", "red", "black" };
    private static final String[] CLOTH_NAMES = { "white", "orange", "magenta", "light_blue",
        "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown",
        "green", "red", "black", "andesite", "brass", "copper" };
    /** Create's translations into the languages 1.12.2 offers. */
    private static final String[] LANGUAGES = { "af_za", "ar_sa", "be_by", "bg_bg", "ca_es",
        "cs_cz", "cy_gb", "da_dk", "de_de", "el_gr", "en_gb", "en_pt", "en_ud", "en_us", "eo_uy",
        "es_cl", "es_es", "es_mx", "et_ee", "eu_es", "fa_ir", "fi_fi", "fr_ca", "fr_fr", "he_il",
        "hr_hr", "hu_hu", "hy_am", "id_id", "is_is", "it_it", "ja_jp", "ko_kr", "lol_us", "lt_lt",
        "nl_nl", "no_no", "pl_pl", "pt_br", "pt_pt", "ro_ro", "ru_ru", "sv_se", "th_th", "tr_tr",
        "uk_ua", "vi_vn", "zh_cn", "zh_tw" };
    private static final Map<String, String> RENAMED = new LinkedHashMap<>();
    private static final Map<String, List<String>> VANILLA = new LinkedHashMap<>();

    static {
        relays();
        track();
        bogeys();
        trackPoints();
        transmission();
        encasing();
        chainDrive();
        belts();
        waterWheel();
        sails();
        cranks();
        press();
        millstone();
        basin();
        mixer();
        saw();
        drill();
        deployer();
        fan();
        crushingWheel();
        harvester();
        roller();
        speedController();
        sequencedGearshift();
        chassis();
        sticker();
        superGlue();
        equipment();
        pistons();
        pulleys();
        bearings();
        gantry();
        minecartAssembly();
        contacts();
        minecartItems();
        partials();
        toolbox();
        packagePorts();
        redstoneRequester();
        factoryGauge();
        tableCloths();
        mechanicalCrafter();
        mechanicalArm();
        displayBoard();
        fluids();
        blazeBurner();
        gauges();
        palettes();
        stonePalettes();
        windowsAndRoofing();
        seats();
        metalwork();
        girdersAndPlacards();
        fluidExtras();
        steamPower();
        copycatsAndClocks();
        controlsAndConveyor();
        schematicsAndCardboard();
        schematicItems();
        fluidTextures();
        materials();
        clipboard();
        vaultAndCrate();
        funnels();
        chutesAndHatch();
        tunnels();
        ejector();
        redstone();
        packages();
        backtanks();
        bells();
        ingredients();
        languages();
        guiTextures();
        specialTextures();
        particleTextures();
        sounds();
    }

    private PromptAssets() {}

    /**
     * Subscribed to the concrete client event, not to {@link MoveAssetEvent} itself. Forge refuses
     * to register a listener for an abstract event class. Only the client needs these, since they
     * are models and textures.
     */
    @SubscribeEvent
    public static void onMoveAssets(MoveAssetEvent.Client event) {
        AssetMoverAPI assetMover = event.getAssetMover();
        source(assetMover).move(VERBATIM);
        // A second request, because moving and renaming the same file in one request would collide
        // on the source path. The jar is downloaded once either way.
        RENAMED.forEach((from, to) -> source(assetMover).moveAs(from, to));
        VANILLA.forEach((version, paths) -> assetMover.fromJava(version).move(paths));
    }

    private static AssetRequest source(AssetMoverAPI assetMover) {
        return assetMover.fromMaven(MAVEN, COORDINATE).verify("SHA-256", SHA256);
    }

    /**
     * A block model, placed twice.
     *
     * <p>1.12.2 reads a blockstate variant's {@code model} as relative to {@code models/block/},
     * so Create's {@code "create:block/shaft"} resolves to {@code models/block/block/shaft.json}.
     * A model's own {@code parent} is relative to {@code models/}, so the same name also has to
     * exist at {@code models/block/shaft.json}, which is where the item model points. Copying it
     * to both is the price of using Create's blockstate files unchanged.
     */
    private static void blockModel(String name) {
        String path = "assets/create/models/block/" + name + ".json";
        VERBATIM.add(path);
        RENAMED.put(path, "assets/create/models/block/block/" + name + ".json");
    }

    /**
     * An OBJ with the material file it names, which is read from the same folder. Both are placed
     * twice, because a blockstate variant asked for on behalf of an item resolves under
     * {@code models/item/} rather than {@code models/block/}.
     */
    private static void obj(String name) {
        for (String extension : new String[] { ".obj", ".mtl" }) {
            String path = "assets/create/models/block/" + name + extension;
            VERBATIM.add(path);
            RENAMED.put(path, "assets/create/models/item/block/" + name + extension);
        }
    }

    private static void itemModel(String name) {
        VERBATIM.add("assets/create/models/item/" + name + ".json");
    }

    private static void blockState(String name) {
        VERBATIM.add("assets/create/blockstates/" + name + ".json");
    }

    /** An animated texture needs its .mcmeta beside it or the atlas rejects the tall strip. */
    private static void animatedBlockTexture(String name) {
        blockTexture(name);
        VERBATIM.add("assets/create/textures/block/" + name + ".png.mcmeta");
    }

    private static void itemTexture(String name) {
        VERBATIM.add("assets/create/textures/item/" + name + ".png");
    }

    private static void blockTexture(String name) {
        VERBATIM.add("assets/create/textures/block/" + name + ".png");
    }

    private static void waterWheel() {
        blockModel("water_wheel/block");
        blockModel("water_wheel/wheel");
        blockModel("water_wheel/textures");
        blockModel("large_wheels");

        // The wheel itself is an OBJ, loaded by path rather than through the model registry, so it
        // and its material file go in verbatim.
        obj("water_wheel/water_wheel");
        obj("water_wheel/water_wheel_item");
        blockModel("water_wheel/item");
        itemModel("water_wheel");

        blockTexture("gearbox");
        blockTexture("waterwheel_metal");
        VERBATIM.add("assets/create/textures/block/funnel/andesite_funnel_frame.png");

        blockModel("large_water_wheel/block");
        blockModel("large_water_wheel/block_extension");
        blockModel("large_water_wheel/textures");
        obj("large_water_wheel/waterwheel_large");
        VERBATIM.add("assets/create/models/block/large_water_wheel/waterwheel_large_extension.obj");
        blockModel("large_water_wheel/item");
        itemModel("large_water_wheel");

        vanillaTexture("1.21.1", "block/oak_log");
        vanillaTexture("1.21.1", "block/oak_log_top");
        vanillaTexture("1.21.1", "block/oak_planks");
        vanillaTexture("1.21.1", "block/spruce_log");
        vanillaTexture("1.21.1", "block/spruce_planks");
    }

    private static void cranks() {
        blockModel("hand_crank/block");
        blockModel("hand_crank/handle");
        blockModel("hand_crank/item");
        itemModel("hand_crank");
        blockTexture("andesite_casing_short");
        blockTexture("smooth_dark_log_top");

        // The valve handle is one OBJ for every colour, so only its texture changes.
        obj("valve_handle/valve_handle");
        blockModel("valve_handle");
        blockModel("copper_valve_handle");
        itemModel("copper_valve_handle");
        blockTexture("valve_handle/valve_handle_copper");
        for (EnumDyeColor color : EnumDyeColor.values()) {
            blockTexture("valve_handle/valve_handle_" + DyeNames.of(color));
            blockModel(DyeNames.of(color) + "_valve_handle");
            itemModel(DyeNames.of(color) + "_valve_handle");
        }
    }

    /**
     * The blockstate is Prompt's own: Create generates it at build time, so the jar has none.
     */
    private static void press() {
        blockModel("mechanical_press/block");
        blockModel("mechanical_press/head");
        blockModel("mechanical_press/item");
        itemModel("mechanical_press");
        blockTexture("mechanical_press_side");
        blockTexture("mechanical_press_top");
        blockTexture("mechanical_press_bottom");
        blockTexture("mechanical_press_head");
        blockTexture("mechanical_press_pole");
        blockTexture("gearbox_top");
    }

    private static void basin() {
        blockModel("basin/block");
        blockModel("basin/block_directional");
        itemModel("basin");
        blockTexture("basin");
        blockTexture("basin_canal");
        blockTexture("industrial_iron_block");
    }

    private static void mixer() {
        blockModel("mechanical_mixer/block");
        blockModel("mechanical_mixer/head");
        blockModel("mechanical_mixer/pole");
        blockModel("mechanical_mixer/item");
        blockModel("cogwheel_shaftless");
        itemModel("mechanical_mixer");
        blockTexture("mixer_base_side");
        blockTexture("mixer_head");
        vanillaTexture("1.21.1", "block/stripped_spruce_log_top");
    }

    private static void saw() {
        blockModel("mechanical_saw/horizontal");
        blockModel("mechanical_saw/vertical");
        blockModel("mechanical_saw/item");
        for (String blade : new String[] { "horizontal", "vertical" }) {
            for (String state : new String[] { "active", "inactive", "reversed" }) {
                blockModel("mechanical_saw/blade_" + blade + "_" + state);
            }
        }
        itemModel("mechanical_saw");
        blockTexture("mechanical_saw_top");
        blockTexture("mechanical_saw_top_no_slot");
        blockTexture("static_saw");
        vanillaTexture("1.21.1", "block/stonecutter_saw");
        VANILLA.get("1.21.1").add("assets/minecraft/textures/block/stonecutter_saw.png.mcmeta");
    }

    private static void drill() {
        // The parent this model and several other machines name.
        VERBATIM.add("assets/create/models/block/block.json");
        blockModel("mechanical_drill/block");
        blockModel("mechanical_drill/head");
        blockModel("mechanical_drill/item");
        itemModel("mechanical_drill");
        blockTexture("mechanical_drill_top");
        blockTexture("andesite_casing_very_short");
        vanillaTexture("1.21.1", "block/anvil");
        vanillaTexture("1.21.1", "block/polished_andesite");
    }

    private static void deployer() {
        blockModel("deployer/horizontal");
        blockModel("deployer/vertical");
        blockModel("deployer/pole");
        blockModel("deployer/hand_pointing");
        blockModel("deployer/hand_punching");
        blockModel("deployer/hand_holding");
        blockModel("deployer/item");
        itemModel("deployer");
        blockTexture("deployer");
        blockTexture("andesite_casing_piston");
        blockTexture("piston_bottom");
        blockTexture("piston_inner");
    }

    private static void fan() {
        blockModel("encased_fan/block");
        blockModel("encased_fan/propeller");
        blockModel("encased_fan/item");
        blockModel("shaft_half");
        itemModel("encased_fan");
        blockTexture("fan_casing");
        blockTexture("fan_side");
        blockTexture("fan_blades");
        blockTexture("funnel/andesite_funnel_frame");
    }

    private static void millstone() {
        blockModel("millstone/block");
        blockModel("millstone/inner");
        blockModel("millstone/item");
        itemModel("millstone");
        blockTexture("millstone");
        blockTexture("palettes/stone_types/cap/andesite_cut_cap");
    }

    /**
     * The wheel is an OBJ Create wraps for NeoForge's loader, so only the OBJ and its materials
     * are fetched and the blockstate Prompt ships names the OBJ directly.
     */
    private static void crushingWheel() {
        obj("crushing_wheel/crushing_wheel");
        blockModel("crushing_wheel/textures");
        blockModel("crushing_wheel/item");
        itemModel("crushing_wheel");
        blockTexture("crushing_wheel_plates");
        blockTexture("crushing_wheel_insert");
        blockTexture("palettes/stone_types/cut/andesite_cut");
        vanillaTexture("1.21.1", "block/spruce_log_top");
    }

    private static void harvester() {
        blockModel("mechanical_harvester/block");
        blockModel("mechanical_harvester/blade");
        blockModel("mechanical_harvester/item");
        itemModel("mechanical_harvester");
        blockTexture("harvester");
    }

    private static void roller() {
        blockModel("mechanical_roller/block");
        blockModel("mechanical_roller/frame");
        blockModel("mechanical_roller/item");
        itemModel("mechanical_roller");

        // The wheel is an OBJ, loaded by path, so it and its material file go in verbatim.
        obj("mechanical_roller/wheel");
        obj("mechanical_roller/item");

        blockTexture("roller_casing");
        blockTexture("roller_metal");
        blockTexture("roller_wheel");
        blockTexture("andesite_casing");
    }

    private static void speedController() {
        blockModel("rotation_speed_controller/block");
        blockModel("rotation_speed_controller/bracket");
        blockModel("rotation_speed_controller/item");
        itemModel("rotation_speed_controller");
        blockTexture("rotation_speed_controller");
        blockTexture("rotation_speed_controller_top");
        blockTexture("rotation_speed_controller_bracket");
        blockTexture("brass_block");
        blockTexture("brass_casing");
        blockTexture("brass_gearbox");
        blockTexture("funnel/brass_funnel_neutral");
    }

    private static void sequencedGearshift() {
        blockModel("sequenced_gearshift/idle");
        blockModel("sequenced_gearshift/item");
        for (int step = 1; step <= 5; step++) {
            blockModel("sequenced_gearshift/seq_" + step);
            blockTexture("sequenced_gearshift_" + step);
        }
        itemModel("sequenced_gearshift");
        blockTexture("sequenced_gearshift");
        blockTexture("brass_gearbox");
    }

    private static void sails() {
        blockModel("white_sail");
        blockModel("sail_frame");
        blockState("white_sail");
        blockState("sail_frame");
        itemModel("white_sail");
        itemModel("sail_frame");
        blockTexture("sail/frame");
        blockTexture("sail/canvas_white");

        for (EnumDyeColor color : EnumDyeColor.values()) {
            if (color == EnumDyeColor.WHITE) {
                continue;
            }
            String name = DyeNames.of(color);
            blockModel(name + "_sail");
            blockState(name + "_sail");
            blockTexture("sail/canvas_" + name);
        }
    }

    /**
     * The radial chassis draws its four sides as separate multipart models, so each side model and
     * each of their sticky twins is fetched.
     */
    private static void chassis() {
        for (String kind : new String[] { "linear_chassis", "secondary_linear_chassis" }) {
            blockState(kind);
            blockModel(kind);
            blockModel(kind + "_top");
            blockModel(kind + "_bottom");
            blockModel(kind + "_top_bottom");
            itemModel(kind);
        }
        blockModel("radial_chassis/base");
        for (String axis : new String[] { "x", "y", "z" }) {
            blockModel("radial_chassis/side_" + axis);
            blockModel("radial_chassis_side_" + axis);
            blockModel("radial_chassis_side_" + axis + "_sticky");
        }
        blockState("radial_chassis");
        itemModel("radial_chassis");

        blockTexture("linear_chassis_end");
        blockTexture("linear_chassis_end_sticky");
        blockTexture("linear_chassis_side");
        blockTexture("secondary_linear_chassis_side");
        for (String chassis : new String[] {"linear_chassis_end", "linear_chassis_end_sticky",
            "linear_chassis_side", "secondary_linear_chassis_side"}) {
            blockTexture(chassis + "_connected");
        }
        blockTexture("radial_chassis_end");
        blockTexture("radial_chassis_side");
        blockTexture("radial_chassis_side_sticky");
    }

    private static void equipment() {
        itemModel("wrench");
        itemModel("wrench/item");
        itemModel("wrench/gear");
        VERBATIM.add("assets/create/textures/item/wrench.png");

        itemModel("goggles");
        VERBATIM.add("assets/create/textures/item/goggles.png");

        itemModel("extendo_grip");
        for (String part : new String[] {
            "item", "cog", "thin_short", "thin_long", "wide_short", "wide_long" }) {
            itemModel("extendo_grip/" + part);
        }
        vanillaTexture("1.21.1", "block/stripped_dark_oak_log");
        VERBATIM.add("assets/create/textures/item/extendo_grip.png");

        itemModel("tree_fertilizer");
        VERBATIM.add("assets/create/textures/item/tree_fertilizer.png");

        itemModel("builders_tea");
        VERBATIM.add("assets/create/textures/item/builders_tea.png");
    }

private static void pistons() {
        blockState("mechanical_piston");
        blockState("sticky_mechanical_piston");
        blockState("mechanical_piston_head");
        blockState("piston_extension_pole");
        blockModel("mechanical_piston/extended/block");
        blockModel("mechanical_piston/extended/block_rotated");
        blockModel("mechanical_piston/moving/block");
        blockModel("mechanical_piston/moving/block_rotated");
        blockModel("mechanical_piston/normal/block");
        blockModel("mechanical_piston/normal/block_rotated");
        blockModel("mechanical_piston/normal/head");
        blockModel("mechanical_piston/normal/item");
        blockModel("mechanical_piston/sticky/block");
        blockModel("mechanical_piston/sticky/block_rotated");
        blockModel("mechanical_piston/sticky/head");
        blockModel("mechanical_piston/sticky/item");
        blockModel("piston_extension_pole");
        itemModel("mechanical_piston");
        itemModel("piston_extension_pole");
        itemModel("sticky_mechanical_piston");
        blockTexture("pole_end");
        vanillaTexture("1.21.1", "block/piston_top");
        vanillaTexture("1.21.1", "block/piston_top_sticky");
    }

    private static void pulleys() {
        blockState("rope_pulley");
        blockState("elevator_pulley");
        blockModel("elevator_pulley/block");
        blockModel("elevator_pulley/item");
        blockModel("rope_pulley/block");
        blockModel("rope_pulley/item");
        blockModel("rope_pulley/pulley_magnet");
        blockModel("rope_pulley/rope");
        itemModel("elevator_pulley");
        itemModel("rope_pulley");
        blockTexture("chute_large");
        blockTexture("elevator_pulley");
        blockTexture("elevator_pulley_coil");
        blockTexture("elevator_pulley_coil_scroll");
        blockTexture("elevator_pulley_belt");
        blockTexture("elevator_pulley_belt_scroll");
        for (String part : new String[] {"rope_coil", "pulley_magnet", "rope", "rope_half"}) {
            blockModel("elevator_pulley/" + part);
        }
        blockTexture("pulley_magnet");
        blockTexture("pulley_rope");
        blockTexture("rope_pulley");
        blockTexture("rope_pulley_coil");
        blockTexture("rope_pulley_coil_scroll");
    }

    private static void bearings() {
        blockState("mechanical_bearing");
        blockState("windmill_bearing");
        blockState("clockwork_bearing");
        blockModel("bearing/block");
        blockModel("bearing/item");
        blockModel("clockwork_bearing");
        blockModel("mechanical_bearing");
        blockModel("windmill_bearing");
        itemModel("clockwork_bearing");
        itemModel("mechanical_bearing");
        itemModel("windmill_bearing");
        blockTexture("bearing_top");
        blockTexture("clockwork_bearing_side");
        blockTexture("mechanical_bearing_side");
        blockTexture("windmill_bearing_side");
    }

    private static void gantry() {
        blockState("gantry_shaft");
        blockState("gantry_carriage");
        blockModel("gantry_carriage/horizontal");
        blockModel("gantry_carriage/item");
        blockModel("gantry_carriage/vertical");
        blockModel("gantry_carriage/wheels");
        blockModel("gantry_shaft/block_end");
        blockModel("gantry_shaft/block_middle");
        blockModel("gantry_shaft/block_single");
        blockModel("gantry_shaft/block_start");
        blockModel("gantry_shaft_end_flipped");
        blockModel("gantry_shaft_end_powered");
        blockModel("gantry_shaft_end_powered_flipped");
        blockModel("gantry_shaft_middle_flipped");
        blockModel("gantry_shaft_middle_powered");
        blockModel("gantry_shaft_middle_powered_flipped");
        blockModel("gantry_shaft_single_flipped");
        blockModel("gantry_shaft_single_powered");
        blockModel("gantry_shaft_single_powered_flipped");
        blockModel("gantry_shaft_start_flipped");
        blockModel("gantry_shaft_start_powered");
        blockModel("gantry_shaft_start_powered_flipped");
        itemModel("gantry_carriage");
        itemModel("gantry_shaft");
        blockTexture("gantry_shaft");
        blockTexture("gantry_shaft_flipped");
        blockTexture("gantry_shaft_powered");
        blockTexture("gantry_shaft_powered_flipped");
        blockTexture("pinion");
        blockTexture("pinion_bottom");
    }

    private static void minecartAssembly() {
        blockModel("cart_assembler/block");
        blockModel("cart_assembler/block_activator_rail");
        blockModel("cart_assembler/block_activator_rail_powered");
        blockModel("cart_assembler/block_controller_rail");
        blockModel("cart_assembler/block_controller_rail_powered");
        blockModel("cart_assembler/block_detector_rail");
        blockModel("cart_assembler/block_detector_rail_powered");
        blockModel("cart_assembler/block_powered_rail");
        blockModel("cart_assembler/block_powered_rail_powered");
        blockModel("cart_assembler/block_regular");
        blockModel("cart_assembler/block_regular_powered");
        blockModel("cart_assembler/item");
        blockModel("cart_assembler/minecart_anchor");
        blockModel("controller_rail/block_ascending_north");
        blockModel("controller_rail/block_ascending_south");
        blockModel("controller_rail/block_north_south");
        itemModel("cart_assembler");
        itemModel("controller_rail");
        blockTexture("andesite_block");
        blockTexture("cart_assembler_side");
        blockTexture("cart_assembler_side_off");
        blockTexture("cart_assembler_side_on");
        blockTexture("cart_assembler_top");
        blockTexture("controller_rail");
        blockTexture("controller_rail_base");
        blockTexture("controller_rail_powered");
        blockTexture("controller_rail_tint");
        vanillaTexture("1.21.1", "block/rail");
        vanillaTexture("1.21.1", "block/powered_rail");
        vanillaTexture("1.21.1", "block/powered_rail_on");
        vanillaTexture("1.21.1", "block/detector_rail");
        vanillaTexture("1.21.1", "block/detector_rail_on");
        vanillaTexture("1.21.1", "block/activator_rail");
        vanillaTexture("1.21.1", "block/activator_rail_on");
    }

    private static void contacts() {
        blockState("redstone_contact");
        blockState("elevator_contact");
        blockModel("elevator_contact/block");
        blockModel("elevator_contact/block_dim");
        blockModel("elevator_contact/block_powered");
        blockModel("redstone_contact/block");
        blockModel("redstone_contact/block_powered");
        itemModel("elevator_contact");
        itemModel("redstone_contact");
        blockTexture("contact_back");
        blockTexture("contact_front");
        blockTexture("contact_side");
        blockTexture("contact_side_powered");
        blockTexture("elevator_contact_side");
        blockTexture("elevator_contact_side_dim");
        blockTexture("elevator_contact_side_powered");
        blockTexture("rose_quartz_lamp");
        blockTexture("rose_quartz_lamp_dim");
        blockTexture("rose_quartz_lamp_powered");
    }

    private static void minecartItems() {
        itemModel("minecart_coupling");
        VERBATIM.add("assets/create/textures/item/minecart_coupling.png");
        for (String part : new String[] {"attachment", "ring", "connector"}) {
            String path = "assets/create/models/entity/minecart_coupling/" + part + ".json";
            VERBATIM.add(path);
            RENAMED.put(path, "assets/create/models/block/entity/minecart_coupling/" + part + ".json");
        }
        VERBATIM.add("assets/create/textures/entity/coupling.png");
        itemModel("schedule");
        VERBATIM.add("assets/create/textures/item/schedule.png");
        for (String name : new String[] { "minecart_contraption", "furnace_minecart_contraption",
            "chest_minecart_contraption" }) {
            itemModel(name);
            VERBATIM.add("assets/create/textures/item/" + name + ".png");
        }
    }

    /**
     * The models the block entity renderers reach for by name. Nothing registers them through a
     * blockstate, so they are fetched here.
     */
    private static void partials() {
        blockModel("bearing/top");
        blockModel("bearing/top_wooden");
        blockModel("rope_pulley/rope_coil");
        blockModel("rope_pulley/rope_half");
        blockModel("rope_pulley/rope_half_magnet");
    }

    private static void ingredients() {
        ingredient("andesite_alloy");
        ingredient("brass_hand");
        ingredient("brass_ingot");
        ingredient("brass_nugget");
        ingredient("brass_sheet");
        ingredient("cardboard");
        ingredient("cinder_flour");
        ingredient("copper_nugget");
        ingredient("copper_sheet");
        ingredient("crafter_slot_cover");
        ingredient("dough");
        ingredient("electron_tube");
        ingredient("golden_sheet");
        ingredient("incomplete_precision_mechanism");
        ingredient("incomplete_track");
        ingredient("iron_sheet");
        ingredient("polished_rose_quartz");
        ingredient("powdered_obsidian");
        ingredient("precision_mechanism");
        ingredient("propeller");
        ingredient("pulp");
        ingredient("raw_zinc");
        ingredient("refined_radiance");
        ingredient("rose_quartz");
        ingredient("shadow_steel");
        ingredient("sturdy_sheet");
        ingredient("unprocessed_obsidian_sheet");
        ingredient("wheat_flour");
        vanillaTexture("1.21.1", "item/honeycomb");
        VERBATIM.add("assets/create/textures/gui/advancements.png");
        ingredient("whisk");
        ingredient("zinc_ingot");
        ingredient("zinc_nugget");
        ingredient("blaze_cake_base");
        ingredient("empty_schematic");
        ingredient("transmitter");
        ingredient("sand_paper");
        ingredient("red_sand_paper");
        ingredient("potato_cannon");
        ingredient("wand_of_symmetry");
        blockTexture("symmetry_mirror");
        for (String mirror : new String[] { "plane", "crossplane", "tripleplane" }) {
            blockModel("symmetry_effect/" + mirror);
        }
        ingredient("crafting_blueprint");
        // Create's own models for these list armour trims, which 1.12.2 does not have, so Prompt
        // ships the models itself.
        itemTexture("cardboard_helmet");
        itemTexture("cardboard_chestplate");
        itemTexture("cardboard_leggings");
        itemTexture("cardboard_boots");
        ingredient("cardboard_sword");
        ingredient("handheld_worldshaper");
        for (String name : new String[] { "potato_cannon", "wand_of_symmetry", "cardboard_sword",
            "handheld_worldshaper" }) {
            itemModel(name + "/item");
        }
        itemModel("potato_cannon/cog");
        itemModel("cardboard_sword/item_in_hand");
        itemTexture("cardboard_sword_in_hand");
        for (String part : new String[] { "core", "core_glow" }) {
            itemModel("wand_of_symmetry/" + part);
            itemModel("handheld_worldshaper/" + part);
        }
        itemModel("wand_of_symmetry/bits");
        itemModel("handheld_worldshaper/accelerator");
        for (String texture : new String[] { "white_concrete_powder", "light_blue_concrete_powder",
            "dark_oak_log", "white_stained_glass", "light_blue_stained_glass" }) {
            vanillaTexture("1.21.1", "block/" + texture);
        }
        blockTexture("terrain_zapper_mesh");
        vanillaTexture("1.21.1", "block/obsidian");
        vanillaTexture("1.21.1", "block/smooth_stone_slab_side");
        ingredient("experience_nugget");
        itemModel("chromatic_compound");
        for (int frame = 0; frame < 3; frame++) {
            itemTexture("chromatic_compound_" + frame);
        }
        ingredient("filter");
        ingredient("attribute_filter");
        ingredient("package_filter");
        itemModel("vertical_gearbox");
        blockModel("gearbox/item_vertical");
        ingredient("blaze_cake");
        ingredient("creative_blaze_cake");
        VERBATIM.add("assets/create/textures/entity/blueprint_small.png");
        VERBATIM.add("assets/create/textures/entity/blueprint_medium.png");
        VERBATIM.add("assets/create/textures/entity/blueprint_large.png");
        ingredient("copper_diving_helmet");
        ingredient("netherite_diving_helmet");
        ingredient("copper_diving_boots");
        ingredient("netherite_diving_boots");
        ingredient("bar_of_chocolate");
        ingredient("sweet_roll");
        ingredient("chocolate_glazed_berries");
        ingredient("honeyed_apple");
        ingredient("crushed_raw_aluminum");
        ingredient("crushed_raw_copper");
        ingredient("crushed_raw_gold");
        ingredient("crushed_raw_iron");
        ingredient("crushed_raw_lead");
        ingredient("crushed_raw_nickel");
        ingredient("crushed_raw_osmium");
        ingredient("crushed_raw_platinum");
        ingredient("crushed_raw_quicksilver");
        ingredient("crushed_raw_silver");
        ingredient("crushed_raw_tin");
        ingredient("crushed_raw_uranium");
        ingredient("crushed_raw_zinc");
    }

    private static void ingredient(String name) {
        itemModel(name);
        VERBATIM.add("assets/create/textures/item/" + name + ".png");
    }

    private static void backtanks() {
        for (String tank : new String[] { "copper_backtank", "netherite_backtank" }) {
            blockModel(tank + "/block");
            blockModel(tank + "/block_cogs");
            blockModel(tank + "/block_shaft_input");
            blockModel(tank + "/item");
            itemModel(tank);
            itemModel(tank + "_placeable");
        }
        VERBATIM.add("assets/create/textures/block/copper_backtank.png");
        VERBATIM.add("assets/create/textures/block/netherite_backtank.png");
        VERBATIM.add("assets/create/textures/models/armor/netherite_diving_arm.png");
        for (String layer : new String[] { "copper_diving_layer_1", "netherite_diving_layer_1",
            "netherite_diving_layer_2", "cardboard_layer_1", "cardboard_layer_2" }) {
            VERBATIM.add("assets/create/textures/models/armor/" + layer + ".png");
        }
    }

    private static void bells() {
        for (String bell : new String[] { "peculiar_bell", "haunted_bell" }) {
            for (String mount : new String[] { "ceiling", "floor", "single_wall", "double_wall" }) {
                blockModel(bell + "_" + mount);
            }
            blockModel(bell);
            itemModel(bell);
            blockTexture(bell);
        }
        for (String mount : new String[] { "ceiling", "floor", "single_wall", "double_wall" }) {
            blockModel("bell_base/block_" + mount);
        }
        blockTexture("bell");
        blockTexture("bell_frame");
        blockTexture("bell_frame_side");
        animatedBlockTexture("bell_anim");
    }

    private static void packages() {
        for (String model : new String[] {"block", "block_powered", "block_vertical",
            "block_vertical_powered", "block_linked", "block_vertical_linked", "hatch_closed",
            "hatch_open", "item", "tray"}) {
            blockModel("packager/" + model);
        }
        itemModel("packager");
        for (String model : new String[] {"block", "block_powered", "block_vertical",
            "block_vertical_powered"}) {
            blockModel("repackager/" + model);
        }
        itemModel("repackager");
        blockModel("repackager/item");
        blockModel("repackager/tray");
        blockTexture("repackager_particle");
        for (String texture : new String[] {"packager_details", "packager_frame",
            "packager_horizontal_unpowered", "packager_horizontal_powered",
            "packager_vertical_unpowered", "packager_vertical_powered", "packager_horizontal_linked",
            "packager_vertical_linked", "packager_iris_closed",
            "packager_iris_open", "packager_particle", "vault/vault_front_small"}) {
            blockTexture(texture);
        }

        itemModel("package_transforms");
        for (String size : new String[] {"12x12", "10x12", "10x8", "12x10"}) {
            itemModel("cardboard_package_" + size);
            itemModel("package/cardboard_" + size);
            itemModel("package/rigging_" + size);
        }
        blockModel("stock_ticker");
        for (String shape : new String[] { "vertical", "horizontal" }) {
            blockModel("stock_link/block_" + shape);
            blockModel("stock_link/block_" + shape + "_powered");
        }
        itemModel("stock_link");
        itemModel("stock_ticker");
        blockTexture("stock_ticker");

        itemModel("package/custom_12x10");
        for (String rare : new String[] { "creeper", "darcy", "evan", "jinx", "kryppers", "simi",
            "starlotte", "thunder", "up", "vector" }) {
            VERBATIM.add("assets/create/textures/item/package/rare_" + rare + ".png");
        }
        VERBATIM.add("assets/create/textures/item/package/cardboard.png");
        VERBATIM.add("assets/create/textures/item/package/cardboard_particle.png");
    }

    private static void redstone() {
        blockModel("analog_lever/block");
        blockModel("analog_lever/handle");
        blockModel("analog_lever/indicator");
        blockModel("analog_lever/item");
        itemModel("analog_lever");
        blockTexture("analog_lever");
        vanillaTexture("1.21.1", "block/lever");

        blockModel("content_observer/block");
        blockModel("content_observer/block_powered");
        itemModel("content_observer");
        for (String texture : new String[] {"smart_observer", "smart_observer_powered",
            "smart_observer_bottom", "smart_observer_front", "smart_observer_side",
            "smart_observer_side_powered", "smart_observer_top"}) {
            blockTexture(texture);
        }

        blockModel("desk_bell/block");
        blockModel("desk_bell/block_powered");
        blockModel("desk_bell/bell");
        blockModel("desk_bell/plunger");
        itemModel("desk_bell");
        blockTexture("desk_bell");

        for (String place : new String[] {"wall", "floor", "ceiling"}) {
            for (int level = 0; level <= 5; level++) {
                blockModel("threshold_switch/block_" + place + "_" + level);
            }
            blockModel("threshold_switch/block_" + place);
        }
        itemModel("stockpile_switch");
        blockTexture("threshold_switch_front");
        blockTexture("threshold_switch_back");
        blockTexture("tunnel/brass_tunnel_top_connected");
        for (int level = 0; level <= 5; level++) {
            blockTexture("threshold_switch/level_" + level);
        }

        for (String model : new String[] {"receiver", "transmitter", "receiver_vertical",
            "transmitter_vertical"}) {
            blockModel("redstone_link/" + model);
            blockModel("redstone_link/" + model + "_powered");
        }
        itemModel("redstone_link");
        blockTexture("redstone_antenna");
        blockTexture("redstone_bridge");
        blockTexture("redstone_bridge_powered");

        itemModel("linked_controller");
        itemModel("linked_controller/item");
        itemModel("linked_controller/powered");
        itemModel("linked_controller/button");
        VERBATIM.add("assets/create/textures/item/linked_controller.png");
        VERBATIM.add("assets/create/textures/item/linked_controller_powered.png");
        blockTexture("redstone_antenna_powered");

        blockModel("display_link/block");
        blockModel("display_link/block_powered");
        blockModel("display_link/glow");
        blockModel("display_link/tube");
        itemModel("display_link");
        // The lectern is vanilla's own, from a release that has one.
        VANILLA.computeIfAbsent("1.21.1", ignored -> new ArrayList<>())
            .add("assets/minecraft/models/block/lectern.json");
        for (String texture : new String[] { "lectern_base", "lectern_front", "lectern_sides",
            "lectern_top" }) {
            vanillaTexture("1.21.1", "block/" + texture);
        }
        vanillaTexture("1.21.1", "block/oak_planks");
        blockTexture("link_base_powered");
        blockTexture("link_base_unpowered");
        blockTexture("link_details");

        blockModel("nixie_tube/block");
        blockModel("nixie_tube/item");
        itemModel("nixie_tube");
        blockTexture("nixie_tube");
        blockModel("track_signal/panel");
        for (String part : List.of("white_cube", "white_glow", "white_tube", "red_glow",
            "red_tube", "yellow_glow", "yellow_tube", "computer_white_cube", "computer_white_glow",
            "computer_white_tube", "computer_white_tube_base")) {
            blockModel("track_signal/" + part);
        }
        blockTexture("signal_glow");
        blockTexture("signal_glow_2");
        blockTexture("signal_glow_3");

        blockModel("rose_quartz_lamp");
        blockModel("rose_quartz_lamp_powered");
        itemModel("rose_quartz_lamp");
        blockTexture("rose_quartz_lamp");
        blockTexture("rose_quartz_lamp_powered");

        blockModel("diodes/indicator");
        blockModel("diodes/latch_off");
        blockModel("diodes/latch_on");
        blockTexture("diodes/brass_diode_base");
        blockTexture("diodes/amethyst_diode_base");
        vanillaTexture("1.21.1", "block/redstone_torch");
        vanillaTexture("1.21.1", "block/redstone_torch_off");
        vanillaTexture("1.21.1", "block/smooth_stone");
        vanillaTexture("1.21.1", "block/cobblestone");
        for (String diode : new String[] {"pulse_repeater", "pulse_extender", "pulse_timer"}) {
            blockModel("diodes/" + diode);
            blockModel(diode + "_powering");
            blockModel(diode + "_powered");
            blockModel(diode + "_powered_powering");
            itemModel(diode);
            for (String texture : new String[] {"idle", "item", "powering", "powered",
                "powered_powering"}) {
                blockTexture("diodes/" + diode + "/" + texture);
            }
        }
        blockModel("powered_latch");
        blockModel("powered_latch_powered");
        blockModel("powered_toggle_latch_off_powered");
        blockModel("powered_toggle_latch_on_powered");
        itemModel("powered_latch");
        itemModel("powered_toggle_latch");
        for (String texture : new String[] {"idle", "powering"}) {
            blockTexture("diodes/powered_latch/" + texture);
        }
        for (String texture : new String[] {"idle", "powering", "powered", "powered_powering"}) {
            blockTexture("diodes/powered_toggle_latch/" + texture);
        }
    }

    private static void ejector() {
        blockModel("weighted_ejector/block");
        blockModel("weighted_ejector/top");
        blockModel("weighted_ejector/item");
        itemModel("weighted_ejector");
        for (String texture : new String[] {"weighted_ejector_casing", "weighted_ejector_top",
            "weighted_ejector_inner"}) {
            blockTexture(texture);
        }
    }

    private static void tunnels() {
        for (String model : new String[] {"flap", "item", "straight", "window", "cross",
            "t_left", "t_right"}) {
            blockModel("belt_tunnel/" + model);
        }
        for (String tunnel : new String[] {"andesite_tunnel", "brass_tunnel"}) {
            for (String model : new String[] {"straight", "window", "cross", "t_left", "t_right"}) {
                blockModel("tunnel/" + tunnel + "/" + model);
            }
            itemModel(tunnel);
        }
        for (String texture : new String[] {"tunnel/andesite_tunnel", "tunnel/andesite_tunnel_top",
            "tunnel/andesite_tunnel_top_window", "tunnel/brass_tunnel", "tunnel/brass_tunnel_top",
            "tunnel/brass_tunnel_top_window"}) {
            blockTexture(texture);
        }
    }

    private static void chutesAndHatch() {
        for (String model : new String[] {"block", "block_windowed", "block_intersection",
            "block_diagonal", "block_diagonal_intersection", "block_diagonal_encased"}) {
            blockModel("chute/" + model);
        }
        blockModel("smart_chute/block");
        blockModel("smart_chute/block_powered");
        blockModel("item_hatch/block_closed");
        blockModel("item_hatch/block_open");
        itemModel("chute");
        itemModel("smart_chute");
        itemModel("item_hatch");
        for (String texture : new String[] {"chute", "chute_hole", "chute_large", "chute_smart",
            "chute_smart_powered", "chute_smart_top", "hatch", "hatch_closed", "hatch_open"}) {
            blockTexture(texture);
        }
    }

    private static void funnels() {
        blockModel("funnel/block_horizontal");
        blockModel("funnel/block_vertical");
        blockModel("funnel/block_vertical_filterless");
        blockModel("funnel/flap");
        blockModel("funnel/item");
        blockModel("belt_funnel/block_extended");
        blockModel("belt_funnel/block_pulling");
        blockModel("belt_funnel/block_pushing");
        blockModel("belt_funnel/block_retracted");
        blockModel("belt_funnel/flap");
        for (String tier : new String[] {"andesite", "brass"}) {
            itemModel(tier + "_funnel");
            itemModel(tier + "_belt_funnel");
            for (String part : new String[] {"", "_frame", "_neutral", "_powered", "_pull",
                "_push", "_unpowered"}) {
                blockTexture("funnel/" + tier + "_funnel" + part);
            }
            for (String shape : new String[] {"horizontal_pull", "horizontal_push"}) {
                blockModel(tier + "_funnel_" + shape + "_unpowered");
            }
            String vertical = tier.equals("andesite") ? "vertical_filterless" : "vertical";
            blockModel(tier + "_funnel_" + vertical + "_pull_unpowered");
            blockModel(tier + "_funnel_" + vertical + "_push_unpowered");
            for (String shape : new String[] {"extended", "pulling", "pushing", "retracted"}) {
                blockModel(tier + "_belt_funnel_" + shape + "_unpowered");
            }
        }
        blockTexture("funnel/funnel_back");
        blockTexture("funnel/funnel_closed");
        blockTexture("funnel/funnel_open");
    }

    private static void vaultAndCrate() {
        blockModel("item_vault");
        itemModel("item_vault");
        for (String size : new String[] {"small", "medium", "large"}) {
            for (String face : new String[] {"bottom", "front", "side", "top"}) {
                blockTexture("vault/vault_" + face + "_" + size);
            }
        }
        blockModel("depot/block");
        itemModel("depot");
        blockTexture("depot_side");
        blockTexture("depot_top");
        blockModel("crate/single");
        blockModel("crate/creative/single");
        itemModel("creative_crate");
        blockTexture("crate_creative");
        blockTexture("crate_creative_side");
    }

    private static void clipboard() {
        blockModel("clipboard/block_empty");
        blockModel("clipboard/block_written");
        blockTexture("clipboard_model_blank");
        blockTexture("clipboard_model_filled");
        blockTexture("belt/andesite_belt_casing");
        VERBATIM.add("assets/create/textures/item/empty_clipboard.png");
        VERBATIM.add("assets/create/textures/item/clipboard.png");
        VERBATIM.add("assets/create/textures/gui/clipboard.png");
    }

    /** Every stone Create cuts, with the textures of each shape it cuts them into. */
    /** The windows and their panes, and the copper roofing. */
    /** Bars, ladders, scaffolding, doors and trapdoors. */
    /** The valve, the smart pipe, the hose pulley and the two portable interfaces. */
    /** The powered shaft, the steam engine, the flywheel and the whistle. */
    /** The copycats and the two cuckoo clocks. */
    /** Create's materials: one sprite and one model each. */
    private static void materials() {
        for (String name : new String[] {
            "andesite_alloy", "brass_ingot", "brass_nugget", "brass_sheet", "copper_nugget",
            "copper_sheet", "zinc_ingot", "zinc_nugget", "raw_zinc", "iron_sheet", "golden_sheet",
            "sturdy_sheet", "unprocessed_obsidian_sheet", "powdered_obsidian", "rose_quartz",
            "polished_rose_quartz", "refined_radiance", "shadow_steel", "electron_tube",
            "precision_mechanism", "incomplete_precision_mechanism", "propeller", "whisk",
            "brass_hand", "crafter_slot_cover", "transmitter", "cinder_flour", "wheat_flour",
            "dough", "pulp", "cardboard", "bar_of_chocolate", "chocolate_glazed_berries",
            "honeyed_apple", "sweet_roll", "blaze_cake", "blaze_cake_base", "creative_blaze_cake",
            "empty_schematic", "schematic", "schematic_and_quill", "shopping_list",
            "crushed_raw_aluminum", "crushed_raw_copper", "crushed_raw_gold", "crushed_raw_iron",
            "crushed_raw_lead", "crushed_raw_nickel", "crushed_raw_osmium",
            "crushed_raw_platinum", "crushed_raw_quicksilver", "crushed_raw_silver",
            "crushed_raw_tin", "crushed_raw_uranium", "crushed_raw_zinc" }) {
            itemModel(name);
            itemTexture(name);
        }
        for (String copper : new String[] {
            "block/copper_ore", "block/copper_block", "item/copper_ingot", "item/raw_copper" }) {
            vanillaTexture("1.21.1", copper);
        }
    }

    /** The face textures the outliner tiles across boxes. */
    private static void particleTextures() {
        VERBATIM.add("assets/create/textures/misc/package_blur.png");
        for (int frame = 0; frame < 16; frame++) {
            VERBATIM.add("assets/create/textures/particle/wifi_" + frame + ".png");
        }
        for (String kind : new String[] {"sprite_start_17", "sprite_anim_16", "sprite_end_20"}) {
            int count = Integer.parseInt(kind.substring(kind.lastIndexOf('_') + 1));
            String name = kind.substring(0, kind.lastIndexOf('_'));
            for (int frame = 1; frame <= count; frame++) {
                VERBATIM.add("assets/create/textures/particle/soul_" + name + "_" + frame + ".png");
            }
        }
        for (int frame = 0; frame < 8; frame++) {
            VERBATIM.add("assets/create/textures/particle/soul_base_" + frame + ".png");
        }
        for (int frame = 0; frame < 23; frame++) {
            VERBATIM.add("assets/create/textures/particle/steam_jet_" + frame + ".png");
        }
    }

    private static void specialTextures() {
        for (String name : new String[] { "checkerboard", "thin_checkerboard",
            "cutout_checkerboard", "highlighted_checkerboard", "selection", "glue" }) {
            VERBATIM.add("assets/create/textures/special/" + name + ".png");
        }
    }

    /** Create's own fluids. */
    private static void fluidTextures() {
        for (String name : new String[] { "honey", "chocolate", "tea", "milk", "potion" }) {
            for (String part : new String[] { "still", "flow" }) {
                VERBATIM.add("assets/create/textures/fluid/" + name + "_" + part + ".png");
            }
        }

        for (String name : new String[] { "honey_bucket", "chocolate_bucket" }) {
            itemModel(name);
            itemTexture(name);
        }

        // Create ships no .mcmeta for honey's still frame.
        VERBATIM.add("assets/create/textures/fluid/honey_flow.png.mcmeta");
        for (String name : new String[] { "chocolate", "tea", "milk", "potion" }) {
            VERBATIM.add("assets/create/textures/fluid/" + name + "_still.png.mcmeta");
            VERBATIM.add("assets/create/textures/fluid/" + name + "_flow.png.mcmeta");
        }
    }

    /** The schematic items, the clipboard and the two backtank placeables. */
    private static void schematicItems() {
        for (String name : new String[] {
            "schematic", "schematic_and_quill", "shopping_list" }) {
            itemModel(name);
            itemTexture(name);
        }
        itemTexture("empty_clipboard");
        itemTexture("clipboard_and_quill");
    }

    /** The schematic table, the cannon and the cardboard blocks. */
    private static void schematicsAndCardboard() {
        blockModel("schematic_table");
        itemModel("schematic_table");
        blockTexture("schematic_table_side");
        blockTexture("schematic_table_top");

        for (String part : new String[] { "block", "connector", "item", "pipe" }) {
            blockModel("schematicannon/" + part);
        }
        itemModel("schematicannon");
        blockTexture("schematicannon");
        vanillaTexture("1.21.1", "block/stone");
        vanillaTexture("1.21.1", "block/stonecutter_bottom");

        for (String name : new String[] { "cardboard_block", "bound_cardboard_block" }) {
            blockModel(name);
            itemModel(name);
            blockTexture(name + "_front");
            blockTexture(name + "_side");
            blockTexture(name + "_top");
        }
    }

    /** The controls, the plough and the chain conveyor. */
    private static void controlsAndConveyor() {
        for (String part : new String[] {
            "block_closed", "block_open", "block_virtual", "item", "train/cover", "train/lever" }) {
            blockModel("controls/" + part);
        }
        blockTexture("controls");
        blockTexture("controls_frame");
        blockTexture("train_controller_base");
        itemModel("controls");

        blockModel("contraption_controls/block");
        blockModel("contraption_controls/button");
        for (int step = 0; step < 8; step++) {
            blockModel("contraption_controls/indicator_" + step);
        }
        blockModel("contraption_controls/item");
        blockTexture("contraption_controls");
        blockTexture("contraption_controls_frame");
        blockTexture("contraption_controls_indicator");
        blockTexture("fluid_chute_powered");
        itemModel("contraption_controls");

        blockModel("mechanical_plough");
        itemModel("mechanical_plough");

        blockModel("chain_conveyor/block");
        blockModel("chain_conveyor/textures");
        blockModel("chain_conveyor/item");
        obj("chain_conveyor/item");
        itemModel("chain_conveyor");
        blockTexture("conveyor_casing");
        blockTexture("conveyor_port");
        blockTexture("bullwheel");
        obj("chain_conveyor/conveyor_wheel");
        obj("chain_conveyor/conveyor_ports");
        obj("chain_conveyor/conveyor_shaft");
        VANILLA.get("1.21.1").add("assets/minecraft/textures/block/chain.png");
        VANILLA.get("1.21.1").add("assets/minecraft/textures/item/chain.png");
        blockTexture("froggles");
        for (String part : new String[] { "body", "head", "head_goggles", "tongue" }) {
            blockModel("package_frogport/" + part);
        }
    }

    /** The copycats and the two cuckoo clocks. */
    private static void copycatsAndClocks() {
        for (String part : new String[] { "block", "panel", "step" }) {
            blockModel("copycat_base/" + part);
        }
        blockModel("copycat_panel/bars");
        blockModel("copycat_panel/bars_vertical");
        blockTexture("copycat_base");
        vanillaTexture("1.21.1", "block/iron_bars");
        itemModel("copycat_panel");
        itemModel("copycat_step");

        for (String part : new String[] {
            "block", "creeper", "hour_hand", "item", "left_door", "minute_hand", "pig",
            "right_door" }) {
            blockModel("cuckoo_clock/" + part);
        }
        blockTexture("cuckoo_clock");
        vanillaTexture("1.21.1", "block/spruce_log");
        vanillaTexture("1.21.1", "block/stripped_oak_log");
        itemModel("cuckoo_clock");
        itemModel("mysterious_cuckoo_clock");
    }

    /** The powered shaft, the steam engine, the flywheel and the whistle. */
    private static void steamPower() {
        blockModel("powered_shaft");

        for (String part : new String[] {
            "block", "gauge", "gauge_dial", "item", "linkage", "piston", "shaft_connector" }) {
            blockModel("steam_engine/" + part);
        }
        blockTexture("engine");
        blockTexture("cam_linkage");
        blockTexture("boiler_gauge");
        itemModel("steam_engine");

        blockModel("flywheel/flywheel");
        obj("flywheel/flywheel");
        blockModel("flywheel/item");
        itemModel("flywheel");
        VERBATIM.add("assets/create/models/block/flywheel/flywheel_shaftless.obj");
        blockTexture("flywheel");

        blockModel("steam_whistle/item");
        for (String size : new String[] {"small", "medium", "large"}) {
            for (String mount : new String[] {"floor", "wall"}) {
                blockModel("steam_whistle/block_" + size + "_" + mount);
                blockModel("steam_whistle/block_" + size + "_" + mount + "_powered");
            }
            blockModel("steam_whistle/" + size + "_mouth");
            for (String part : new String[] {"single", "double", "top_rim", "bottom_rim"}) {
                blockModel("steam_whistle/extension/" + size + "_" + part);
            }
        }
        blockTexture("copper_redstone_plate_powered");
        blockTexture("whistle");
        blockTexture("whistle_particle");
        blockTexture("copper_redstone_plate");
        itemModel("steam_whistle");
    }

    /** The valve, the smart pipe, the hose pulley and the two portable interfaces. */
    private static void fluidExtras() {
        for (String part : new String[] {
            "block_horizontal_closed", "block_horizontal_open", "block_vertical_closed",
            "block_vertical_open", "item", "pointer" }) {
            blockModel("fluid_valve/" + part);
        }
        blockTexture("fluid_valve");
        blockTexture("valve_closed");
        blockTexture("valve_open");
        itemModel("fluid_valve");

        blockModel("smart_fluid_pipe/block");
        blockModel("smart_fluid_pipe/item");
        blockTexture("smart_pipe_1");
        blockTexture("smart_pipe_2");
        blockTexture("smart_pipe_3");
        vanillaTexture("1.21.1", "block/copper_block");
        itemModel("smart_fluid_pipe");

        for (String part : new String[] {
            "block", "hose_coil", "item", "pulley_magnet", "rope", "rope_half",
            "rope_half_magnet" }) {
            blockModel("hose_pulley/" + part);
        }
        blockTexture("hose_pulley");
        blockTexture("hose_pulley_coil");
        blockTexture("hose_pulley_coil_scroll");
        blockTexture("hose");
        itemModel("hose_pulley");

        for (String name : new String[] {
            "portable_storage_interface", "portable_fluid_interface" }) {
            for (String part : new String[] {
                "block", "block_middle", "block_middle_powered", "block_top", "item" }) {
                blockModel(name + "/" + part);
            }
            blockTexture(name);
            itemModel(name);
        }
        blockTexture("fluid_chute_unpowered");
    }

    private static void girdersAndPlacards() {
        for (String part : new String[] {
            "block_pole", "block_x", "block_z", "block_top", "block_bottom", "block_cross",
            "item", "segment_top", "segment_middle", "segment_bottom" }) {
            blockModel("metal_girder/" + part);
        }
        itemModel("metal_girder");
        blockTexture("girder");
        blockTexture("girder_pole");
        blockTexture("girder_pole_side");
        blockTexture("girder_pole_side_connected");

        for (String part : new String[] { "block", "block_top", "block_bottom" }) {
            blockModel("metal_girder_encased_shaft/" + part);
        }


        blockModel("bracket/item");
        for (String type : new String[] { "cog", "shaft", "pipe" }) {
            blockModel("bracket/" + type + "/ground");
            blockModel("bracket/" + type + "/wall");
        }
        for (String material : new String[] { "metal", "wooden" }) {
            blockModel("bracket/cog/ground_" + material);
            blockModel("bracket/cog/wall_" + material);
            blockModel("bracket/shaft/ground_" + material);
            blockModel("bracket/shaft/wall_" + material);
            blockModel("bracket/pipe/ground_" + material);
            blockModel("bracket/pipe/wall_" + material);
            blockTexture("bracket_" + material);
            blockTexture("bracket_plate_" + material);
        }
        itemModel("metal_bracket");
        itemModel("wooden_bracket");

        blockModel("placard");
        itemModel("placard");
        blockTexture("placard");
    }

    /** Bars, ladders, scaffolding, doors and trapdoors. */
    private static void metalwork() {
        for (String part : new String[] {
            "post", "post_ends", "cap", "cap_alt", "side", "side_alt" }) {
            blockModel("bars/" + part);
        }
        blockModel("ladder");
        blockModel("scaffold/block");
        blockModel("scaffold/block_horizontal");

        for (String metal : new String[] { "andesite", "brass", "copper" }) {
            for (String part : new String[] {
                "post", "post_ends", "cap", "cap_alt", "side", "side_alt" }) {
                blockModel(metal + "_" + part);
            }
            blockModel(metal + "_ladder");
            blockModel(metal + "_scaffolding");
            blockModel(metal + "_scaffolding_horizontal");
            blockModel(metal + "_door/block_bottom");
            blockModel(metal + "_door/block_top");
            if (!metal.equals("brass")) {
                blockModel(metal + "_door/fold_left");
                blockModel(metal + "_door/fold_right");
            }
            itemModel(metal + "_bars");
            itemModel(metal + "_ladder");
            itemModel(metal + "_scaffolding");
            itemModel(metal + "_door");

            blockTexture("bars/" + metal + "_bars");
            blockTexture("bars/" + metal + "_bars_edge");
            blockTexture("ladder_" + metal);
            blockTexture("ladder_" + metal + "_hoop");
            blockTexture("scaffold/" + metal + "_scaffold");
            blockTexture("scaffold/" + metal + "_scaffold_inside");
            blockTexture("scaffold/" + metal + "_scaffold_connected");
            blockTexture("scaffold/" + metal + "_scaffold_inside_connected");
            blockTexture("funnel/" + metal + "_funnel_frame");
            blockTexture(metal + "_door_bottom");
            blockTexture(metal + "_door_top");
            blockTexture(metal + "_door_side");
            itemTexture(metal + "_door");
        }

        for (String part : new String[] { "block_bottom", "block_top" }) {
            blockModel("framed_glass_door/" + part);
            blockModel("train_door/" + part);
        }
        for (String name : new String[] { "framed_glass_trapdoor", "train_trapdoor" }) {
            for (String part : new String[] { "block_bottom", "block_top", "block_open" }) {
                blockModel(name + "/" + part);
            }
            blockModel(name);
            itemModel(name);
        }
        itemModel("framed_glass_door");
        itemModel("train_door");
        blockTexture("glass_door_side");
        blockTexture("glass_door_bottom");
        blockTexture("glass_door_top");
        blockTexture("train_door_bottom");
        blockTexture("train_door_top");
        blockTexture("train_door_side");
        blockTexture("train_trapdoor");
        itemTexture("glass_door");
        itemTexture("train_door");
    }

    private static void seats() {
        blockModel("seat");
        blockTexture("seat/bottom");
        for (EnumDyeColor color : EnumDyeColor.values()) {
            blockModel(DyeNames.of(color) + "_seat");
            itemModel(DyeNames.of(color) + "_seat");
            blockTexture("seat/top_" + DyeNames.of(color));
            blockTexture("seat/side_" + DyeNames.of(color));
        }
    }

    private static void windowsAndRoofing() {
        for (String part : new String[] { "post", "side", "side_alt", "noside", "noside_alt" }) {
            blockModel("connected_glass_pane/" + part);
        }
        for (String wood : new String[] {
            "oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "bamboo",
            "crimson", "warped" }) {
            blockTexture("palettes/" + wood + "_window");
        }
        // Woods 1.12.2 lacks, whose planks frame their windows.
        for (String wood : new String[] { "mangrove", "cherry", "bamboo", "crimson", "warped" }) {
            vanillaTexture("1.21.1", "block/" + wood + "_planks");
        }
        for (String metal : new String[] { "industrial_iron", "ornate_iron", "weathered_iron" }) {
            blockTexture("palettes/" + metal + "_window");
            blockTexture("palettes/" + metal + "_window_pane_top");
        }
        blockTexture("palettes/industrial_iron_window_end");
        blockTexture("palettes/ornate_iron_window_end");

        for (int variant = 1; variant <= 4; variant++) {
            blockTexture("palettes/weathered_iron_window_" + variant + "_end");
        }
        blockTexture("palettes/framed_glass_pane_top");

        for (String window : new String[] {
            "oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "bamboo",
            "crimson", "warped", "industrial_iron", "ornate_iron", "weathered_iron_window_1",
            "weathered_iron_window_2", "weathered_iron_window_3", "weathered_iron_window_4" }) {
            blockTexture("palettes/" + (window.startsWith("weathered") ? window : window + "_window")
                + "_connected");
        }
        for (String glass : new String[] {
            "framed_glass", "horizontal_framed_glass", "vertical_framed_glass" }) {
            blockTexture("palettes/" + glass + "_connected");
        }
        for (String age : new String[] {
            "copper", "exposed_copper", "weathered_copper", "oxidized_copper" }) {
            blockTexture("copper/" + age + "_roof_top");
            blockTexture("copper/" + age + "_shingles");
            blockTexture("copper/" + age + "_tiles");
            blockTexture("copper/" + age + "_shingles_top_connected");
            blockTexture("copper/" + age + "_tiles_top_connected");
        }
    }

    /** Every stone Create cuts, with the textures of each shape it cuts them into. */
    private static void stonePalettes() {
        String[] palettes = {
            "andesite", "asurine", "calcite", "crimsite", "deepslate", "diorite", "dripstone",
            "granite", "limestone", "ochrum", "scorchia", "scoria", "tuff", "veridium" };
        for (String palette : palettes) {
            paletteTexture("cut/" + palette + "_cut");
            paletteTexture("brick/" + palette + "_cut_brick");
            paletteTexture("small_brick/" + palette + "_cut_small_brick");
            paletteTexture("polished/" + palette + "_cut_polished");
            paletteTexture("layered/" + palette + "_cut_layered");
            paletteTexture("pillar/" + palette + "_cut_pillar");
            paletteTexture("cap/" + palette + "_cut_cap");
            paletteTexture("layered/" + palette + "_cut_layered_connected");
            paletteTexture("pillar/" + palette + "_cut_pillar_connected");
            paletteTexture("cap/" + palette + "_cut_cap_connected");
        }
        for (String stone : new String[] { "asurine", "crimsite", "ochrum", "veridium" }) {
            for (int index = 0; index < 4; index++) {
                paletteTexture("natural/" + stone + "_" + index);
            }
        }
        for (String stone : new String[] { "limestone", "scorchia", "scoria" }) {
            paletteTexture(stone);
        }
        for (String stone : new String[] {
            "calcite", "deepslate", "deepslate_top", "dripstone_block", "tuff" }) {
            vanillaTexture("1.21.1", "block/" + stone);
        }
    }

    private static void paletteTexture(String name) {
        blockTexture("palettes/stone_types/" + name);
    }

    private static void palettes() {
        for (String name : new String[] {
            "copper_casing", "refined_radiance_casing", "shadow_steel_casing", "framed_glass",
            "horizontal_framed_glass", "vertical_framed_glass", "tiled_glass", "zinc_ore",
            "deepslate_zinc_ore", "zinc_block", "brass_block", "andesite_alloy_block",
            "industrial_iron_block", "weathered_iron_block", "raw_zinc_block", "experience_block",
            "rose_quartz_block", "rose_quartz_tiles",
            "small_rose_quartz_tiles" }) {
            blockModel(name);
        }
        for (String name : new String[] {
            "copper_casing", "refined_radiance_casing", "shadow_steel_casing", "framed_glass",
            "horizontal_framed_glass", "vertical_framed_glass", "tiled_glass", "zinc_ore",
            "deepslate_zinc_ore", "zinc_block", "brass_block", "andesite_alloy_block",
            "industrial_iron_block", "weathered_iron_block", "raw_zinc_block", "experience_block",
            "rose_quartz_block", "rose_quartz_tiles", "small_rose_quartz_tiles" }) {
            itemModel(name);
        }
        for (String texture : new String[] {
            "copper_casing", "deepslate_zinc_ore", "industrial_iron_block",
            "industrial_iron_block_top", "raw_zinc_block", "refined_radiance_casing",
            "shadow_steel_casing", "weathered_iron_block", "weathered_iron_block_top",
            "zinc_block", "zinc_ore" }) {
            blockTexture(texture);
        }
        animatedBlockTexture("experience_block");
        for (String texture : new String[] {
            "framed_glass", "horizontal_framed_glass", "vertical_framed_glass", "tiled_glass",
            "rose_quartz_side", "rose_quartz_top",
            "rose_quartz_tiles", "small_rose_quartz_tiles" }) {
            blockTexture("palettes/" + texture);
        }
    }

    private static void gauges() {
        blockModel("gauge/base");
        blockModel("gauge/base_wall");
        blockModel("gauge/dial");
        blockModel("gauge/indicator");
        blockModel("gauge/speedometer/head");
        blockModel("gauge/speedometer/item");
        blockModel("gauge/stressometer/head");
        blockModel("gauge/stressometer/item");
        itemModel("speedometer");
        itemModel("stressometer");
        blockTexture("gauge");
        blockModel("turntable");
        itemModel("turntable");
        blockModel("nozzle/block");
        blockModel("nozzle/item");
        itemModel("nozzle");
        blockTexture("net");
    }

    private static void blazeBurner() {
        obj("blaze_burner/blaze_cage");
        // Entity models load from under block/, while the hat's parent is looked up as written.
        VERBATIM.add("assets/create/models/entity/train_hat.json");
        RENAMED.put("assets/create/models/entity/train_hat.json", "assets/create/models/block/entity/train_hat.json");
        VERBATIM.add("assets/create/models/entity/logistics_hat.json");
        RENAMED.put("assets/create/models/entity/logistics_hat.json",
            "assets/create/models/block/entity/logistics_hat.json");
        VERBATIM.add("assets/create/textures/entity/train_hat.png");
        VERBATIM.add("assets/create/textures/entity/logistics_hat.png");
        blockModel("blaze_burner/block");
        itemModel("empty_blaze_burner");
        blockTexture("blaze_heater_brazier");

        // The blaze itself and what floats or burns around it, all drawn by the renderer.
        for (String part : new String[] { "blaze/inert", "blaze/idle", "blaze/active", "blaze/super",
            "blaze/super_active", "goggles", "goggles_small" }) {
            blockModel("blaze_burner/" + part);
        }
        obj("blaze_burner/blaze_flame");
        for (String rods : new String[] { "blaze_rods_small", "blaze_rods_large" }) {
            VERBATIM.add("assets/create/models/block/blaze_burner/" + rods + ".obj");
        }
        VERBATIM.add("assets/create/models/block/blaze_burner/blaze_rods.mtl");
        for (String texture : new String[] { "blaze_inert", "blaze_active", "blaze_super",
            "blaze_super_active", "blaze_burner_flame", "blaze_burner_flame_scroll",
            "blaze_burner_flame_superheated_scroll" }) {
            blockTexture(texture);
        }

        // The burner item with its blaze showing.
        obj("blaze_burner/item");
        blockModel("blaze_burner/block_with_blaze");
        itemModel("blaze_burner");
        blockTexture("blaze_idle");

        // The empty burner with a fire in it, and the blue flame particle.
        obj("blaze_burner/campfire");
        blockTexture("blaze_heater_brazier_soul");
        for (String fire : new String[] { "block/campfire_fire", "block/soul_campfire_fire" }) {
            vanillaTexture("1.21.1", fire);
            VANILLA.get("1.21.1").add("assets/minecraft/textures/" + fire + ".png.mcmeta");
        }
        vanillaTexture("1.21.1", "particle/soul_fire_flame");
    }

    private static void fluids() {
        blockModel("fluid_pipe/core_x");
        blockModel("fluid_pipe/core_y");
        blockModel("fluid_pipe/core_z");
        blockModel("fluid_pipe/window");
        blockModel("fluid_pipe/item");
        blockModel("fluid_pipe/casing");
        for (String part : new String[] {"connection", "rim_connector", "rim", "drain"}) {
            for (EnumFacing side : EnumFacing.VALUES) {
                blockModel("fluid_pipe/" + part + "/" + side.getName());
            }
        }
        blockModel("fluid_pipe/d_x");
        blockModel("fluid_pipe/l_x");
        blockModel("fluid_pipe/r_x");
        blockModel("fluid_pipe/u_x");
        blockModel("fluid_pipe/ld_x");
        blockModel("fluid_pipe/lr_x");
        blockModel("fluid_pipe/lu_x");
        blockModel("fluid_pipe/rd_x");
        blockModel("fluid_pipe/ru_x");
        blockModel("fluid_pipe/ud_x");
        blockModel("fluid_pipe/d_y");
        blockModel("fluid_pipe/l_y");
        blockModel("fluid_pipe/r_y");
        blockModel("fluid_pipe/u_y");
        blockModel("fluid_pipe/ld_y");
        blockModel("fluid_pipe/lr_y");
        blockModel("fluid_pipe/lu_y");
        blockModel("fluid_pipe/rd_y");
        blockModel("fluid_pipe/ru_y");
        blockModel("fluid_pipe/ud_y");
        blockModel("fluid_pipe/d_z");
        blockModel("fluid_pipe/l_z");
        blockModel("fluid_pipe/r_z");
        blockModel("fluid_pipe/u_z");
        blockModel("fluid_pipe/ld_z");
        blockModel("fluid_pipe/lr_z");
        blockModel("fluid_pipe/lu_z");
        blockModel("fluid_pipe/rd_z");
        blockModel("fluid_pipe/ru_z");
        blockModel("fluid_pipe/ud_z");
        for (EnumFacing side : EnumFacing.VALUES) {
            blockModel("fluid_pipe/connection/" + side);
            blockModel("fluid_pipe/rim_connector/" + side);
        }
        itemModel("fluid_pipe");
        blockModel("encased_fluid_pipe/block_flat");
        blockModel("encased_fluid_pipe/block_open");
        blockModel("mechanical_pump/block");
        blockModel("mechanical_pump/cog");
        blockModel("mechanical_pump/item");
        itemModel("mechanical_pump");
        blockModel("spout/block");
        blockModel("spout/top");
        blockModel("spout/middle");
        blockModel("spout/bottom");
        blockModel("spout/item");
        itemModel("spout");
        blockModel("item_drain");
        itemModel("item_drain");
        for (String part : new String[] {"single", "top", "middle", "bottom"}) {
            blockModel("fluid_tank/block_" + part);
            blockModel("fluid_tank/block_" + part + "_window");
            blockModel("creative_" + part);
            blockModel("creative_" + part + "_window");
            for (String corner : new String[] {"nw", "sw", "ne", "se"}) {
                blockModel("fluid_tank/block_" + part + "_window_" + corner);
                blockModel("creative_" + part + "_window_" + corner);
            }
        }
        itemModel("fluid_tank");
        itemModel("creative_fluid_tank");
        blockTexture("copper_casing");
        blockTexture("copper_underside");
        blockTexture("creative_casing");
        blockTexture("creative_fluid_tank");
        blockTexture("creative_fluid_tank_window");
        blockTexture("creative_fluid_tank_window_single");
        blockTexture("creative_casing_connected");
        blockTexture("creative_fluid_tank_connected");
        blockTexture("fluid_tank_connected");
        blockTexture("fluid_tank_inner_connected");
        blockTexture("fluid_tank_top_connected");
        blockTexture("encased_pipe");
        blockTexture("fluid_tank");
        blockTexture("fluid_tank_inner");
        blockTexture("fluid_tank_top");
        blockTexture("fluid_tank_window");
        blockTexture("fluid_tank_window_single");
        blockTexture("glass_fluid_pipe");
        blockTexture("item_drain_side");
        blockTexture("item_drain_top");
        blockTexture("pipes");
        blockTexture("pipes_connected");
        blockTexture("pump");
        blockTexture("spout");
        blockTexture("spout_nozzle");
    }

    private static void displayBoard() {
        blockModel("display_board/block");
        blockModel("display_board/item");
        itemModel("display_board");
        blockTexture("flap_display_front");
        blockTexture("flap_display_inside");
        blockTexture("flap_display_side");
        blockTexture("flap_display_top");
        blockTexture("dark_metal_block");
    }

    private static void mechanicalArm() {
        for (String model : new String[] {"block", "item", "base", "lower_body", "upper_body",
            "claw_base", "claw_base_goggles", "upper_claw_grip", "lower_claw_grip", "cog"}) {
            blockModel("mechanical_arm/" + model);
        }
        itemModel("mechanical_arm");
        blockTexture("mechanical_arm");
        blockTexture("hat_test");
        blockTexture("elevator_pulley");
    }

    private static void mechanicalCrafter() {
        blockModel("mechanical_crafter/block");
        blockModel("mechanical_crafter/item");
        blockModel("mechanical_crafter/lid");
        blockModel("mechanical_crafter/arrow");
        blockModel("mechanical_crafter/belt");
        blockModel("mechanical_crafter/belt_animated");
        itemModel("mechanical_crafter");
        blockTexture("crafter_side");
        blockTexture("crafter_side_connected");
        blockTexture("crafter_thingies");
    }

    private static void tableCloths() {
        blockModel("table_cloth/block");
        blockModel("table_cloth/item");
        blockModel("table_cloth/price_tag_top");
        for (String corner : new String[] { "south_west", "north_west", "north_east", "south_east" }) {
            blockModel("table_cloth/" + corner);
        }
        blockTexture("table_cloth/price_tag");
        for (String name : CLOTH_NAMES) {
            blockModel(name + "_table_cloth");
            itemModel(name + "_table_cloth");
            blockTexture("table_cloth/" + name);
        }
    }

    private static void factoryGauge() {
        blockModel("factory_gauge/item");
        for (String part : new String[] { "panel", "panel_with_bulb", "panel_restocker",
            "panel_restocker_with_bulb", "bulb_light", "bulb_red" }) {
            blockModel("factory_gauge/" + part);
        }
        itemModel("factory_gauge");
        blockTexture("factory_panel");
        blockTexture("factory_panel_packager_mode");
        for (String side : new String[] { "north", "south", "east", "west" }) {
            for (String kind : new String[] { "arrow_", "line_", "dotted_" }) {
                blockModel("factory_gauge/connections/" + kind + side);
            }
        }
        blockTexture("factory_panel_connections");
        blockTexture("factory_panel_dotted_connections");
        blockTexture("factory_panel_connections_animated");
        VERBATIM.add(
            "assets/create/textures/block/factory_panel_connections_animated.png.mcmeta");
    }

    private static void redstoneRequester() {
        blockModel("redstone_requester/block");
        blockModel("redstone_requester/block_powered");
        itemModel("redstone_requester");
        blockTexture("redstone_requester");
        blockTexture("redstone_requester_unpowered");
        blockTexture("redstone_requester_powered");
    }

    private static void packagePorts() {
        blockModel("package_frogport/block");
        blockModel("package_frogport/item");
        itemModel("package_frogport");
        blockTexture("port");
        blockTexture("port2");
        blockTexture("vault/vault_top_small");

        blockModel("package_postbox/flag");
        blockModel("package_postbox/block_closed");
        blockModel("package_postbox/block_open");
        blockModel("package_postbox/item");
        for (String color : DYE_NAMES) {
            blockModel(color + "_postbox_closed");
            blockModel(color + "_postbox_open");
            itemModel(color + "_postbox");
            blockTexture("post_box/post_box_" + color);
            blockTexture("post_box/post_box_" + color + "_closed");
            blockTexture("post_box/post_box_" + color + "_open");
        }
    }

    private static void toolbox() {
        blockModel("toolbox/block");
        blockModel("toolbox/drawer");
        blockModel("toolbox/item");
        for (String color : DYE_NAMES) {
            blockModel(color + "_toolbox");
            blockModel("toolbox/lid/" + color);
            itemModel(color + "_toolbox");
            blockTexture("toolbox/" + color);
        }
        VERBATIM.add("assets/create/textures/gui/toolbox.png");
        VERBATIM.add("assets/create/textures/gui/player_inventory.png");
        vanillaTexture("1.21.1", "block/dark_oak_planks");
    }

    private static void superGlue() {
        itemModel("super_glue");
        VERBATIM.add("assets/create/textures/item/super_glue.png");
    }

    private static void sticker() {
        blockState("sticker");
        blockModel("sticker/block");
        blockModel("sticker/block_powered");
        blockModel("sticker/head");
        blockModel("sticker/item");
        itemModel("sticker");
        blockTexture("sticker");
        blockTexture("sticker_side");
        blockTexture("sticker_side_powered");
        blockTexture("piston_bottom");
        vanillaTexture("1.21.1", "block/piston_side");
        vanillaTexture("1.21.1", "block/piston_bottom");
        vanillaTexture("1.21.1", "block/piston_inner");
    }

    private static void vanillaTexture(String version, String path) {
        VANILLA.computeIfAbsent(version, ignored -> new ArrayList<>())
            .add("assets/minecraft/textures/" + path + ".png");
    }

    /**
     * Resolved from the jar with {@code tools/asset-manifest.sh} plus the models' own parent and
     * texture references, so nothing here is guessed.
     */
    private static void relays() {
        blockState("shaft");
        blockState("cogwheel");
        blockState("large_cogwheel");
        blockState("creative_motor");

        blockModel("shaft");
        blockModel("cogwheel");
        blockModel("cogwheel_shaft");
        blockModel("large_cogwheel");
        blockModel("large_cogwheel_shaftless");
        blockModel("large_wheels");
        blockModel("creative_motor/block");
        blockModel("creative_motor/block_vertical");
        blockModel("creative_motor/item");

        itemModel("shaft");
        itemModel("cogwheel");
        itemModel("large_cogwheel");
        itemModel("creative_motor");

        blockTexture("axis");
        blockTexture("axis_top");
        blockTexture("cogwheel");
        blockTexture("cogwheel_axis");
        blockTexture("large_cogwheel");
        blockTexture("creative_casing");
        blockTexture("creative_motor");
        blockTexture("flap_display_front");

        // Create's cogwheel models name vanilla 1.21 textures, which 1.12.2 has no equivalent of,
        // so they come from the modern client jar at the path the models ask for.
        vanillaTexture("1.21.1", "block/stripped_spruce_log");
        vanillaTexture("1.21.1", "block/stripped_spruce_log_top");
    }

    private static void transmission() {
        blockState("gearbox");
        blockState("clutch");
        blockState("gearshift");

        blockModel("gearbox/block");
        blockModel("gearbox/item");
        blockModel("clutch/block");
        blockModel("clutch/block_powered");
        blockModel("clutch/item");
        blockModel("gearshift/block");
        blockModel("gearshift/block_powered");
        blockModel("gearshift/item");

        itemModel("gearbox");
        itemModel("clutch");
        itemModel("gearshift");

        blockTexture("andesite_casing");
        blockTexture("gearbox");
        blockTexture("clutch_off");
        blockTexture("clutch_on");
        blockTexture("gearshift_off");
        blockTexture("gearshift_on");
        blockTexture("funnel/andesite_funnel_frame");
    }

    /**
     * The casing blockstates are not fetched. Create writes their single variant under the key
     * {@code ""}, which 1.12.2 never looks up, so Prompt ships its own two files keyed
     * {@code "normal"} instead. Everything else comes from the jar.
     */
    private static void encasing() {
        blockState("andesite_encased_shaft");
        blockState("brass_encased_shaft");
        blockState("andesite_encased_cogwheel");
        blockState("brass_encased_cogwheel");
        blockState("andesite_encased_large_cogwheel");
        blockState("brass_encased_large_cogwheel");

        blockModel("andesite_casing");
        blockModel("brass_casing");
        blockModel("encased_shaft/block");
        blockModel("encased_shaft/block_andesite");
        blockModel("encased_shaft/block_brass");
        blockModel("encased_shaft/item");
        blockModel("encased_shaft/item_andesite");
        blockModel("encased_shaft/item_brass");
        blockModel("encased_cogwheel/block");
        blockModel("encased_cogwheel/block_top");
        blockModel("encased_cogwheel/block_bottom");
        blockModel("encased_cogwheel/block_top_bottom");
        blockModel("encased_cogwheel/item");
        blockModel("encased_large_cogwheel/block");
        blockModel("encased_large_cogwheel/block_top");
        blockModel("encased_large_cogwheel/block_bottom");
        blockModel("encased_large_cogwheel/block_top_bottom");
        blockModel("encased_large_cogwheel/item");

        for (String casing : new String[] { "andesite", "brass" }) {
            for (String cog : new String[] { "encased_cogwheel", "encased_large_cogwheel" }) {
                blockModel(casing + "_" + cog);
                blockModel(casing + "_" + cog + "_top");
                blockModel(casing + "_" + cog + "_bottom");
                blockModel(casing + "_" + cog + "_top_bottom");
            }
        }

        itemModel("andesite_casing");
        itemModel("brass_casing");
        itemModel("andesite_encased_shaft");
        itemModel("brass_encased_shaft");
        itemModel("andesite_encased_cogwheel");
        itemModel("brass_encased_cogwheel");
        itemModel("andesite_encased_large_cogwheel");
        itemModel("brass_encased_large_cogwheel");

        blockTexture("brass_casing");
        blockTexture("brass_gearbox");
        blockTexture("andesite_encased_cogwheel_side");
        blockTexture("andesite_encased_cogwheel_side_connected");
        blockTexture("brass_encased_cogwheel_side");
        blockTexture("brass_encased_cogwheel_side_connected");

        vanillaTexture("1.21.1", "block/stripped_dark_oak_log_top");
    }

    private static void chainDrive() {
        blockState("encased_chain_drive");
        blockState("adjustable_chain_gearshift");

        blockModel("encased_chain_drive/single");
        blockModel("encased_chain_drive/end_horizontal");
        blockModel("encased_chain_drive/middle_horizontal");
        blockModel("encased_chain_drive/end_vertical");
        blockModel("encased_chain_drive/middle_vertical");
        blockModel("encased_chain_drive/item");

        for (String section : new String[] { "single", "end_horizontal", "middle_horizontal",
            "end_vertical", "middle_vertical" }) {
            blockModel("adjustable_chain_gearshift_" + section);
            blockModel("adjustable_chain_gearshift_" + section + "_powered");
        }

        itemModel("encased_chain_drive");
        itemModel("adjustable_chain_gearshift");

        blockTexture("encased_chain_drive");
        blockTexture("encased_chain_drive_end");
        blockTexture("encased_chain_drive_middle");
        blockTexture("adjustable_chain_gearshift");
        blockTexture("adjustable_chain_gearshift_powered");
    }

    /**
     * The belt blockstates are Prompt's own files. Create keys its on a slope property that
     * 1.12.2 has no room for, and maps every uncased variant to the same empty model anyway, so
     * there is nothing in its file worth fetching.
     */
    /**
     * The blockstates are Prompt's own, because Create keys its on properties 1.12.2 has no room
     * for.
     */
    private static void track() {
        blockTexture("standard_track");
        blockTexture("standard_track_mip");
        blockTexture("standard_track_crossing");
        for (String part : new String[] { "tie", "segment_left", "segment_right" }) {
            VERBATIM.add("assets/create/models/block/track/" + part + ".obj");
        }
        VERBATIM.add("assets/create/models/block/track/track.mtl");
        for (String shape : new String[] { "z_ortho", "x_ortho", "cross_ortho" }) {
            blockModel("track/" + shape);
        }
        for (String shape : new String[] { "diag", "diag_2", "cross_diag", "cross_d1_xo",
            "cross_d1_zo", "cross_d2_xo", "cross_d2_zo" }) {
            VERBATIM.add("assets/create/models/block/track/" + shape + ".obj");
        }
        obj("track/ascending");
        for (String marker : new String[] { "station", "signal", "observer", "assembling" }) {
            blockModel("track_overlay/" + marker);
        }
        blockTexture("track_station_indicator");
        blockTexture("track_assembly_overlay");
        blockTexture("track_signal_indicator");
        blockTexture("observer_indicator");
        blockTexture("depot_top");
        ingredient("track");
    }

    /**
     * The bogey parts are OBJs, loaded by path, so each one needs its material file too. The
     * anchor on top is a plain cube model and comes from the jar unchanged.
     */
    private static void bogeys() {
        blockModel("track/bogey/top");
        blockModel("track/bogey/textures");
        blockModel("track/bogey/coupling_head");
        blockModel("track/bogey/coupling_cable");

        for (String part : new String[] { "bogey_frame", "bogey_wheel", "bogey_drive",
            "bogey_drive_belt", "bogey_drive_piston", "bogey_drive_wheel",
            "bogey_drive_wheel_pin" }) {
            obj("track/bogey/" + part);
        }

        blockTexture("bogey/belt");
        blockTexture("bogey/belt_scroll");
        blockTexture("bogey/frame");
        blockTexture("bogey/frame2");
        blockTexture("bogey/piston");
        blockTexture("bogey/wheel");
        blockTexture("bogey/top");
        blockTexture("bogey/particle");

        // The casing's own model is Prompt's: Create generates it at build time with a
        // connected-texture loader the 1.12.2 pipeline has no reader for.
        blockTexture("railway_casing");
        blockTexture("railway_casing_side");
        for (String casing : new String[] {"andesite_casing", "brass_casing", "copper_casing",
            "shadow_steel_casing", "refined_radiance_casing", "railway_casing", "railway_casing_side",
            "andesite_encased_cogwheel_side", "brass_encased_cogwheel_side"}) {
            blockTexture(casing + "_connected");
        }
    }

    /**
     * The station, signal and observer boxes are plain element models and come from the jar as
     * they are. The signal lamp is Prompt's own: Create draws its lamp cubes from a block entity
     * renderer, so there is no model in the jar sized to sit on the box.
     */
    private static void trackPoints() {
        blockModel("track_station/block");
        blockModel("track_station/item");
        blockModel("track_station/flag_on");
        blockModel("track_station/flag_off");
        blockModel("track_station/flag_assemble");
        itemModel("track_station");
        blockTexture("indicator/0");
        blockTexture("indicator/6");
        blockModel("track_signal/block_entry_signal");
        blockModel("track_signal/block_cross_signal");
        blockTexture("chain_signal_box");
        blockTexture("chain_signal_box_top");
        blockTexture("signal_glow_3");
        blockModel("track_observer/block");
        blockModel("track_observer/block_powered");

        blockTexture("station");
        blockTexture("signal_box");
        blockTexture("signal_box_top");
        blockTexture("observer_box");
        blockTexture("observer_box_powered");
        blockTexture("train_observer_top");
        blockTexture("signal_glow");
        blockTexture("signal_glow_2");
    }

    private static void belts() {
        blockModel("belt/particle");
        blockModel("belt/start");
        blockModel("belt/middle");
        blockModel("belt/end");
        blockModel("belt/start_bottom");
        blockModel("belt/middle_bottom");
        blockModel("belt/end_bottom");
        blockModel("belt/diagonal_start");
        blockModel("belt/diagonal_middle");
        blockModel("belt/diagonal_end");
        blockModel("belt_pulley");
        for (String run : new String[] { "horizontal", "diagonal", "sideways" }) {
            for (String part : new String[] { "start", "middle", "end", "pulley" }) {
                blockModel("belt_casing/" + run + "_" + part);
            }
        }
        for (String metal : new String[] { "andesite", "brass" }) {
            blockModel("belt_cover/" + metal + "_belt_cover_x");
            blockModel("belt_cover/" + metal + "_belt_cover_z");
            blockTexture(metal + "_belt_cover");
        }
        blockTexture("belt/brass_belt_casing");
        for (String color : DYE_NAMES) {
            blockTexture("belt/" + color + "_scroll");
            blockTexture("belt/" + color + "_diagonal_scroll");
        }

        itemModel("belt_connector");

        blockTexture("belt");
        blockTexture("belt_offset");
        blockTexture("belt_diagonal");
        blockTexture("belt_scroll");
        blockTexture("belt_diagonal_scroll");
        VERBATIM.add("assets/create/textures/item/belt_connector.png");

        vanillaTexture("1.21.1", "block/dark_oak_log");
        vanillaTexture("1.21.1", "block/dark_oak_log_top");
    }

    private static void languages() {
        for (String language : LANGUAGES) {
            VERBATIM.add("assets/create/lang/" + language + ".json");
        }
    }

    /** The sheets the screens and overlays are cut from, less the three their own blocks bring. */
    private static void guiTextures() {
        for (String sheet : new String[] {
            "assemble", "curiosities", "curiosities_2", "display_link", "factory_gauge", "filters",
            "filters_2", "frogport_and_mailbox", "icons", "jei/widgets", "logo", "overlay",
            "platform_icons/curseforge", "platform_icons/modrinth", "requester", "schedule",
            "schedule_2", "schematics", "schematics_2", "sequencer", "stock_keeper",
            "stock_keeper_categories", "threshold_switch", "trainmap_sprite_sheet",
            "value_settings", "widgets" }) {
            VERBATIM.add("assets/create/textures/gui/" + sheet + ".png");
        }
        VERBATIM.add("assets/create/textures/map/decorations/station.png");
    }

    /** The recordings alone. Prompt's own {@code sounds.json} names them. */
    private static void sounds() {
        for (String name : new String[] {
            "cardboard_bonk", "chiff", "clipboard_check", "clipboard_erase", "cogs", "confirm_2", "desk_bell",
            "frogport_catch", "frogport_catch_1", "frogport_catch_2", "frogport_catch_3", "frogport_close",
            "fwoomp", "haunted_bell_convert", "haunted_bell_use", "sanding_long", "sanding_short",
            "sanding_short_1", "spout", "spout_1", "spout_2", "spout_3", "steam", "stock_link",
            "stock_ticker_request", "stock_ticker_trade", "train", "train2", "train3", "whistle", "whistle_high",
            "whistle_low", "whistle_train", "whistle_train_low", "whistle_train_manual", "whistle_train_manual_end",
            "whistle_train_manual_low", "whistle_train_manual_low_end"
        }) {
            VERBATIM.add("assets/create/sounds/" + name + ".ogg");
        }
    }
}
