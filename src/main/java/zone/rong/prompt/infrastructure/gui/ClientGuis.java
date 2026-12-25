/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.infrastructure.gui;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.client.ToolboxScreen;
import zone.rong.prompt.content.equipment.toolbox.ToolboxBlockEntity;
import zone.rong.prompt.content.equipment.toolbox.ToolboxContainer;

/**
 * Builds the screens. Kept apart from the handler so the server never loads a screen class.
 */
@SideOnly(Side.CLIENT)
final class ClientGuis {

    private ClientGuis() {}

    public static Object filter(net.minecraft.entity.player.EntityPlayer player,
                                net.minecraft.util.EnumHand hand) {
        return new zone.rong.prompt.client.FilterScreen(
            new zone.rong.prompt.content.logistics.filter.FilterContainer(player.inventory, hand));
    }

    static Object toolbox(EntityPlayer player, ToolboxBlockEntity blockEntity) {
        return new ToolboxScreen(new ToolboxContainer(player.inventory, blockEntity), blockEntity);
    }
}
