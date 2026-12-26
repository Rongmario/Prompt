/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.io.IOException;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.equipment.toolbox.ToolboxBlockEntity;
import zone.rong.prompt.content.equipment.toolbox.ToolboxDisposeAllPacket;
import zone.rong.prompt.content.equipment.toolbox.ToolboxEquipPacket;
import zone.rong.prompt.content.equipment.toolbox.ToolboxHandler;
import zone.rong.prompt.content.equipment.toolbox.ToolboxInventory;
import zone.rong.prompt.foundation.gui.AbstractSimiScreen;
import zone.rong.prompt.foundation.gui.AllGuiTextures;
import zone.rong.prompt.foundation.gui.AllIcons;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * The wheel the toolbox key opens. It picks one of the toolboxes in reach, then one of its
 * compartments to lend to the held hotbar slot. Letting go of the key takes whatever is pointed at.
 */
@SideOnly(Side.CLIENT)
public class RadialToolboxMenu extends AbstractSimiScreen {

    private static final int NOTHING = -1;

    private static final int UNEQUIP = -5;

    private static final int DEPOSIT = -7;

    private enum State {
        SELECT_BOX, SELECT_ITEM, SELECT_ITEM_UNEQUIP, DETACH
    }

    private final List<ToolboxBlockEntity> toolboxes;

    private State state;

    private ToolboxBlockEntity selected;

    private int hovered = NOTHING;

    private boolean scrolling;

    private int scrollSlot;

    private RadialToolboxMenu(List<ToolboxBlockEntity> toolboxes, State state,
                              ToolboxBlockEntity selected) {
        this.toolboxes = toolboxes;
        this.state = state;
        this.selected = selected;
    }

