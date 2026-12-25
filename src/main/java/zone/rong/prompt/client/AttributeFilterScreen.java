/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.text.Component;
import zone.rong.prompt.backport.text.MutableComponent;
import zone.rong.prompt.content.logistics.filter.AttributeFilterContainer;
import zone.rong.prompt.content.logistics.filter.FilterItem;
import zone.rong.prompt.content.logistics.filter.FilterScreenPacket.Option;
import zone.rong.prompt.content.logistics.filter.attribute.AttributeMode;
import zone.rong.prompt.content.logistics.filter.attribute.ItemAttribute;
import zone.rong.prompt.foundation.gui.AllGuiTextures;
import zone.rong.prompt.foundation.gui.AllIcons;
import zone.rong.prompt.foundation.gui.widget.IconButton;
import zone.rong.prompt.foundation.gui.widget.Label;
import zone.rong.prompt.foundation.gui.widget.SelectionScrollInput;
import zone.rong.prompt.foundation.utility.PromptLang;

/** Picks attributes off a reference item. */
@SideOnly(Side.CLIENT)
public class AttributeFilterScreen extends AbstractFilterScreen<AttributeFilterContainer> {

    private IconButton any;

    private IconButton all;

    private IconButton deny;

    private IconButton add;

    private IconButton addInverted;

    private SelectionScrollInput selector;

    private Label label;

    private ItemStack scanned;

    private List<ItemAttribute> offered = List.of();

    public AttributeFilterScreen(AttributeFilterContainer menu) {
        super(menu, AllGuiTextures.ATTRIBUTE_FILTER);
    }

    @Override
    public void initGui() {
        this.setWindowOffset(-11, 7);
        super.initGui();
        this.any = this.mode(38, AllIcons.I_WHITELIST_OR, Option.ALLOW);
        this.all = this.mode(56, AllIcons.I_WHITELIST_AND, Option.ALLOW_ALL);
        this.deny = this.mode(74, AllIcons.I_WHITELIST_NOT, Option.DENY);
        this.add = this.adder(182, AllIcons.I_ADD, "add_attribute", Option.ADD);
        this.addInverted = this.adder(200, AllIcons.I_ADD_INVERTED_ATTRIBUTE, "add_inverted_attribute",
            Option.ADD_INVERTED);
        this.selector = new SelectionScrollInput(this.guiLeft + 39, this.guiTop + 26, 137, 18);
        this.label = new Label(this.guiLeft + 43, this.guiTop + 31, Component.literal(""))
            .colored(0xF3EBDE).withShadow();
        this.buttonList.add(this.selector);
        this.buttonList.add(this.label);
        this.referenceChanged(this.reference());
        this.refresh();
    }

    private IconButton mode(int x, AllIcons icon, Option option) {
        IconButton button = new IconButton(this.guiLeft + x, this.guiTop + 61, icon);
        button.withCallback(() -> {
            this.send(option);
            this.refresh();
        });
        this.buttonList.add(button);
        return button;
    }

    private IconButton adder(int x, AllIcons icon, String key, Option option) {
        IconButton button = new IconButton(this.guiLeft + x, this.guiTop + 26, icon);
        button.setToolTip(PromptLang.translateDirect("gui.attribute_filter." + key));
        button.withCallback(() -> {
            int chosen = this.selector.getState();
            if (chosen < this.offered.size()) {
                NBTTagCompound data = this.offered.get(chosen).write();
                this.send(option, data);
                this.setAdding(false);
            }
        });
        this.buttonList.add(button);
        return button;
    }

    private void refresh() {
        AttributeMode mode = FilterItem.getAttributeMode(this.menu.filter());
        this.describe(this.any, mode == AttributeMode.ANY,
            "gui.attribute_filter.allow_list_disjunctive");
        this.describe(this.all, mode == AttributeMode.ALL,
            "gui.attribute_filter.allow_list_conjunctive");
        this.describe(this.deny, mode == AttributeMode.DENY, "gui.attribute_filter.deny_list");
    }

    private ItemStack reference() {
        return this.menu.getSlot(AttributeFilterContainer.REFERENCE).getStack();
    }

    private boolean isSelected(ItemAttribute attribute) {
        return FilterItem.getAttributes(this.menu.filter()).stream()
            .anyMatch(entry -> entry.attribute().equals(attribute));
    }

    private void setAdding(boolean possible) {
        this.add.enabled = possible;
        this.addInverted.enabled = possible;
    }

    private void referenceChanged(ItemStack stack) {
        this.scanned = stack.copy();
        this.offered = stack.isEmpty() ? List.of() : ItemAttribute.allOf(stack);
        this.selector.removeCallback();
        this.selector.visible = !this.offered.isEmpty();
        this.selector.enabled = this.selector.visible;
        if (this.offered.isEmpty()) {
            this.label.text = PromptLang.translateDirect("gui.attribute_filter.add_reference_item")
                .withStyle(TextFormatting.ITALIC);
            this.setAdding(false);
            return;
        }
        List<MutableComponent> options =
            this.offered.stream().map(attribute -> attribute.format(false)).toList();
        this.selector.forOptions(options);
        this.selector.setState(0);
        this.selector.titled(Component.literal(stack.getDisplayName() + "..."));
        this.selector.calling(index -> {
            this.label.setTextAndTrim(options.get(index), true, 112);
            this.setAdding(!this.isSelected(this.offered.get(index)));
        });
        this.selector.onChanged();
    }

    @Override
    protected void contentsCleared() {
        this.setAdding(!this.offered.isEmpty());
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (!ItemStack.areItemStacksEqual(this.reference(), this.scanned)) {
            this.referenceChanged(this.reference());
        }
        this.refresh();
    }

    @Override
    protected void renderForeground(int mouseX, int mouseY, float partialTicks) {
        Slot selected = this.menu.getSlot(AttributeFilterContainer.SELECTED);
        GlStateManager.disableDepth();
        this.itemRender.renderItemOverlayIntoGUI(this.fontRenderer, selected.getStack(),
            this.guiLeft + selected.xPos, this.guiTop + selected.yPos,
            String.valueOf(FilterItem.getAttributes(this.menu.filter()).size()));
        GlStateManager.enableDepth();
        super.renderForeground(mouseX, mouseY, partialTicks);
    }

    /** The tag in the second slot lists what has been chosen. */
    @Override
    protected void renderHoveredToolTip(int mouseX, int mouseY) {
        Slot hovered = this.getSlotUnderMouse();
        if (hovered == null || hovered.slotNumber != AttributeFilterContainer.SELECTED
            || !this.mc.player.inventory.getItemStack().isEmpty()) {
            super.renderHoveredToolTip(mouseX, mouseY);
            return;
        }
        var entries = FilterItem.getAttributes(this.menu.filter());
        List<String> lines = new ArrayList<>();
        lines.add(PromptLang.translateDirect("gui.attribute_filter."
                + (entries.isEmpty() ? "no_selected_attributes" : "selected_attributes"))
            .withStyle(TextFormatting.YELLOW).getFormattedText());
        entries.forEach(entry -> lines.add(Component.literal("- ").append(entry.format())
            .withStyle(TextFormatting.GRAY).getFormattedText()));
        this.drawHoveringText(lines, mouseX, mouseY);
    }
}
