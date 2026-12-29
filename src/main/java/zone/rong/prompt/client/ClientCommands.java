/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import dev.engine_room.flywheel.api.backend.Backend;
import dev.engine_room.flywheel.api.backend.BackendManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.text.TextComponentTranslation;
import org.lwjgl.opengl.GL11;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.foundation.outliner.AllSpecialTextures;
import zone.rong.prompt.foundation.outliner.Outliner;
import zone.rong.prompt.infrastructure.command.ClientCommandPacket;
import zone.rong.prompt.infrastructure.command.DebugInfo;
import zone.rong.prompt.infrastructure.config.ClientConfig;

/** Carries out what a command asks of this game. */
public final class ClientCommands {

    private ClientCommands() {}

    public static void run(ClientCommandPacket packet) {
        Minecraft mc = Minecraft.getMinecraft();
        switch (packet.action) {
            case OVERLAY_SCREEN -> mc.displayGuiScreen(new GoggleConfigScreen());
            case OVERLAY_RESET -> ClientConfig.resetOverlayOffset();
            case CLEAR_BUFFERS -> SuperByteBufferCache.invalidate();
            case HIGHLIGHT -> Outliner.getInstance()
                .showAABB("highlightCommand", new AxisAlignedBB(packet.pos), 200)
                .lineWidth(1 / 32F)
                .colored(0xEEEEEE)
                .withFaceTexture(AllSpecialTextures.SELECTION);
            case DEBUG_INFO -> {
                GuiScreen.setClipboardString(packet.text + DebugInfo.collect("Client")
                    + "  Graphics: " + GlStateManager.glGetString(GL11.GL_RENDERER)
                    + ", OpenGL " + GlStateManager.glGetString(GL11.GL_VERSION) + "\n"
                    + "  Flywheel backend: " + Backend.REGISTRY.getIdOrThrow(BackendManager.currentBackend()) + "\n");
                mc.player.sendMessage(
                    new TextComponentTranslation(Prompt.ID + ".command.debuginfo.saved_to_clipboard"));
            }
        }
    }
}
