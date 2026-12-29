/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.text.Component;
import zone.rong.prompt.content.equipment.symmetryWand.ConfigureSymmetryWandPacket;
import zone.rong.prompt.content.equipment.symmetryWand.SymmetryWandItem;
import zone.rong.prompt.content.equipment.symmetryWand.mirror.CrossPlaneMirror;
import zone.rong.prompt.content.equipment.symmetryWand.mirror.EmptyMirror;
import zone.rong.prompt.content.equipment.symmetryWand.mirror.PlaneMirror;
import zone.rong.prompt.content.equipment.symmetryWand.mirror.SymmetryMirror;
import zone.rong.prompt.content.equipment.symmetryWand.mirror.TriplePlaneMirror;
import zone.rong.prompt.foundation.gui.AbstractSimiScreen;
import zone.rong.prompt.foundation.gui.AllGuiTextures;
import zone.rong.prompt.foundation.gui.AllIcons;
import zone.rong.prompt.foundation.gui.element.GuiGameElement;
import zone.rong.prompt.foundation.gui.widget.IconButton;
import zone.rong.prompt.foundation.gui.widget.Label;
import zone.rong.prompt.foundation.gui.widget.ScrollInput;
import zone.rong.prompt.foundation.gui.widget.SelectionScrollInput;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/** The wand's mirror and which way it faces. Sent when the screen closes. */
@SideOnly(Side.CLIENT)
public class SymmetryWandScreen extends AbstractSimiScreen {

    private final EnumHand hand;

    private ItemStack wand;

    private SymmetryMirror mirror;

    private ScrollInput align;

    private Label alignLabel;

    public SymmetryWandScreen(EnumHand hand) {
        this.hand = hand;
    }

    @Override
    public void initGui() {
        if (this.wand == null) {
            this.wand = this.mc.player.getHeldItem(this.hand);
            this.mirror = SymmetryWandItem.getMirror(this.wand);
            if (this.mirror instanceof EmptyMirror) {
                this.mirror = new PlaneMirror(Vec3d.ZERO);
            }
        }
        this.setWindowSize(AllGuiTextures.WAND_OF_SYMMETRY.getWidth(),
            AllGuiTextures.WAND_OF_SYMMETRY.getHeight());
        this.setWindowOffset(-20, 0);
        super.initGui();
        this.buttonList.clear();
        this.align = null;
        int x = this.guiLeft;
        int y = this.guiTop;

        Label typeLabel = new Label(x + 51, y + 28, Component.empty()).withShadow();
        ScrollInput type = new SelectionScrollInput(x + 45, y + 21, 109, 18)
            .forOptions(PromptLang.translatedOptions("symmetry.mirror", "plane", "doublePlane", "triplePlane"))
            .titled(PromptLang.translateDirect("gui.symmetryWand.mirrorType"))
            .writingTo(typeLabel);
        type.setState(this.mirror instanceof TriplePlaneMirror ? 2
            : this.mirror instanceof CrossPlaneMirror ? 1 : 0);
        type.calling(index -> {
            Vec3d position = this.mirror.getPosition();
            this.mirror = switch (index) {
                case 1 -> new CrossPlaneMirror(position);
                case 2 -> new TriplePlaneMirror(position);
                default -> new PlaneMirror(position);
            };
            this.initAlign();
        });
        this.buttonList.add(type);
        this.buttonList.add(typeLabel);
        this.initAlign();

        IconButton confirm = new IconButton(x + this.windowWidth - 33, y + this.windowHeight - 24,
            AllIcons.I_CONFIRM);
        confirm.withCallback(() -> this.mc.displayGuiScreen(null));
        this.buttonList.add(confirm);
    }

    /** Each mirror has its own orientations, so the input is made again when the mirror changes. */
    private void initAlign() {
        this.buttonList.remove(this.align);
        this.buttonList.remove(this.alignLabel);
        String[] keys = this.mirror instanceof TriplePlaneMirror ? new String[] { "horizontal" }
            : this.mirror instanceof CrossPlaneMirror ? new String[] { "orthogonal", "diagonal" }
            : new String[] { "alongZ", "alongX" };
        this.alignLabel = new Label(this.guiLeft + 51, this.guiTop + 50, Component.empty()).withShadow();
        this.align = new SelectionScrollInput(this.guiLeft + 45, this.guiTop + 43, 109, 18)
            .forOptions(PromptLang.translatedOptions("orientation", keys))
            .titled(PromptLang.translateDirect("gui.symmetryWand.orientation"))
            .writingTo(this.alignLabel);
        this.align.setState(this.mirror.getOrientationIndex());
        this.align.calling(this.mirror::setOrientation);
        this.buttonList.add(this.align);
        this.buttonList.add(this.alignLabel);
    }

    @Override
    public void onGuiClosed() {
        PromptNetwork.sendToServer(new ConfigureSymmetryWandPacket(this.hand, this.mirror));
    }

    @Override
    protected void renderWindow(int mouseX, int mouseY, float partialTicks) {
        int x = this.guiLeft;
        int y = this.guiTop;
        AllGuiTextures.WAND_OF_SYMMETRY.render(x, y);
        String title = this.wand.getDisplayName();
        this.fontRenderer.drawString(title,
            x + (this.windowWidth - this.fontRenderer.getStringWidth(title)) / 2, y + 4, 0x592424);

        GuiGameElement.of(SymmetryMirrorRenderer.model(this.mirror))
            .at(x + 26, y + 39, 20)
            .scale(16)
            .rotateBlock(-6.5F, SymmetryMirrorRenderer.yaw(this.mirror) - 21.5F, 0)
            .render();
        GuiGameElement.of(this.wand)
            .at(x + this.windowWidth, y + this.windowHeight - 48, -200)
            .scale(4)
            .render();
    }
}
