/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.equipment.toolbox.ToolboxHandler;

/** Where the toolbox sync packet lands, so the packet never names {@link Minecraft}. */
@SideOnly(Side.CLIENT)
public final class ToolboxSyncHandler {

    private ToolboxSyncHandler() {}

    public static void accept(NBTTagCompound slots) {
        if (Minecraft.getMinecraft().player != null) {
            NBTTagCompound data = ToolboxHandler.data(Minecraft.getMinecraft().player);
            new java.util.ArrayList<>(data.getKeySet()).forEach(data::removeTag);
            data.merge(slots);
        }
    }
}
