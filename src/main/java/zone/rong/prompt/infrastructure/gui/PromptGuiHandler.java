/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.infrastructure.gui;

import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;
import zone.rong.prompt.content.equipment.toolbox.ToolboxBlockEntity;
import zone.rong.prompt.content.equipment.toolbox.ToolboxContainer;

/**
 * Prompt's screens. 1.12.2 opens one by id through the mod, so both sides build it from the
 * position the player clicked.
 */
public class PromptGuiHandler implements IGuiHandler {

    public static final int TOOLBOX = 0;

    @Nullable
    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id != TOOLBOX) {
            return null;
        }
        TileEntity blockEntity = world.getTileEntity(new BlockPos(x, y, z));
        return blockEntity instanceof ToolboxBlockEntity toolbox
            ? new ToolboxContainer(player.inventory, toolbox) : null;
    }

    @Nullable
    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id != TOOLBOX) {
            return null;
        }
        TileEntity blockEntity = world.getTileEntity(new BlockPos(x, y, z));
        return blockEntity instanceof ToolboxBlockEntity toolbox
            ? ClientGuis.toolbox(player, toolbox) : null;
    }
}
