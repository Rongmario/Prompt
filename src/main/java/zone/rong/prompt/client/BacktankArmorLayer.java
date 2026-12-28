/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.animation.AnimationTickHolder;
import zone.rong.prompt.content.equipment.armor.BacktankItem;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;

/** Draws a worn tank on the wearer's back, its cogs turning. */
@SideOnly(Side.CLIENT)
public final class BacktankArmorLayer implements LayerRenderer<EntityLivingBase> {

    private final ModelBiped model;

    private BacktankArmorLayer(ModelBiped model) {
        this.model = model;
    }

    /** Gives the layer to players and to every other renderer that draws a humanoid. */
    public static void registerOnAll() {
        RenderManager manager = Minecraft.getMinecraft().getRenderManager();
        for (RenderPlayer renderer : manager.getSkinMap().values()) {
            renderer.addLayer(new BacktankArmorLayer(renderer.getMainModel()));
        }
        for (Render<?> renderer : manager.entityRenderMap.values()) {
            if (renderer instanceof RenderLivingBase<?> living && living.getMainModel() instanceof ModelBiped biped) {
                living.addLayer(new BacktankArmorLayer(biped));
            }
        }
    }

    @Override
    public void doRenderLayer(EntityLivingBase entity, float limbSwing, float limbSwingAmount, float partialTicks,
                              float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        ItemStack stack = entity.getItemStackFromSlot(EntityEquipmentSlot.CHEST);
        if (entity.isPlayerSleeping() || !(stack.getItem() instanceof BacktankItem item)) {
            return;
        }
        boolean netherite = item.isFireResistant();
        Block block = netherite ? AllBlocks.NETHERITE_BACKTANK.get() : AllBlocks.COPPER_BACKTANK.get();
        IBlockState state = block.getDefaultState()
            .withProperty(HorizontalKineticBlock.HORIZONTAL_FACING, EnumFacing.SOUTH);
        Minecraft client = Minecraft.getMinecraft();
        client.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);

        GlStateManager.pushMatrix();
        if (entity.isSneaking()) {
            GlStateManager.translate(0.0F, 0.2F, 0.0F);
        }
        this.model.bipedBody.postRender(scale);
        GlStateManager.translate(-0.5F, 10.0F / 16, 1.0F);
        GlStateManager.scale(1.0F, -1.0F, -1.0F);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        draw(stack, client.getBlockRendererDispatcher().getModelForState(state));

        GlStateManager.pushMatrix();
        GlStateManager.translate(0.0F, -3.0F / 16, 0.0F);
        draw(stack, BacktankRenderer.shaft(netherite).get());
        GlStateManager.popMatrix();

        GlStateManager.translate(0.5F, 6.5F / 16, 0.5F);
        GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.translate(0.0F, 0.0F, 3.0F / 16);
        GlStateManager.rotate((float) (2 * AnimationTickHolder.getRenderTime(partialTicks) % 360), 1.0F, 0.0F, 0.0F);
        GlStateManager.translate(-0.5F, -6.5F / 16, -11.0F / 16);
        draw(stack, BacktankRenderer.cogs(netherite).get());
        GlStateManager.popMatrix();
    }

    private static void draw(ItemStack stack, IBakedModel model) {
        GlStateManager.pushMatrix();
        // The item renderer centres what it draws on the origin.
        GlStateManager.translate(0.5F, 0.5F, 0.5F);
        Minecraft.getMinecraft().getRenderItem().renderItem(stack, model);
        GlStateManager.popMatrix();
    }

    @Override
    public boolean shouldCombineTextures() {
        return false;
    }
}
