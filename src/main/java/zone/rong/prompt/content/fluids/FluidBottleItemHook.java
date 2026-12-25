/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemGlassBottle;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import zone.rong.prompt.AllFluids;
import zone.rong.prompt.Prompt;

/** Create's fluids are made of water to the game, which would fill a glass bottle from them. */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public final class FluidBottleItemHook {

    private FluidBottleItemHook() {}

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getItemStack().getItem() instanceof ItemGlassBottle)) {
            return;
        }
        EntityPlayer player = event.getEntityPlayer();
        Vec3d eyes = player.getPositionEyes(1.0F);
        double reach = player.getEntityAttribute(EntityPlayer.REACH_DISTANCE).getAttributeValue();
        RayTraceResult hit = event.getWorld().rayTraceBlocks(eyes,
            eyes.add(player.getLookVec().scale(reach)), true, false, false);
        if (hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK && event.getWorld()
            .getBlockState(hit.getBlockPos()).getBlock() instanceof AllFluids.FluidBlock) {
            event.setCancellationResult(EnumActionResult.PASS);
            event.setCanceled(true);
        }
    }
}
