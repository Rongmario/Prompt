/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.schematics;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import zone.rong.prompt.Prompt;

/**
 * Finds the 1.12.2 state closest to a block named the way 1.13 and later name them. Blocks that did
 * not exist yet are given a stand-in.
 */
public final class FlatteningRemap {

    /** A target is a 1.12.2 block name, optionally followed by the properties that pick its variant. */
    private static final Map<String, String> RENAMES = new HashMap<>();

    private static final Map<String, String> WOODS = Map.ofEntries(
        Map.entry("oak", "oak"), Map.entry("spruce", "spruce"), Map.entry("birch", "birch"),
        Map.entry("jungle", "jungle"), Map.entry("acacia", "acacia"), Map.entry("dark_oak", "dark_oak"),
        Map.entry("mangrove", "jungle"), Map.entry("cherry", "birch"), Map.entry("bamboo", "birch"),
        Map.entry("crimson", "acacia"), Map.entry("warped", "dark_oak"), Map.entry("pale_oak", "birch"));

    static {
        for (EnumDyeColor dye : EnumDyeColor.values()) {
            String old = dye.getName();
            String color = dye == EnumDyeColor.SILVER ? "light_gray" : old;
            for (String block : new String[] {"wool", "carpet", "concrete", "concrete_powder", "stained_glass",
                "stained_glass_pane"}) {
                put(color + "_" + block, block + " color=" + old);
            }
            put(color + "_terracotta", "stained_hardened_clay color=" + old);
            put(color + "_glazed_terracotta", old + "_glazed_terracotta");
            put(color + "_shulker_box", old + "_shulker_box");
            put(color + "_bed", "bed");
            put(color + "_banner", "standing_banner");
            put(color + "_wall_banner", "wall_banner");
        }

        WOODS.forEach((wood, old) -> {
            boolean second = old.equals("acacia") || old.equals("dark_oak");
            String log = (second ? "log2" : "log") + " variant=" + old;
            for (String name : new String[] {"_log", "_stem"}) {
                put(wood + name, log);
                put("stripped_" + wood + name, log);
            }
            for (String name : new String[] {"_wood", "_hyphae"}) {
                put(wood + name, log + " axis=none");
                put("stripped_" + wood + name, log + " axis=none");
            }
            put(wood + "_leaves", (second ? "leaves2" : "leaves") + " variant=" + old);
            put(wood + "_sapling", "sapling type=" + old);
            put(wood + "_planks", "planks variant=" + old);
            put(wood + "_slab", "wooden_slab variant=" + old);
            put(wood + "_stairs", old + "_stairs");
            put(wood + "_fence", old.equals("oak") ? "fence" : old + "_fence");
            put(wood + "_fence_gate", old.equals("oak") ? "fence_gate" : old + "_fence_gate");
            put(wood + "_door", old.equals("oak") ? "wooden_door" : old + "_door");
            put(wood + "_trapdoor", "trapdoor");
            put(wood + "_button", "wooden_button");
            put(wood + "_pressure_plate", "wooden_pressure_plate");
            put(wood + "_sign", "standing_sign");
            put(wood + "_hanging_sign", "standing_sign");
            put(wood + "_wall_sign", "wall_sign");
            put(wood + "_wall_hanging_sign", "wall_sign");
        });

        put("stone", "stone variant=stone");
        put("granite", "stone variant=granite");
        put("polished_granite", "stone variant=smooth_granite");
        put("diorite", "stone variant=diorite");
        put("polished_diorite", "stone variant=smooth_diorite");
        put("andesite", "stone variant=andesite");
        put("polished_andesite", "stone variant=smooth_andesite");
        put("tuff", "stone variant=andesite");
        put("deepslate", "stone variant=stone");
        put("cobbled_deepslate", "cobblestone");
        put("deepslate_bricks", "stonebrick");
        put("deepslate_tiles", "stonebrick");
        for (String ore : new String[] {"coal", "iron", "gold", "diamond", "emerald", "lapis", "redstone"}) {
            put("deepslate_" + ore + "_ore", ore + "_ore");
        }
        put("nether_quartz_ore", "quartz_ore");
        put("stone_bricks", "stonebrick variant=stonebrick");
        put("mossy_stone_bricks", "stonebrick variant=mossy_stonebrick");
        put("cracked_stone_bricks", "stonebrick variant=cracked_stonebrick");
        put("chiseled_stone_bricks", "stonebrick variant=chiseled_stonebrick");
        put("smooth_stone", "double_stone_slab variant=stone seamless=true");
        put("smooth_stone_slab", "stone_slab variant=stone");
        put("cobblestone_slab", "stone_slab variant=cobblestone");
        put("brick_slab", "stone_slab variant=brick");
        put("stone_brick_slab", "stone_slab variant=stone_brick");
        put("nether_brick_slab", "stone_slab variant=nether_brick");
        put("quartz_slab", "stone_slab variant=quartz");
        put("sandstone_slab", "stone_slab variant=sandstone");
        put("red_sandstone_slab", "stone_slab2 variant=red_sandstone");
        put("mossy_cobblestone_wall", "cobblestone_wall variant=mossy_cobblestone");
        put("stone_brick_wall", "cobblestone_wall");
        put("sandstone", "sandstone type=sandstone");
        put("chiseled_sandstone", "sandstone type=chiseled_sandstone");
        put("cut_sandstone", "sandstone type=smooth_sandstone");
        put("red_sandstone", "red_sandstone type=red_sandstone");
        put("chiseled_red_sandstone", "red_sandstone type=chiseled_red_sandstone");
        put("cut_red_sandstone", "red_sandstone type=smooth_red_sandstone");
        put("chiseled_quartz_block", "quartz_block variant=chiseled");
        put("quartz_pillar", "quartz_block variant=lines_y");
        put("prismarine", "prismarine variant=prismarine");
        put("prismarine_bricks", "prismarine variant=prismarine_bricks");
        put("dark_prismarine", "prismarine variant=dark_prismarine");
        put("end_stone_bricks", "end_bricks");
        put("nether_bricks", "nether_brick");
        put("red_nether_bricks", "red_nether_brick");
        put("bricks", "brick_block");
        put("terracotta", "hardened_clay");
        put("amethyst_block", "purpur_block");
        put("crimson_nylium", "netherrack");
        put("warped_nylium", "netherrack");

        put("grass_block", "grass");
        put("podzol", "dirt variant=podzol");
        put("coarse_dirt", "dirt variant=coarse_dirt");
        put("red_sand", "sand variant=red_sand");
        put("snow", "snow_layer");
        put("snow_block", "snow");
        put("grass", "tallgrass type=tall_grass");
        put("short_grass", "tallgrass type=tall_grass");
        put("fern", "tallgrass type=fern");
        put("dead_bush", "deadbush");
        put("dandelion", "yellow_flower");
        put("poppy", "red_flower type=poppy");
        put("blue_orchid", "red_flower type=blue_orchid");
        put("allium", "red_flower type=allium");
        put("azure_bluet", "red_flower type=houstonia");
        put("lily_of_the_valley", "red_flower type=oxeye_daisy");
        put("oxeye_daisy", "red_flower type=oxeye_daisy");
        put("red_tulip", "red_flower type=red_tulip");
        put("orange_tulip", "red_flower type=orange_tulip");
        put("white_tulip", "red_flower type=white_tulip");
        put("pink_tulip", "red_flower type=pink_tulip");
        put("sunflower", "double_plant variant=sunflower");
        put("lilac", "double_plant variant=syringa");
        put("tall_grass", "double_plant variant=double_grass");
        put("large_fern", "double_plant variant=double_fern");
        put("rose_bush", "double_plant variant=double_rose");
        put("peony", "double_plant variant=paeonia");
        put("lily_pad", "waterlily");
        put("sugar_cane", "reeds");
        put("melon", "melon_block");
        put("carved_pumpkin", "pumpkin");
        put("jack_o_lantern", "lit_pumpkin");
        put("magma_block", "magma");
        put("slime_block", "slime");
        put("cobweb", "web");

        put("note_block", "noteblock");
        put("powered_rail", "golden_rail");
        put("spawner", "mob_spawner");
        put("nether_portal", "portal");
        put("torch", "torch facing=up");
        put("wall_torch", "torch");
        put("barrel", "chest");
        put("campfire", "wooden_slab variant=spruce");
        put("lectern", "bookshelf");
        put("chain", "iron_bars");
    }

