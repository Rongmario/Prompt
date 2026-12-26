/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelBehaviour;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelBlock;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelConnection;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelConnectionPacket;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelPosition;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelSupportBehaviour;
import zone.rong.prompt.content.logistics.factoryBoard.PanelSlot;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/** The second click of wiring a panel, or of moving one. */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = Prompt.ID)
public final class FactoryPanelConnectionHandler {

    private static FactoryPanelPosition from;

    private static boolean relocating;

    private FactoryPanelConnectionHandler() {}

    public static void start(FactoryPanelBehaviour panel, boolean move) {
        from = panel.position();
        relocating = move;
    }

    /** Takes a click on a panel as the source of the one being wired. */
    public static boolean panelClicked(FactoryPanelBehaviour source) {
        if (from == null || relocating) {
            return false;
        }
        FactoryPanelBehaviour panel =
            FactoryPanelBehaviour.at(Minecraft.getMinecraft().world, from);
        if (panel == null || source.position().equals(from)) {
            from = null;
            return true;
        }
        String issue = panel.connectionIssue(source);
        if (issue != null) {
            refuse(issue);
            return true;
        }
        PromptNetwork.sendToServer(
            new FactoryPanelConnectionPacket(from, source.position(), false));
        connected("factory_panel.panels_connected", source.getFilter().getDisplayName(),
            panel.getFilter().getDisplayName());
        return true;
    }

    @SubscribeEvent
    public static void onClick(MouseEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (from == null || !event.isButtonstate()
            || event.getButton() - 100 != mc.gameSettings.keyBindUseItem.getKeyCode()) {
            return;
        }
        FactoryPanelBehaviour panel = FactoryPanelBehaviour.at(mc.world, from);
        RayTraceResult hit = mc.objectMouseOver;
        BlockPos pos = hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK
            ? hit.getBlockPos() : null;
        if (panel == null || pos == null || mc.player.isSneaking()) {
            abort();
        } else if (relocating) {
            event.setCanceled(true);
            move(panel, pos, hit);
        } else if (FactoryPanelSupportBehaviour.at(mc.world, pos) != null) {
            event.setCanceled(true);
            link(panel, pos);
        } else if (!(mc.world.getBlockState(pos).getBlock() instanceof FactoryPanelBlock)) {
            event.setCanceled(true);
            abort();
        }
    }

    private static void move(FactoryPanelBehaviour panel, BlockPos pos, RayTraceResult hit) {
        Minecraft mc = Minecraft.getMinecraft();
        BlockPos target = mc.world.getBlockState(pos).getBlock() instanceof FactoryPanelBlock
            ? pos : pos.offset(hit.sideHit);
        Vec3d local = hit.hitVec.subtract(target.getX(), target.getY(), target.getZ());
        PromptNetwork.sendToServer(new FactoryPanelConnectionPacket(from,
            new FactoryPanelPosition(target, PanelSlot.at(panel.front(), local)), true));
        from = null;
    }

    private static void link(FactoryPanelBehaviour panel, BlockPos pos) {
        Minecraft mc = Minecraft.getMinecraft();
        String issue = panel.linkIssue(pos);
        if (issue != null) {
            refuse(issue);
            return;
        }
        // The arrow runs to whichever quarter of the link is nearest
        PanelSlot nearest = PanelSlot.BOTTOM_LEFT;
        double best = Double.MAX_VALUE;
        for (PanelSlot slot : PanelSlot.values()) {
            double distance = new FactoryPanelConnection(new FactoryPanelPosition(pos, slot), 1)
                .pathDiff(panel.blockEntity.getBlockState(), from).lengthSquared();
            if (distance < best) {
                best = distance;
                nearest = slot;
            }
        }
        PromptNetwork.sendToServer(new FactoryPanelConnectionPacket(from,
            new FactoryPanelPosition(pos, nearest), false));
        connected("factory_panel.link_connected",
            mc.world.getBlockState(pos).getBlock().getLocalizedName());
    }

    private static void connected(String key, Object... args) {
        Minecraft mc = Minecraft.getMinecraft();
        PromptLang.translate(key, args).sendStatus(mc.player);
        mc.player.playSound(AllSoundEvents.CONFIRM.getMainEvent(), 0.5F, 0.5F);
        from = null;
    }

    private static void refuse(String key) {
        Minecraft mc = Minecraft.getMinecraft();
        PromptLang.translate(key).sendStatus(mc.player);
        mc.player.playSound(AllSoundEvents.DENY.getMainEvent(), 1, 1);
        from = null;
    }

    private static void abort() {
        PromptLang.translate(relocating ? "factory_panel.relocation_aborted"
            : "factory_panel.connection_aborted").sendStatus(Minecraft.getMinecraft().player);
        from = null;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (from == null || event.phase != TickEvent.Phase.END) {
            return;
        }
        if (mc.world == null || FactoryPanelBehaviour.at(mc.world, from) == null
            || mc.player.getDistanceSqToCenter(from.pos()) > 16 * 16) {
            from = null;
            return;
        }
        PromptLang.translate(relocating ? "factory_panel.click_to_relocate"
            : "factory_panel.click_second_panel").sendStatus(mc.player);
    }
}
