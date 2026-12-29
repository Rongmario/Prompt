/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import zone.rong.prompt.content.kinetics.belt.BeltPart;
import net.minecraftforge.client.model.IModel;
import java.util.function.UnaryOperator;
import net.minecraft.util.EnumFacing;
import java.util.stream.IntStream;
import java.util.HashMap;
import java.util.Map;

import javax.annotation.Nullable;

import com.google.common.collect.ImmutableMap;

import net.minecraft.item.EnumDyeColor;
import java.util.EnumMap;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.logistics.box.PackageStyles;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.backport.render.PartialModel;
import zone.rong.prompt.foundation.utility.DyeNames;

/**
 * Models a renderer draws itself. Mirrors Create's own {@code AllPartialModels}.
 *
 * <p>Their textures are listed here too, because nothing else asks the atlas for them. A model the
 * chunk renderer never picks is never scanned for textures, so the stitch has to be told.
 */
@SideOnly(Side.CLIENT)
public final class AllPartialModels {

    public static final PartialModel STATION_ON = block("track_station/flag_on");
    public static final PartialModel STATION_OFF = block("track_station/flag_off");
    public static final PartialModel STATION_ASSEMBLE = block("track_station/flag_assemble");
    public static final PartialModel BELT_START = block("belt/start");
    public static final PartialModel BELT_MIDDLE = block("belt/middle");
    public static final PartialModel BELT_END = block("belt/end");
    public static final PartialModel BELT_START_BOTTOM = block("belt/start_bottom");
    public static final PartialModel BELT_MIDDLE_BOTTOM = block("belt/middle_bottom");
    public static final PartialModel BELT_END_BOTTOM = block("belt/end_bottom");
    public static final PartialModel BELT_DIAGONAL_START = block("belt/diagonal_start");
    public static final PartialModel BELT_DIAGONAL_MIDDLE = block("belt/diagonal_middle");
    public static final PartialModel BELT_DIAGONAL_END = block("belt/diagonal_end");
    public static final PartialModel BELT_PULLEY = block("belt_pulley");
    public static final PartialModel SCHEMATICANNON_CONNECTOR = block("schematicannon/connector");
    public static final PartialModel SCHEMATICANNON_PIPE = block("schematicannon/pipe");

    public static final PartialModel TRAIN_CONTROLS_COVER = block("controls/train/cover");
    public static final PartialModel TRAIN_CONTROLS_LEVER = block("controls/train/lever");
    public static final PartialModel CONTRAPTION_CONTROLS_BUTTON = block("contraption_controls/button");
    public static final PartialModel[] CONTRAPTION_CONTROLS_INDICATORS = IntStream.range(0, 8)
        .mapToObj(step -> block("contraption_controls/indicator_" + step))
        .toArray(PartialModel[]::new);

    public static final PartialModel FUNNEL_FLAP = block("funnel/flap");

    public static final PartialModel BELT_FUNNEL_FLAP = block("belt_funnel/flap");

    public static final PartialModel BELT_TUNNEL_FLAP = block("belt_tunnel/flap");

    public static final PartialModel EJECTOR_TOP = block("weighted_ejector/top");

    public static final PartialModel ARM_COG = block("mechanical_arm/cog");
    public static final PartialModel ARM_BASE = block("mechanical_arm/base");
    public static final PartialModel ARM_LOWER_BODY = block("mechanical_arm/lower_body");
    public static final PartialModel ARM_UPPER_BODY = block("mechanical_arm/upper_body");
    public static final PartialModel ARM_CLAW_BASE = block("mechanical_arm/claw_base");
    public static final PartialModel ARM_CLAW_BASE_GOGGLES = block("mechanical_arm/claw_base_goggles");
    public static final PartialModel ARM_CLAW_GRIP_UPPER =
        block("mechanical_arm/upper_claw_grip");
    public static final PartialModel ARM_CLAW_GRIP_LOWER =
        block("mechanical_arm/lower_claw_grip");

    public static final PartialModel MECHANICAL_PUMP_COG = block("mechanical_pump/cog");

    public static final PartialModel FLUID_PIPE_CASING = block("fluid_pipe/casing");

    public static final PartialModel SPOUT_TOP = block("spout/top");

    public static final PartialModel SPOUT_MIDDLE = block("spout/middle");

    public static final PartialModel SPOUT_BOTTOM = block("spout/bottom");

    public static final PartialModel ENGINE_PISTON = block("steam_engine/piston");

    public static final PartialModel ENGINE_LINKAGE = block("steam_engine/linkage");

    public static final PartialModel ENGINE_CONNECTOR = block("steam_engine/shaft_connector");

    public static final PartialModel BOILER_GAUGE = block("steam_engine/gauge");

    public static final PartialModel BOILER_GAUGE_DIAL = block("steam_engine/gauge_dial");

    public static final PartialModel ANDESITE_BELT_COVER_X = block("belt_cover/andesite_belt_cover_x");