    private FlatteningRemap() {}

    private static void put(String name, String target) {
        RENAMES.put(name, target);
    }

    public static @Nullable IBlockState resolve(String name, NBTTagCompound properties) {
        ResourceLocation id = new ResourceLocation(name);
        boolean vanilla = id.getNamespace().equals("minecraft");
        String path = id.getPath();
        Map<String, String> values = new HashMap<>();
        for (String key : properties.getKeySet()) {
            values.put(key, properties.getString(key));
        }

        String namespace = id.getNamespace().equals("create") ? Prompt.ID : id.getNamespace();
        String target = vanilla ? path : namespace + ":"
            + (path.equals("water_wheel_structure") ? "water_wheel_structural" : path);
        if (vanilla && path.startsWith("potted_")) {
            target = "flower_pot";
        } else if (vanilla) {
            target = adjust(path, RENAMES.getOrDefault(path, path), values);
        }

        String[] parts = target.split(" ");
        for (int i = 1; i < parts.length; i++) {
            int split = parts[i].indexOf('=');
            values.putIfAbsent(parts[i].substring(0, split), parts[i].substring(split + 1));
        }

        ResourceLocation block = new ResourceLocation(parts[0]);
        if (!Block.REGISTRY.containsKey(block)) {
            return null;
        }
        IBlockState state = Block.REGISTRY.getObject(block).getDefaultState();
        for (Map.Entry<String, String> value : values.entrySet()) {
            IProperty<?> property = state.getBlock().getBlockState().getProperty(value.getKey());
            if (property != null) {
                state = with(state, property, value.getValue());
            }
        }
        return state;
    }

