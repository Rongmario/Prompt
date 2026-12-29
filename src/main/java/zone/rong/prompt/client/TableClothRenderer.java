/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import java.util.List;
import java.util.Random;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.logistics.tableCloth.TableClothBlockEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;

/** The goods standing on a table cloth, and the price tag of a shop. */
@SideOnly(Side.CLIENT)
public class TableClothRenderer extends BlockEntityRenderer<TableClothBlockEntity> {

    @Override
    public void render(TableClothBlockEntity cloth, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        List<ItemStack> items = cloth.getDisplayedItems();
        if (cloth.isShop()) {
            // The model lies against the north edge.
            pose.pushPose();
            pose.translate(0.5F, 0, 0.5F);
            pose.mulPose(new Quaternionf().rotateY(
                (float) Math.toRadians(180 - cloth.getFacing().getHorizontalAngle())));
            pose.translate(-0.5F, 0, -0.5F);
            SuperByteBufferCache.partial(AllPartialModels.TABLE_CLOTH_PRICE_TOP)
                .light(packedLight)
                .renderInto(pose, buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT));
            pose.popPose();
        }
        pose.pushPose();
        pose.translate(0.5F, 3 / 16.0F, 0.5F);
        pose.mulPose(new Quaternionf()
            .rotateY((float) Math.toRadians(AngleHelper.horizontalAngle(cloth.getFacing()))));
        for (int index = 0; index < items.size(); index++) {
            pose.pushPose();
            if (items.size() > 1) {
                float turn = (float) Math.toRadians(index * 360.0F / items.size() + 45);
                pose.mulPose(new Quaternionf().rotateY(turn));
                pose.translate(0, index % 2 == 0 ? -0.005F : 0, 5 / 16.0F);
                pose.mulPose(new Quaternionf().rotateY(-turn));
            }
            DepotRenderer.renderItem(pose, items.get(index), 0, new Random(0), packedLight,
                new Vec3d(cloth.getPos()).add(0.5D, 0.5D, 0.5D));
            pose.popPose();
        }
        pose.popPose();
    }
}
