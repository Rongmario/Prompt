/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client.connected;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.fluids.pipes.FluidPipeBlock;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.content.kinetics.simpleRelays.encased.EncasedCogwheelBlock;

/** Which blocks join their textures, and how. */
@SideOnly(Side.CLIENT)
public final class ConnectedTextures {

    private static final CTShift ANDESITE = omni("andesite_casing");
    private static final CTShift BRASS = omni("brass_casing");
    private static final CTShift COPPER = omni("copper_casing");
    private static final CTShift SHADOW_STEEL = omni("shadow_steel_casing");
    private static final CTShift REFINED_RADIANCE = omni("refined_radiance_casing");
    private static final CTShift RAILWAY = omni("railway_casing");
    private static final CTShift RAILWAY_SIDE = omni("railway_casing_side");

    private static final List<CTShift> SHIFTS = new ArrayList<>(List.of(ANDESITE, BRASS, COPPER,
        SHADOW_STEEL, REFINED_RADIANCE, RAILWAY, RAILWAY_SIDE));

    private static final Map<Block, CTBehaviour> BEHAVIOURS = new HashMap<>();
    private static final Map<Block, Casing> CASINGS = new HashMap<>();

    private ConnectedTextures() {}

    private static void register() {
        casing(AllBlocks.ANDESITE_CASING.get(), ANDESITE);
        casing(AllBlocks.BRASS_CASING.get(), BRASS);
        casing(AllBlocks.COPPER_CASING.get(), COPPER);
        casing(AllBlocks.SHADOW_STEEL_CASING.get(), SHADOW_STEEL);
        casing(AllBlocks.REFINED_RADIANCE_CASING.get(), REFINED_RADIANCE);
        glass();
        stones();
        BEHAVIOURS.put(AllBlocks.METAL_GIRDER.get(),
            new GirderCTBehaviour(shift(CTType.VERTICAL, "girder_pole_side")));
        scaffolding();
        roofing();

        BEHAVIOURS.put(AllBlocks.RAILWAY_CASING.get(), new HorizontalCTBehaviour(RAILWAY_SIDE, RAILWAY));
        wears(AllBlocks.RAILWAY_CASING.get(), RAILWAY_SIDE, (state, face) -> true);

        CTShift chassisEnd = shift(CTType.OMNIDIRECTIONAL, "linear_chassis_end");
        CTShift stickyChassisEnd = shift(CTType.OMNIDIRECTIONAL, "linear_chassis_end_sticky");
        BEHAVIOURS.put(AllBlocks.LINEAR_CHASSIS.get(), new ChassisCTBehaviour(
            shift(CTType.OMNIDIRECTIONAL, "linear_chassis_side"), chassisEnd, stickyChassisEnd));
        BEHAVIOURS.put(AllBlocks.SECONDARY_LINEAR_CHASSIS.get(), new ChassisCTBehaviour(
            shift(CTType.OMNIDIRECTIONAL, "secondary_linear_chassis_side"), chassisEnd, stickyChassisEnd));
        BEHAVIOURS.put(AllBlocks.MECHANICAL_CRAFTER.get(), new CrafterCTBehaviour(BRASS,
            shift(CTType.VERTICAL, "crafter_side"), shift(CTType.HORIZONTAL, "crafter_side")));
        BEHAVIOURS.put(AllBlocks.BRASS_TUNNEL.get(),
            new BrassTunnelCTBehaviour(shift(CTType.VERTICAL, "tunnel/brass_tunnel_top")));
        BEHAVIOURS.put(AllBlocks.ITEM_VAULT.get(),
            new ItemVaultCTBehaviour(vaultSheets("medium"), vaultSheets("large")));

        BEHAVIOURS.put(AllBlocks.FLUID_TANK.get(), new FluidTankCTBehaviour(
            shift(CTType.RECTANGLE, "fluid_tank"), shift(CTType.RECTANGLE, "fluid_tank_top"),
            shift(CTType.RECTANGLE, "fluid_tank_inner")));
        CTShift creative = shift(CTType.OMNIDIRECTIONAL, "creative_casing");
        BEHAVIOURS.put(AllBlocks.CREATIVE_FLUID_TANK.get(), new FluidTankCTBehaviour(
            shift(CTType.RECTANGLE, "creative_fluid_tank"), creative, creative));

        encasedShaft(AllBlocks.ANDESITE_ENCASED_SHAFT.get(), ANDESITE);
        encasedShaft(AllBlocks.BRASS_ENCASED_SHAFT.get(), BRASS);

        BiPredicate<IBlockState, EnumFacing> ends =
            (state, face) -> face.getAxis() == state.getValue(RotatedPillarKineticBlock.AXIS);
        BEHAVIOURS.put(AllBlocks.GEARBOX.get(), new EncasedCTBehaviour(ANDESITE));
        wears(AllBlocks.GEARBOX.get(), ANDESITE, ends);

        BEHAVIOURS.put(AllBlocks.ENCASED_FLUID_PIPE.get(), new EncasedCTBehaviour(COPPER));
        wears(AllBlocks.ENCASED_FLUID_PIPE.get(), COPPER,
            (state, face) -> !state.getValue(FluidPipeBlock.propertyOf(face)));

        encasedCog(AllBlocks.ANDESITE_ENCASED_COGWHEEL.get(), ANDESITE, "andesite");
        encasedCog(AllBlocks.BRASS_ENCASED_COGWHEEL.get(), BRASS, "brass");
        encasedLargeCog(AllBlocks.ANDESITE_ENCASED_LARGE_COGWHEEL.get(), ANDESITE);
        encasedLargeCog(AllBlocks.BRASS_ENCASED_LARGE_COGWHEEL.get(), BRASS);
    }