    public static final PartialModel ANDESITE_BELT_COVER_Z = block("belt_cover/andesite_belt_cover_z");

    public static final PartialModel BRASS_BELT_COVER_X = block("belt_cover/brass_belt_cover_x");

    public static final PartialModel BRASS_BELT_COVER_Z = block("belt_cover/brass_belt_cover_z");

    public static final PartialModel COPPER_BACKTANK_SHAFT = block("copper_backtank/block_shaft_input");

    public static final PartialModel COPPER_BACKTANK_COGS = block("copper_backtank/block_cogs");

    public static final PartialModel NETHERITE_BACKTANK_SHAFT = block("netherite_backtank/block_shaft_input");

    public static final PartialModel NETHERITE_BACKTANK_COGS = block("netherite_backtank/block_cogs");

    public static final PartialModel FLUID_VALVE_POINTER = block("fluid_valve/pointer");

    public static final PartialModel MECHANICAL_CRAFTER_LID = block("mechanical_crafter/lid");
    public static final PartialModel MECHANICAL_CRAFTER_ARROW = block("mechanical_crafter/arrow");
    public static final PartialModel MECHANICAL_CRAFTER_BELT_FRAME = block("mechanical_crafter/belt");
    public static final PartialModel MECHANICAL_CRAFTER_BELT = block("mechanical_crafter/belt_animated");

    /**
     * An OBJ, so it is loaded by file path and its materials are wired to textures here rather
     * than through a model JSON. {@code flip-v} matches the exporter's texture origin, and the
     * keys carry the material file's own {@code #} prefix, which is what the loader matches on.
     */
    public static final PartialModel BLAZE_INERT = block("blaze_burner/blaze/inert");
    public static final PartialModel BLAZE_IDLE = block("blaze_burner/blaze/idle");
    public static final PartialModel BLAZE_ACTIVE = block("blaze_burner/blaze/active");
    public static final PartialModel BLAZE_SUPER = block("blaze_burner/blaze/super");
    public static final PartialModel BLAZE_SUPER_ACTIVE = block("blaze_burner/blaze/super_active");
    public static final PartialModel TRAIN_HAT = PartialModel.of(Prompt.ID, "entity/train_hat");

    public static final PartialModel LOGISTICS_HAT =
        PartialModel.of(Prompt.ID, "entity/logistics_hat");
    public static final PartialModel BLAZE_GOGGLES = block("blaze_burner/goggles");
    public static final PartialModel BLAZE_GOGGLES_SMALL = block("blaze_burner/goggles_small");
    public static final PartialModel BLAZE_FLAME = burnerPart("blaze_flame", "blaze_burner_flame");
    public static final PartialModel BLAZE_RODS = burnerPart("blaze_rods_small", "blaze_active");
    public static final PartialModel BLAZE_RODS_2 = burnerPart("blaze_rods_large", "blaze_active");
    public static final PartialModel BLAZE_SUPER_RODS = burnerPart("blaze_rods_small", "blaze_super");
    public static final PartialModel BLAZE_SUPER_RODS_2 = burnerPart("blaze_rods_large", "blaze_super");

    public static final PartialModel WATER_WHEEL =
        wheel("block/water_wheel/water_wheel.obj");

    public static final PartialModel LARGE_WATER_WHEEL =
        wheel("block/large_water_wheel/waterwheel_large.obj");

    public static final PartialModel LARGE_WATER_WHEEL_EXTENSION =
        wheel("block/large_water_wheel/waterwheel_large_extension.obj");

    /**
     * The press housing model leaves the shaft out, so the renderer draws it from here.
     */
    public static final PartialModel SHAFT = block("shaft");

    public static final PartialModel MECHANICAL_PRESS_HEAD = block("mechanical_press/head");

    public static final PartialModel CHAIN_CONVEYOR_SHAFT = conveyor("conveyor_shaft");
    public static final PartialModel CHAIN_CONVEYOR_WHEEL = conveyor("conveyor_wheel");
    public static final PartialModel CHAIN_CONVEYOR_GUARD = conveyor("conveyor_ports");

    public static final PartialModel POSTBOX_FLAG = block("package_postbox/flag");

    public static final PartialModel TABLE_CLOTH_PRICE_TOP = block("table_cloth/price_tag_top");
    public static final PartialModel TABLE_CLOTH_SOUTH_WEST = block("table_cloth/south_west");
    public static final PartialModel TABLE_CLOTH_NORTH_WEST = block("table_cloth/north_west");
    public static final PartialModel TABLE_CLOTH_NORTH_EAST = block("table_cloth/north_east");
    public static final PartialModel TABLE_CLOTH_SOUTH_EAST = block("table_cloth/south_east");
    public static final PartialModel PACKAGER_HATCH_OPEN = block("packager/hatch_open");
    public static final PartialModel PACKAGER_HATCH_CLOSED = block("packager/hatch_closed");
    public static final PartialModel PACKAGER_TRAY_REGULAR = block("packager/tray");
    public static final PartialModel PACKAGER_TRAY_DEFRAG = block("repackager/tray");
    public static final PartialModel FROGPORT_BODY = block("package_frogport/body");
    public static final PartialModel FROGPORT_HEAD = block("package_frogport/head");
    public static final PartialModel FROGPORT_HEAD_GOGGLES =
        block("package_frogport/head_goggles");
    public static final PartialModel FROGPORT_TONGUE = block("package_frogport/tongue");

