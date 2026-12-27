/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.io.File;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jetbrains.annotations.Nullable;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.schematics.SchematicExport;
import zone.rong.prompt.content.schematics.SchematicFiles;
import zone.rong.prompt.content.schematics.SchematicInstantPacket;
import zone.rong.prompt.foundation.outliner.AllSpecialTextures;
import zone.rong.prompt.foundation.outliner.Outliner;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * Marks out two corners with a held schematic and quill. Holding Ctrl picks a point in the air, and
 * Ctrl with the wheel changes its distance or pushes and pulls the faces of a finished box.
 */
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = Prompt.ID)
@SideOnly(Side.CLIENT)
public final class SchematicQuillHandler {

    private static final Object OUTLINE = new Object();

    private static @Nullable BlockPos first;
    private static @Nullable BlockPos second;
    private static @Nullable BlockPos selected;
    private static @Nullable EnumFacing face;
    private static int range = 10;

    private SchematicQuillHandler() {}

    private static boolean isActive() {
        Minecraft mc = Minecraft.getMinecraft();
        return mc.world != null && mc.currentScreen == null && mc.player != null
            && mc.player.getHeldItemMainhand().getItem() == AllItems.SCHEMATIC_AND_QUILL.get();
    }

    static void tick() {
        if (!isActive()) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP player = mc.player;
        Vec3d eyes = player.getPositionEyes(1.0F);
        Vec3d look = player.getLookVec();
        if (GuiScreen.isCtrlKeyDown()) {
            selected = new BlockPos(eyes.add(look.scale(range)));
        } else {
            RayTraceResult trace = player.rayTrace(75, 1.0F);
            if (trace == null || trace.typeOfHit != RayTraceResult.Type.BLOCK) {
                selected = null;
            } else {
                BlockPos hit = trace.getBlockPos();
                selected = trace.sideHit.getAxis().isVertical()
                    && !mc.world.getBlockState(hit).getBlock().isReplaceable(mc.world, hit)
                    ? hit.offset(trace.sideHit) : hit;
            }
        }
        AxisAlignedBB box = box();
        face = null;
        if (second != null) {
            RayTraceResult trace = box.grow(0.45D).calculateIntercept(eyes, eyes.add(look.scale(70)));
            face = trace == null ? null : trace.sideHit;
        }
        if (box != null) {
            Outliner.getInstance().chaseAABB(OUTLINE, box).colored(0x6886C5)
                .withFaceTexture(AllSpecialTextures.CHECKERED).lineWidth(1 / 16.0F).highlightFace(face);
        }
    }

    private static @Nullable AxisAlignedBB box() {
        BlockPos from = first != null ? first : selected;
        BlockPos to = second != null ? second : selected != null ? selected : first;
        return from == null ? null : new AxisAlignedBB(from).union(new AxisAlignedBB(to));
    }

    @SubscribeEvent
    public static void onMouse(MouseEvent event) {
        if (!isActive()) {
            return;
        }
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        if (event.getDwheel() != 0) {
            if (GuiScreen.isCtrlKeyDown()) {
                event.setCanceled(true);
                scroll(player, Integer.signum(event.getDwheel()));
            }
        } else if (event.getButton() == 1 && event.isButtonstate()) {
            event.setCanceled(true);
            click(player);
        }
    }

    private static void click(EntityPlayerSP player) {
        String message;
        if (player.isSneaking()) {
            discard();
            return;
        } else if (second != null) {
            Minecraft.getMinecraft().displayGuiScreen(new SchematicPromptScreen());
            return;
        } else if (selected == null) {
            message = "noTarget";
        } else if (first != null) {
            second = selected;
            message = "secondPos";
        } else {
            first = selected;
            message = "firstPos";
        }
        PromptLang.translate("schematicAndQuill." + message).sendStatus(player);
    }

    private static void scroll(EntityPlayerSP player, int amount) {
        if (second == null) {
            range = MathHelper.clamp(range + amount, 1, 100);
        }
        if (face == null || second == null) {
            return;
        }
        AxisAlignedBB box = box();
        int[] min = { (int) box.minX, (int) box.minY, (int) box.minZ };
        int[] max = { (int) box.maxX - 1, (int) box.maxY - 1, (int) box.maxZ - 1 };
        // Seen from inside, the faces move the other way.
        if (box.contains(player.getPositionEyes(1.0F))) {
            amount = -amount;
        }
        int axis = face.getAxis().ordinal();
        if (face.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE) {
            max[axis] = Math.max(max[axis] - amount, min[axis]);
        } else {
            min[axis] = Math.min(min[axis] + amount, max[axis]);
        }
        first = new BlockPos(min[0], min[1], min[2]);
        second = new BlockPos(max[0], max[1], max[2]);
        PromptLang.translate("schematicAndQuill.dimensions", max[0] - min[0] + 1, max[1] - min[1] + 1,
            max[2] - min[2] + 1).sendStatus(player);
    }

    static void discard() {
        first = null;
        second = null;
        PromptLang.translate("schematicAndQuill.abort").sendStatus(Minecraft.getMinecraft().player);
    }

    static void clear() {
        first = null;
        second = null;
        selected = null;
    }

    /** Saves the box to the client's schematics folder, and may have the server write it at once. */
    static void save(String name, boolean convert) {
        Minecraft mc = Minecraft.getMinecraft();
        if (second == null) {
            return;
        }
        AxisAlignedBB box = box();
        BlockPos origin = new BlockPos(box.minX, box.minY, box.minZ);
        BlockPos size = new BlockPos(box.maxX - box.minX, box.maxY - box.minY, box.maxZ - box.minZ);
        File file = SchematicExport.save(new File(mc.gameDir, SchematicFiles.DIRECTORY),
            name.isEmpty() ? I18n.format("prompt.schematicAndQuill.fallbackName") : name, mc.world, origin, size);
        if (file == null) {
            PromptLang.translate("schematicAndQuill.failed").style(TextFormatting.RED).sendStatus(mc.player);
            return;
        }
        PromptLang.translate("schematicAndQuill.saved", file.getName()).sendStatus(mc.player);
        first = null;
        second = null;
        if (convert) {
            PromptNetwork.sendToServer(new SchematicInstantPacket(file.getName(), origin, size));
        }
    }
}
