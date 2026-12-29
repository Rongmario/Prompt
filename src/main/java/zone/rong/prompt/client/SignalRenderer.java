/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PartialModel;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.content.trains.signal.SignalBlockEntity;

/**
 * A signal's marker on its track, and the light of its lamp. The lamp itself is part of the block
 * model, so it is drawn again here at full brightness.
 */
@SideOnly(Side.CLIENT)
public final class SignalRenderer extends BlockEntityRenderer<SignalBlockEntity> {

    private static final int FULL_BRIGHT = 0xF000F0;

    /** Keeps the lit faces clear of the block model's. */
    private static final float SWELL = 1.02F;

    private final TrackTargetRenderer<SignalBlockEntity> marker =
        new TrackTargetRenderer<>(AllPartialModels.TRACK_SIGNAL_OVERLAY);

    @Override
    public void render(SignalBlockEntity tile, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        this.marker.render(tile, partialTick, pose, buffer, packedLight, packedOverlay);
        PartialModel lamp = switch (tile.getState()) {
            case RED -> AllPartialModels.SIGNAL_LAMP_RED;
            case GREEN -> AllPartialModels.SIGNAL_LAMP_GREEN;
            case YELLOW -> AllPartialModels.SIGNAL_LAMP_YELLOW;
            // Blinks red for as long as its block of track is unresolved.
            case INVALID -> tile.getWorld().getTotalWorldTime() % 40 < 3
                ? AllPartialModels.SIGNAL_LAMP_RED : null;
        };
        if (lamp == null) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5F, 18 / 16.0F, 0.5F);
        pose.scale(SWELL, SWELL, SWELL);
        pose.translate(-0.5F, -18 / 16.0F, -0.5F);
        SuperByteBufferCache.partial(lamp)
            .light(FULL_BRIGHT)
            .renderInto(pose, buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT));
        pose.popPose();
    }
}