    private static final Map<String, PartialModel> RIGGING = rigging();

    public static final PartialModel GAUGE_DIAL = block("gauge/dial");
    public static final PartialModel GAUGE_INDICATOR = block("gauge/indicator");
    public static final PartialModel GAUGE_HEAD_SPEED = block("gauge/speedometer/head");
    public static final PartialModel GAUGE_HEAD_STRESS = block("gauge/stressometer/head");

    /** The two leaves of each folding door, by the door's name. */
    public static final Map<String, PartialModel[]> FOLDING_DOORS = Map.of(
        "andesite_door", new PartialModel[] { block("andesite_door/fold_left"), block("andesite_door/fold_right") },
        "copper_door", new PartialModel[] { block("copper_door/fold_left"), block("copper_door/fold_right") });

    public static final PartialModel CUCKOO_HOUR_HAND = block("cuckoo_clock/hour_hand");
    public static final PartialModel CUCKOO_MINUTE_HAND = block("cuckoo_clock/minute_hand");
    public static final PartialModel CUCKOO_LEFT_DOOR = block("cuckoo_clock/left_door");
    public static final PartialModel CUCKOO_RIGHT_DOOR = block("cuckoo_clock/right_door");
    public static final PartialModel CUCKOO_PIG = block("cuckoo_clock/pig");
    public static final PartialModel CUCKOO_CREEPER = block("cuckoo_clock/creeper");

    public static final PartialModel MILLSTONE_COG = block("millstone/inner");

    public static final PartialModel SAW_BLADE_HORIZONTAL_ACTIVE =
        block("mechanical_saw/blade_horizontal_active");
    public static final PartialModel SAW_BLADE_HORIZONTAL_INACTIVE =
        block("mechanical_saw/blade_horizontal_inactive");
    public static final PartialModel SAW_BLADE_HORIZONTAL_REVERSED =
        block("mechanical_saw/blade_horizontal_reversed");
    public static final PartialModel SAW_BLADE_VERTICAL_ACTIVE =
        block("mechanical_saw/blade_vertical_active");
    public static final PartialModel SAW_BLADE_VERTICAL_INACTIVE =
        block("mechanical_saw/blade_vertical_inactive");
    public static final PartialModel SAW_BLADE_VERTICAL_REVERSED =
        block("mechanical_saw/blade_vertical_reversed");

    public static final PartialModel PSI_MIDDLE = block("portable_storage_interface/block_middle");
    public static final PartialModel PSI_MIDDLE_POWERED =
        block("portable_storage_interface/block_middle_powered");
    public static final PartialModel PSI_TOP = block("portable_storage_interface/block_top");
    public static final PartialModel PSI_FLUID_MIDDLE = block("portable_fluid_interface/block_middle");
    public static final PartialModel PSI_FLUID_MIDDLE_POWERED =
        block("portable_fluid_interface/block_middle_powered");
    public static final PartialModel PSI_FLUID_TOP = block("portable_fluid_interface/block_top");

    public static final PartialModel DRILL_HEAD = block("mechanical_drill/head");

    public static final PartialModel DEPLOYER_POLE = block("deployer/pole");
    public static final PartialModel DEPLOYER_HAND_POINTING = block("deployer/hand_pointing");
    public static final PartialModel DEPLOYER_HAND_PUNCHING = block("deployer/hand_punching");
    public static final PartialModel DEPLOYER_HAND_HOLDING = block("deployer/hand_holding");

    public static final PartialModel SHAFT_HALF = block("shaft_half");
    public static final PartialModel ENCASED_FAN_INNER = block("encased_fan/propeller");

    public static final PartialModel SHAFTLESS_COGWHEEL = block("cogwheel_shaftless");
    public static final PartialModel SHAFTLESS_LARGE_COGWHEEL = block("large_cogwheel_shaftless");
    public static final PartialModel COGWHEEL_SHAFT = block("cogwheel_shaft");

    public static final PartialModel FLYWHEEL = PartialModel.of(Prompt.ID,
        "block/flywheel/flywheel_shaftless.obj", model -> model
            .process(ImmutableMap.of("flip-v", "true"))
            .retexture(ImmutableMap.of("#0", "prompt:block/flywheel",
                "#1", "prompt:block/axis", "#2", "prompt:block/axis_top")));

    public static final PartialModel GANTRY_COGS = block("gantry_carriage/wheels");

    public static final PartialModel MECHANICAL_MIXER_POLE = block("mechanical_mixer/pole");
    public static final PartialModel MECHANICAL_MIXER_HEAD = block("mechanical_mixer/head");