    public static void stitch(TextureMap map) {
        if (BEHAVIOURS.isEmpty()) {
            register();
        }
        SHIFTS.forEach(shift -> shift.stitch(map));
    }

    public static void wrap(ModelBakeEvent event) {
        TextureMap map = Minecraft.getMinecraft().getTextureMapBlocks();
        SHIFTS.forEach(shift -> shift.resolve(map));
        for (ModelResourceLocation location : new ArrayList<>(event.getModelRegistry().getKeys())) {
            if (!Prompt.ID.equals(location.getNamespace()) || "inventory".equals(location.getVariant())) {
                continue;
            }
            Block block = Block.REGISTRY.getObject(new ResourceLocation(Prompt.ID, location.getPath()));
            CTBehaviour behaviour = BEHAVIOURS.get(block);
            IBakedModel baked = behaviour == null ? null : event.getModelRegistry().getObject(location);
            if (baked != null) {
                event.getModelRegistry().putObject(location, new CTModel(baked, behaviour));
            }
        }
    }

    /** Whether both wear the same casing on that side. */
    public static boolean sameCasing(IBlockState state, IBlockState other, EnumFacing face) {
        Casing here = CASINGS.get(state.getBlock());
        Casing there = CASINGS.get(other.getBlock());
        return here != null && there != null && here.shift == there.shift
            && here.sides.test(state, face) && there.sides.test(other, face);
    }

    private static void glass() {
        CTShift framed = shift(CTType.OMNIDIRECTIONAL, "palettes/framed_glass");
        CTShift horizontal = shift(CTType.HORIZONTAL_KRYPPERS, "palettes/framed_glass",
            "palettes/horizontal_framed_glass_connected");
        CTShift vertical = shift(CTType.VERTICAL, "palettes/framed_glass",
            "palettes/vertical_framed_glass_connected");
        BEHAVIOURS.put(block("framed_glass"), new SimpleCTBehaviour(framed));
        BEHAVIOURS.put(block("horizontal_framed_glass"), new HorizontalCTBehaviour(horizontal, framed));
        BEHAVIOURS.put(block("vertical_framed_glass"), new HorizontalCTBehaviour(vertical, null));
        BEHAVIOURS.put(block("framed_glass_pane"), new GlassPaneCTBehaviour(framed));
        BEHAVIOURS.put(block("horizontal_framed_glass_pane"), new GlassPaneCTBehaviour(horizontal));
        BEHAVIOURS.put(block("vertical_framed_glass_pane"), new GlassPaneCTBehaviour(vertical));

        BEHAVIOURS.put(block("framed_glass_trapdoor"), new TrapdoorCTBehaviour(framed));
        for (String window : AllBlocks.WINDOWS) {
            if (window.equals("weathered_iron")) {
                CTShift[] weathered = IntStream.rangeClosed(1, 4)
                    .mapToObj(variant -> shift(CTType.RECTANGLE, "palettes/weathered_iron_window",
                        "palettes/weathered_iron_window_" + variant + "_connected"))
                    .toArray(CTShift[]::new);
                BEHAVIOURS.put(block("weathered_iron_window"), new SimpleCTBehaviour(weathered));
                BEHAVIOURS.put(block("weathered_iron_window_pane"), new GlassPaneCTBehaviour(weathered));
                continue;
            }
            CTShift sheet = shift(window.equals("industrial_iron") ? CTType.RECTANGLE : CTType.VERTICAL,
                "palettes/" + window + "_window");
            BEHAVIOURS.put(block(window + "_window"), new HorizontalCTBehaviour(sheet, null));
            BEHAVIOURS.put(block(window + "_window_pane"), new GlassPaneCTBehaviour(sheet));
        }
    }

