/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.io.IOException;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.equipment.symmetryWand.ConfigureSymmetryWandPacket;
import zone.rong.prompt.content.equipment.symmetryWand.SymmetryWandItem;
import zone.rong.prompt.content.equipment.symmetryWand.mirror.CrossPlaneMirror;
import zone.rong.prompt.content.equipment.symmetryWand.mirror.PlaneMirror;
import zone.rong.prompt.content.equipment.symmetryWand.mirror.SymmetryMirror;
import zone.rong.prompt.content.equipment.symmetryWand.mirror.TriplePlaneMirror;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * Picks which mirror the wand uses. Create draws its own panel; this is three buttons.
 */
@SideOnly(Side.CLIENT)
public class SymmetryWandScreen extends GuiScreen {

    private final EnumHand hand;

    public SymmetryWandScreen(EnumHand hand) {
        this.hand = hand;
    }

    @Override
    public void initGui() {
        int x = this.width / 2 - 60;
        int y = this.height / 2 - 30;
        this.buttonList.add(new GuiButton(0, x, y, 120, 20,
            PromptLang.translate("symmetry.mirror.plane").string()));
        this.buttonList.add(new GuiButton(1, x, y + 24, 120, 20,
            PromptLang.translate("symmetry.mirror.doublePlane").string()));
        this.buttonList.add(new GuiButton(2, x, y + 48, 120, 20,
            PromptLang.translate("symmetry.mirror.triplePlane").string()));
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        ItemStack wand = this.mc.player.getHeldItem(this.hand);
        if (!(wand.getItem() instanceof SymmetryWandItem)) {
            this.mc.displayGuiScreen(null);
            return;
        }

        SymmetryMirror current = SymmetryWandItem.getMirror(wand);
        SymmetryMirror picked = switch (button.id) {
            case 1 -> new CrossPlaneMirror(current.getPosition());
            case 2 -> new TriplePlaneMirror(current.getPosition());
            default -> new PlaneMirror(current.getPosition());
        };
        picked.setOrientation(current.getOrientationIndex());
        PromptNetwork.sendToServer(new ConfigureSymmetryWandPacket(this.hand, picked));
        this.mc.displayGuiScreen(null);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        this.drawCenteredString(this.fontRenderer, I18n.format("item.prompt.wand_of_symmetry.name"), this.width / 2,
            this.height / 2 - 50, 0xFFFFFF);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