    /**
     * The whole wheel, because the block itself draws no chunk geometry.
     */
    public static final PartialModel CRUSHING_WHEEL =
        PartialModel.of(Prompt.ID, "block/crushing_wheel/crushing_wheel.obj", model -> model
            .process(ImmutableMap.of("flip-v", "true"))
            .retexture(ImmutableMap.<String, String>builder()
                .put("#plates", "prompt:block/crushing_wheel_plates")
                .put("#insert", "prompt:block/crushing_wheel_insert")
                .put("#axis", "prompt:block/axis")
                .put("#axis_top", "prompt:block/axis_top")
                .put("#spruce_log_top", "minecraft:block/spruce_log_top")
                .build()));

    public static final PartialModel SPEED_CONTROLLER_BRACKET =
        block("rotation_speed_controller/bracket");

    public static final PartialModel HARVESTER_BLADE = block("mechanical_harvester/blade");

    public static final PartialModel ROLLER_FRAME = block("mechanical_roller/frame");

    /** An OBJ, with its one material pointing at the wheel texture. */
    public static final PartialModel ROLLER_WHEEL =
        PartialModel.of(Prompt.ID, "block/mechanical_roller/wheel.obj", model -> model
            .process(ImmutableMap.of("flip-v", "true"))
            .retexture(ImmutableMap.of("#wheel", "prompt:block/roller_wheel")));

    /**
     * The bogey parts, all OBJs sharing one material file, so they share one texture wiring.
     */
    public static final PartialModel BOGEY_FRAME = bogeyPart("bogey_frame");
    public static final PartialModel SMALL_BOGEY_WHEELS = bogeyPart("bogey_wheel");
    public static final PartialModel BOGEY_DRIVE = bogeyPart("bogey_drive");
    public static final PartialModel BOGEY_DRIVE_BELT = bogeyPart("bogey_drive_belt");
    public static final PartialModel BOGEY_PISTON = bogeyPart("bogey_drive_piston");
    public static final PartialModel LARGE_BOGEY_WHEELS = bogeyPart("bogey_drive_wheel");
    public static final PartialModel BOGEY_PIN = bogeyPart("bogey_drive_wheel_pin");

    public static final PartialModel TRACK_STATION_OVERLAY = block("track_overlay/station");
    public static final PartialModel TRACK_ASSEMBLING_OVERLAY = block("track_overlay/assembling");
    public static final PartialModel TRACK_SIGNAL_OVERLAY = block("track_overlay/signal");
    public static final PartialModel TRACK_OBSERVER_OVERLAY = block("track_overlay/observer");
    public static final PartialModel TRACK_TIE = trackPart("tie");
    public static final PartialModel TRACK_SEGMENT_LEFT = trackPart("segment_left");
    public static final PartialModel TRACK_SEGMENT_RIGHT = trackPart("segment_right");
    public static final PartialModel GIRDER_SEGMENT_TOP = block("metal_girder/segment_top");
    public static final PartialModel GIRDER_SEGMENT_MIDDLE = block("metal_girder/segment_middle");
    public static final PartialModel GIRDER_SEGMENT_BOTTOM = block("metal_girder/segment_bottom");

    public static final PartialModel STICKER_HEAD = block("sticker/head");

    public static final PartialModel COUPLING_ATTACHMENT = block("entity/minecart_coupling/attachment");
    public static final PartialModel COUPLING_RING = block("entity/minecart_coupling/ring");
    public static final PartialModel COUPLING_CONNECTOR = block("entity/minecart_coupling/connector");
    public static final PartialModel TRAIN_COUPLING_HEAD = couplingPart("coupling_head");
    public static final PartialModel TRAIN_COUPLING_CABLE = couplingPart("coupling_cable");

    public static final PartialModel ANALOG_LEVER_HANDLE = block("analog_lever/handle");
    public static final PartialModel ANALOG_LEVER_INDICATOR = block("analog_lever/indicator");
    public static final PartialModel DESK_BELL_PLUNGER = block("desk_bell/plunger");
    public static final PartialModel DESK_BELL_BELL = block("desk_bell/bell");

    public static final PartialModel WHISTLE_MOUTH_SMALL = block("steam_whistle/small_mouth");
    public static final PartialModel WHISTLE_MOUTH_MEDIUM = block("steam_whistle/medium_mouth");
    public static final PartialModel WHISTLE_MOUTH_LARGE = block("steam_whistle/large_mouth");

    public static final PartialModel TOOLBOX_DRAWER = block("toolbox/drawer");

    public static final PartialModel PECULIAR_BELL = block("peculiar_bell");
    public static final PartialModel HAUNTED_BELL = block("haunted_bell");

    public static final Map<EnumDyeColor, PartialModel> TOOLBOX_LIDS = toolboxLids();

    public static final PartialModel BEARING_TOP = block("bearing/top");
    public static final PartialModel BEARING_TOP_WOODEN = block("bearing/top_wooden");

