package zone.rong.prompt.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.common.config.ConfigElement;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.fml.client.IModGuiFactory;
import net.minecraftforge.fml.client.config.DummyConfigElement.DummyCategoryElement;
import net.minecraftforge.fml.client.config.GuiConfig;
import net.minecraftforge.fml.client.config.IConfigElement;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.infrastructure.config.AllConfigs;

/** Forge's own config screen over the two config files. */
public class PromptGuiFactory implements IModGuiFactory {

    @Override
    public void initialize(Minecraft minecraft) {}

    @Override
    public boolean hasConfigGui() {
        return true;
    }

    @Override
    public GuiScreen createConfigGui(GuiScreen parent) {
        List<IConfigElement> elements = new ArrayList<>();
        elements.add(side("prompt.config.client", AllConfigs.client()));
        // Elsewhere the server's own file is in force, and this player's would change nothing.
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.world == null || minecraft.isIntegratedServerRunning()) {
            elements.add(side("prompt.config.server", AllConfigs.server()));
        }
        return new GuiConfig(parent, elements, Prompt.ID, false, false,
            I18n.format("prompt.menu.title"));
    }

    @Override
    public @Nullable Set<RuntimeOptionCategoryElement> runtimeGuiCategories() {
        return null;
    }

    private static IConfigElement side(String key, Configuration config) {
        List<IConfigElement> categories = new ArrayList<>();
        for (String name : config.getCategoryNames()) {
            if (!name.contains(Configuration.CATEGORY_SPLITTER)) {
                categories.add(new ConfigElement(config.getCategory(name)));
            }
        }
        return new DummyCategoryElement(I18n.format(key), key, categories);
    }
}
