/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client.lang;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;
import java.util.regex.Pattern;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.LanguageManager;
import net.minecraft.client.resources.Locale;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.translation.LanguageMap;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.client.resource.IResourceType;
import net.minecraftforge.client.resource.ISelectiveResourceReloadListener;
import net.minecraftforge.client.resource.VanillaResourceType;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.backport.util.Fields;
import zone.rong.prompt.foundation.utility.LangNumberFormat;

/**
 * Reads Create's {@code lang/*.json} files, which 1.12.2 does not look at, into the current locale.
 *
 * <p>Every key goes in with Prompt's namespace in place of Create's. A name 1.12.2 looks up under a key of its own shape goes
 * in under that key as well, or for an item under that key alone, see {@link #legacyKey}.
 */
@SideOnly(Side.CLIENT)
public final class PromptLangLoader implements ISelectiveResourceReloadListener {

    private static final String FALLBACK = "en_us";

    private static final Gson GSON = new Gson();

    private static final Type TABLE = new TypeToken<Map<String, String>>() {}.getType();

    /** {@code %d} and {@code %.2f}, which vanilla also turns into {@code %s} as it loads a file. */
    private static final Pattern NUMERIC = Pattern.compile("%(\\d+\\$)?[\\d.]*[df]");

    /** A percent sign that formats nothing. 1.12.2 gives up on the entry and shows its key. */
    private static final Pattern LONE_PERCENT = Pattern.compile("(?<!%)%(?!%|(\\d+\\$)?s)");

    /** The namespace in a key such as {@code block.create.shaft} or {@code create.gui.done}. */
    private static final Pattern CREATE = Pattern.compile("(^|\\.)create(?=\\.)");

    @Override
    public void onResourceManagerReload(IResourceManager manager, Predicate<IResourceType> reloading) {
        if (!reloading.test(VanillaResourceType.LANGUAGES)) {
            return;
        }

        // The declared names cover what Create has no entry for, so every other source overrides them.
        Map<String, String> names = new HashMap<>(Prompt.REGISTRATE.englishNames());
        load(manager, FALLBACK, names);
        String current = Minecraft.getMinecraft().getLanguageManager().getCurrentLanguage().getLanguageCode();
        if (!FALLBACK.equals(current)) {
            load(manager, current, names);
        }

        // Vanilla has just filled this map from the .lang files, and a resource pack's entry wins.
        Map<String, String> locale = localeEntries();
        names.forEach(locale::putIfAbsent);
        LanguageMap.replaceWith(locale);
        LangNumberFormat.update(MinecraftForgeClient.getLocale());
    }

    public static void load(IResourceManager manager, String language, Map<String, String> names) {
        ResourceLocation location =
            new ResourceLocation(Prompt.ID, "lang/" + language + ".json");
        try {
            for (IResource resource : manager.getAllResources(location)) {
                try (Reader reader =
                         new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)) {
                    Map<String, String> entries = GSON.fromJson(reader, TABLE);
                    entries.forEach((created, value) -> {
                        String key = CREATE.matcher(created).replaceFirst("$1" + Prompt.ID);
                        String text = NUMERIC.matcher(value).replaceAll("%$1s");
                        text = LONE_PERCENT.matcher(text).replaceAll("%%");
                        String legacy = legacyKey(key);

                        // 1.12.2 appends .name to whatever an item's bare key translates to.
                        if (legacy == null || !key.startsWith("item.")) {
                            names.put(key, text);
                        }
                        if (legacy != null) {
                            names.put(legacy, text);
                        }
                    });
                }
            }
        } catch (FileNotFoundException e) {
            // Create is not translated into every language 1.12.2 lists.
        } catch (IOException | JsonParseException e) {
            Prompt.LOGGER.error("Could not read {}", location, e);
        }
    }

    /**
     * The key 1.12.2 asks for, or null when it asks for Create's. {@code block.prompt.shaft} is
     * looked up as {@code tile.prompt.shaft.name}, and Prompt's one creative tab is named after
     * the namespace alone.
     */
    public static String legacyKey(String key) {
        if (key.equals("itemGroup." + Prompt.ID + ".base")) {
            return "itemGroup." + Prompt.ID;
        }
        String[] parts = key.split("\\.");
        if (parts.length != 3 || !parts[1].equals(Prompt.ID)) {
            return null;
        }
        return switch (parts[0]) {
            case "block" -> "tile." + parts[1] + "." + parts[2] + ".name";
            case "item", "entity" -> key + ".name";
            default -> null;
        };
    }

    @SuppressWarnings("unchecked")
    private static Map<String, String> localeEntries() {
        Object locale = Fields.get(null,
            Fields.find(LanguageManager.class, "CURRENT_LOCALE", "field_135049_a"));
        return (Map<String, String>) Fields.get(locale,
            Fields.find(Locale.class, "properties", "field_135032_a"));
    }
}
