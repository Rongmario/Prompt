/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextFormatting;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.backport.text.Component;
import zone.rong.prompt.backport.text.MutableComponent;
import zone.rong.prompt.content.trains.schedule.Schedule;
import zone.rong.prompt.content.trains.schedule.ScheduleEditPacket;
import zone.rong.prompt.content.trains.schedule.ScheduleEntry;
import zone.rong.prompt.content.trains.schedule.condition.ScheduleWaitCondition;
import zone.rong.prompt.content.trains.schedule.condition.ScheduledDelay;
import zone.rong.prompt.content.trains.schedule.destination.DestinationInstruction;
import zone.rong.prompt.content.trains.schedule.destination.ScheduleInstruction;
import zone.rong.prompt.foundation.gui.AbstractSimiScreen;
import zone.rong.prompt.foundation.gui.AllGuiTextures;
import zone.rong.prompt.foundation.gui.AllIcons;
import zone.rong.prompt.foundation.gui.widget.IconButton;
import zone.rong.prompt.foundation.gui.widget.Label;
import zone.rong.prompt.foundation.gui.widget.ScrollInput;
import zone.rong.prompt.foundation.gui.widget.SelectionScrollInput;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * Create's schedule editor: a scrolling column of cards, one for each stop, with its wait
 * conditions on it, and an editor for whichever is clicked. It is saved when the screen closes.
 */
public class ScheduleScreen extends AbstractSimiScreen {

    private static final int CARD_HEADER = 22;
    private static final int CARD_WIDTH = 195;
    private static final int SUGGESTIONS = 6;

    /** One card's or condition's face: an item and a line of text. */
    private record Summary(ItemStack icon, String text) {}

    private final EnumHand hand;
    private final Schedule schedule;
    private final List<String> stations;

    private final LerpedFloat scroll = LerpedFloat.linear();
    private final List<LerpedFloat> sideScrolls = new ArrayList<>();

    /** What the editor is changing, one of these two, or neither while the cards show. */
    private @Nullable ScheduleInstruction instruction;
    private @Nullable ScheduleWaitCondition condition;
    private Consumer<Boolean> onEditorClose;
    private boolean removable;
    private @Nullable GuiTextField text;
    private String textKey;

    public ScheduleScreen(EnumHand hand, Schedule schedule, List<String> stations) {
        this.hand = hand;
        this.schedule = schedule;
        this.stations = stations;
    }

    @Override
    public void initGui() {
        this.setWindowSize(AllGuiTextures.SCHEDULE.getWidth(), AllGuiTextures.SCHEDULE.getHeight());
        super.initGui();
        Keyboard.enableRepeatEvents(true);
        this.buttonList.clear();
        while (this.sideScrolls.size() < this.schedule.entries.size()) {
            this.sideScrolls.add(LerpedFloat.linear());
        }
        if (this.editing()) {
            this.buildEditor();
        } else {
            this.buildButtons();
        }
    }

    private void buildButtons() {
        IconButton confirm = new IconButton(this.guiLeft + this.windowWidth - 42,
            this.guiTop + this.windowHeight - 30, AllIcons.I_CONFIRM);
        confirm.withCallback(() -> this.mc.displayGuiScreen(null));
        this.addButton(confirm);

        IconButton cyclic = new IconButton(this.guiLeft + 21, this.guiTop + 196, AllIcons.I_REFRESH);
        cyclic.withCallback(() -> {
            this.schedule.cyclic = !this.schedule.cyclic;
            this.initGui();
        });
        cyclic.green = this.schedule.cyclic;
        cyclic.getToolTip().add(line("schedule.loop", TextFormatting.WHITE));
        cyclic.getToolTip().add(this.schedule.cyclic
            ? line("gui.schematicannon.optionEnabled", TextFormatting.DARK_GREEN)
            : line("gui.schematicannon.optionDisabled", TextFormatting.RED));
        cyclic.getToolTip().add(line("schedule.loop1", TextFormatting.GRAY));
        cyclic.getToolTip().add(line("schedule.loop2", TextFormatting.GRAY));
        this.addButton(cyclic);

        IconButton reset = new IconButton(this.guiLeft + 45, this.guiTop + 196, AllIcons.I_PRIORITY_VERY_HIGH);
        reset.withCallback(() -> {
            this.schedule.savedProgress = 0;
            this.initGui();
        });
        reset.setActive(this.schedule.savedProgress > 0 && !this.schedule.entries.isEmpty());
        reset.getToolTip().add(line("schedule.reset", TextFormatting.WHITE));
        this.addButton(reset);

        IconButton skip = new IconButton(this.guiLeft + 63, this.guiTop + 196, AllIcons.I_PRIORITY_LOW);
        skip.withCallback(() -> {
            this.schedule.savedProgress = (this.schedule.savedProgress + 1) % this.schedule.entries.size();
            this.initGui();
        });
        skip.setActive(this.schedule.entries.size() > 1);
        skip.getToolTip().add(line("schedule.skip", TextFormatting.WHITE));
        this.addButton(skip);
    }

