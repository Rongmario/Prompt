/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.asset;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.data.IMetadataSection;
import net.minecraft.client.resources.data.MetadataSerializer;
import net.minecraft.launchwrapper.Launch;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.backport.util.Fields;

/**
 * Serves the files AssetMover fetched for Create under Prompt's own namespace.
 *
 * <p>AssetMover copies a file as it is, so what lands on disk still says {@code create:} inside.
 * The models and blockstates are rewritten as they are read. The language files are not, because
 * {@code PromptLangLoader} has to take their keys apart anyway.
 */
@SideOnly(Side.CLIENT)
public final class FetchedAssetPack implements IResourcePack {

    private final Path root = Launch.minecraftHome.toPath().resolve("assetmover/assets/create");

    private FetchedAssetPack() {}

    /** Goes in below every other pack, so that a file Prompt ships replaces the fetched one. */
    @SuppressWarnings("unchecked")
    public static void install() {
        List<IResourcePack> packs = (List<IResourcePack>) Fields.get(Minecraft.getMinecraft(),
            Fields.find(Minecraft.class, "defaultResourcePacks", "field_110449_ao"));
        packs.add(0, new FetchedAssetPack());
    }

    @Override
    public InputStream getInputStream(ResourceLocation location) throws IOException {
        Path file = this.root.resolve(location.getPath());
        if (!location.getPath().endsWith(".json") || location.getPath().startsWith("lang/")) {
            return Files.newInputStream(file);
        }
        String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        text = text.replace("\"create:", "\"" + Prompt.ID + ":");

        // 1.12.2 has no composite loader, so each child's textures and elements move to the root.
        if (text.contains("\"neoforge:composite\"")) {
            JsonObject model = new Gson().fromJson(text, JsonObject.class);
            JsonObject textures = model.getAsJsonObject("textures");
            JsonArray elements = new JsonArray();
            for (Map.Entry<String, JsonElement> child : model.getAsJsonObject("children").entrySet()) {
                JsonObject part = child.getValue().getAsJsonObject();
                part.getAsJsonObject("textures").entrySet()
                    .forEach(texture -> textures.add(texture.getKey(), texture.getValue()));
                elements.addAll(part.getAsJsonArray("elements"));
            }
            model.remove("loader");
            model.remove("children");
            model.add("elements", elements);
            text = model.toString();
        }

        // Prompt's rare packages override custom_12x10's texture, so its particle is left as it is.
        if (location.getPath().startsWith("models/")
            && !location.getPath().equals("models/item/package/custom_12x10.json")) {
            JsonObject model = new Gson().fromJson(text, JsonObject.class);
            String particle = this.particle(model);
            if (particle != null) {
                if (!model.has("textures")) {
                    model.add("textures", new JsonObject());
                }
                model.getAsJsonObject("textures").addProperty("particle", particle);
                text = model.toString();
            }
        }
        return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 1.12.2 cannot follow a particle that points at a texture of the same model. This finds where
     * such a particle ends up, and returns null for any other model. A child that overrides the
     * texture gets its own answer.
     */
    private String particle(JsonObject model) throws IOException {
        Map<String, String> textures = new HashMap<>();
        JsonObject part = model;
        while (part != null) {
            if (part.has("textures")) {
                part.getAsJsonObject("textures").entrySet()
                    .forEach(texture -> textures.putIfAbsent(texture.getKey(), texture.getValue().getAsString()));
            }
            Path parent = null;
            if (part.has("parent")) {
                ResourceLocation name = new ResourceLocation(part.get("parent").getAsString());
                if (!"minecraft".equals(name.getNamespace())) {
                    parent = this.root.resolve("models/" + name.getPath() + ".json");
                }
            }
            part = parent == null || !Files.isRegularFile(parent) ? null
                : new Gson().fromJson(new String(Files.readAllBytes(parent), StandardCharsets.UTF_8), JsonObject.class);
        }

        String value = textures.get("particle");
        if (value == null || !value.startsWith("#")) {
            return null;
        }
        while (value != null && value.startsWith("#")) {
            value = textures.get(value.substring(1));
        }
        return value == null ? null : value.replace("create:", Prompt.ID + ":");
    }

    @Override
    public boolean resourceExists(ResourceLocation location) {
        return Prompt.ID.equals(location.getNamespace())
            && Files.isRegularFile(this.root.resolve(location.getPath()));
    }

    @Override
    public Set<String> getResourceDomains() {
        return Collections.singleton(Prompt.ID);
    }

    @Override
    public <T extends IMetadataSection> T getPackMetadata(MetadataSerializer serializer, String section) {
        return null;
    }

    @Override
    public BufferedImage getPackImage() throws IOException {
        throw new IOException(this.getPackName() + " has no image");
    }

    @Override
    public String getPackName() {
        return "Prompt's fetched assets";
    }
}
