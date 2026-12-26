/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.thresholdSwitch;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Opens the switch's window. Kept apart from the block so the server never loads the screen. */
public final class ThresholdSwitchScreens {

    private ThresholdSwitchScreens() {}

    @SideOnly(Side.CLIENT)
    public static void open(EntityPlayer player, BlockPos pos) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        if (mc.player == player
            && mc.world.getTileEntity(pos) instanceof ThresholdSwitchBlockEntity switchEntity) {
            mc.displayGuiScreen(new zone.rong.prompt.client.ThresholdSwitchScreen(switchEntity));
        }
    }
}
