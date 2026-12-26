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

import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;

import zone.rong.prompt.content.trains.schedule.Schedule;
import zone.rong.prompt.content.trains.schedule.ScheduleEditPacket;
import zone.rong.prompt.content.trains.schedule.ScheduleEntry;
import zone.rong.prompt.content.trains.schedule.condition.ScheduleWaitCondition;
import zone.rong.prompt.content.trains.schedule.destination.ScheduleInstruction;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * Edits a schedule: stops on the left, the picked stop's instruction and wait conditions on the
 * right. It is saved when the screen closes.
 */
public class ScheduleScreen extends ButtonScreen {

    private static final int STOPS_SHOWN = 9;
    private static final int CONDITIONS_SHOWN = 4;
    private static final int RIGHT = 118;
    private static final int INVENTORY_Y = 66;

    /** One editable value of an instruction or condition. */
    private record Setting(String key, Kind kind, int min, int max, int step,
                           String... choices) {

        private enum Kind { TEXT, NUMBER, SECONDS, CHOICE, ITEM }
    }

    private final EnumHand hand;
    private final Schedule schedule;
    private final List<String> stations;

    private int selected;
    private int stopScroll;
    private int column;
    private int condition = -1;
    private String itemKey;

    public ScheduleScreen(EnumHand hand, Schedule schedule, List<String> stations) {
        this.hand = hand;
        this.schedule = schedule;
        this.stations = stations;
    }

    @Override
    public void initGui() {
        this.setWindowSize(312, 224);
        super.initGui();
    }

    @Override
    protected void build() {
        this.selected = Math.max(0, Math.min(this.selected, this.schedule.entries.size() - 1));
        this.stopScroll = Math.max(0,
            Math.min(this.stopScroll, this.schedule.entries.size() - STOPS_SHOWN));
        this.buildStops();
        ScheduleEntry entry = this.entry();
        if (entry == null) {
            return;
        }

        ScheduleInstruction instruction = entry.instruction;
        this.button(RIGHT, 0, 194, this.name("instruction", instruction.getId()), () -> {
            ScheduleInstruction next = Schedule.createInstruction(
                next(Schedule.INSTRUCTION_TYPES.keySet(), instruction.getId()));
            entry.instruction = next;
            this.condition = -1;
        });
        this.buildSettings(instruction.getId().getPath(), instruction.getData(), 18);
        if (instruction.supportsConditions()) {
            this.buildConditions(entry);
        }
    }

    private void buildStops() {
        for (int row = 0; row < STOPS_SHOWN; row++) {
            int index = this.stopScroll + row;
            if (index >= this.schedule.entries.size()) {
                break;
            }
            ScheduleInstruction instruction = this.schedule.entries.get(index).instruction;
            String detail = instruction.getData().getString("Filter")
                + instruction.getData().getString("Text");
            String label = (index == this.selected ? "> " : "") + (index + 1) + ". "
                + (detail.isEmpty() ? this.name("instruction", instruction.getId()) : detail);
            this.button(0, row * 15, 112, this.fontRenderer.trimStringToWidth(label, 104), () -> {
                this.selected = index;
                this.column = 0;
                this.condition = -1;
            });
        }

        int y = STOPS_SHOWN * 15 + 2;
        this.button(0, y, 28, "+", () -> {
            ScheduleEntry added = new ScheduleEntry(Schedule.createInstruction(
                Schedule.INSTRUCTION_TYPES.keySet().iterator().next()));
            added.add(Schedule.createCondition(
                Schedule.CONDITION_TYPES.keySet().iterator().next()));
            this.selected = this.schedule.entries.isEmpty() ? 0 : this.selected + 1;
            this.schedule.entries.add(this.selected, added);
            this.stopScroll = this.selected - STOPS_SHOWN + 1;
            this.column = 0;
            this.condition = -1;
        });
        this.button(28, y, 28, "x", () -> {
            if (!this.schedule.entries.isEmpty()) {
                this.schedule.entries.remove(this.selected);
                this.condition = -1;
            }
        });
        this.button(56, y, 28, "\u25b2", () -> this.moveStop(-1));
        this.button(84, y, 28, "\u25bc", () -> this.moveStop(1));
        this.button(0, y + 16, 112,
            I18n.format("prompt.schedule.loop") + ": "
                + I18n.format(this.schedule.cyclic ? "gui.yes" : "gui.no"),
            () -> this.schedule.cyclic = !this.schedule.cyclic);
        this.button(0, y + 32, 112,
            I18n.format("prompt.schedule.start_at") + ": " + (this.schedule.savedProgress + 1),
            () -> this.schedule.savedProgress =
                (this.schedule.savedProgress + 1) % Math.max(1, this.schedule.entries.size()));
        this.button(0, y + 52, 112, I18n.format("gui.done"),
            () -> this.mc.displayGuiScreen(null));
    }

