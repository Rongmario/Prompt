/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.common.crafting.IShapedRecipe;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelBehaviour;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelConfigurationPacket;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelConnection;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelPosition;
import zone.rong.prompt.foundation.gui.AbstractSimiScreen;
import zone.rong.prompt.foundation.gui.AllGuiTextures;
import zone.rong.prompt.foundation.gui.AllIcons;
import zone.rong.prompt.foundation.gui.widget.IconButton;
import zone.rong.prompt.foundation.gui.widget.ScrollInput;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/** A panel's inputs, output, address and promises. Closing the screen saves it. */
@SideOnly(Side.CLIENT)
public class FactoryPanelScreen extends AbstractSimiScreen {

    private static final String KEY = "gui.factory_panel.";

    private final FactoryPanelBehaviour panel;

    private final boolean restocker;

    private final List<FactoryPanelConnection> connections = new ArrayList<>();

    private final List<BigItemStack> inputs = new ArrayList<>();

    private int output;

    private IRecipe recipe;

    private boolean crafting;

    private AddressEditBox address;

    private ScrollInput expiry;

    private boolean reset;

    private boolean dropLinks;

    public FactoryPanelScreen(FactoryPanelBehaviour panel) {
        this.panel = panel;
        this.restocker = panel.isRestocker();
        this.crafting = !panel.craftingArrangement.isEmpty();
        this.output = panel.recipeOutput;
        this.updateInputs();
    }

    private void updateInputs() {
        this.connections.clear();
        this.connections.addAll(this.panel.targetedBy.values());
        this.inputs.clear();
        for (FactoryPanelConnection connection : this.connections) {
            FactoryPanelBehaviour source =
                FactoryPanelBehaviour.at(this.panel.getWorld(), connection.from);
            this.inputs.add(new BigItemStack(
                source == null ? ItemStack.EMPTY : source.getFilter(), connection.amount));
        }
        this.recipe = this.findRecipe();
        this.crafting &= this.recipe != null;
    }

    /** A recipe for the panel's item that uses every input and nothing else. */
    private IRecipe findRecipe() {
        List<ItemStack> available = this.inputs.stream()
            .map(input -> input.stack)
            .filter(stack -> !stack.isEmpty())
            .toList();
        if (available.isEmpty()) {
            return null;
        }
        for (IRecipe candidate : ForgeRegistries.RECIPES) {
            if (!ItemStack.areItemsEqual(candidate.getRecipeOutput(), this.panel.getFilter())
                || !candidate.canFit(3, 3)) {
                continue;
            }
            List<Ingredient> needed = candidate.getIngredients().stream()
                .filter(ingredient -> ingredient != Ingredient.EMPTY)
                .toList();
            if (!needed.isEmpty()
                && needed.stream().allMatch(ingredient ->
                    available.stream().anyMatch(ingredient::apply))
                && available.stream().allMatch(stack ->
                    needed.stream().anyMatch(ingredient -> ingredient.apply(stack)))) {
                return candidate;
            }
        }
        return null;
    }

    /** The recipe laid out on a 3x3 grid with the inputs standing in for its ingredients. */
    private List<ItemStack> arrangement() {
        List<Ingredient> ingredients = this.recipe.getIngredients();
        int width = this.recipe instanceof IShapedRecipe shaped
            ? shaped.getRecipeWidth() : Math.min(3, ingredients.size());
        List<ItemStack> grid = new ArrayList<>();
        for (int slot = 0; slot < 9; slot++) {
            grid.add(ItemStack.EMPTY);
        }
        // Single rows and columns sit in the middle
        int offsetX = width == 1 ? 1 : 0;
        int offsetY = ingredients.size() <= width ? 1 : 0;
        for (int index = 0; index < ingredients.size(); index++) {
            Ingredient ingredient = ingredients.get(index);
            int slot = (index / width + offsetY) * 3 + index % width + offsetX;
            this.inputs.stream()
                .map(input -> input.stack)
                .filter(stack -> !stack.isEmpty() && ingredient.apply(stack))
                .findFirst()
                .ifPresent(stack -> grid.set(slot, stack.copy()));
        }
        return grid;
    }

