/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.backport.render.BlockEntityRenderers;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.backport.render.VertexConsumer;
import zone.rong.prompt.content.contraptions.minecart.CouplingHandler;
import zone.rong.prompt.content.contraptions.minecart.capability.MinecartController;
import zone.rong.prompt.foundation.utility.AngleHelper;
import zone.rong.prompt.foundation.utility.VecHelper;

/** The ring on each of two coupled carts, and the chain between them. */
@SideOnly(Side.CLIENT)
public final class CouplingRenderer {

    /** How far a cart's ring sits from its middle. */
    private static final float REACH = 13 / 16.0F;

    private CouplingRenderer() {}

    /** Draws into the batched buffers, which the caller flushes. */
    public static void render(Vec3d camera, float partialTick) {
        World world = Minecraft.getMinecraft().world;
        if (world == null) {
            return;
        }
        for (MinecartController[] coupling : CouplingHandler.loadedCouplings(world)) {
            EntityMinecart first = coupling[0].cart();
            EntityMinecart second = coupling[1].cart();
            if (first != null && second != null && !coupling[0].hasContraptionCoupling(true)) {
                draw(world, first, second, camera, partialTick);
            }
        }
    }

    private static void draw(World world, EntityMinecart first, EntityMinecart second,
                             Vec3d camera, float partialTick) {
        Vec3d middle = first.getPositionVector()
            .add(second.getPositionVector())
            .scale(0.5D);
        Endpoint from = endpoint(first, middle, partialTick);
        Endpoint to = endpoint(second, middle, partialTick);
        Vec3d start = from.coupling();
        Vec3d span = to.coupling()
            .subtract(start);
        float yaw = (float) -Math.toDegrees(Math.atan2(span.z, span.x));
        float pitch = (float) Math.toDegrees(Math.atan2(span.y, Math.sqrt(span.x * span.x + span.z * span.z)));

        PoseStack pose = BlockEntityRenderers.pose();
        VertexConsumer consumer = BlockEntityRenderers.buffers()
            .getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT);
        int firstLight = lightOf(world, first);
        int secondLight = lightOf(world, second);
        for (int i = 0; i < 2; i++) {
            Endpoint end = i == 0 ? from : to;
            int light = i == 0 ? firstLight : secondLight;
            pose.pushPose();
            end.apply(pose, camera);
            SuperByteBufferCache.partial(AllPartialModels.COUPLING_ATTACHMENT)
                .light(light)
                .renderInto(pose, consumer);
            pose.mulPose(new Quaternionf().rotateY(AngleHelper.rad(yaw - end.yaw())));
            SuperByteBufferCache.partial(AllPartialModels.COUPLING_RING)
                .light(light)
                .renderInto(pose, consumer);
            pose.popPose();
        }