    public static final PartialModel ROPE_COIL = block("rope_pulley/rope_coil");
    public static final PartialModel ROPE_HALF = block("rope_pulley/rope_half");
    public static final PartialModel ROPE_HALF_MAGNET = block("rope_pulley/rope_half_magnet");

    public static final PartialModel HOSE_COIL = block("hose_pulley/hose_coil");
    public static final PartialModel HOSE = block("hose_pulley/rope");
    public static final PartialModel HOSE_MAGNET = block("hose_pulley/pulley_magnet");
    public static final PartialModel HOSE_HALF = block("hose_pulley/rope_half");
    public static final PartialModel HOSE_HALF_MAGNET = block("hose_pulley/rope_half_magnet");

    public static final PartialModel ELEVATOR_COIL = block("elevator_pulley/rope_coil");
    public static final PartialModel ELEVATOR_MAGNET = block("elevator_pulley/pulley_magnet");
    public static final PartialModel ELEVATOR_BELT = block("elevator_pulley/rope");
    public static final PartialModel ELEVATOR_BELT_HALF = block("elevator_pulley/rope_half");

    public static final PartialModel HAND_CRANK_BASE = block("hand_crank/block");
    public static final PartialModel HAND_CRANK_HANDLE = block("hand_crank/handle");

    public static final PartialModel DISPLAY_LINK_GLOW = block("display_link/glow");

    public static final PartialModel SIGNAL_LAMP_RED = block("track_signal/lamp_red");
    public static final PartialModel SIGNAL_LAMP_GREEN = block("track_signal/lamp_green");
    public static final PartialModel SIGNAL_LAMP_YELLOW = block("track_signal/lamp_yellow");
    public static final PartialModel SIGNAL_PANEL = block("track_signal/panel");
    public static final PartialModel SIGNAL_WHITE_CUBE = block("track_signal/white_cube");
    public static final PartialModel SIGNAL_WHITE_GLOW = block("track_signal/white_glow");
    public static final PartialModel SIGNAL_WHITE = block("track_signal/white_tube");
    public static final PartialModel SIGNAL_COMPUTER_WHITE_CUBE = block("track_signal/computer_white_cube");
    public static final PartialModel SIGNAL_COMPUTER_WHITE_GLOW = block("track_signal/computer_white_glow");
    public static final PartialModel SIGNAL_COMPUTER_WHITE = block("track_signal/computer_white_tube");
    public static final PartialModel SIGNAL_COMPUTER_WHITE_BASE =
        block("track_signal/computer_white_tube_base");
    public static final PartialModel SIGNAL_RED_GLOW = block("track_signal/red_glow");
    public static final PartialModel SIGNAL_RED = block("track_signal/red_tube");
    public static final PartialModel SIGNAL_YELLOW_GLOW = block("track_signal/yellow_glow");
    public static final PartialModel SIGNAL_YELLOW = block("track_signal/yellow_tube");

    public static final PartialModel EXTENDO_COG = PartialModel.of(Prompt.ID, "item/extendo_grip/cog");

    public static final PartialModel EXTENDO_THIN_SHORT = PartialModel.of(Prompt.ID, "item/extendo_grip/thin_short");

    public static final PartialModel EXTENDO_THIN_LONG = PartialModel.of(Prompt.ID, "item/extendo_grip/thin_long");

    public static final PartialModel EXTENDO_WIDE_SHORT = PartialModel.of(Prompt.ID, "item/extendo_grip/wide_short");

    public static final PartialModel EXTENDO_WIDE_LONG = PartialModel.of(Prompt.ID, "item/extendo_grip/wide_long");

    public static final PartialModel SYMMETRY_PLANE = block("symmetry_effect/plane");

    public static final PartialModel SYMMETRY_CROSSPLANE = block("symmetry_effect/crossplane");

    public static final PartialModel SYMMETRY_TRIPLEPLANE = block("symmetry_effect/tripleplane");

    public static final PartialModel SYMMETRY_CORE =
        PartialModel.of(Prompt.ID, "item/wand_of_symmetry/core");

    public static final PartialModel SYMMETRY_CORE_GLOW =
        PartialModel.of(Prompt.ID, "item/wand_of_symmetry/core_glow");

    public static final PartialModel SYMMETRY_BITS =
        PartialModel.of(Prompt.ID, "item/wand_of_symmetry/bits");

    public static final PartialModel WORLDSHAPER_CORE =
        PartialModel.of(Prompt.ID, "item/handheld_worldshaper/core");

    public static final PartialModel WORLDSHAPER_CORE_GLOW =
        PartialModel.of(Prompt.ID, "item/handheld_worldshaper/core_glow");

    public static final PartialModel WORLDSHAPER_ACCELERATOR =
        PartialModel.of(Prompt.ID, "item/handheld_worldshaper/accelerator");

    public static final PartialModel WRENCH_GEAR = PartialModel.of(Prompt.ID, "item/wrench/gear");

    public static final PartialModel POTATO_CANNON_COG = PartialModel.of(Prompt.ID, "item/potato_cannon/cog");

