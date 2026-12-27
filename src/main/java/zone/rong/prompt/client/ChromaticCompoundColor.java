/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.color.IItemColor;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.animation.AnimationTickHolder;
import zone.rong.prompt.content.legacy.ChromaticCompoundItem;

/** The compound's three layers drift between colours as time passes and the player turns. */
@SideOnly(Side.CLIENT)
public final class ChromaticCompoundColor implements IItemColor {

    @Override
    public int colorMultiplier(ItemStack stack, int layer) {
        EntityPlayer player = Minecraft.getMinecraft().player;
        float partialTicks = Minecraft.getMinecraft().getRenderPartialTicks();
        float progress = (float) (AnimationTickHolder.getRenderTime(partialTicks) / 10
            + (player == null ? 0 : player.rotationYaw / 180 * Math.PI));
        return switch (layer) {
            case 0 -> mix(0x6E5773, 0x6B3074, progress);
            case 1 -> mix(0xD45D79, 0x6E5773, progress + (float) Math.PI);
            case 2 -> mix(0xEA9085, 0xD45D79, progress * 1.5F + (float) Math.PI);
            default -> -1;
        };
    }

    private static int mix(int from, int to, float phase) {
        return ChromaticCompoundItem.mixColors(from, to, (MathHelper.sin(phase) + 1) / 2);
    }
}