    private static MutableComponent line(String key, TextFormatting colour) {
        return Component.translatable("prompt." + key).withStyle(colour);
    }

    // The editor

    private boolean editing() {
        return this.instruction != null || this.condition != null;
    }

    private ResourceLocation editedId() {
        return this.condition != null ? this.condition.getId() : this.instruction.getId();
    }

    private NBTTagCompound editedData() {
        return this.condition != null ? this.condition.getData() : this.instruction.getData();
    }

    private void edit(ScheduleInstruction picked, Consumer<Boolean> onClose, boolean canDelete) {
        this.instruction = picked;
        this.condition = null;
        this.open(onClose, canDelete);
    }

    private void edit(ScheduleWaitCondition picked, Consumer<Boolean> onClose, boolean canDelete) {
        this.condition = picked;
        this.instruction = null;
        this.open(onClose, canDelete);
    }

    private void open(Consumer<Boolean> onClose, boolean canDelete) {
        this.onEditorClose = onClose;
        this.removable = canDelete;
        this.initGui();
    }

    private void closeEditor(boolean confirmed) {
        this.onEditorClose.accept(confirmed);
        this.instruction = null;
        this.condition = null;
        this.text = null;
        this.initGui();
    }

    private void buildEditor() {
        this.text = null;
        boolean waiting = this.condition != null;
        List<ResourceLocation> types = new ArrayList<>(
            waiting ? Schedule.CONDITION_TYPES.keySet() : Schedule.INSTRUCTION_TYPES.keySet());
        String kind = waiting ? "condition" : "instruction";

        Label label = new Label(this.guiLeft + 59, this.guiTop + 69, Component.empty()).withShadow();
        ScrollInput type = new SelectionScrollInput(this.guiLeft + 56, this.guiTop + 65, 143, 16)
            .forOptions(types.stream().map(id -> Component.literal(name(kind, id))).toList())
            .titled(Component.translatable("prompt.schedule." + kind + "_type"))
            .writingTo(label)
            .calling(index -> {
                ResourceLocation id = types.get(index);
                if (id.equals(this.editedId())) {
                    return;
                }
                if (waiting) {
                    this.condition = Schedule.createCondition(id);
                } else {
                    this.instruction = Schedule.createInstruction(id);
                }
                this.initGui();
            })
            .setState(types.indexOf(this.editedId()));
        this.addButton(type);
        this.addButton(label);

        IconButton confirm = new IconButton(this.guiLeft + 224, this.guiTop + 87, AllIcons.I_CONFIRM);
        confirm.withCallback(() -> this.closeEditor(true));
        this.addButton(confirm);
        if (this.removable) {
            IconButton delete = new IconButton(this.guiLeft + 11, this.guiTop + 87, AllIcons.I_TRASH);
            delete.withCallback(() -> this.closeEditor(false));
            this.addButton(delete);
        }
        this.buildSettings();
    }

    private void buildSettings() {
        NBTTagCompound data = this.editedData();
        String path = this.editedId().getPath();
        int slots = slots(path).length;
        int x = this.guiLeft + (slots > 1 ? 57 + 20 * slots : 77);
        int y = this.guiTop + 92;
        String threshold = "prompt.schedule.condition.threshold.";
        switch (path) {
            case "destination" -> this.textInput(x, y, 121, "Filter");
            case "package_retrieval", "rename" -> this.textInput(x, y, 121, "Text");
            case "throttle" -> this.number(x, y, 40, "Value", 5, 100, 1, "%");
            case "delay", "idle" -> this.number(x, y, 40, "Ticks", 1, 3600, 20, "s");
            case "time_of_day" -> {
                this.number(x, y, 24, "Hour", 0, 23, 1, "");
                this.number(x + 28, y, 24, "Minute", 0, 59, 1, "");
                this.choice(x + 56, y, 60, "Rotation",
                    List.of("24h", "12h", "6h", "4h", "3h", "2h", "1h", "0:45", "0:30", "0:15"));
            }
            case "item_threshold", "fluid_threshold" -> {
                this.choice(x, y, 20, "Operator", List.of(">", "<", "="));
                this.textInput(x + 26, y, 46, "Threshold");
                if (path.equals("item_threshold")) {
                    this.choice(x + 76, y, 46, "Measure",
                        List.of(I18n.format(threshold + "items"), I18n.format(threshold + "stacks")));
                }
            }
            case "redstone_link" -> this.choice(x, y, 100, "Inverted",
                List.of(I18n.format("prompt.schedule.condition.redstone_link_on"),
                    I18n.format("prompt.schedule.condition.redstone_link_off")));
            case "player_count" -> {
                this.number(x, y, 24, "Count", 0, 100, 1, "");
                this.choice(x + 28, y, 80, "Exact",
                    List.of(I18n.format("prompt.schedule.condition.player_count.exactly"),
                        I18n.format("prompt.schedule.condition.player_count.or_above")));
            }
            default -> {}
        }
    }

