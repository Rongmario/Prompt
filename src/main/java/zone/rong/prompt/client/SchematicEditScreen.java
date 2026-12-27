/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.resources.I18n;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import zone.rong.prompt.content.schematics.SchematicItem.Placement;

/** Sets a held schematic's position, rotation and mirroring by number. */
@SideOnly(Side.CLIENT)
public class SchematicEditScreen extends ButtonScreen {

    private final int[] anchor;
    private Rotation rotation;
    private Mirror mirror;

    public SchematicEditScreen(Placement placement) {
        this.anchor = new int[] { placement.anchor().getX(), placement.anchor().getY(), placement.anchor().getZ() };
        this.rotation = placement.rotation();
        this.mirror = placement.mirror();
    }

    @Override
    public void initGui() {
        this.setWindowSize(180, 90);
        super.initGui();
    }

    @Override
    protected void build() {
        for (int i = 0; i < 3; i++) {
            int axis = i;
            this.field(i * 62, 18, 56, String.valueOf(this.anchor[i]), value -> {
                if (value.matches("-?\\d{1,8}")) {
                    this.anchor[axis] = Integer.parseInt(value);
                }
            });
        }
        this.button(0, 36, 180, I18n.format("prompt.schematic.rotation") + ": "
            + I18n.format("prompt.schematic.rotation." + switch (this.rotation) {
                case NONE -> "none";
                case CLOCKWISE_90 -> "cw90";
                case CLOCKWISE_180 -> "cw180";
                case COUNTERCLOCKWISE_90 -> "cw270";
            }), () -> this.rotation = this.rotation.add(Rotation.CLOCKWISE_90));
        this.button(0, 52, 180, I18n.format("prompt.schematic.mirror") + ": "
            + I18n.format("prompt.schematic.mirror." + switch (this.mirror) {
                case NONE -> "none";
                case LEFT_RIGHT -> "leftRight";
                case FRONT_BACK -> "frontBack";
            }), () -> this.mirror = Mirror.values()[(this.mirror.ordinal() + 1) % 3]);
        this.button(0, 74, 180, I18n.format("gui.done"), () -> {
            SchematicHandler.place(new Placement(
                new BlockPos(this.anchor[0], this.anchor[1], this.anchor[2]), this.rotation, this.mirror));
            this.mc.displayGuiScreen(null);
        });
    }

    @Override
    protected void renderWindow(int mouseX, int mouseY, float partialTicks) {
        super.renderWindow(mouseX, mouseY, partialTicks);
        this.text(I18n.format("prompt.schematic.position"), 0, 4);
    }
}
