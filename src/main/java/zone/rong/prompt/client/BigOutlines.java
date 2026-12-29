/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ITickableTextureObject;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.foundation.block.IHaveBigOutline;

/** Aims the crosshair at the parts of a block that hang outside its cell, which the game's ray misses. */
@Mod.EventBusSubscriber(modid = Prompt.ID, value = Side.CLIENT)
public final class BigOutlines {

    private BigOutlines() {}

    /**
     * Nothing in Forge fires between the game picking its target and acting on it. The texture manager
     * ticks right there, so a texture that is never drawn does the second look.
     */
    public static void install() {
        Minecraft.getMinecraft().getTextureManager()
            .loadTickableTexture(new ResourceLocation(Prompt.ID, "big_outlines"), new ITickableTextureObject() {
                @Override
                public void tick() {
                    pick(1.0F);
                }

                @Override
                public void setBlurMipmap(boolean blur, boolean mipmap) {}

                @Override
                public void restoreLastBlurMipmap() {}

                @Override
                public void loadTexture(IResourceManager resources) {}

                @Override
                public int getGlTextureId() {
                    return 0;
                }
            });
    }

    /** Each frame picks again, so the outline drawn has to be moved again too. */
    @SubscribeEvent
    public static void onCameraSetup(EntityViewRenderEvent.CameraSetup event) {
        pick((float) event.getRenderPartialTicks());
    }

    private static void pick(float partialTicks) {
        Minecraft mc = Minecraft.getMinecraft();
        Entity viewer = mc.getRenderViewEntity();
        if (mc.world == null || viewer == null || mc.playerController == null) {
            return;
        }
        Vec3d origin = viewer.getPositionEyes(partialTicks);
        double reach = mc.playerController.getBlockReachDistance();
        Vec3d target = origin.add(viewer.getLook(partialTicks).scale(reach));

        // Create lets a hanging part win over what is just behind it.
        RayTraceResult vanilla = mc.objectMouseOver;
        double nearest = vanilla == null || vanilla.typeOfHit == RayTraceResult.Type.MISS
            ? reach * reach : vanilla.hitVec.squareDistanceTo(origin) + 0.5D;
        RayTraceResult found = null;
        AxisAlignedBB around = new AxisAlignedBB(origin, target).grow(1);
        for (BlockPos pos : BlockPos.getAllInBoxMutable(
            new BlockPos(MathHelper.floor(around.minX), MathHelper.floor(around.minY), MathHelper.floor(around.minZ)),
            new BlockPos(MathHelper.floor(around.maxX), MathHelper.floor(around.maxY), MathHelper.floor(around.maxZ)))) {
            IBlockState state = mc.world.getBlockState(pos);
            if (!(state.getBlock() instanceof IHaveBigOutline)) {
                continue;
            }
            RayTraceResult hit = state.collisionRayTrace(mc.world, pos.toImmutable(), origin, target);
            if (hit != null && hit.hitVec.squareDistanceTo(origin) < nearest) {
                nearest = hit.hitVec.squareDistanceTo(origin);
                found = hit;
            }
        }
        if (found == null) {
            return;
        }
        mc.objectMouseOver = found;
        mc.pointedEntity = null;
    }
}
