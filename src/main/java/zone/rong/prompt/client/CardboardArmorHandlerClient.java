/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.equipment.armor.CardboardArmorItem;
import zone.rong.prompt.content.logistics.box.PackageStyles;

/** A hidden player is drawn as a package, and sees out of one. */
@Mod.EventBusSubscriber(modid = Prompt.ID, value = Side.CLIENT)
@SideOnly(Side.CLIENT)
public final class CardboardArmorHandlerClient {

    private static final ResourceLocation BLUR =
        new ResourceLocation("create", "textures/misc/package_blur.png");

    private static float blur;

    private static float previousBlur;

    private CardboardArmorHandlerClient() {}

    /** Which box a player hides as, the same every time. */
    private static ItemStack boxOf(EntityPlayer player) {
        int index = Math.floorMod(player.getUniqueID().hashCode(), PackageStyles.ALL_BOXES.size());
        return new ItemStack(PackageStyles.ALL_BOXES.get(index));
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void renderAsBox(RenderPlayerEvent.Pre event) {
        EntityPlayer player = event.getEntityPlayer();
        if (!CardboardArmorItem.isHiding(player)) {
            return;
        }
        event.setCanceled(true);
        float partialTicks = event.getPartialRenderTick();
        double step = Math.sqrt((player.posX - player.prevPosX) * (player.posX - player.prevPosX)
            + (player.posZ - player.prevPosZ) * (player.posZ - player.prevPosZ));
        double hop = !player.onGround ? 0 : Math.min(step * 5, 0.125
            * Math.abs(MathHelper.cos((player.ticksExisted + partialTicks) / 2.0F)));
        float yaw = player.prevRotationYaw
            + MathHelper.wrapDegrees(player.rotationYaw - player.prevRotationYaw) * partialTicks;

        GlStateManager.pushMatrix();
        // The player renderer is handed a position lowered for sneaking.
        GlStateManager.translate(event.getX(), event.getY() + 0.125 + 0.5 + hop, event.getZ());
        GlStateManager.rotate(-(yaw + 90.0F), 0.0F, 1.0F, 0.0F);
        GlStateManager.enableRescaleNormal();
        Minecraft client = Minecraft.getMinecraft();
        client.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        RenderHelper.enableStandardItemLighting();
        client.getRenderItem().renderItem(boxOf(player), ItemCameraTransforms.TransformType.NONE);
        GlStateManager.disableRescaleNormal();
        GlStateManager.popMatrix();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        EntityPlayer player = Minecraft.getMinecraft().player;
        if (event.phase != TickEvent.Phase.END || player == null) {
            return;
        }
        previousBlur = blur;
        blur += ((CardboardArmorItem.isHiding(player) ? 1 : 0) - blur) * 0.25F;
    }

    @SubscribeEvent
    public static void renderBlur(RenderGameOverlayEvent.Pre event) {
        float opacity = previousBlur + (blur - previousBlur) * event.getPartialTicks();
        Minecraft client = Minecraft.getMinecraft();
        if (event.getType() != RenderGameOverlayEvent.ElementType.HOTBAR || opacity < 0.01F
            || client.gameSettings.thirdPersonView != 0) {
            return;
        }
        int width = event.getResolution().getScaledWidth();
        int height = event.getResolution().getScaledHeight();
        GlStateManager.enableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, opacity);
        client.getTextureManager().bindTexture(BLUR);
        Gui.drawModalRectWithCustomSizedTexture(0, 0, 0, 0, width, height, width, height);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }
}