    @Override
    public void initGui() {
        int width = AllGuiTextures.FACTORY_GAUGE_BOTTOM.getWidth();
        int height = this.background().getHeight()
            + AllGuiTextures.FACTORY_GAUGE_BOTTOM.getHeight();
        this.setWindowSize(width, height);
        super.initGui();
        Keyboard.enableRepeatEvents(true);
        this.buttonList.clear();
        int x = this.guiLeft;
        int y = this.guiTop;

        String typed = this.address == null ? this.panel.recipeAddress : this.address.getText();
        this.address = new AddressEditBox(x + 36, y + height - 51, 108, 10, null).openUpward();
        this.address.setTextColor(0x555555);
        this.address.setText(typed);

        int state = this.expiry == null
            ? this.panel.promiseClearingInterval : this.expiry.getState();
        this.expiry = new ScrollInput(x + 97, y + height - 24, 28, 16).withRange(-1, 31)
            .titled(PromptLang.translateDirect(KEY + "promises_expire_title"));
        this.expiry.setState(state);
        this.addButton(this.expiry);

        this.button(x + width - 33, y + height - 25, AllIcons.I_CONFIRM, "save_and_close",
            () -> this.mc.displayGuiScreen(null));
        this.button(x + width - 55, y + height - 25, AllIcons.I_TRASH, "reset", () -> {
            this.reset = true;
            this.mc.displayGuiScreen(null);
        });
        if (this.restocker) {
            return;
        }
        this.button(x + 31, y + 47, AllIcons.I_ADD, "connect_input", () -> {
            FactoryPanelConnectionHandler.start(this.panel, false);
            this.mc.displayGuiScreen(null);
        });
        this.button(x + 31, y + 67, AllIcons.I_MOVE_GAUGE, "relocate", () -> {
            FactoryPanelConnectionHandler.start(this.panel, true);
            this.mc.displayGuiScreen(null);
        });
        if (this.recipe != null) {
            IconButton toggle = this.button(x + 31, y + 27, AllIcons.I_3x3, "activate_crafting",
                () -> {
                });
            toggle.green = this.crafting;
            toggle.withCallback(() -> {
                this.crafting = !this.crafting;
                toggle.green = this.crafting;
                if (this.crafting) {
                    this.output = this.recipe.getRecipeOutput().getCount();
                }
            });
        }
    }

    private IconButton button(int x, int y, AllIcons icon, String tip, Runnable action) {
        IconButton button = new IconButton(x, y, icon);
        button.setToolTip(PromptLang.translateDirect(KEY + tip));
        button.withCallback(action);
        this.addButton(button);
        return button;
    }

    private AllGuiTextures background() {
        return this.restocker ? AllGuiTextures.FACTORY_GAUGE_RESTOCK
            : AllGuiTextures.FACTORY_GAUGE_RECIPE;
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (!this.panel.active || this.panel.blockEntity.isInvalid()) {
            this.mc.displayGuiScreen(null);
            return;
        }
        this.address.updateCursorCounter();
        if (this.inputs.size() != this.panel.targetedBy.size()) {
            this.updateInputs();
            this.initGui();
        }
        this.expiry.titled(PromptLang.translateDirect(KEY + (this.expiry.getState() == -1
            ? "promises_do_not_expire" : "promises_expire_title")));
    }

    private int inputX(int index) {
        return this.guiLeft + (this.restocker ? 88 : 68 + index % 3 * 20);
    }

    private int inputY(int index) {
        return this.guiTop + (this.restocker ? 12 : 28 + index / 3 * 20);
    }