    private void moveStop(int by) {
        int to = this.selected + by;
        if (to >= 0 && to < this.schedule.entries.size()) {
            this.schedule.entries.add(to, this.schedule.entries.remove(this.selected));
            this.selected = to;
        }
    }

    private void buildConditions(ScheduleEntry entry) {
        this.column = Math.max(0, Math.min(this.column, entry.columns.size() - 1));
        int columns = entry.columns.size();
        this.button(RIGHT, 52, 20, "<", () -> {
            this.column = Math.floorMod(this.column - 1, Math.max(1, columns));
            this.condition = -1;
        });
        this.button(RIGHT + 130, 52, 20, ">", () -> {
            this.column = (this.column + 1) % Math.max(1, columns);
            this.condition = -1;
        });
        this.button(RIGHT + 152, 52, 42, "+ OR", () -> {
            List<ScheduleWaitCondition> added = new ArrayList<>();
            added.add(Schedule.createCondition(
                Schedule.CONDITION_TYPES.keySet().iterator().next()));
            entry.columns.add(added);
            this.column = entry.columns.size() - 1;
            this.condition = 0;
        });
        if (columns == 0) {
            return;
        }

        List<ScheduleWaitCondition> list = entry.columns.get(this.column);
        this.condition = Math.min(this.condition, list.size() - 1);
        int first = Math.max(0, this.condition - CONDITIONS_SHOWN + 1);
        for (int row = 0; row < CONDITIONS_SHOWN && first + row < list.size(); row++) {
            int index = first + row;
            this.button(RIGHT, 68 + row * 15, 150,
                (index == this.condition ? "> " : "")
                    + this.name("condition", list.get(index).getId()),
                () -> this.condition = index);
        }
        this.button(RIGHT + 152, 68, 42, "+ AND", () -> {
            list.add(Schedule.createCondition(
                Schedule.CONDITION_TYPES.keySet().iterator().next()));
            this.condition = list.size() - 1;
        });
        if (this.condition < 0) {
            return;
        }

        ScheduleWaitCondition picked = list.get(this.condition);
        this.button(RIGHT + 152, 84, 42, "x", () -> {
            list.remove(this.condition);
            this.condition = -1;
            if (list.isEmpty()) {
                entry.columns.remove(this.column);
            }
        });
        this.button(RIGHT, 132, 194, this.name("condition", picked.getId()), () -> {
            list.set(this.condition, Schedule.createCondition(
                next(Schedule.CONDITION_TYPES.keySet(), picked.getId())));
        });
        this.buildSettings(picked.getId().getPath(), picked.getData(), 150);
    }

    private void buildSettings(String type, NBTTagCompound data, int y) {
        for (Setting setting : settings(type)) {
            String key = setting.key;
            switch (setting.kind) {
                case TEXT -> this.field(RIGHT, y, 194, data.getString(key),
                    value -> data.setString(key, value));
                case NUMBER, SECONDS -> {
                    int unit = setting.kind == Setting.Kind.SECONDS ? 20 : 1;
                    int value = data.getInteger(key) / unit;
                    this.button(RIGHT, y, 20, "-", () -> data.setInteger(key, unit * Math.max(
                        setting.min, value - setting.step * (isShiftKeyDown() ? 10 : 1))));
                    this.button(RIGHT + 90, y, 20, "+", () -> data.setInteger(key, unit * Math.min(
                        setting.max, value + setting.step * (isShiftKeyDown() ? 10 : 1))));
                }
                case CHOICE -> {
                    int value = Math.floorMod(data.getInteger(key), setting.choices.length);
                    String choice = setting.choices[value];
                    this.button(RIGHT, y, 110,
                        choice.startsWith("prompt.") ? I18n.format(choice) : choice,
                        () -> data.setInteger(key, (value + 1) % setting.choices.length));
                }
                case ITEM -> {
                    int x = RIGHT + 130 + (key.equals("Frequency2") ? 20 : 0);
                    this.button(x - 1, y - 15, 18, "", () -> this.itemKey = key);
                }
            }
            if (setting.kind != Setting.Kind.ITEM) {
                y += 16;
            }
        }
    }