    public static final PartialModel LINKED_CONTROLLER_POWERED =
        PartialModel.of(Prompt.ID, "item/linked_controller/powered");

    public static final PartialModel LINKED_CONTROLLER_BUTTON =
        PartialModel.of(Prompt.ID, "item/linked_controller/button");

    public static final PartialModel DIODE_INDICATOR = block("diodes/indicator");

    /**
     * One OBJ per colour, differing only in the single texture its material names.
     */
    private static final Map<EnumDyeColor, PartialModel> VALVE_HANDLES = valveHandles();

    /** A belt's casings, named by how it runs and which part of the run it is, such as "diagonal_end". */
    public static final Map<String, PartialModel> BRASS_BELT_CASINGS = beltCasings(UnaryOperator.identity());

    /** The brass casings' models wearing andesite. Their sheet sits under one of these keys in each. */
    public static final Map<String, PartialModel> ANDESITE_BELT_CASINGS = beltCasings(model -> {
        String sheet = Prompt.ID + ":block/belt/andesite_belt_casing";
        return model.retexture(ImmutableMap.of("3", sheet, "4", sheet, "7", sheet, "10", sheet));
    });

    public static final Map<EnumFacing, PartialModel> PIPE_CONNECTION = pipeParts("connection");
    public static final Map<EnumFacing, PartialModel> PIPE_RIM_CONNECTOR = pipeParts("rim_connector");
    public static final Map<EnumFacing, PartialModel> PIPE_RIM = pipeParts("rim");
    public static final Map<EnumFacing, PartialModel> PIPE_DRAIN = pipeParts("drain");

    private static final ResourceLocation[] TEXTURES = {
        texture("pipes"),
        texture("boiler_gauge"),
        texture("cam_linkage"),
        texture("belt/brass_belt_casing"),
        texture("belt/andesite_belt_casing"),
        texture("brass_belt_cover"),
        texture("andesite_belt_cover"),
        texture("redstone_antenna_powered"),
        texture("hose"),
        texture("hose_pulley_coil"),
        texture("elevator_pulley_coil"),
        texture("elevator_pulley_belt"),
        texture("nixie_tube"),
        texture("signal_glow"),
        texture("signal_glow_2"),
        new ResourceLocation(Prompt.ID, "item/linked_controller_powered"),
        texture("gauge"),
        texture("cuckoo_clock"),
        texture("factory_panel"),
        texture("factory_panel_packager_mode"),
        texture("factory_panel_connections"),
        texture("factory_panel_connections_animated"),
        texture("factory_panel_dotted_connections"),
        texture("belt"),
        texture("belt_offset"),
        texture("belt_diagonal"),
        texture("axis"),
        texture("axis_top"),
        texture("waterwheel_metal"),
        texture("andesite_casing_short"),
        texture("smooth_dark_log_top"),
        texture("mechanical_press_head"),
        texture("mechanical_press_pole"),
        texture("millstone"),
        texture("mixer_base_side"),
        texture("mixer_head"),
        texture("static_saw"),
        new ResourceLocation("block/stonecutter_saw"),
        new ResourceLocation("block/anvil"),
        texture("deployer"),
        texture("fan_blades"),
        texture("harvester"),
        texture("brass_casing"),
        texture("link_details"),
        texture("brass_block"), texture("symmetry_mirror"),
        texture("rotation_speed_controller_bracket"),
        texture("funnel/brass_funnel_neutral"),
        texture("funnel/brass_funnel"),
        texture("funnel/andesite_funnel"),
        texture("weighted_ejector_casing"),
        texture("weighted_ejector_top"),
        texture("weighted_ejector_inner"),
        texture("tunnel/andesite_tunnel"),
        texture("tunnel/andesite_tunnel_top"),
        texture("tunnel/brass_tunnel"),
        texture("tunnel/brass_tunnel_top"),
        texture("roller_metal"),
        texture("roller_wheel"),
        texture("standard_track_mip"),
        texture("standard_track_crossing"),
        texture("track_station_indicator"),
        texture("track_assembly_overlay"),
        texture("station"),
        texture("indicator/0"),
        texture("indicator/6"),
        new ResourceLocation(Prompt.ID, "entity/blueprint_small"),
        texture("track_signal_indicator"),
        texture("observer_indicator"),
        texture("depot_top"),
        texture("roller_casing"),
        texture("andesite_casing_very_short"),
        texture("sticker"),
        texture("bearing_top"),
        texture("mechanical_bearing_side"),
        texture("windmill_bearing_side"),
        texture("rope_pulley_coil"),
        texture("pulley_rope"),
        texture("pulley_magnet"),
        texture("chute_large"),
        new ResourceLocation("block/piston_side"),
        texture("cogwheel"),
        new ResourceLocation("block/stripped_spruce_log_top"),
        texture("crushing_wheel_plates"),
        texture("crushing_wheel_insert"),
        new ResourceLocation("block/spruce_log_top"),
        new ResourceLocation("block/oak_log"),
        new ResourceLocation("block/oak_log_top"),
        new ResourceLocation("block/oak_planks"),
        texture("bogey/belt"),
        texture("bogey/frame"),
        texture("bogey/frame2"),
        texture("bogey/piston"),
        texture("bogey/wheel"),
        new ResourceLocation("block/dark_oak_log"),
        new ResourceLocation("block/dark_oak_log_top"),
        new ResourceLocation("block/stripped_dark_oak_log"),
        new ResourceLocation("block/obsidian"),
        new ResourceLocation("block/white_concrete_powder"),
        new ResourceLocation("block/light_blue_concrete_powder"),
        new ResourceLocation("block/white_stained_glass"),
        new ResourceLocation("block/light_blue_stained_glass"),
        texture("crafter_thingies"),
        texture("mechanical_arm"), texture("hat_test"),
        texture("blaze_inert"), texture("blaze_idle"), texture("blaze_active"), texture("blaze_super"),
        texture("blaze_super_active"), texture("blaze_burner_flame"),
        texture("pump"),
        texture("elevator_pulley"),
        texture("brass_casing"),
        texture("fluid_valve"),
        texture("contraption_controls_indicator"), texture("port"), texture("port2"), texture("froggles"),
        texture("packager_details"), texture("packager_iris_open"), texture("vault/vault_front_small"),
        texture("portable_fluid_interface"), texture("fluid_chute_powered"), texture("copper_casing"),
        texture("table_cloth/price_tag"),
        new ResourceLocation(Prompt.ID, "entity/coupling"),
    };

