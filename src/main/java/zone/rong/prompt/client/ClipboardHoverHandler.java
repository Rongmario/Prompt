/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.client.config.GuiUtils;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.equipment.clipboard.ClipboardBlockEntity;
import zone.rong.prompt.content.equipment.clipboard.ClipboardCloneable;
import zone.rong.prompt.content.equipment.clipboard.ClipboardValueSettingsHandler;
import zone.rong.prompt.foundation.outliner.Outliner;
import zone.rong.prompt.foundation.utility.PromptLang;

/** Outlines a block a held clipboard can copy or paste, and says which click does which. */
@Mod.EventBusSubscriber(modid = Prompt.ID, value = Side.CLIENT)
public final class ClipboardHoverHandler {

    private static final List<String> TIP = new ArrayList<>();

    private ClipboardHoverHandler() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        TIP.clear();
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer player = mc.player;
        RayTraceResult target = mc.objectMouseOver;
        if (player == null || target == null || target.typeOfHit != RayTraceResult.Type.BLOCK
            || !ClipboardValueSettingsHandler.isClipboard(player.getHeldItemMainhand())) {
            return;
        }
        BlockPos pos = target.getBlockPos();
        TileEntity blockEntity = mc.world.getTileEntity(pos);
        String use = mc.gameSettings.keyBindUseItem.getDisplayName();
        if (blockEntity instanceof ClipboardBlockEntity) {
            add("clipboard.copy_other_clipboard", use);
        } else {
            ItemStack held = player.getHeldItemMainhand();
            NBTTagCompound values = held.hasTagCompound()
                ? held.getTagCompound().getCompoundTag(ClipboardValueSettingsHandler.COPIED)
                : new NBTTagCompound();
            boolean copy = false;
            boolean paste = false;
            for (ClipboardCloneable cloneable
                : ClipboardValueSettingsHandler.cloneables(blockEntity)) {
                copy |= cloneable.writeToClipboard(new NBTTagCompound(), target.sideHit);
                paste |= values.hasKey(cloneable.getClipboardKey())
                    && cloneable.readFromClipboard(
                        values.getCompoundTag(cloneable.getClipboardKey()), player,
                        target.sideHit, true);
            }
            if (copy) {
                add("clipboard.to_copy", use);
            }
            if (paste) {
                add("clipboard.to_paste", mc.gameSettings.keyBindAttack.getDisplayName());
            }
        }
        if (!TIP.isEmpty()) {
            TIP.add(0, TextFormatting.GOLD
                + PromptLang.translateDirect("clipboard.actions").getString());
            Outliner.getInstance()
                .showAABB("clipboardTarget",
                    mc.world.getBlockState(pos).getSelectedBoundingBox(mc.world, pos))
                .colored(0x6886C5)
                .lineWidth(1 / 16.0F);
        }
    }

    private static void add(String key, String binding) {
        TIP.add(PromptLang.translateDirect(key, binding).getString());
    }

    @SubscribeEvent
    public static void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.getType() != RenderGameOverlayEvent.ElementType.HOTBAR || TIP.isEmpty()
            || mc.currentScreen != null || mc.gameSettings.hideGUI) {
            return;
        }
        ScaledResolution screen = event.getResolution();
        GuiUtils.drawHoveringText(TIP, screen.getScaledWidth() / 2,
            screen.getScaledHeight() / 2 + 16, screen.getScaledWidth(), screen.getScaledHeight(),
            -1, mc.fontRenderer);
    }
}