    private static List<Setting> settings(String type) {
        String threshold = "prompt.schedule.condition.threshold.";
        return switch (type) {
            case "destination" -> List.of(new Setting("Filter", Setting.Kind.TEXT, 0, 0, 0));
            case "package_retrieval", "rename" ->
                List.of(new Setting("Text", Setting.Kind.TEXT, 0, 0, 0));
            case "throttle" -> List.of(new Setting("Value", Setting.Kind.NUMBER, 5, 100, 5));
            case "delay", "idle" ->
                List.of(new Setting("Ticks", Setting.Kind.SECONDS, 1, 3600, 1));
            case "time_of_day" -> List.of(
                new Setting("Hour", Setting.Kind.NUMBER, 0, 23, 1),
                new Setting("Minute", Setting.Kind.NUMBER, 0, 59, 1),
                new Setting("Rotation", Setting.Kind.CHOICE, 0, 0, 0, "24h", "12h", "6h", "4h",
                    "3h", "2h", "1h", "0:45", "0:30", "0:15"));
            case "item_threshold" -> List.of(
                new Setting("Operator", Setting.Kind.CHOICE, 0, 0, 0, threshold + "greater",
                    threshold + "less", threshold + "equal"),
                new Setting("Threshold", Setting.Kind.NUMBER, 0, 100000, 1),
                new Setting("Measure", Setting.Kind.CHOICE, 0, 0, 0, threshold + "items",
                    threshold + "stacks"),
                new Setting("Item", Setting.Kind.ITEM, 0, 0, 0));
            case "fluid_threshold" -> List.of(
                new Setting("Operator", Setting.Kind.CHOICE, 0, 0, 0, threshold + "greater",
                    threshold + "less", threshold + "equal"),
                new Setting("Threshold", Setting.Kind.NUMBER, 0, 100000, 1),
                new Setting("Item", Setting.Kind.ITEM, 0, 0, 0));
            case "redstone_link" -> List.of(
                new Setting("Inverted", Setting.Kind.CHOICE, 0, 0, 0,
                    "prompt.schedule.condition.redstone_link_on",
                    "prompt.schedule.condition.redstone_link_off"),
                new Setting("Frequency1", Setting.Kind.ITEM, 0, 0, 0),
                new Setting("Frequency2", Setting.Kind.ITEM, 0, 0, 0));
            case "player_count" -> List.of(
                new Setting("Count", Setting.Kind.NUMBER, 0, 100, 1),
                new Setting("Exact", Setting.Kind.CHOICE, 0, 0, 0,
                    "prompt.schedule.condition.player_count.exactly",
                    "prompt.schedule.condition.player_count.or_above"));
            default -> List.of();
        };
    }

    private @Nullable ScheduleEntry entry() {
        return this.schedule.entries.isEmpty() ? null : this.schedule.entries.get(this.selected);
    }

    private @Nullable NBTTagCompound pickedData() {
        ScheduleEntry entry = this.entry();
        if (entry == null || this.condition < 0 || entry.columns.isEmpty()) {
            return null;
        }
        return entry.columns.get(this.column).get(this.condition).getData();
    }

    private String name(String kind, ResourceLocation id) {
        return I18n.format("prompt.schedule." + kind + "." + id.getPath());
    }

    private static ResourceLocation next(Iterable<ResourceLocation> types, ResourceLocation current) {
        List<ResourceLocation> list = new ArrayList<>();
        types.forEach(list::add);
        return list.get((list.indexOf(current) + 1) % list.size());
    }

    @Override
    protected void renderWindow(int mouseX, int mouseY, float partialTicks) {
        super.renderWindow(mouseX, mouseY, partialTicks);
        ScheduleEntry entry = this.entry();
        if (entry != null && entry.instruction.supportsConditions()) {
            this.text(entry.columns.isEmpty() ? "-"
                : (this.column + 1) + " / " + entry.columns.size(), RIGHT + 60, 55);
        }
    }

