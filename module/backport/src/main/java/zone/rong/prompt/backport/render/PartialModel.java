/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.render;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.IModel;
import net.minecraftforge.client.model.ModelLoaderRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * A model a renderer draws itself, rather than one the chunk renderer picks from a blockstate.
 *
 * <p>Create loads these through Flywheel. Nothing in 1.12.2 bakes a model that no blockstate
 * mentions, so each one is declared here and baked in {@link #bakeAll()}, which the mod calls from
 * {@code ModelBakeEvent}. Their textures have to be stitched separately, since nothing else asks
 * for them.
 */
@SideOnly(Side.CLIENT)
public final class PartialModel {

    private static final List<PartialModel> ALL = new ArrayList<>();

    private final ResourceLocation location;
    private final UnaryOperator<IModel> customizer;

    private IBakedModel baked;

    private PartialModel(ResourceLocation location, UnaryOperator<IModel> customizer) {
        this.location = location;
        this.customizer = customizer;
    }

    public static PartialModel of(String namespace, String path) {
        return of(namespace, path, UnaryOperator.identity());
    }

    /**
     * @param customizer runs before the bake, for the {@code process} and {@code retexture} calls
     *                   a format like OBJ needs
     */
    public static PartialModel of(String namespace, String path, UnaryOperator<IModel> customizer) {
        PartialModel model = new PartialModel(new ResourceLocation(namespace, path), customizer);
        ALL.add(model);
        return model;
    }

    /**
     * Bakes every declared model. Call from {@code ModelBakeEvent}, after the atlas is stitched.
     */
    public static void bakeAll() {
        for (PartialModel partial : ALL) {
            IModel model = ModelLoaderRegistry.getModelOrLogError(partial.location,
                "Prompt could not load the partial model " + partial.location);
            model = partial.customizer.apply(model);
            partial.baked = model.bake(model.getDefaultState(), DefaultVertexFormats.ITEM,
                net.minecraftforge.client.model.ModelLoader.defaultTextureGetter());
        }
    }

    public ResourceLocation getLocation() {
        return this.location;
    }

    /**
     * Null until {@link #bakeAll()} has run, which a renderer can only hit if it draws before the
     * first bake.
     */
    public IBakedModel get() {
        return this.baked;
    }
}
