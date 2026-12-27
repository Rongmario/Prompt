/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import zone.rong.prompt.content.schematics.SchematicPlacePacket;
import java.util.List;
import java.io.File;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jetbrains.annotations.Nullable;

import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.schematics.Schematic;
import zone.rong.prompt.content.schematics.SchematicFiles;
import zone.rong.prompt.content.schematics.SchematicItem;
import zone.rong.prompt.content.schematics.SchematicItem.Placement;
import zone.rong.prompt.content.schematics.SchematicSyncPacket;
import zone.rong.prompt.foundation.outliner.Outliner;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * Shows a held schematic where it is placed and moves it about. Right click uses the picked tool,
 * Ctrl and the wheel nudge with it, and holding the tool menu key lets the wheel pick another.
 */
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = Prompt.ID)
@SideOnly(Side.CLIENT)
public final class SchematicHandler {

    private static final double REACH = 128;
    private static final Object OUTLINE = new Object();

    enum Tool {
        DEPLOY("deploy"),
        MOVE("move"),
        MOVE_Y("movey"),
        ROTATE("rotate"),
        FLIP("flip"),
        PRINT("print");

        private final String key;

        Tool(String key) {
            this.key = key;
        }

        String label() {
            return I18n.format("prompt.schematic.tool." + this.key);
        }
    }

    private static @Nullable Schematic schematic;
    private static String file = "";
    private static @Nullable Placement shown;
    private static @Nullable SchematicPreview preview;
    private static Tool tool = Tool.DEPLOY;

    private SchematicHandler() {}

    private static ItemStack held() {
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        ItemStack stack = player == null ? ItemStack.EMPTY : player.getHeldItemMainhand();
        return SchematicItem.isWritten(stack) ? stack : ItemStack.EMPTY;
    }

    public static void tick() {
        ItemStack stack = held();
        Minecraft client = Minecraft.getMinecraft();
        if (stack.isEmpty()) {
            clear();
            return;
        }
        String name = SchematicItem.fileName(stack);
        if (!name.equals(file)) {
            clear();
            file = name;
            File source = new File(new File(client.gameDir, SchematicFiles.DIRECTORY), name);
            schematic = SchematicFiles.isFileName(name) && source.isFile() ? SchematicFiles.load(source) : null;
        }
        if (schematic == null || !SchematicItem.isDeployed(stack)) {
            shown = null;
            preview = null;
            return;
        }
        Placement placement = SchematicItem.placement(stack);
        if (!placement.equals(shown)) {
            shown = placement;
            preview = new SchematicPreview(client.world, schematic, placement);
        }
        Outliner.getInstance().chaseAABB(OUTLINE, placement.box(schematic.size()))
            .colored(0x6886C5)
            .lineWidth(1 / 16.0F);
    }

    public static void clear() {
        schematic = null;
        file = "";
        shown = null;
        preview = null;
    }

    static void render(Vec3d camera, float partialTick) {
        if (preview != null) {
            preview.render(camera, partialTick);
        }
    }

    /** Puts the held schematic somewhere, here at once and on the server when it hears. */
    static void place(Placement placement) {
        ItemStack stack = held();
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        if (!stack.isEmpty()) {
            SchematicItem.deploy(stack, placement);
            PromptNetwork.sendToServer(new SchematicSyncPacket(player.inventory.currentItem, placement));
        }
    }

    /** The block a new block would go into where the player looks, or a spot ahead in open air. */
    private static BlockPos target() {
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        RayTraceResult hit = player.rayTrace(REACH, 1.0F);
        return hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK
            ? hit.getBlockPos().offset(hit.sideHit)
            : new BlockPos(player.getPositionEyes(1.0F).add(player.getLookVec().scale(10)));
    }

    private static void use(int wheel) {
        ItemStack stack = held();
        if (schematic == null) {
            return;
        }
        BlockPos size = schematic.size();
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        Placement placement = SchematicItem.placement(stack);
        if (tool == Tool.PRINT && player.isCreative() && SchematicItem.isDeployed(stack)) {
            if (wheel == 0) {
                PromptNetwork.sendToServer(new SchematicPlacePacket(player.inventory.currentItem));
            }
            return;
        }
        if (!SchematicItem.isDeployed(stack) || wheel == 0 && (tool == Tool.DEPLOY || tool == Tool.MOVE)) {
            place(placement.centredOn(target(), size));
            return;
        }
        int step = wheel < 0 ? -1 : 1;
        switch (tool) {
            case DEPLOY, MOVE -> {
                EnumFacing ahead = player.getHorizontalFacing();
                place(new Placement(placement.anchor().offset(ahead, step), placement.rotation(), placement.mirror()));
            }
            case MOVE_Y -> place(new Placement(placement.anchor().up(wheel == 0 ? 0 : step), placement.rotation(),
                placement.mirror()));
            case ROTATE -> place(placement.reshaped(placement.rotation().add(
                step > 0 ? Rotation.CLOCKWISE_90 : Rotation.COUNTERCLOCKWISE_90), placement.mirror(), size));
            case FLIP -> place(placement.flipped(player.getHorizontalFacing().rotateY().getAxis(), size));
            case PRINT -> {}
        }
    }

    /** Printing is for creative players alone. */
    private static List<Tool> tools() {
        return Minecraft.getMinecraft().player.isCreative() ? List.of(Tool.values())
            : List.of(Tool.DEPLOY, Tool.MOVE, Tool.MOVE_Y, Tool.ROTATE, Tool.FLIP);
    }

    @SubscribeEvent
    public static void onMouse(MouseEvent event) {
        Minecraft client = Minecraft.getMinecraft();
        ItemStack stack = held();
        if (stack.isEmpty() || client.currentScreen != null) {
            return;
        }
        if (event.getButton() == 1 && event.isButtonstate()) {
            if (client.player.isSneaking()) {
                client.displayGuiScreen(new SchematicEditScreen(SchematicItem.placement(stack)));
            } else if (usesBlock(client)) {
                return;
            } else {
                use(0);
            }
            event.setCanceled(true);
        } else if (event.getDwheel() != 0) {
            if (PromptClient.TOOL_MENU.isKeyDown()) {
                List<Tool> tools = tools();
                tool = tools.get(Math.floorMod(tools.indexOf(tool) - Integer.signum(event.getDwheel()), tools.size()));
            } else if (GuiScreen.isCtrlKeyDown() && SchematicItem.isDeployed(stack)) {
                use(event.getDwheel());
            } else {
                return;
            }
            event.setCanceled(true);
        }
    }

    /** The cannon takes a schematic by right click. */
    private static boolean usesBlock(Minecraft client) {
        RayTraceResult hit = client.objectMouseOver;
        return hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK
            && client.world.getBlockState(hit.getBlockPos()).getBlock() == AllBlocks.SCHEMATICANNON.get();
    }

    static void renderOverlay(ScaledResolution resolution) {
        ItemStack stack = held();
        if (stack.isEmpty() || schematic == null || Minecraft.getMinecraft().gameSettings.hideGUI) {
            return;
        }
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        StringBuilder line = new StringBuilder();
        if (PromptClient.TOOL_MENU.isKeyDown()) {
            for (Tool each : tools()) {
                line.append(each == tool ? TextFormatting.WHITE : TextFormatting.GRAY).append(each.label())
                    .append("  ");
            }
        } else {
            line.append(tool.label());
        }
        String text = line.toString().trim();
        font.drawStringWithShadow(text, (resolution.getScaledWidth() - font.getStringWidth(text)) / 2.0F,
            resolution.getScaledHeight() - 68, 0xFFFFFF);
    }
}