    @Override
    protected void renderWindowForeground(int mouseX, int mouseY, float partialTicks) {
        super.renderWindowForeground(mouseX, mouseY, partialTicks);
        ScheduleEntry entry = this.entry();
        if (entry == null) {
            return;
        }
        this.drawValues(entry.instruction.getId().getPath(), entry.instruction.getData(), 18);
        NBTTagCompound data = this.pickedData();
        if (data != null) {
            this.drawValues(entry.columns.get(this.column).get(this.condition).getId().getPath(),
                data, 150);
        }
        if (this.itemKey != null) {
            GlStateManager.disableDepth();
            drawRect(this.guiLeft + 70, this.guiTop + INVENTORY_Y - 6, this.guiLeft + 250,
                this.guiTop + INVENTORY_Y + 80, 0xFF373737);
            drawRect(this.guiLeft + 71, this.guiTop + INVENTORY_Y - 5, this.guiLeft + 249,
                this.guiTop + INVENTORY_Y + 79, 0xFFC6C6C6);
            GlStateManager.enableDepth();
            for (int slot = 0; slot < 36; slot++) {
                drawRect(this.guiLeft + slotX(slot), this.guiTop + slotY(slot),
                    this.guiLeft + slotX(slot) + 16, this.guiTop + slotY(slot) + 16, 0xFF8B8B8B);
                this.drawItem(this.mc.player.inventory.getStackInSlot(slot), slotX(slot),
                    slotY(slot));
            }
        }
    }

    private void drawValues(String type, NBTTagCompound data, int y) {
        for (Setting setting : settings(type)) {
            if (setting.kind == Setting.Kind.NUMBER) {
                this.text(String.valueOf(data.getInteger(setting.key)), RIGHT + 30, y + 3);
            } else if (setting.kind == Setting.Kind.SECONDS) {
                this.text(data.getInteger(setting.key) / 20 + "s", RIGHT + 30, y + 3);
            } else if (setting.kind == Setting.Kind.ITEM) {
                int x = RIGHT + 130 + (setting.key.equals("Frequency2") ? 20 : 0);
                this.drawItem(new ItemStack(data.getCompoundTag(setting.key)), x, y - 16);
                continue;
            }
            y += 16;
        }
    }

    private void drawItem(ItemStack stack, int x, int y) {
        if (stack.isEmpty()) {
            return;
        }
        RenderHelper.enableGUIStandardItemLighting();
        this.itemRender.renderItemAndEffectIntoGUI(stack, this.guiLeft + x, this.guiTop + y);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableLighting();
    }

    private static int slotX(int slot) {
        return 80 + slot % 9 * 18;
    }

    /** The hotbar sits under the three rows of the backpack. */
    private static int slotY(int slot) {
        return INVENTORY_Y + (slot < 9 ? 58 : (slot / 9 - 1) * 18);
    }

    /** While an item is being picked, clicks belong to the inventory drawn over the screen. */
    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        NBTTagCompound data = this.pickedData();
        if (this.itemKey == null || data == null) {
            super.mouseClicked(mouseX, mouseY, button);
            return;
        }
        for (int slot = 0; slot < 36; slot++) {
            int x = this.guiLeft + slotX(slot);
            int y = this.guiTop + slotY(slot);
            if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) {
                ItemStack one = this.mc.player.inventory.getStackInSlot(slot).copy();
                // An empty slot clears the choice.
                if (one.isEmpty()) {
                    data.removeTag(this.itemKey);
                } else {
                    one.setCount(1);
                    data.setTag(this.itemKey, one.serializeNBT());
                }
                break;
            }
        }
        this.itemKey = null;
    }

    @Override
    protected boolean mouseScrolled(int mouseX, int mouseY, int wheel) {
        if (mouseX < this.guiLeft + RIGHT) {
            this.stopScroll -= wheel;
            this.initGui();
            return true;
        }
        return false;
    }

    @Override
    protected void complete(GuiTextField field, Consumer<String> listener) {
        String typed = field.getText().toLowerCase(Locale.ROOT);
        this.stations.stream()
            .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(typed))
            .findFirst()
            .ifPresent(name -> {
                field.setText(name);
                listener.accept(name);
            });
    }

    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
        PromptNetwork.sendToServer(new ScheduleEditPacket(this.hand, this.schedule.write()));
    }
}
