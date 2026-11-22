/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.client;

import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.item.Item;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.backport.render.BlockEntityRenderers;
import zone.rong.prompt.content.kinetics.ShaftBlockEntity;

/**
 * Client wiring. Renderers are bound here rather than from the registry declarations, because
 * binding one loads client-only classes and those declarations run on both sides. See
 * {@code docs/divergences.md}.
 */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = Prompt.ID)
public final class PromptClient {

    private PromptClient() {}

    @SubscribeEvent
    public static void onRegisterModels(ModelRegistryEvent event) {
        Item shaft = Item.getItemFromBlock(AllBlocks.SHAFT.get());
        ModelLoader.setCustomModelResourceLocation(shaft, 0,
            new ModelResourceLocation(shaft.getRegistryName(), "inventory"));

        BlockEntityRenderers.register(ShaftBlockEntity.class, new ShaftRenderer());
    }

    /**
     * Draws everything the frame's block entity renderers collected.
     *
     * <p>Block entities render earlier in the same pass, and their geometry is written relative to
     * the camera, which is the space this event's matrix is also in. The sort origin is therefore
     * the origin, not the camera's world position.
     */
    @SubscribeEvent
    public static void onRenderWorldLast(RenderWorldLastEvent event) {
        BlockEntityRenderers.flush(0.0D, 0.0D, 0.0D);
    }
}
