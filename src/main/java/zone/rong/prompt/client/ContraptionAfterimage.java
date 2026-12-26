/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.Prompt;

/**
 * Keeps drawing a structure for a few ticks after it has gone back into blocks. Chunks away from the
 * player are rebuilt off the client thread, and would otherwise show neither for a frame or two.
 */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = Prompt.ID)
public final class ContraptionAfterimage {

    private static final int TICKS = 3;

    private static final List<Image> IMAGES = new ArrayList<>();

    private ContraptionAfterimage() {}

    static void keep(Entity structure) {
        IMAGES.add(new Image(structure));
    }

    @SubscribeEvent
    public static void age(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            IMAGES.removeIf(image -> image.entity.world != Minecraft.getMinecraft().world
                || !image.entity.isAddedToWorld() && ++image.age > TICKS);
        }
    }

    @SubscribeEvent
    public static void draw(RenderWorldLastEvent event) {
        if (IMAGES.isEmpty()) {
            return;
        }
        Minecraft client = Minecraft.getMinecraft();
        client.entityRenderer.enableLightmap();
        for (Image image : IMAGES) {
            // While the entity is still in the world it is drawn with the others.
            if (!image.entity.isAddedToWorld()) {
                client.getRenderManager().renderEntityStatic(image.entity, event.getPartialTicks(), false);
            }
        }
        client.entityRenderer.disableLightmap();
    }

    private static final class Image {

        private final Entity entity;
        private int age;

        private Image(Entity entity) {
            this.entity = entity;
        }
    }
}