    private void textInput(int x, int y, int width, String key) {
        boolean number = key.equals("Threshold");
        this.textKey = key;
        this.text = new GuiTextField(0, this.fontRenderer, x + 2, y + 1, width - 4, 9);
        this.text.setEnableBackgroundDrawing(false);
        this.text.setMaxStringLength(number ? 6 : 128);
        this.text.setText(number ? String.valueOf(this.editedData().getInteger(key))
            : this.editedData().getString(key));
        this.text.setFocused(true);
    }

    private void number(int x, int y, int width, String key, int min, int max, int unit, String suffix) {
        NBTTagCompound data = this.editedData();
        Label label = new Label(x + 3, y + 1, Component.empty()).withShadow().withSuffix(suffix);
        this.addButton(new ScrollInput(x, y - 4, width, 18)
            .withRange(min, max + 1)
            .writingTo(label)
            .titled(Component.literal(key))
            .calling(value -> data.setInteger(key, value * unit))
            .setState(MathHelper.clamp(data.getInteger(key) / unit, min, max)));
        this.addButton(label);
    }

    private void choice(int x, int y, int width, String key, List<String> options) {
        NBTTagCompound data = this.editedData();
        Label label = new Label(x + 3, y + 1, Component.empty()).withShadow();
        this.addButton(new SelectionScrollInput(x, y - 4, width, 18)
            .forOptions(options.stream().map(Component::literal).toList())
            .writingTo(label)
            .calling(index -> data.setInteger(key, index))
            .setState(MathHelper.clamp(data.getInteger(key), 0, options.size() - 1)));
        this.addButton(label);
    }

    /** The settings of the edited thing that hold an item each. */
    private static String[] slots(String path) {
        return switch (path) {
            case "item_threshold", "fluid_threshold" -> new String[] { "Item" };
            case "redstone_link" -> new String[] { "Frequency1", "Frequency2" };
            default -> new String[0];
        };
    }