    private static void stones() {
        for (String palette : AllBlocks.PALETTES) {
            String textures = "palettes/stone_types/";
            CTShift cap = shift(CTType.OMNIDIRECTIONAL, textures + "cap/" + palette + "_cut_cap");
            BEHAVIOURS.put(block("layered_" + palette), new HorizontalCTBehaviour(
                shift(CTType.HORIZONTAL_KRYPPERS, textures + "layered/" + palette + "_cut_layered"), cap));
            BEHAVIOURS.put(block(palette + "_pillar"), new RotatedPillarCTBehaviour(
                shift(CTType.RECTANGLE, textures + "pillar/" + palette + "_cut_pillar"), cap));
        }
    }

    private static void scaffolding() {
        Map<String, CTShift> casings = Map.of("andesite", ANDESITE, "brass", BRASS, "copper", COPPER);
        for (String metal : AllBlocks.METALS) {
            String scaffold = "scaffold/" + metal + "_scaffold";
            BEHAVIOURS.put(block(metal + "_scaffolding"), new MetalScaffoldingCTBehaviour(
                shift(CTType.HORIZONTAL, scaffold), shift(CTType.HORIZONTAL, scaffold + "_inside"),
                casings.get(metal)));
        }
    }

    private static void roofing() {
        Set<Block> roofing = new HashSet<>();
        AllBlocks.allRoofingBlocks().forEach(entry -> roofing.add(entry.get()));
        for (String age : AllBlocks.COPPER_AGES) {
            for (String cover : new String[] {"shingle", "tile"}) {
                String original = "copper/" + age + "_roof_top";
                String connected = "copper/" + age + "_" + cover + "s_top_connected";
                RoofCTBehaviour behaviour = new RoofCTBehaviour(shift(CTType.ROOF, original, connected),
                    shift(CTType.ROOF_STAIR, original, connected), roofing);
                for (String name : new String[] {age + "_" + cover, "waxed_" + age + "_" + cover}) {
                    for (String shape : new String[] {"s", "_slab", "_slab_double", "_stairs"}) {
                        BEHAVIOURS.put(block(name + shape), behaviour);
                    }
                }
            }
        }
    }

    private static Block block(String name) {
        return Objects.requireNonNull(Block.REGISTRY.getObject(new ResourceLocation(Prompt.ID, name)));
    }

    private static CTShift[] vaultSheets(String size) {
        return Stream.of("front", "top", "bottom", "side")
            .map(face -> shift(CTType.RECTANGLE, "vault/vault_" + face + "_small",
                "vault/vault_" + face + "_" + size))
            .toArray(CTShift[]::new);
    }

    private static void casing(Block block, CTShift shift) {
        BEHAVIOURS.put(block, new EncasedCTBehaviour(shift));
        wears(block, shift, (state, face) -> true);
    }

    private static void encasedShaft(Block block, CTShift shift) {
        BEHAVIOURS.put(block, new EncasedCTBehaviour(shift));
        wears(block, shift,
            (state, face) -> face.getAxis() != state.getValue(RotatedPillarKineticBlock.AXIS));
    }

    private static void encasedCog(Block block, CTShift casing, String name) {
        CTShift vertical = shift(CTType.VERTICAL, name + "_encased_cogwheel_side");
        CTShift horizontal = shift(CTType.HORIZONTAL, name + "_encased_cogwheel_side");
        BEHAVIOURS.put(block, new EncasedCogCTBehaviour(casing, vertical, horizontal));
        wearsBesideTheAxle(block, casing);
    }

    private static void encasedLargeCog(Block block, CTShift casing) {
        BEHAVIOURS.put(block, new EncasedCogCTBehaviour(casing));
        wearsBesideTheAxle(block, casing);
    }

    /** An encased cogwheel wears casing only on the ends of its axle that no shaft comes out of. */
    private static void wearsBesideTheAxle(Block block, CTShift casing) {
        wears(block, casing, (state, face) -> face.getAxis() == state.getValue(RotatedPillarKineticBlock.AXIS)
            && !state.getValue(face.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE
                ? EncasedCogwheelBlock.TOP_SHAFT : EncasedCogwheelBlock.BOTTOM_SHAFT));
    }

    private static void wears(Block block, CTShift shift, BiPredicate<IBlockState, EnumFacing> sides) {
        CASINGS.put(block, new Casing(shift, sides));
    }

    private static CTShift omni(String name) {
        return new CTShift(CTType.OMNIDIRECTIONAL, name, name + "_connected");
    }

    private static CTShift shift(CTType type, String name) {
        return shift(type, name, name + "_connected");
    }

    private static CTShift shift(CTType type, String original, String connected) {
        CTShift shift = new CTShift(type, original, connected);
        SHIFTS.add(shift);
        return shift;
    }

    private record Casing(CTShift shift, BiPredicate<IBlockState, EnumFacing> sides) {}
}