    public static void open() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.player.isSpectator()) {
            return;
        }
        List<ToolboxBlockEntity> nearby = ToolboxHandler.getNearest(mc.world, mc.player, 8);
        // Held still while the player walks among them.
        nearby.sort(Comparator.comparing(ToolboxBlockEntity::getUniqueId));
        NBTTagCompound data = ToolboxHandler.data(mc.player);
        String held = String.valueOf(mc.player.inventory.currentItem);
        if (data.hasKey(held)) {
            NBTTagCompound loan = data.getCompoundTag(held);
            BlockPos pos = BlockPos.fromLong(loan.getLong("Pos"));
            if (ToolboxHandler.withinRange(mc.player, pos)
                && mc.world.getTileEntity(pos) instanceof ToolboxBlockEntity toolbox) {
                RadialToolboxMenu menu =
                    new RadialToolboxMenu(nearby, State.SELECT_ITEM_UNEQUIP, toolbox);
                menu.scrollSlot = loan.getInteger("Compartment");
                mc.displayGuiScreen(menu);
            } else {
                mc.displayGuiScreen(new RadialToolboxMenu(List.of(), State.DETACH, null));
            }
            return;
        }
        if (nearby.isEmpty()) {
            return;
        }
        mc.displayGuiScreen(nearby.size() == 1
            ? new RadialToolboxMenu(nearby, State.SELECT_ITEM, nearby.get(0))
            : new RadialToolboxMenu(nearby, State.SELECT_BOX, null));
    }

    private boolean picksItems() {
        return this.state == State.SELECT_ITEM || this.state == State.SELECT_ITEM_UNEQUIP;
    }

    private boolean available(int compartment) {
        ToolboxInventory inventory = this.selected.inventory;
        return !inventory.filters.get(compartment).isEmpty() && !inventory
            .getStackInSlot(compartment * ToolboxInventory.STACKS_PER_COMPARTMENT).isEmpty();
    }

    private boolean choosable(int slot) {
        if (this.picksItems()) {
            return this.available(slot);
        }
        return this.state != State.SELECT_BOX || slot < this.toolboxes.size();
    }

    private int chosen() {
        return this.scrolling ? this.scrollSlot : this.hovered;
    }

    @Override
    protected void renderWindow(int mouseX, int mouseY, float partialTicks) {
        int centerX = this.width / 2;
        int centerY = this.height / 2;
        int x = mouseX - centerX;
        int y = mouseY - centerY;
        int distance = x * x + y * y;
        this.hovered = NOTHING;
        if (distance > 25 && distance < 10000) {
            double degrees = Math.toDegrees(MathHelper.atan2(y, x)) + 360 + 180 - 22.5;
            this.hovered = MathHelper.floor(degrees) % 360 / 45;
        }
        if (this.scrolling && distance > 150) {
            this.scrolling = false;
        }
        boolean centre = this.state == State.SELECT_ITEM_UNEQUIP;
        if (centre && distance <= 150) {
            this.hovered = UNEQUIP;
        }
        String tip = null;

        if (this.state == State.DETACH) {
            tip = text("toolbox.outOfRange");
            if (x > -20 && x < 20 && y > -80 && y < -20) {
                this.hovered = UNEQUIP;
            }
            AllGuiTextures.TOOLBELT_INACTIVE_SLOT.render(centerX - 12, centerY - 12);
            this.item(new ItemStack(AllBlocks.toolbox(
                EnumDyeColor.BROWN).get()), centerX - 8, centerY - 8);
            AllGuiTextures.TOOLBELT_SLOT.render(centerX - 12, centerY - 52);
            this.icon(AllIcons.I_DISABLE, centerX - 9, centerY - 49);
            if (this.hovered == UNEQUIP) {
                AllGuiTextures.TOOLBELT_SLOT_HIGHLIGHT.render(centerX - 13, centerY - 53);
                tip = TextFormatting.GOLD + text("toolbox.detach");
            }
        } else {
            if (x > 60 && x < 100 && y > -20 && y < 20) {
                this.hovered = DEPOSIT;
            }
            AllGuiTextures.TOOLBELT_SLOT.render(centerX + 68, centerY - 12);
            this.icon(AllIcons.I_TOOLBOX, centerX + 71, centerY - 9);
            if (!this.scrolling && this.hovered == DEPOSIT) {
                AllGuiTextures.TOOLBELT_SLOT_HIGHLIGHT.render(centerX + 67, centerY - 13);
                tip = TextFormatting.GOLD + text(this.state == State.SELECT_BOX
                    ? "toolbox.depositAll" : "toolbox.depositBox");
            }
            for (int slot = 0; slot < ToolboxInventory.COMPARTMENTS; slot++) {
                double angle = Math.toRadians((slot - 1) * 45);
                int left = centerX + (int) Math.round(40 * Math.sin(angle)) - 12;
                int top = centerY - (int) Math.round(40 * Math.cos(angle)) - 12;
                String name = this.slot(slot, left, top);
                if (name != null) {
                    tip = name;
                }
            }
            if (centre) {
                AllGuiTextures.TOOLBELT_SLOT.render(centerX - 12, centerY - 12);
                this.icon(this.scrolling ? AllIcons.I_REFRESH : AllIcons.I_FLIP, centerX - 9,
                    centerY - 9);
                if (!this.scrolling && this.hovered == UNEQUIP) {
                    AllGuiTextures.TOOLBELT_SLOT_HIGHLIGHT.render(centerX - 13, centerY - 13);
                    tip = TextFormatting.GOLD + PromptLang.translateDirect("toolbox.unequip",
                        this.mc.player.getHeldItemMainhand().getDisplayName()).getString();
                }
            }
        }
        if (tip != null) {
            this.drawCenteredString(this.fontRenderer, tip, centerX, this.height - 72, 0xFFFFFF);
        }
    }

    /** Draws one of the eight places on the wheel, and names it if it is the chosen one. */
    private String slot(int slot, int x, int y) {
        ItemStack shown = ItemStack.EMPTY;
        boolean active = true;
        if (this.picksItems()) {
            shown = this.selected.inventory.filters.get(slot);
            active = !shown.isEmpty() && this.available(slot);
        } else if (slot < this.toolboxes.size()) {
            shown = new ItemStack(AllBlocks.toolbox(this.toolboxes.get(slot).getColor()).get());
        }
        if (shown.isEmpty()) {
            AllGuiTextures.TOOLBELT_EMPTY_SLOT.render(x + 1, y + 1);
            return null;
        }
        (active ? AllGuiTextures.TOOLBELT_SLOT : AllGuiTextures.TOOLBELT_INACTIVE_SLOT)
            .render(x + 1, y + 1);
        this.item(shown, x + 4, y + 4);
        if (slot != this.chosen() || !active) {
            return null;
        }
        AllGuiTextures.TOOLBELT_SLOT_HIGHLIGHT.render(x, y);
        if (this.picksItems()) {
            return shown.getDisplayName();
        }
        String custom = this.toolboxes.get(slot).getCustomName();
        return custom != null ? custom : shown.getDisplayName();
    }

    private void item(ItemStack stack, int x, int y) {
        RenderHelper.enableGUIStandardItemLighting();
        this.itemRender.renderItemAndEffectIntoGUI(stack, x, y);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableLighting();
    }

    private void icon(AllIcons icon, int x, int y) {
        GlStateManager.enableBlend();
        GlStateManager.color(1, 1, 1, 1);
        icon.render(x, y);
    }

    private static String text(String key) {
        return PromptLang.translateDirect(key).getString();
    }

    private void send(BlockPos pos, int compartment) {
        PromptNetwork.sendToServer(
            new ToolboxEquipPacket(pos, compartment, this.mc.player.inventory.currentItem));
    }

    @Override
    public void onGuiClosed() {
        int chosen = this.chosen();
        if (chosen == DEPOSIT) {
            if (this.state == State.SELECT_BOX) {
                this.toolboxes.forEach(toolbox -> PromptNetwork.sendToServer(
                    new ToolboxDisposeAllPacket(toolbox.getPos())));
            } else if (this.state != State.DETACH) {
                PromptNetwork.sendToServer(new ToolboxDisposeAllPacket(this.selected.getPos()));
            }
        } else if (this.state == State.DETACH) {
            if (chosen == UNEQUIP) {
                this.send(BlockPos.ORIGIN, -1);
            }
        } else if (this.state != State.SELECT_BOX) {
            if (chosen == UNEQUIP) {
                this.send(this.selected.getPos(), -1);
            } else if (chosen >= 0 && this.available(chosen)) {
                this.send(this.selected.getPos(), chosen);
            }
        }
    }

    private void close() {
        this.mc.displayGuiScreen(null);
    }

    /** Takes the chosen place, as a left click does. */
    private boolean take() {
        int chosen = this.chosen();
        if (chosen == DEPOSIT) {
            this.close();
        } else if (this.state == State.SELECT_BOX) {
            if (chosen < 0 || chosen >= this.toolboxes.size()) {
                return false;
            }
            this.selected = this.toolboxes.get(chosen);
            this.state = State.SELECT_ITEM;
            this.scrolling = false;
        } else if (chosen == UNEQUIP || chosen >= 0) {
            this.close();
        }
        return true;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (button == 0) {
            this.take();
        } else if (button == 1) {
            if (this.state == State.SELECT_ITEM && this.toolboxes.size() > 1) {
                this.state = State.SELECT_BOX;
            } else if (this.state == State.SELECT_ITEM_UNEQUIP && this.chosen() == UNEQUIP) {
                if (this.toolboxes.size() > 1) {
                    this.send(this.selected.getPos(), -1);
                    this.state = State.SELECT_BOX;
                } else {
                    this.close();
                }
            }
        }
    }

    @Override
    protected boolean mouseScrolled(int mouseX, int mouseY, int wheel) {
        int x = mouseX - this.width / 2;
        int y = mouseY - this.height / 2;
        if (x * x + y * y > 150) {
            return false;
        }
        this.scrolling = true;
        for (int step = 0; step < ToolboxInventory.COMPARTMENTS; step++) {
            this.scrollSlot = Math.floorMod(this.scrollSlot - wheel, ToolboxInventory.COMPARTMENTS);
            if (this.choosable(this.scrollSlot)) {
                break;
            }
        }
        return true;
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        for (int slot = 0; slot < ToolboxInventory.COMPARTMENTS; slot++) {
            if (this.mc.gameSettings.keyBindsHotbar[slot].isActiveAndMatches(keyCode)) {
                if (this.choosable(slot)) {
                    this.scrolling = true;
                    this.scrollSlot = slot;
                    this.take();
                }
                return;
            }
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public void handleKeyboardInput() throws IOException {
        if (!Keyboard.getEventKeyState()
            && Keyboard.getEventKey() == PromptClient.TOOLBOX_MENU.getKeyCode()) {
            this.close();
            return;
        }
        super.handleKeyboardInput();
    }
}