    private List<String> suggestions() {
        if (this.text == null || !"destination".equals(this.editedId().getPath())) {
            return List.of();
        }
        String typed = this.text.getText().toLowerCase(Locale.ROOT);
        return this.stations.stream()
            .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(typed) && !name.equalsIgnoreCase(typed))
            .distinct()
            .limit(SUGGESTIONS)
            .toList();
    }

    private void typed(String value) {
        NBTTagCompound data = this.editedData();
        if (!this.textKey.equals("Threshold")) {
            data.setString(this.textKey, value);
            return;
        }
        String digits = value.replaceAll("[^0-9]", "");
        this.text.setText(digits);
        data.setInteger(this.textKey, digits.isEmpty() ? 0 : Integer.parseInt(digits));
    }

    // Card contents

    private static String name(String kind, ResourceLocation id) {
        return I18n.format("prompt.schedule." + kind + "." + id.getPath());
    }

    private static Summary summary(String kind, ResourceLocation id, NBTTagCompound data) {
        String path = id.getPath();
        String[] symbols = { ">", "<", "=" };
        String operator = symbols[MathHelper.clamp(data.getInteger("Operator"), 0, 2)] + " ";
        String shown = switch (path) {
            case "destination" -> data.getString("Filter");
            case "package_retrieval", "rename" -> data.getString("Text");
            case "throttle" -> data.getInteger("Value") + "%";
            case "delay", "idle" -> data.getInteger("Ticks") / 20 + "s";
            case "time_of_day" ->
                String.format(Locale.ROOT, "%d:%02d", data.getInteger("Hour"), data.getInteger("Minute"));
            case "item_threshold" -> operator + data.getInteger("Threshold") + " " + I18n.format(
                "prompt.schedule.condition.threshold." + (data.getInteger("Measure") == 0 ? "items" : "stacks"));
            case "fluid_threshold" -> operator + data.getInteger("Threshold") + "B";
            case "redstone_link" -> I18n.format("prompt.schedule.condition.redstone_link_"
                + (data.getInteger("Inverted") == 0 ? "on" : "off"));
            case "player_count" -> String.valueOf(data.getInteger("Count"));
            default -> "";
        };
        return new Summary(icon(path, data), shown.isEmpty() ? name(kind, id) : shown);
    }

    private static ItemStack icon(String path, NBTTagCompound data) {
        return switch (path) {
            case "destination" -> new ItemStack(AllBlocks.TRACK_STATION.get());
            case "package_delivery", "package_retrieval" -> new ItemStack(AllItems.PACKAGES.get(0).get());
            case "rename" -> new ItemStack(Items.NAME_TAG);
            case "throttle" -> new ItemStack(AllBlocks.CONTROLS.get());
            case "delay" -> new ItemStack(Items.REPEATER);
            case "time_of_day" -> new ItemStack(Items.CLOCK);
            case "item_threshold" -> stored(data, "Item", new ItemStack(Blocks.CHEST));
            case "fluid_threshold" -> stored(data, "Item", new ItemStack(Items.BUCKET));
            case "redstone_link" -> stored(data, "Frequency1", new ItemStack(Blocks.REDSTONE_TORCH));
            case "player_count" -> new ItemStack(AllBlocks.seat(EnumDyeColor.WHITE).get());
            case "idle" -> new ItemStack(Blocks.HOPPER);
            case "unloaded" -> new ItemStack(Items.MINECART);
            case "powered" -> new ItemStack(Blocks.LEVER);
            default -> ItemStack.EMPTY;
        };
    }

    private static ItemStack stored(NBTTagCompound data, String key, ItemStack otherwise) {
        ItemStack stack = data.hasKey(key) ? new ItemStack(data.getCompoundTag(key)) : ItemStack.EMPTY;
        return stack.isEmpty() ? otherwise : stack;
    }

    private int fieldSize(int minimum, Summary summary) {
        return Math.min(150, Math.max(this.fontRenderer.getStringWidth(summary.text())
            + (summary.icon().isEmpty() ? 0 : 20) + 16, minimum));
    }

    private int columnWidth(List<ScheduleWaitCondition> column) {
        int width = 0;
        for (ScheduleWaitCondition held : column) {
            width = Math.max(width, this.fieldSize(32, summary("condition", held.getId(), held.getData())));
        }
        return width;
    }

    private static int cardHeight(ScheduleEntry entry) {
        int rows = 0;
        for (List<ScheduleWaitCondition> column : entry.columns) {
            rows = Math.max(rows, column.size());
        }
        return CARD_HEADER + (entry.instruction.supportsConditions() ? 24 + rows * 18 : 4);
    }

    private boolean scrollsSideways(ScheduleEntry entry) {
        int width = 26;
        for (List<ScheduleWaitCondition> column : entry.columns) {
            width += this.columnWidth(column) + 10;
        }
        return width + 16 > CARD_WIDTH - 26;
    }

    private float sideScroll(ScheduleEntry entry, float partialTicks, int index) {
        float offset = 0;
        float columns = this.sideScrolls.get(index).getValue(partialTicks);
        for (List<ScheduleWaitCondition> column : entry.columns) {
            float share = Math.min(1, columns);
            offset += (this.columnWidth(column) + 10) * share;
            columns -= share;
        }
        return offset;
    }

    // Drawing

    @Override
    public void updateScreen() {
        super.updateScreen();
        this.scroll.tickChaser();
        this.sideScrolls.forEach(LerpedFloat::tickChaser);
        if (this.text != null) {
            this.text.updateCursorCounter();
        }
    }

    @Override
    protected void renderWindow(int mouseX, int mouseY, float partialTicks) {
        AllGuiTextures.SCHEDULE.render(this.guiLeft, this.guiTop);
        this.centred(I18n.format("item.prompt.schedule.name"), 4);
        this.renderCards(partialTicks);
        if (!this.editing()) {
            return;
        }

        // The items on the cards underneath would otherwise show through the editor.
        GlStateManager.clear(GL11.GL_DEPTH_BUFFER_BIT);
        this.drawGradientRect(0, 0, this.width, this.height, 0xC0101010, 0xD0101010);
        GlStateManager.color(1, 1, 1, 1);
        AllGuiTextures.SCHEDULE_EDITOR.render(this.guiLeft - 2, this.guiTop + 40);
        AllGuiTextures.PLAYER_INVENTORY.render(this.guiLeft + 38, this.guiTop + 122);
        this.fontRenderer.drawString(this.mc.player.inventory.getDisplayName().getUnformattedText(),
            this.guiLeft + 46, this.guiTop + 128, 0x505050);
        this.centred(I18n.format("prompt.schedule." + (this.condition != null ? "condition" : "instruction")
            + ".editor"), 44);

        String[] keys = slots(this.editedId().getPath());
        for (int i = 0; i < keys.length; i++) {
            AllGuiTextures.SCHEDULE_EDITOR_ADDITIONAL_SLOT.render(this.guiLeft + 53 + 20 * i, this.guiTop + 87);
            this.item(stored(this.editedData(), keys[i], ItemStack.EMPTY), this.guiLeft + 54 + 20 * i,
                this.guiTop + 88);
        }
        if (keys.length == 0) {
            this.item(icon(this.editedId().getPath(), this.editedData()), this.guiLeft + 54, this.guiTop + 88);
        }
        for (int slot = 0; slot < 36; slot++) {
            this.item(this.mc.player.inventory.getStackInSlot(slot), this.slotX(slot), this.slotY(slot));
        }
        if (this.text != null) {
            Gui.drawRect(this.text.x - 2, this.text.y - 4, this.text.x + this.text.width + 2,
                this.text.y + 12, 0xFF3A3A3A);
        }
    }

    @Override
    protected void renderWindowForeground(int mouseX, int mouseY, float partialTicks) {
        if (!this.editing()) {
            this.item(new ItemStack(AllItems.SCHEDULE.get()), this.guiLeft + this.windowWidth,
                this.guiTop + this.windowHeight - 56);
            this.pointAt(mouseX, mouseY, -1);
            return;
        }
        if (this.text == null) {
            return;
        }
        GlStateManager.pushMatrix();
        GlStateManager.translate(0, 0, 300);
        this.text.drawTextBox();
        List<String> names = this.suggestions();
        int y = this.text.y + 14;
        for (String name : names) {
            Gui.drawRect(this.text.x - 2, y, this.text.x + this.text.width + 2, y + 11, 0xF0101010);
            this.fontRenderer.drawStringWithShadow(name, this.text.x, y + 2, 0xAAAAAA);
            y += 11;
        }
        GlStateManager.popMatrix();
    }

    private void centred(String title, int y) {
        int centre = this.guiLeft + (this.windowWidth - 8) / 2;
        this.fontRenderer.drawString(title, centre - this.fontRenderer.getStringWidth(title) / 2,
            this.guiTop + y, 0x505050);
    }

    private void item(ItemStack stack, int x, int y) {
        if (stack.isEmpty()) {
            return;
        }
        RenderHelper.enableGUIStandardItemLighting();
        this.itemRender.renderItemAndEffectIntoGUI(stack, x, y);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableLighting();
    }

    private static void stretch(AllGuiTextures texture, int x, int y, int width, int height) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(texture.location);
        Gui.drawScaledCustomSizeModalRect(x, y, texture.getStartX(), texture.getStartY(), texture.getWidth(),
            texture.getHeight(), width, height, 256, 256);
    }

    private void clip(int left, int top, int right, int bottom) {
        int scale = new ScaledResolution(this.mc).getScaleFactor();
        GL11.glScissor(left * scale, this.mc.displayHeight - bottom * scale,
            Math.max(0, right - left) * scale, Math.max(0, bottom - top) * scale);
    }

    private void renderCards(float partialTicks) {
        stretch(AllGuiTextures.SCHEDULE_STRIP_DARK, this.guiLeft + 33, this.guiTop + 16, 3, 173);
        int y = 25;
        List<ScheduleEntry> entries = this.schedule.entries;
        int offset = -Math.round(this.scroll.getValue(partialTicks));

        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        for (int i = 0; i <= entries.size(); i++) {
            this.clip(this.guiLeft + 16, this.guiTop + 16, this.guiLeft + 236, this.guiTop + 189);
            if (this.schedule.savedProgress == i && !entries.isEmpty()) {
                int expected = offset + this.guiTop + y + 4;
                int shown = MathHelper.clamp(expected, this.guiTop + 18, this.guiTop + 170);
                (expected == shown ? AllGuiTextures.SCHEDULE_POINTER : AllGuiTextures.SCHEDULE_POINTER_OFFSCREEN)
                    .render(this.guiLeft, shown);
            }
            if (i == 0) {
                stretch(AllGuiTextures.SCHEDULE_STRIP_LIGHT, this.guiLeft + 33, this.guiTop + 16 + offset, 3, 10);
            }
            if (i == entries.size()) {
                if (i > 0) {
                    y += 9;
                }
                AllGuiTextures.SCHEDULE_STRIP_END.render(this.guiLeft + 29, this.guiTop + y + offset);
                AllGuiTextures.SCHEDULE_CARD_NEW.render(this.guiLeft + 43, this.guiTop + y + offset);
                break;
            }

            ScheduleEntry entry = entries.get(i);
            int height = cardHeight(entry);
            int top = this.guiTop + y + offset;
            this.renderCard(entry, i, this.guiLeft + 25, top, height);
            y += height;
            if (i + 1 < entries.size()) {
                AllGuiTextures.SCHEDULE_STRIP_DOTTED.render(this.guiLeft + 29, this.guiTop + y + offset - 3);
                y += 10;
            }
            if (!entry.instruction.supportsConditions()) {
                continue;
            }

            this.clip(this.guiLeft + 43, Math.max(this.guiTop + 16, top + 24), this.guiLeft + 204,
                Math.min(this.guiTop + 189, top + height - 2));
            this.renderConditions(entry, this.guiLeft + 25 - Math.round(this.sideScroll(entry, partialTicks, i)), top);
            if (this.scrollsSideways(entry)) {
                this.clip(this.guiLeft + 16, this.guiTop + 16, this.guiLeft + 236, this.guiTop + 189);
                int centre = (height - 8 + CARD_HEADER) / 2;
                float column = this.sideScrolls.get(i).getChaseTarget();
                if (column > 0) {
                    AllGuiTextures.SCHEDULE_SCROLL_LEFT.render(this.guiLeft + 40, top + centre);
                }
                if (column < entry.columns.size() - 1) {
                    AllGuiTextures.SCHEDULE_SCROLL_RIGHT.render(this.guiLeft + 203, top + centre);
                }
            }
        }
        GL11.glDisable(GL11.GL_SCISSOR_TEST);

        this.drawGradientRect(this.guiLeft + 16, this.guiTop + 16, this.guiLeft + 236, this.guiTop + 26,
            0x77000000, 0x00000000);
        this.drawGradientRect(this.guiLeft + 16, this.guiTop + 179, this.guiLeft + 236, this.guiTop + 189,
            0x00000000, 0x77000000);
        GlStateManager.color(1, 1, 1, 1);
    }

    private void renderCard(ScheduleEntry entry, int index, int x, int y, int height) {
        boolean waits = entry.instruction.supportsConditions();
        AllGuiTextures light = AllGuiTextures.SCHEDULE_CARD_LIGHT;
        AllGuiTextures medium = AllGuiTextures.SCHEDULE_CARD_MEDIUM;
        stretch(light, x, y + 1, CARD_WIDTH, height - 2);
        stretch(light, x + 1, y, CARD_WIDTH - 2, height);
        stretch(AllGuiTextures.SCHEDULE_CARD_DARK, x + 1, y + 1, CARD_WIDTH - 2, height - 2);
        stretch(medium, x + 2, y + 2, CARD_WIDTH - 4, height - 4);
        stretch(waits ? light : medium, x + 2, y + 2, CARD_WIDTH - 4, CARD_HEADER);

        AllGuiTextures.SCHEDULE_CARD_REMOVE.render(x + CARD_WIDTH - 14, y + 2);
        AllGuiTextures.SCHEDULE_CARD_DUPLICATE.render(x + CARD_WIDTH - 14, y + height - 14);
        if (index > 0) {
            AllGuiTextures.SCHEDULE_CARD_MOVE_UP.render(x + CARD_WIDTH, y + CARD_HEADER - 14);
        }
        if (index < this.schedule.entries.size() - 1) {
            AllGuiTextures.SCHEDULE_CARD_MOVE_DOWN.render(x + CARD_WIDTH, y + CARD_HEADER);
        }

        stretch(AllGuiTextures.SCHEDULE_STRIP_LIGHT, x + 8, y, 3, height + 10);
        (waits ? AllGuiTextures.SCHEDULE_STRIP_TRAVEL : AllGuiTextures.SCHEDULE_STRIP_ACTION).render(x + 4, y + 6);
        if (waits) {
            AllGuiTextures.SCHEDULE_STRIP_WAIT.render(x + 4, y + 28);
        }
        this.field(summary("instruction", entry.instruction.getId(), entry.instruction.getData()), x + 26, y + 5,
            100);
    }

    private void renderConditions(ScheduleEntry entry, int x, int y) {
        int offset = x + 26;
        for (List<ScheduleWaitCondition> column : entry.columns) {
            int width = this.columnWidth(column);
            for (int row = 0; row < column.size(); row++) {
                ScheduleWaitCondition held = column.get(row);
                this.field(summary("condition", held.getId(), held.getData()), offset, y + 29 + row * 18, width);
            }
            AllGuiTextures.SCHEDULE_CONDITION_APPEND.render(offset + (width - 10) / 2, y + 29 + column.size() * 18);
            offset += width + 10;
        }
        AllGuiTextures.SCHEDULE_CONDITION_NEW.render(offset - 3, y + 29);
    }

    private void field(Summary summary, int x, int y, int minimum) {
        int width = this.fieldSize(minimum, summary);
        boolean hasItem = !summary.icon().isEmpty();
        stretch(AllGuiTextures.SCHEDULE_CONDITION_MIDDLE, x, y, width, 16);
        AllGuiTextures.SCHEDULE_CONDITION_LEFT.render(x - 3, y);
        AllGuiTextures.SCHEDULE_CONDITION_RIGHT.render(x + width - 2, y);
        if (hasItem) {
            AllGuiTextures.SCHEDULE_CONDITION_ITEM.render(x + 3, y);
            this.item(summary.icon(), x + 4, y);
        }
        this.fontRenderer.drawStringWithShadow(this.fontRenderer.trimStringToWidth(summary.text(), 120),
            x + (hasItem ? 28 : 8), y + 4, 0xF2F2EE);
        GlStateManager.color(1, 1, 1, 1);
    }

    // Input

    private void hint(boolean show, int mouseX, int mouseY, String... lines) {
        if (show) {
            this.drawHoveringText(List.of(lines), mouseX, mouseY);
            GlStateManager.disableLighting();
        }
    }

    private static String gui(String key) {
        return I18n.format("prompt.gui.schedule." + key);
    }

    /**
     * Finds what of the cards is under the mouse. A button of 0 or 1 acts on it, and -1 only says
     * what it is.
     */
    private boolean pointAt(int mouseX, int mouseY, int button) {
        int x = mouseX - this.guiLeft - 25;
        int y = mouseY - this.guiTop - 25;
        if (x < 0 || x >= 205 || y < 0 || y >= 173) {
            return false;
        }
        y += Math.round(this.scroll.getValue());

        boolean look = button == -1;
        String edit = TextFormatting.DARK_GRAY + "" + TextFormatting.ITALIC + gui("lmb_edit");
        String erase = TextFormatting.DARK_GRAY + "" + TextFormatting.ITALIC + gui("rmb_remove");
        List<ScheduleEntry> entries = this.schedule.entries;
        for (int i = 0; i < entries.size(); i++) {
            ScheduleEntry entry = entries.get(i);
            int height = cardHeight(entry);
            if (y >= height + 5) {
                y -= height + 10;
                if (y < 0) {
                    return false;
                }
                continue;
            }

            Summary face = summary("instruction", entry.instruction.getId(), entry.instruction.getData());
            if (x > 25 && x <= 25 + this.fieldSize(100, face) && y > 4 && y <= 20) {
                this.hint(look, mouseX, mouseY, name("instruction", entry.instruction.getId()), face.text(), edit);
                if (button == 0) {
                    ScheduleInstruction copy = ScheduleInstruction.fromTag(entry.instruction.write());
                    this.edit(copy, confirmed -> {
                        if (confirmed) {
                            entry.instruction = this.instruction;
                        }
                    }, false);
                }
                return true;
            }

            if (x > 180 && x <= 192) {
                if (y > 0 && y <= 14) {
                    this.hint(look, mouseX, mouseY, gui("remove_entry"));
                    if (button == 0) {
                        entries.remove(i);
                        this.sideScrolls.remove(i);
                        this.initGui();
                    }
                    return true;
                }
                if (y > height - 14) {
                    this.hint(look, mouseX, mouseY, gui("duplicate"));
                    if (button == 0) {
                        entries.add(i, ScheduleEntry.fromTag(entry.write()));
                        this.initGui();
                    }
                    return true;
                }
            }

            if (x > 194) {
                if (y > 7 && y <= 20 && i > 0) {
                    this.hint(look, mouseX, mouseY, gui("move_up"));
                    if (button == 0) {
                        entries.add(i - 1, entries.remove(i));
                        this.initGui();
                    }
                    return true;
                }
                if (y > 20 && y <= 33 && i < entries.size() - 1) {
                    this.hint(look, mouseX, mouseY, gui("move_down"));
                    if (button == 0) {
                        entries.add(i + 1, entries.remove(i));
                        this.initGui();
                    }
                    return true;
                }
            }

            int centre = (height - 8 + CARD_HEADER) / 2;
            if (y > centre - 1 && y <= centre + 7 && this.scrollsSideways(entry)) {
                LerpedFloat side = this.sideScrolls.get(i);
                float column = side.getChaseTarget();
                if (x > 12 && x <= 19 && column > 0) {
                    if (button == 0) {
                        side.chase(column - 1, 0.5F, LerpedFloat.Chaser.EXP);
                    }
                    return true;
                }
                if (x > 177 && x <= 184 && column < entry.columns.size() - 1) {
                    if (button == 0) {
                        side.chase(column + 1, 0.5F, LerpedFloat.Chaser.EXP);
                    }
                    return true;
                }
            }

            x -= 18;
            y -= 28;
            if (x < 0 || y < 0 || x > 160 || !entry.instruction.supportsConditions()) {
                return false;
            }
            x += Math.round(this.sideScroll(entry, 1, i)) - 8;
            return this.pointAtCondition(entry, x, y, mouseX, mouseY, button, edit, erase);
        }

        if (x < 18 || x > 33 || y > 14) {
            return false;
        }
        this.hint(look, mouseX, mouseY, gui("add_entry"));
        if (button == 0) {
            this.edit(new DestinationInstruction(), confirmed -> {
                if (!confirmed) {
                    return;
                }
                ScheduleEntry added = new ScheduleEntry(this.instruction);
                added.add(new ScheduledDelay());
                this.schedule.entries.add(added);
            }, true);
        }
        return true;
    }

    private boolean pointAtCondition(ScheduleEntry entry, int x, int y, int mouseX, int mouseY, int button,
                                     String edit, String erase) {
        boolean look = button == -1;
        List<List<ScheduleWaitCondition>> columns = entry.columns;
        for (List<ScheduleWaitCondition> column : columns) {
            if (x < 0) {
                return false;
            }
            int width = this.columnWidth(column);
            if (x >= width) {
                x -= width + 10;
                continue;
            }

            int row = y / 18;
            if (row < column.size()) {
                ScheduleWaitCondition held = column.get(row);
                boolean canRemove = column.size() > 1 || columns.size() > 1;
                Summary face = summary("condition", held.getId(), held.getData());
                if (canRemove) {
                    this.hint(look, mouseX, mouseY, name("condition", held.getId()), face.text(), edit, erase);
                } else {
                    this.hint(look, mouseX, mouseY, name("condition", held.getId()), face.text(), edit);
                }
                Runnable remove = () -> {
                    column.remove(row);
                    if (column.isEmpty()) {
                        columns.remove(column);
                    }
                };
                if (button == 1 && canRemove) {
                    remove.run();
                }
                if (button == 0) {
                    this.edit(ScheduleWaitCondition.fromTag(held.write()), confirmed -> {
                        if (confirmed) {
                            column.set(row, this.condition);
                        } else {
                            remove.run();
                        }
                    }, canRemove);
                }
                return true;
            }

            if (y > 18 * column.size() && y <= 18 * column.size() + 10 && x >= width / 2 - 5 && x < width / 2 + 5) {
                this.hint(look, mouseX, mouseY, gui("add_condition"));
                if (button == 0) {
                    this.edit(new ScheduledDelay(), confirmed -> {
                        if (confirmed) {
                            column.add(this.condition);
                        }
                    }, true);
                }
                return true;
            }
            return false;
        }

        if (x < 0 || x > 15 || y > 20) {
            return false;
        }
        this.hint(look, mouseX, mouseY, gui("alternative_condition"));
        if (button == 0) {
            this.edit(new ScheduledDelay(), confirmed -> {
                if (confirmed) {
                    columns.add(new ArrayList<>(List.of(this.condition)));
                }
            }, true);
        }
        return true;
    }

    private int slotX(int slot) {
        return this.guiLeft + 46 + slot % 9 * 18;
    }

    /** The hotbar sits under the three rows of the backpack. */
    private int slotY(int slot) {
        return this.guiTop + (slot < 9 ? 198 : 140 + (slot / 9 - 1) * 18);
    }

    private static boolean over(int mouseX, int mouseY, int x, int y) {
        return mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (!this.editing()) {
            if (!this.pointAt(mouseX, mouseY, button)) {
                super.mouseClicked(mouseX, mouseY, button);
            }
            return;
        }

        if (this.text != null) {
            int y = this.text.y + 14;
            for (String name : this.suggestions()) {
                if (mouseX >= this.text.x - 2 && mouseX < this.text.x + this.text.width + 2 && mouseY >= y
                    && mouseY < y + 11) {
                    this.text.setText(name);
                    this.typed(name);
                    return;
                }
                y += 11;
            }
            this.text.mouseClicked(mouseX, mouseY, button);
        }

        NBTTagCompound data = this.editedData();
        String[] keys = slots(this.editedId().getPath());
        for (int i = 0; i < keys.length; i++) {
            if (over(mouseX, mouseY, this.guiLeft + 54 + 20 * i, this.guiTop + 88)) {
                data.removeTag(keys[i]);
                return;
            }
        }
        for (int slot = 0; slot < 36 && keys.length > 0; slot++) {
            ItemStack clicked = this.mc.player.inventory.getStackInSlot(slot);
            if (clicked.isEmpty() || !over(mouseX, mouseY, this.slotX(slot), this.slotY(slot))) {
                continue;
            }
            // The first free slot, or else the last.
            String key = keys[keys.length - 1];
            for (String candidate : keys) {
                if (!data.hasKey(candidate)) {
                    key = candidate;
                    break;
                }
            }
            ItemStack one = clicked.copy();
            one.setCount(1);
            data.setTag(key, one.serializeNBT());
            return;
        }
        super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected boolean mouseScrolled(int mouseX, int mouseY, int wheel) {
        if (this.editing()) {
            return super.mouseScrolled(mouseX, mouseY, wheel);
        }
        if (isShiftKeyDown()) {
            int y = mouseY - this.guiTop - 25 + Math.round(this.scroll.getValue());
            for (int i = 0; i < this.schedule.entries.size(); i++) {
                ScheduleEntry entry = this.schedule.entries.get(i);
                int height = cardHeight(entry);
                if (y >= height) {
                    y -= height + 9;
                    if (y < 0) {
                        break;
                    }
                    continue;
                }
                if (y < 24 || !this.scrollsSideways(entry)) {
                    break;
                }
                LerpedFloat side = this.sideScrolls.get(i);
                float column = MathHelper.clamp(side.getChaseTarget() - wheel, 0, entry.columns.size() - 1);
                side.chase(column, 0.5F, LerpedFloat.Chaser.EXP);
                return true;
            }
        }

        int most = 40 - 173;
        for (ScheduleEntry entry : this.schedule.entries) {
            most += cardHeight(entry) + 10;
        }
        this.scroll.chase(most > 0 ? MathHelper.clamp((int) this.scroll.getChaseTarget() - wheel * 12, 0, most) : 0,
            0.7F, LerpedFloat.Chaser.EXP);
        return true;
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (!this.editing()) {
            super.keyTyped(typedChar, keyCode);
            return;
        }
        if (keyCode == Keyboard.KEY_ESCAPE) {
            super.keyTyped(typedChar, keyCode);
            return;
        }
        if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
            this.closeEditor(true);
            return;
        }
        if (this.text == null) {
            return;
        }
        if (keyCode == Keyboard.KEY_TAB) {
            List<String> names = this.suggestions();
            if (!names.isEmpty()) {
                this.text.setText(names.get(0));
                this.typed(names.get(0));
            }
        } else if (this.text.textboxKeyTyped(typedChar, keyCode)) {
            this.typed(this.text.getText());
        }
    }

    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
        Keyboard.enableRepeatEvents(false);
        PromptNetwork.sendToServer(new ScheduleEditPacket(this.hand, this.schedule.write()));
    }
}
