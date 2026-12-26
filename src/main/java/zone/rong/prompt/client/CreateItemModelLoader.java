/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.block.model.ModelBlock;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.ICustomModelLoader;
import net.minecraftforge.client.model.IModel;
import net.minecraftforge.client.model.ModelLoaderRegistry;
import net.minecraftforge.client.model.PerspectiveMapWrapper;
import net.minecraftforge.client.model.SimpleModelState;
import net.minecraftforge.client.model.obj.OBJLoader;
import net.minecraftforge.common.model.IModelState;
import net.minecraftforge.common.model.TRSRTransformation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.backport.render.PoseStack;

/**
 * Reads the item models of Create that 1.12.2 cannot.
 *
 * <p>Some are a NeoForge wrapper around an OBJ, with the item's display settings beside it. Others
 * are a tool whose moving parts Create draws from code. Those parts are put where they rest, and do
 * not move. The cardboard sword has one model for the inventory and another for everywhere else.
 */
@SideOnly(Side.CLIENT)
final class CreateItemModelLoader implements ICustomModelLoader {

    private static final String FOLDER = "models/item/";

    private static final Set<String> OBJ_ITEMS = Set.of("blaze_burner", "chain_conveyor",
        "crushing_wheel", "empty_blaze_burner", "flywheel", "large_water_wheel",
        "mechanical_roller", "water_wheel");

    private static final Map<String, List<Part>> TOOLS = Map.of(
        "wrench", parts("wrench/gear"),
        "potato_cannon", parts("potato_cannon/cog"),
        "handheld_worldshaper", parts("handheld_worldshaper/core",
            "handheld_worldshaper/core_glow", "handheld_worldshaper/accelerator"),
        "wand_of_symmetry", parts("wand_of_symmetry/core", "wand_of_symmetry/bits",
            "wand_of_symmetry/core_glow"),
        "extendo_grip", extendoGrip());

    private static final String SWORD = "cardboard_sword";

    private IResourceManager manager;

    private record Part(String model, TRSRTransformation place) {}

    @Override
    public void onResourceManagerReload(IResourceManager resourceManager) {
        this.manager = resourceManager;
    }

    @Override
    public boolean accepts(ResourceLocation location) {
        if (!Prompt.ID.equals(location.getNamespace()) || !location.getPath().startsWith(FOLDER)) {
            return false;
        }
        String item = location.getPath().substring(FOLDER.length());
        return OBJ_ITEMS.contains(item) || item.endsWith("_valve_handle") || TOOLS.containsKey(item)
            || item.equals(SWORD);
    }

    @Override
    public IModel loadModel(ResourceLocation location) throws Exception {
        String item = location.getPath().substring(FOLDER.length());
        if (item.equals(SWORD)) {
            return new SwordModel(ModelLoaderRegistry.getModel(part(SWORD + "/item")),
                ModelLoaderRegistry.getModel(part(SWORD + "/item_in_hand")));
        }
        List<Part> tool = TOOLS.get(item);
        return tool == null ? this.loadObj(location) : loadTool(item, tool);
    }

    private IModel loadObj(ResourceLocation location) throws Exception {
        List<ModelBlock> chain = new ArrayList<>();
        String obj = null;
        ResourceLocation next = location;
        while (next != null) {
            JsonObject json = this.read(next);
            if (obj == null && json.has("model")) {
                obj = json.get("model").getAsString();
            }
            ModelBlock block = ModelBlock.deserialize(json.toString());
            if (!chain.isEmpty()) {
                chain.getLast().parent = block;
            }
            chain.add(block);
            ResourceLocation parent = block.getParentLocation();
            next = parent == null ? null
                : new ResourceLocation(parent.getNamespace(), "models/" + parent.getPath());
        }
        ModelBlock model = chain.getFirst();
        Map<String, String> textures = new HashMap<>();
        for (ModelBlock block : chain) {
            for (String slot : block.textures.keySet()) {
                if (!slot.equals("particle")) {
                    textures.put("#" + slot, model.resolveTextureName("#" + slot));
                }
            }
        }
        IModel shape = OBJLoader.INSTANCE.loadModel(new ResourceLocation(obj))
            .process(ImmutableMap.of("flip-v", "true"))
            .retexture(ImmutableMap.copyOf(textures));
        return new ItemModel(shape, new SimpleModelState(
            PerspectiveMapWrapper.getTransforms(model.getAllTransforms())), List.of());
    }

    private JsonObject read(ResourceLocation model) throws IOException {
        ResourceLocation file = new ResourceLocation(model.getNamespace(), model.getPath() + ".json");
        try (Reader reader = new InputStreamReader(
            this.manager.getResource(file).getInputStream(), StandardCharsets.UTF_8)) {
            return new JsonParser().parse(reader).getAsJsonObject();
        }
    }

    private static IModel loadTool(String item, List<Part> parts) throws Exception {
        IModel body = ModelLoaderRegistry.getModel(part(item + "/item"));
        List<ItemModel> attached = new ArrayList<>();
        for (Part part : parts) {
            attached.add(new ItemModel(ModelLoaderRegistry.getModel(part(part.model)), part.place, List.of()));
        }
        return new ItemModel(body, body.getDefaultState(), attached);
    }

    private static ResourceLocation part(String model) {
        return new ResourceLocation(Prompt.ID, model.startsWith("block/") ? model : "item/" + model);
    }

    private static List<Part> parts(String... models) {
        List<Part> parts = new ArrayList<>();
        for (String model : models) {
            parts.add(new Part(model, TRSRTransformation.identity()));
        }
        return parts;
    }

