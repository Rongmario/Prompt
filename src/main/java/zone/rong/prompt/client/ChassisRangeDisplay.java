/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import zone.rong.prompt.AllItems;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.contraptions.chassis.ChassisBlockEntity;
import zone.rong.prompt.foundation.outliner.AllSpecialTextures;
import zone.rong.prompt.foundation.outliner.Outliner;

/**
 * Lights up what a chassis would carry off while a wrench is on it, or what its whole group would
 * with Ctrl held. The outline lingers after looking away, and briefly once the wrench is put down.
 */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = Prompt.ID)
public final class ChassisRangeDisplay {

    private static final Object SLOT = new Object();
    private static final int LINGER = 200;
    private static final int LINGER_WITHOUT_WRENCH = 20;

    private static @Nullable ChassisBlockEntity shown;
    private static final Set<BlockPos> positions = new HashSet<>();
    private static boolean group;
    private static int range;
    private static int ticksLeft;

    private ChassisRangeDisplay() {}

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.phase != TickEvent.Phase.END || mc.player == null || mc.isGamePaused()) {
            return;
        }
        boolean wrench = mc.player.getHeldItemMainhand().getItem() == AllItems.WRENCH.get();
        RayTraceResult over = mc.objectMouseOver;
        if (wrench && over != null && over.typeOfHit == RayTraceResult.Type.BLOCK
            && mc.world.getTileEntity(over.getBlockPos()) instanceof ChassisBlockEntity chassis) {
            boolean whole = GuiScreen.isCtrlKeyDown();
            if (chassis != shown || whole != group || chassis.getRange() != range) {
                show(chassis, whole);
            }
            ticksLeft = LINGER;
        }
        if (shown == null) {
            return;
        }
        ticksLeft = wrench ? ticksLeft - 1 : Math.min(ticksLeft, LINGER_WITHOUT_WRENCH) - 1;
        if (ticksLeft <= 0 || shown.isInvalid() || shown.getWorld() != mc.world) {
            shown = null;
            return;
        }
        Outliner.getInstance().keep(SLOT);
    }

    private static void show(ChassisBlockEntity chassis, boolean whole) {
        shown = chassis;
        group = whole;
        range = chassis.getRange();
        positions.clear();
        for (ChassisBlockEntity part : whole ? chassis.collectChassisGroup() : List.of(chassis)) {
            positions.addAll(part.getIncludedBlockPositions(null));
        }
        Outliner.getInstance().showCluster(SLOT, positions)
            .colored(0xFFFFFF)
            .lineWidth(1 / 16.0F)
            .withFaceTexture(AllSpecialTextures.HIGHLIGHT_CHECKERED);
    }
}
