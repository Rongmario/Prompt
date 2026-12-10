/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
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

    static Object toolbox(EntityPlayer player, ToolboxBlockEntity blockEntity) {
        return new ToolboxScreen(new ToolboxContainer(player.inventory, blockEntity), blockEntity);
    }
}
