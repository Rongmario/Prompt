/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.processing.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSyntaxException;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import javax.annotation.Nullable;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.JsonUtils;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.crafting.JsonContext;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import net.minecraftforge.oredict.ShapedOreRecipe;
import org.apache.commons.io.FilenameUtils;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.kinetics.crafter.RecipeGridHandler;

/**
 * Reads processing recipes from JSON.
 *
 * <p>A mod ships them in {@code assets/<modid>/processing_recipes}, and a pack puts them in
 * {@code config/prompt/recipes/<namespace>}. Forge reads every file under a mod's {@code recipes}
 * folder as a crafting recipe, so they cannot live there. The files of the pack come last. One
 * with the name of an earlier recipe replaces it, or only removes it when its {@code conditions}
 * do not hold.
 *
 * <p>The fields are Create's. An item and its conditions are written the way Forge's own crafting
 * recipes write them, and an entry with a {@code fluid} is a fluid.
 */
public final class ProcessingRecipeLoader {

    private static final String FOLDER = "processing_recipes";

    /** Written as Forge writes a shaped recipe, with room for more than three rows and columns. */
    private static final String MECHANICAL_CRAFTING = Prompt.ID + ":mechanical_crafting";

    /** The machines a sequenced assembly can pass through. */
    private static final List<ProcessingRecipes> ASSEMBLY_STEPS = List.of(ProcessingRecipes.PRESSING,
        ProcessingRecipes.CUTTING, ProcessingRecipes.FILLING, ProcessingRecipes.DEPLOYING);

    private ProcessingRecipeLoader() {}

    public static void loadAll() {
        for (ModContainer mod : Loader.instance().getActiveModList()) {
            String namespace = Prompt.ID.equals(mod.getModId()) ? Prompt.ID : mod.getModId();
            CraftingHelper.findFiles(mod, "assets/" + namespace + "/" + FOLDER, null,
                (root, file) -> {
                    loadFile(namespace, root, file);
                    return true;
                }, true, true);
        }
        loadFolder(new File(Loader.instance().getConfigDir(), "prompt/recipes").toPath());
    }

    /** Reads a folder that holds one folder for each namespace. */
    public static void loadFolder(Path folder) {
        if (!Files.isDirectory(folder)) {
            return;
        }
        try (Stream<Path> files = Files.walk(folder)) {
            files.sorted().filter(file -> folder.relativize(file).getNameCount() > 1).forEach(file -> {
                String namespace = folder.relativize(file).getName(0).toString();
                loadFile(namespace, folder.resolve(namespace), file);
            });
        } catch (IOException e) {
            Prompt.LOGGER.error("Could not read the processing recipes in {}", folder, e);
        }
    }

    private static void loadFile(String namespace, Path root, Path file) {
        String name = FilenameUtils.separatorsToUnix(root.relativize(file).toString());
        if (!name.endsWith(".json")) {
            return;
        }
        ResourceLocation id = new ResourceLocation(namespace, FilenameUtils.removeExtension(name));
        try (BufferedReader reader = Files.newBufferedReader(file)) {
            load(id, JsonUtils.fromJson(CraftingHelper.GSON, reader, JsonObject.class));
        } catch (IOException | JsonParseException | IllegalArgumentException e) {
            Prompt.LOGGER.error("Could not load the processing recipe {} from {}", id, file, e);
        }
    }

    public static void load(ResourceLocation id, JsonObject json) {
        JsonContext context = new JsonContext(id.getNamespace());
        if (!CraftingHelper.processConditions(json, "conditions", context)) {
            ProcessingRecipes.remove(id);
            RecipeGridHandler.RECIPES.remove(id);
            return;
        }
        if (MECHANICAL_CRAFTING.equals(JsonUtils.getString(json, "type"))) {
            RecipeGridHandler.RECIPES.put(id, ShapedOreRecipe.factory(context, json));
            return;
        }
        ProcessingRecipes type = type(json);
        type.add(id, type == ProcessingRecipes.SEQUENCED_ASSEMBLY ? sequence(json, context)
            : recipe(json, context));
    }

    private static ProcessingRecipes type(JsonObject json) {
        String name = JsonUtils.getString(json, "type");
        ProcessingRecipes type = ProcessingRecipes.byName(new ResourceLocation(name));
        if (type == null) {
            throw new JsonSyntaxException("Unknown processing recipe type '" + name + "'");
        }
        return type;
    }