    /** The scissor linkage as Create draws it when the grip is not reaching. */
    private static List<Part> extendoGrip() {
        float reach = 0.25F * 0.25F * 0.25F;
        float extension = 24 + (156 - 24) * reach;
        float half = extension / 2;
        float opposite = 180 - extension;

        List<Part> parts = new ArrayList<>(parts("extendo_grip/cog"));
        PoseStack ms = new PoseStack();
        ms.translate(0, 1 / 16F, -7 / 16F);
        ms.scale(1, 1, 1 + reach);

        ms.pushPose();
        link(parts, ms, "thin_short", -half, 0);
        ms.translate(0, 5.5F / 16, 0);
        link(parts, ms, "wide_long", -opposite, 0);
        ms.translate(0, 11 / 16F, 0);
        link(parts, ms, "thin_short", opposite, 0.5F / 16);
        ms.popPose();

        link(parts, ms, "wide_short", half - 180, 0);
        ms.translate(0, 5.5F / 16, 0);
        link(parts, ms, "thin_long", opposite, 0);
        ms.translate(0, 11 / 16F, 0);
        link(parts, ms, "wide_short", -opposite, 0.5F / 16);

        ms.translate(0, 5.5F / 16, 0);
        rotateX(ms, 180 - half);
        ms.mulPose(new Quaternionf().rotationY((float) Math.PI));
        ms.translate(0, 0, -4 / 16F);
        ms.scale(1, 1, 1 / (1 + reach));
        parts.add(new Part("block/deployer/hand_pointing", place(ms)));
        return parts;
    }

    /** Turns to the next link and adds it. The turn stays, and {@code gap} moves what follows too. */
    private static void link(List<Part> parts, PoseStack ms, String model, float degrees, float gap) {
        rotateX(ms, degrees);
        ms.translate(0, gap, 0);
        ms.pushPose();
        ms.translate(0, 0.5F, 0.5F);
        parts.add(new Part("extendo_grip/" + model, place(ms)));
        ms.popPose();
    }

    private static void rotateX(PoseStack ms, float degrees) {
        ms.mulPose(new Quaternionf().rotationX((float) Math.toRadians(degrees)));
    }

    private static TRSRTransformation place(PoseStack ms) {
        Matrix4f m = ms.last().pose();
        return TRSRTransformation.blockCenterToCorner(new TRSRTransformation(new javax.vecmath.Matrix4f(
            m.m00(), m.m10(), m.m20(), m.m30(),
            m.m01(), m.m11(), m.m21(), m.m31(),
            m.m02(), m.m12(), m.m22(), m.m32(),
            m.m03(), m.m13(), m.m23(), m.m33())));
    }

    /** A model with its own default placement, and the parts drawn along with it. */
    private record ItemModel(IModel body, IModelState state, List<ItemModel> parts) implements IModel {

        @Override
        public Collection<ResourceLocation> getTextures() {
            return this.body.getTextures();
        }

        @Override
        public IModelState getDefaultState() {
            return this.state;
        }

        @Override
        public IBakedModel bake(IModelState state, VertexFormat format,
                                Function<ResourceLocation, TextureAtlasSprite> textures) {
            IBakedModel baked = this.body.bake(state, format, textures);
            if (this.parts.isEmpty()) {
                return baked;
            }
            List<BakedQuad> quads = new ArrayList<>(baked.getQuads(null, null, 0));
            for (ItemModel part : this.parts) {
                IBakedModel shape = part.bake(part.state, format, textures);
                quads.addAll(shape.getQuads(null, null, 0));
                for (EnumFacing side : EnumFacing.VALUES) {
                    quads.addAll(shape.getQuads(null, side, 0));
                }
            }
            return new Baked(baked, quads);
        }
    }

    /** Flat in the inventory, and built of boxes in the hand or on the ground. */
    private record SwordModel(IModel flat, IModel held) implements IModel {

        @Override
        public Collection<ResourceLocation> getTextures() {
            List<ResourceLocation> textures = new ArrayList<>(this.flat.getTextures());
            textures.addAll(this.held.getTextures());
            return textures;
        }

        @Override
        public IBakedModel bake(IModelState state, VertexFormat format,
                                Function<ResourceLocation, TextureAtlasSprite> textures) {
            IBakedModel icon = this.flat.bake(this.flat.getDefaultState(), format, textures);
            IBakedModel inHand = this.held.bake(this.held.getDefaultState(), format, textures);
            return new BakedModelWrapper<>(icon) {
                @Override
                public Pair<? extends IBakedModel, javax.vecmath.Matrix4f> handlePerspective(
                    ItemCameraTransforms.TransformType type) {
                    return (type == ItemCameraTransforms.TransformType.GUI ? icon : inHand)
                        .handlePerspective(type);
                }
            };
        }
    }

    private static final class Baked extends BakedModelWrapper<IBakedModel> {

        private final List<BakedQuad> quads;

        private Baked(IBakedModel body, List<BakedQuad> quads) {
            super(body);
            this.quads = quads;
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable IBlockState state, @Nullable EnumFacing side, long rand) {
            return side == null ? this.quads : super.getQuads(state, side, rand);
        }

        @Override
        public Pair<? extends IBakedModel, javax.vecmath.Matrix4f> handlePerspective(
            ItemCameraTransforms.TransformType type) {
            return Pair.of(this, super.handlePerspective(type).getRight());
        }
    }
}