    @Override
    protected void renderWindow(int mouseX, int mouseY, float partialTicks) {
        int x = this.guiLeft;
        int y = this.guiTop;
        GlStateManager.color(1, 1, 1, 1);
        if (this.restocker) {
            AllGuiTextures.FACTORY_GAUGE_RECIPE.render(x, y - 16);
        }
        this.background().render(x, y);
        AllGuiTextures.FACTORY_GAUGE_BOTTOM.render(x, y + this.background().getHeight());

        String title = text(this.restocker ? "title_as_restocker" : "title_as_recipe");
        this.fontRenderer.drawString(title,
            x + 97 - this.fontRenderer.getStringWidth(title) / 2, y + (this.restocker ? -12 : 4),
            0x3D3C48);

        if (this.restocker) {
            this.item(this.panel.getFilter(), this.inputX(0), this.inputY(0), null);
        } else if (this.crafting) {
            List<ItemStack> grid = this.arrangement();
            for (int slot = 0; slot < grid.size(); slot++) {
                this.item(grid.get(slot), this.inputX(slot), this.inputY(slot), null);
            }
        } else {
            for (int slot = 0; slot < this.inputs.size(); slot++) {
                BigItemStack input = this.inputs.get(slot);
                this.item(input.stack, this.inputX(slot), this.inputY(slot),
                    Integer.toString(input.count));
            }
        }
        if (!this.restocker) {
            this.item(this.panel.getFilter(), x + 160, y + 48, Integer.toString(this.output));
        }

        GlStateManager.pushMatrix();
        GlStateManager.translate(x + 195, y + (this.restocker ? 55 : 115), 0);
        GlStateManager.scale(3, 3, 3);
        this.item(new ItemStack(AllBlocks.FACTORY_GAUGE.asItem()), 0, 0, null);
        GlStateManager.popMatrix();

        int bottom = y + this.windowHeight - 24;
        this.item(this.panel.getFilter(), x + 68, bottom,
            Integer.toString(this.panel.getPromised()));
        if (!this.panel.targetedByLinks.isEmpty()) {
            this.item(new ItemStack(AllBlocks.REDSTONE_LINK.asItem()), x + 9, bottom, null);
        }
    }

    private void item(ItemStack stack, int x, int y, String label) {
        if (stack.isEmpty()) {
            return;
        }
        RenderHelper.enableGUIStandardItemLighting();
        this.itemRender.renderItemAndEffectIntoGUI(stack, x, y);
        if (label != null) {
            this.itemRender.renderItemOverlayIntoGUI(this.fontRenderer, stack, x, y, label);
        }
        RenderHelper.disableStandardItemLighting();
    }

    @Override
    protected void renderWindowForeground(int mouseX, int mouseY, float partialTicks) {
        GlStateManager.disableDepth();
        int state = this.expiry.getState();
        this.fontRenderer.drawStringWithShadow(
            state == -1 ? " /" : state == 0 ? "30s" : state + "m", this.expiry.x + 3,
            this.expiry.y + 4, 0xEEEEEE);
        this.address.draw(mouseX, mouseY, this.width, this.height);
        List<String> tip = this.tipAt(mouseX, mouseY);
        if (tip != null) {
            this.drawHoveringText(tip, mouseX, mouseY);
            GlStateManager.disableLighting();
        }
        GlStateManager.enableDepth();
    }

    private static String text(String key, Object... args) {
        return PromptLang.translateDirect(KEY + key, args).getFormattedText();
    }

    private static List<String> tip(String header, String... lines) {
        List<String> tip = new ArrayList<>();
        tip.add(TextFormatting.GOLD + header);
        for (String line : lines) {
            tip.add(TextFormatting.GRAY + line);
        }
        return tip;
    }

    private static boolean over(int mouseX, int mouseY, int x, int y) {
        return mouseX >= x - 1 && mouseX < x + 17 && mouseY >= y - 1 && mouseY < y + 17;
    }

    private int inputAt(int mouseX, int mouseY) {
        if (this.restocker || this.crafting) {
            return -1;
        }
        for (int slot = 0; slot < this.inputs.size(); slot++) {
            if (over(mouseX, mouseY, this.inputX(slot), this.inputY(slot))) {
                return slot;
            }
        }
        return -1;
    }