    private static ProcessingRecipe recipe(JsonObject json, JsonContext context) {
        ProcessingRecipe.Builder recipe = ProcessingRecipe.builder();
        for (JsonElement element : JsonUtils.getJsonArray(json, "ingredients")) {
            if (element.isJsonObject() && element.getAsJsonObject().has("fluid")) {
                recipe.require(fluidIngredient(element.getAsJsonObject()));
            } else {
                recipe.require(CraftingHelper.getIngredient(element, context));
            }
        }
        for (JsonElement element : JsonUtils.getJsonArray(json, "results")) {
            JsonObject result = JsonUtils.getJsonObject(element, "result");
            if (result.has("fluid")) {
                recipe.output(fluidResult(result));
            } else {
                recipe.output(output(result, context));
            }
        }
        recipe.duration(JsonUtils.getInt(json, "processing_time", 0));
        recipe.requiresHeat(heat(JsonUtils.getString(json, "heat_requirement", "none")));
        if (JsonUtils.getBoolean(json, "keep_held_item", false)) {
            recipe.toolNotConsumed();
        }
        return recipe.build();
    }

    private static SequencedAssemblyRecipe sequence(JsonObject json, JsonContext context) {
        List<SequencedAssemblyRecipe.Step> steps = new ArrayList<>();
        for (JsonElement element : JsonUtils.getJsonArray(json, "sequence")) {
            JsonObject step = JsonUtils.getJsonObject(element, "step");
            ProcessingRecipes type = type(step);
            if (!ASSEMBLY_STEPS.contains(type)) {
                throw new JsonSyntaxException(type + " is not supported in sequenced assembly");
            }
            ProcessingRecipe recipe = recipe(step, context);
            type.validate(recipe);
            steps.add(new SequencedAssemblyRecipe.Step(type, recipe));
        }
        List<ProcessingOutput> results = new ArrayList<>();
        for (JsonElement element : JsonUtils.getJsonArray(json, "results")) {
            results.add(output(JsonUtils.getJsonObject(element, "result"), context));
        }
        return new SequencedAssemblyRecipe(CraftingHelper.getIngredient(json.get("ingredient"), context),
            CraftingHelper.getItemStack(JsonUtils.getJsonObject(json, "transitional_item"), context),
            steps, JsonUtils.getInt(json, "loops", 1), results);
    }

    private static ProcessingOutput output(JsonObject json, JsonContext context) {
        ItemStack stack = CraftingHelper.getItemStack(json, context);
        return new ProcessingOutput(stack, JsonUtils.getFloat(json, "chance", 1.0F));
    }

    private static HeatCondition heat(String name) {
        for (HeatCondition condition : HeatCondition.values()) {
            if (condition.name().toLowerCase(Locale.ROOT).equals(name)) {
                return condition;
            }
        }
        throw new JsonSyntaxException("Unknown heat requirement '" + name + "'");
    }

    /** One name, or a list of names of which any will do. A fluid no mod has is passed over. */
    private static FluidIngredient fluidIngredient(JsonObject json) {
        List<String> fluids = new ArrayList<>();
        if (json.get("fluid").isJsonArray()) {
            json.getAsJsonArray("fluid").forEach(name -> fluids.add(JsonUtils.getString(name, "fluid")));
        } else {
            fluids.add(JsonUtils.getString(json, "fluid"));
        }
        if (fluids.stream().noneMatch(FluidRegistry::isFluidRegistered)) {
            throw new JsonSyntaxException("Unknown fluid " + fluids);
        }
        return new FluidIngredient(List.copyOf(fluids), amount(json), nbt(json));
    }

    private static FluidStack fluidResult(JsonObject json) {
        String name = JsonUtils.getString(json, "fluid");
        Fluid fluid = FluidRegistry.getFluid(name);
        if (fluid == null) {
            throw new JsonSyntaxException("Unknown fluid '" + name + "'");
        }
        return new FluidStack(fluid, amount(json), nbt(json));
    }

    private static int amount(JsonObject json) {
        return JsonUtils.getInt(json, "amount", Fluid.BUCKET_VOLUME);
    }

    private static @Nullable NBTTagCompound nbt(JsonObject json) {
        if (!json.has("nbt")) {
            return null;
        }
        JsonElement nbt = json.get("nbt");
        try {
            return JsonToNBT.getTagFromJson(nbt.isJsonObject() ? nbt.toString()
                : JsonUtils.getString(nbt, "nbt"));
        } catch (NBTException e) {
            throw new JsonSyntaxException("Invalid NBT: " + nbt, e);
        }
    }
}