    private AllPartialModels() {}

    public static PartialModel valveHandle(@Nullable EnumDyeColor color) {
        return VALVE_HANDLES.get(color);
    }

    private static Map<EnumDyeColor, PartialModel> valveHandles() {
        Map<EnumDyeColor, PartialModel> handles = new HashMap<>();
        handles.put(null, valveHandle("copper"));
        for (EnumDyeColor color : EnumDyeColor.values()) {
            handles.put(color, valveHandle(DyeNames.of(color)));
        }
        return handles;
    }

    private static PartialModel valveHandle(String colorName) {
        return PartialModel.of(Prompt.ID, "block/valve_handle/valve_handle.obj", model -> model
            .process(ImmutableMap.of("flip-v", "true"))
            .retexture(ImmutableMap.of("#3", "prompt:block/valve_handle/valve_handle_" + colorName)));
    }

    public static ResourceLocation[] textures() {
        ResourceLocation[] all = new ResourceLocation[TEXTURES.length + VALVE_HANDLES.size() + 2];
        System.arraycopy(TEXTURES, 0, all, 0, TEXTURES.length);
        int index = TEXTURES.length;
        all[index++] = texture("valve_handle/valve_handle_copper");
        all[index++] = new ResourceLocation(Prompt.ID, "entity/train_hat");
        all[index++] = new ResourceLocation(Prompt.ID, "entity/logistics_hat");
        for (EnumDyeColor color : EnumDyeColor.values()) {
            all[index++] = texture("valve_handle/valve_handle_" + DyeNames.of(color));
        }
        return all;
    }

    /**
     * Both wheels share one material file, so they share one texture wiring.
     */
    private static PartialModel burnerPart(String name, String texture) {
        return PartialModel.of(Prompt.ID, "block/blaze_burner/" + name + ".obj", model -> model
            .process(ImmutableMap.of("flip-v", "true"))
            .retexture(ImmutableMap.of("#0", "prompt:block/" + texture)));
    }

    public static PartialModel rigging(PackageStyles.PackageStyle style) {
        return RIGGING.get(style.getRiggingModelName());
    }

    private static Map<String, PartialModel> rigging() {
        Map<String, PartialModel> models = new HashMap<>();
        for (PackageStyles.PackageStyle style : PackageStyles.STYLES) {
            models.put(style.getRiggingModelName(), PartialModel.of(Prompt.ID,
                "item/package/" + style.getRiggingModelName()));
        }
        return models;
    }

    private static PartialModel conveyor(String name) {
        return PartialModel.of(Prompt.ID, "block/chain_conveyor/" + name + ".obj", model -> model
            .process(ImmutableMap.of("flip-v", "true"))
            .retexture(ImmutableMap.<String, String>builder()
                .put("#axis", "prompt:block/axis")
                .put("#axis_top", "prompt:block/axis_top")
                .put("#bullwheel", "prompt:block/bullwheel")
                .put("#conveyor_casing", "prompt:block/conveyor_casing")
                .put("#conveyor_port", "prompt:block/conveyor_port")
                .build()));
    }

    private static PartialModel wheel(String path) {
        return PartialModel.of(Prompt.ID, path, model -> model
            .process(ImmutableMap.of("flip-v", "true"))
            .retexture(ImmutableMap.<String, String>builder()
                .put("#axis", "prompt:block/axis")
                .put("#axis_top", "prompt:block/axis_top")
                .put("#metal", "prompt:block/waterwheel_metal")
                .put("#log", "minecraft:block/oak_log")
                .put("#log_top", "minecraft:block/oak_log_top")
                .put("#planks", "minecraft:block/oak_planks")
                .build()));
    }