    private List<String> tipAt(int mouseX, int mouseY) {
        int x = this.guiLeft;
        int bottom = this.guiTop + this.windowHeight - 24;
        int input = this.inputAt(mouseX, mouseY);
        if (input >= 0) {
            BigItemStack stack = this.inputs.get(input);
            return tip(text("sending_item", stack.stack.getDisplayName() + " x" + stack.count),
                text("scroll_to_change_amount"), text("left_click_disconnect"));
        }
        if (!this.restocker && over(mouseX, mouseY, x + 160, this.guiTop + 48)) {
            return tip(text("expected_output",
                    this.panel.getFilter().getDisplayName() + " x" + this.output),
                text("expected_output_tip"), text("expected_output_tip_1"));
        }
        if (over(mouseX, mouseY, x + 68, bottom)) {
            int promised = this.panel.getPromised();
            return promised == 0
                ? tip(text("no_open_promises"), text("promise_prevents_oversending"))
                : tip(text("promised_items"),
                    this.panel.getFilter().getDisplayName() + " x" + promised,
                    text("left_click_reset"));
        }
        if (!this.panel.targetedByLinks.isEmpty() && over(mouseX, mouseY, x + 9, bottom)) {
            return tip(text("has_link_connections"), text("left_click_disconnect"));
        }
        if (this.address.getText().isEmpty() && mouseX >= x + 36 && mouseX < x + 144
            && mouseY >= bottom - 29 && mouseY < bottom - 17) {
            String kind = this.restocker ? "restocker_address" : "recipe_address";
            return tip(text(kind), text(kind + "_tip"), text(kind + "_tip_1"));
        }
        return null;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (this.address.click(mouseX, mouseY, button)) {
            return;
        }
        int bottom = this.guiTop + this.windowHeight - 24;
        int input = this.inputAt(mouseX, mouseY);
        if (input >= 0) {
            this.send(this.connections.get(input).from, false);
        } else if (over(mouseX, mouseY, this.guiLeft + 68, bottom)) {
            this.send(null, true);
        } else if (!this.panel.targetedByLinks.isEmpty()
            && over(mouseX, mouseY, this.guiLeft + 9, bottom)) {
            this.dropLinks = true;
            this.send(null, false);
            this.dropLinks = false;
        } else {
            super.mouseClicked(mouseX, mouseY, button);
            return;
        }
        this.mc.player.playSound(SoundEvents.UI_BUTTON_CLICK, 0.25F, 1);
    }

    @Override
    protected boolean mouseScrolled(int mouseX, int mouseY, int wheel) {
        if (this.address.scrollSuggestions(wheel)) {
            return true;
        }
        int step = wheel * (isShiftKeyDown() ? 10 : 1);
        int input = this.inputAt(mouseX, mouseY);
        if (input >= 0) {
            BigItemStack stack = this.inputs.get(input);
            stack.count = MathHelper.clamp(stack.count + step, 1, 64);
            return true;
        }
        if (!this.restocker && over(mouseX, mouseY, this.guiLeft + 160, this.guiTop + 48)) {
            this.output = MathHelper.clamp(this.output + step, 1, 64);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, wheel);
    }

    @Override
    protected void keyTyped(char character, int key) throws IOException {
        if (!this.address.type(character, key)) {
            super.keyTyped(character, key);
        }
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        this.send(null, false);
    }

    private void send(FactoryPanelPosition removed, boolean clearPromises) {
        List<ItemStack> grid = this.crafting ? this.arrangement() : List.of();
        Map<FactoryPanelPosition, Integer> amounts = new LinkedHashMap<>();
        for (int slot = 0; slot < this.inputs.size(); slot++) {
            BigItemStack input = this.inputs.get(slot);
            int amount = input.count;
            if (this.crafting) {
                // Panels holding the same item share its places in the grid between them
                int places = (int) grid.stream()
                    .filter(stack -> ItemStack.areItemsEqual(stack, input.stack))
                    .count();
                int sharers = 0;
                int before = 0;
                for (int other = 0; other < this.inputs.size(); other++) {
                    if (ItemStack.areItemsEqual(this.inputs.get(other).stack, input.stack)) {
                        sharers++;
                        before += other < slot ? 1 : 0;
                    }
                }
                amount = places / sharers + (before < places % sharers ? 1 : 0);
            }
            amounts.put(this.connections.get(slot).from, amount);
        }
        PromptNetwork.sendToServer(new FactoryPanelConfigurationPacket(this.panel.position(),
            this.address.getText(), amounts, grid, this.output, this.expiry.getState(), removed,
            clearPromises, this.reset, this.dropLinks));
    }
}
