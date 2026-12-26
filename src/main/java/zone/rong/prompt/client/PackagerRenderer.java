/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.Vec3i;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.backport.render.VertexConsumer;
import zone.rong.prompt.content.logistics.packager.PackagerBlock;
import zone.rong.prompt.content.logistics.packager.PackagerBlockEntity;
import zone.rong.prompt.content.logistics.packager.repackager.RepackagerBlockEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;

/** The hatch, the tray sliding out of it, and the box riding on the tray. */
@SideOnly(Side.CLIENT)
public class PackagerRenderer extends BlockEntityRenderer<PackagerBlockEntity> {

    @Override
    public void render(PackagerBlockEntity packager, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        EnumFacing facing = packager.getWorld().getBlockState(packager.getPos())
            .getValue(PackagerBlock.FACING).getOpposite();
        Vec3i out = facing.getDirectionVec();
        float tray = packager.getTrayOffset(partialTick);
        float horizontal = (float) Math.toRadians(AngleHelper.horizontalAngle(facing));
        VertexConsumer consumer = buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT);

        pose.pushPose();
        pose.translate(out.getX() * 0.49999F, out.getY() * 0.49999F, out.getZ() * 0.49999F);
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf().rotateY(horizontal)
            .rotateX((float) Math.toRadians(AngleHelper.verticalAngle(facing))));
        pose.translate(-0.5F, -0.5F, -0.5F);
        SuperByteBufferCache.partial(packager.isHatchOpen()
            ? AllPartialModels.PACKAGER_HATCH_OPEN : AllPartialModels.PACKAGER_HATCH_CLOSED)
            .light(packedLight).renderInto(pose, consumer);
        pose.popPose();

        float turn = (float) Math.toRadians(facing.getHorizontalAngle());
        pose.pushPose();
        pose.translate(out.getX() * tray, out.getY() * tray, out.getZ() * tray);
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf().rotateY(turn));
        pose.pushPose();
        pose.translate(-0.5F, -0.5F, -0.5F);
        SuperByteBufferCache.partial(packager instanceof RepackagerBlockEntity
            ? AllPartialModels.PACKAGER_TRAY_DEFRAG : AllPartialModels.PACKAGER_TRAY_REGULAR)
            .light(packedLight).renderInto(pose, consumer);
        pose.popPose();
        ItemStack box = packager.getRenderedBox();
        if (!box.isEmpty()) {
            pose.translate(0, 2 / 16.0F, 0);
            pose.scale(1.49F, 1.49F, 1.49F);
            DepotRenderer.drawItem(pose, box, packedLight);
        }
        pose.popPose();
    }
}
