/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.redstone.diodes.BrassDiodeBlockEntity;

/** The light on a brass diode, which brightens as the count runs. */
@SideOnly(Side.CLIENT)
public final class BrassDiodeRenderer extends BlockEntityRenderer<BrassDiodeBlockEntity> {

    private static final int IDLE = 0x2C0300;

    private static final int FULL = 0xCD0000;

    @Override
    public void render(BrassDiodeBlockEntity diode, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        float progress = diode.getProgress();
        int tint = 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int from = IDLE >> shift & 0xFF;
            int to = FULL >> shift & 0xFF;
            tint |= (int) (from + (to - from) * progress) << shift;
        }
        ModelBuffer.emit(AllPartialModels.DIODE_INDICATOR.get(), pose,
            buffer.getBuffer(PromptRenderTypes.BLOCK_TRANSLUCENT_LIT), packedLight, packedOverlay,
            tint);
    }
}