        // The chain takes the light halfway between its ends.
        int light = (((firstLight & 0xF00000) + (secondLight & 0xF00000)) / 2 & 0xF00000)
            | (((firstLight & 0xF0) + (secondLight & 0xF0)) / 2 & 0xF0);
        pose.pushPose();
        pose.translate(start.x - camera.x, start.y - camera.y, start.z - camera.z);
        pose.mulPose(new Quaternionf().rotateY(AngleHelper.rad(yaw))
            .rotateZ(AngleHelper.rad(pitch)));
        pose.scale((float) span.length(), 1, 1);
        SuperByteBufferCache.partial(AllPartialModels.COUPLING_CONNECTOR)
            .light(light)
            .renderInto(pose, consumer);
        pose.popPose();
    }

    private static int lightOf(World world, EntityMinecart cart) {
        return world.getCombinedLight(new BlockPos(cart.getEntityBoundingBox()
            .getCenter()), 0);
    }

    /** Where a cart's ring goes, leaning with the rail under it and rocking when the cart is hit. */
    private static Endpoint endpoint(EntityMinecart cart, Vec3d middle, float partialTick) {
        // A hair of jitter per cart keeps two rings from fighting over the same pixels.
        long seed = cart.getEntityId() * 493286711L;
        seed = seed * seed * 4392167121L + seed * 98761L;
        double x = (((seed >> 16 & 7L) + 0.5F) / 8.0F - 0.5F) * 0.004F;
        double y = (((seed >> 20 & 7L) + 0.5F) / 8.0F - 0.5F) * 0.004F + 0.375F;
        double z = (((seed >> 24 & 7L) + 0.5F) / 8.0F - 0.5F) * 0.004F;

        double atX = cart.lastTickPosX + (cart.posX - cart.lastTickPosX) * partialTick;
        double atY = cart.lastTickPosY + (cart.posY - cart.lastTickPosY) * partialTick;
        double atZ = cart.lastTickPosZ + (cart.posZ - cart.lastTickPosZ) * partialTick;
        float yaw = cart.prevRotationYaw + (cart.rotationYaw - cart.prevRotationYaw) * partialTick;
        float pitch = cart.prevRotationPitch
            + (cart.rotationPitch - cart.prevRotationPitch) * partialTick;
        float shake = cart.getRollingAmplitude() - partialTick;
        float damage = Math.max(cart.getDamage() - partialTick, 0);
        float roll = shake > 0
            ? MathHelper.sin(shake) * shake * damage / 10.0F * cart.getRollingDirection() : 0;

        Vec3d position = new Vec3d(atX, atY, atZ);
        Vec3d front = position.add(VecHelper.rotate(new Vec3d(0.5, 0, 0), 180 - yaw, EnumFacing.Axis.Y));
        Vec3d back = position.add(VecHelper.rotate(new Vec3d(-0.5, 0, 0), 180 - yaw, EnumFacing.Axis.Y));
        Vec3d rail = cart.getPos(atX, atY, atZ);
        if (rail != null) {
            Vec3d ahead = cart.getPosOffset(atX, atY, atZ, 0.3F);
            Vec3d behind = cart.getPosOffset(atX, atY, atZ, -0.3F);
            front = ahead != null ? ahead : rail;
            back = behind != null ? behind : rail;
            x += rail.x;
            y += (front.y + back.y) / 2;
            z += rail.z;
            Vec3d along = back.subtract(front);
            if (along.lengthSquared() != 0) {
                along = along.normalize();
                yaw = (float) Math.toDegrees(Math.atan2(along.z, along.x));
                pitch = (float) (Math.atan(along.y) * 73.0D);
            }
        } else {
            x += atX;
            y += atY;
            z += atZ;
        }

        boolean backCloser = front.squareDistanceTo(middle) > back.squareDistanceTo(middle);
        return new Endpoint(new Vec3d(x, y + 2 / 16.0F, z), 180 - yaw, -pitch, roll,
            backCloser ? -REACH : REACH, backCloser);
    }

    private record Endpoint(Vec3d at, float yaw, float pitch, float roll, float offset, boolean flip) {

        Vec3d coupling() {
            Vec3d reach = VecHelper.rotate(new Vec3d(this.offset, 0, 0), this.roll, EnumFacing.Axis.X);
            reach = VecHelper.rotate(reach, this.pitch, EnumFacing.Axis.Z);
            return VecHelper.rotate(reach, this.yaw, EnumFacing.Axis.Y)
                .add(this.at);
        }

        void apply(PoseStack pose, Vec3d camera) {
            pose.translate(this.at.x - camera.x, this.at.y - camera.y, this.at.z - camera.z);
            pose.mulPose(new Quaternionf().rotateY(AngleHelper.rad(this.yaw))
                .rotateZ(AngleHelper.rad(this.pitch))
                .rotateX(AngleHelper.rad(this.roll)));
            pose.translate(this.offset, 0, 0);
            if (this.flip) {
                pose.mulPose(new Quaternionf().rotateY((float) Math.PI));
            }
        }
    }
}