    /** Handles the blocks whose properties choose another block or another value in 1.12.2. */
    private static String adjust(String path, String target, Map<String, String> values) {
        String slab = values.get("type");
        if (path.endsWith("_slab") && slab != null) {
            values.remove("type");
            if (slab.equals("double")) {
                return target.replaceFirst("^(wooden_slab|stone_slab2?|purpur_slab)",
                    path.equals("purpur_slab") ? "purpur_double_slab" : "double_$1");
            }
            values.put("half", slab);
        }
        boolean lit = "true".equals(values.get("lit"));
        boolean powered = "true".equals(values.get("powered"));
        String face = values.get("face");
        String facing = values.getOrDefault("facing", "north");
        return switch (path) {
            case "redstone_lamp" -> lit ? "lit_redstone_lamp" : "redstone_lamp";
            case "furnace" -> lit ? "lit_furnace" : "furnace";
            case "redstone_torch" -> (lit ? "" : "unlit_") + "redstone_torch facing=up";
            case "redstone_wall_torch" -> (lit ? "" : "unlit_") + "redstone_torch";
            case "repeater" -> powered ? "powered_repeater" : "unpowered_repeater";
            case "comparator" -> powered ? "powered_comparator" : "unpowered_comparator";
            case "water", "lava" -> "0".equals(values.getOrDefault("level", "0")) ? path : "flowing_" + path;
            case "quartz_pillar" -> "quartz_block variant=lines_" + values.getOrDefault("axis", "y");
            default -> {
                if (face != null && (path.endsWith("_button") || path.equals("lever"))) {
                    String turned = face.equals("wall") ? facing : face.equals("floor") ? "up" : "down";
                    if (path.equals("lever") && !face.equals("wall")) {
                        turned += facing.equals("east") || facing.equals("west") ? "_x" : "_z";
                    }
                    values.put("facing", turned);
                }
                yield target;
            }
        };
    }

    private static <T extends Comparable<T>> IBlockState with(IBlockState state, IProperty<T> property,
                                                             String value) {
        Optional<T> parsed = property.parseValue(value).toJavaUtil();
        return parsed.isPresent() ? state.withProperty(property, parsed.get()) : state;
    }
}