    private static PartialModel trackPart(String name) {
        return PartialModel.of(Prompt.ID, "block/track/" + name + ".obj",
            model -> model
                .process(ImmutableMap.of("flip-v", "true"))
                .retexture(ImmutableMap.of("#0", "prompt:block/standard_track",
                    "#1", "prompt:block/standard_track_mip",
                    "#2", "prompt:block/standard_track_crossing")));
    }

    private static PartialModel bogeyPart(String name) {
        return PartialModel.of(Prompt.ID, "block/track/bogey/" + name + ".obj",
            model -> model
                .process(ImmutableMap.of("flip-v", "true"))
                .retexture(ImmutableMap.<String, String>builder()
                    .put("#belt", "prompt:block/bogey/belt")
                    .put("#bogey", "prompt:block/bogey/frame")
                    .put("#bogey2", "prompt:block/bogey/frame2")
                    .put("#piston", "prompt:block/bogey/piston")
                    .put("#wheel", "prompt:block/bogey/wheel")
                    .put("#axis", "prompt:block/axis")
                    .put("#axis_top", "prompt:block/axis_top")
                    .build()));
    }

    private static Map<EnumDyeColor, PartialModel> toolboxLids() {
        Map<EnumDyeColor, PartialModel> lids = new EnumMap<>(EnumDyeColor.class);
        for (EnumDyeColor color : EnumDyeColor.values()) {
            lids.put(color, block("toolbox/lid/" + DyeNames.of(color)));
        }
        return lids;
    }

    public static final PartialModel FACTORY_PANEL = block("factory_gauge/panel");

    public static final PartialModel FACTORY_PANEL_RESTOCKER =
        block("factory_gauge/panel_restocker");

    public static final PartialModel FACTORY_PANEL_LIGHT = block("factory_gauge/bulb_light");

    public static final PartialModel FACTORY_PANEL_RED = block("factory_gauge/bulb_red");

    public static final PartialModel FACTORY_PANEL_WITH_BULB =
        block("factory_gauge/panel_with_bulb");

    public static final PartialModel FACTORY_PANEL_RESTOCKER_WITH_BULB =
        block("factory_gauge/panel_restocker_with_bulb");

    public static final Map<EnumFacing, PartialModel> FACTORY_PANEL_ARROWS =
        connections("arrow_", null);

    public static final Map<EnumFacing, PartialModel> FACTORY_PANEL_LINES =
        connections("line_", null);

    public static final Map<EnumFacing, PartialModel> FACTORY_PANEL_DOTTED =
        connections("dotted_", null);

    /** The moving sheet an arrow takes while its panel is waiting on the items. */
    public static final Map<EnumFacing, PartialModel> FACTORY_PANEL_ARROWS_FLOWING =
        connections("arrow_", "factory_panel_connections_animated");

    public static final Map<EnumFacing, PartialModel> FACTORY_PANEL_LINES_FLOWING =
        connections("line_", "factory_panel_connections_animated");

    private static Map<EnumFacing, PartialModel> connections(String kind, String sheet) {
        Map<EnumFacing, PartialModel> models = new EnumMap<>(EnumFacing.class);
        for (EnumFacing side : EnumFacing.HORIZONTALS) {
            String path = "block/factory_gauge/connections/" + kind + side.getName();
            models.put(side, sheet == null ? PartialModel.of(Prompt.ID, path)
                : PartialModel.of(Prompt.ID, path, model -> model.retexture(
                    ImmutableMap.of("0", "prompt:block/" + sheet))));
        }
        return models;
    }

    /** Its texture names a key only the parent has, which 1.12 cannot follow. */
    private static PartialModel couplingPart(String name) {
        return PartialModel.of(Prompt.ID, "block/track/bogey/" + name,
            model -> model.retexture(ImmutableMap.of("0", "prompt:block/bogey/wheel")));
    }

    private static Map<String, PartialModel> beltCasings(UnaryOperator<IModel> customizer) {
        Map<String, PartialModel> casings = new HashMap<>();
        for (String run : new String[] { "horizontal", "diagonal", "sideways" }) {
            for (BeltPart part : BeltPart.values()) {
                String name = run + "_" + part.getName();
                casings.put(name, PartialModel.of(Prompt.ID, "block/belt_casing/" + name, customizer));
            }
        }
        return casings;
    }

    private static Map<EnumFacing, PartialModel> pipeParts(String part) {
        Map<EnumFacing, PartialModel> parts = new EnumMap<>(EnumFacing.class);
        for (EnumFacing side : EnumFacing.VALUES) {
            parts.put(side, block("fluid_pipe/" + part + "/" + side.getName()));
        }
        return parts;
    }

    private static PartialModel block(String path) {
        return PartialModel.of(Prompt.ID, "block/" + path);
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation(Prompt.ID, "block/" + name);
    }
}
