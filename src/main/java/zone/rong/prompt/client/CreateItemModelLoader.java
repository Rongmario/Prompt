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
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.block.model.ModelBlock;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.ICustomModelLoader;
import net.minecraftforge.client.model.IModel;
import net.minecraftforge.client.model.ModelLoaderRegistry;
import net.minecraftforge.client.model.PerspectiveMapWrapper;
import net.minecraftforge.client.model.SimpleModelState;
import net.minecraftforge.client.model.obj.OBJLoader;
import net.minecraftforge.common.model.IModelState;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.commons.lang3.tuple.Pair;
import org.joml.Matrix4f;
import zone.rong.prompt.Prompt;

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

    /** Items whose model is the {@code item} part alone, with the moving parts left to their renderers. */
    private static final Set<String> TOOLS =
        Set.of("wrench", "potato_cannon", "extendo_grip", "handheld_worldshaper", "wand_of_symmetry");

    private static final String SWORD = "cardboard_sword";

    private IResourceManager manager;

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
        return OBJ_ITEMS.contains(item) || item.endsWith("_valve_handle") || TOOLS.contains(item)
            || item.equals(SWORD);
    }

    @Override
    public IModel loadModel(ResourceLocation location) throws Exception {
        String item = location.getPath().substring(FOLDER.length());
        if (item.equals(SWORD)) {
            return new SwordModel(ModelLoaderRegistry.getModel(part(SWORD + "/item")),
                ModelLoaderRegistry.getModel(part(SWORD + "/item_in_hand")));
        }
        return TOOLS.contains(item) ? ModelLoaderRegistry.getModel(part(item + "/item")) : this.loadObj(location);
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
            PerspectiveMapWrapper.getTransforms(model.getAllTransforms())));
    }

    private JsonObject read(ResourceLocation model) throws IOException {
        ResourceLocation file = new ResourceLocation(model.getNamespace(), model.getPath() + ".json");
        try (Reader reader = new InputStreamReader(
            this.manager.getResource(file).getInputStream(), StandardCharsets.UTF_8)) {
            return new JsonParser().parse(reader).getAsJsonObject();
        }
    }

    private static ResourceLocation part(String model) {
        return new ResourceLocation(Prompt.ID, model.startsWith("block/") ? model : "item/" + model);
    }

    /** A model with its own default placement. */
    private record ItemModel(IModel body, IModelState state) implements IModel {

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
            return this.body.bake(state, format, textures);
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
}
