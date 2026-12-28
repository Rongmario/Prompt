/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import zone.rong.prompt.content.trains.signal.SignalBlockEntity;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import net.minecraft.util.EnumFacing;
import java.nio.FloatBuffer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import org.lwjgl.BufferUtils;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.redstone.nixieTube.NixieTubeBlock;
import zone.rong.prompt.content.redstone.nixieTube.NixieTubeBlockEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;

/**
 * The two digits glowing inside a nixie pair. Each is drawn twice, bright in front of a darker
 * copy, then mirrored so the tube reads from both sides.
 */
@SideOnly(Side.CLIENT)
public final class NixieTubeRenderer extends BlockEntityRenderer<NixieTubeBlockEntity> {

    /** Create's bright and dark glow of each dye, in dye order. */
    private static final int[][] COLORS = {
        { 0xEDEAE5, 0xBBB6B0 }, { 0xEE9246, 0xD94927 }, { 0xF062B0, 0xC04488 },
        { 0x69CED2, 0x508AA5 }, { 0xE6D756, 0xE9AC29 }, { 0xA3DF55, 0x4FB16F },
        { 0xD5A8CB, 0xB86B95 }, { 0x5D666F, 0x313538 }, { 0x95969B, 0x707070 },
        { 0x3EABB4, 0x3C7872 }, { 0x9F54AE, 0x63366C }, { 0x5391E1, 0x504B90 },
        { 0xAC855C, 0x68533E }, { 0x208A46, 0x1D6045 }, { 0xB13937, 0x632737 },
        { 0x45403B, 0x21201F }
    };

    /** Lamps further off than this have no halo. */
    private static final int GLOW_DISTANCE = 96;

    private static final int FULL_BRIGHT = 0xF000F0;

    private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);

    @Override
    public void render(NixieTubeBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        IBlockState state = blockEntity.getBlockState();
        if (!(state.getBlock() instanceof NixieTubeBlock)) {
            return;
        }
        NixieTubeBlock.Face face = state.getValue(NixieTubeBlock.FACE);
        float yRot = AngleHelper.horizontalAngle(state.getValue(NixieTubeBlock.FACING)) - 90;
        float zRot = face == NixieTubeBlock.Face.WALL ? -90
            : face == NixieTubeBlock.Face.WALL_REVERSED ? 90 : 0;
        if (face == NixieTubeBlock.Face.WALL_REVERSED) {
            yRot += 180;
        }
        float height = face == NixieTubeBlock.Face.CEILING ? 5 / 16.0F : 3 / 16.0F;

        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf().rotateY((float) Math.toRadians(yRot)));
        pose.mulPose(new Quaternionf().rotateZ((float) Math.toRadians(zRot)));

        if (blockEntity.getSignalState() != null || blockEntity.getComputerSignal() != null) {
            pose.translate(-0.5F, -0.5F, -0.5F);
            renderAsSignal(blockEntity, state, partialTick, pose, buffer, packedLight);
            pose.popPose();
            return;
        }

        int[] colors = COLORS[((NixieTubeBlock) state.getBlock()).getColor().getMetadata()];
        float flicker = blockEntity.getWorld().rand.nextFloat() / 4;
        int bright = 0xFF000000 | mix(colors[0], colors[1], flicker);

        pose.pushPose();
        pose.translate(-4 / 16.0F, 0.0F, 0.0F);
        drawTube(pose, blockEntity.getFirstCharacter(), height, bright, colors[1]);
        pose.popPose();

        pose.pushPose();
        pose.translate(4 / 16.0F, 0.0F, 0.0F);
        drawTube(pose, blockEntity.getSecondCharacter(), height, bright, colors[1]);
        pose.popPose();

        pose.popPose();
    }

    private static void drawTube(PoseStack pose, String character, float height, int bright,
                                 int dim) {
        int dark = 0xFF000000 | dim;
        if (character.isEmpty()) {
            return;
        }
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        float scale = 1 / 20.0F / 16.0F * 16.0F;
        float charWidth = font.getStringWidth(character);
        float shadowOffset = 0.5F;

        for (boolean mirrored : new boolean[] {false, true}) {
            pose.pushPose();
            pose.scale(mirrored ? -scale : scale, -scale, scale);
            pose.translate((charWidth - shadowOffset) / -2.0F, -height * 16.0F, 0.0F);
            drawString(pose, font, character, mirrored ? dark : bright);
            pose.pushPose();
            pose.translate(mirrored ? -shadowOffset : shadowOffset, shadowOffset, -1 / 16.0F);
            drawString(pose, font, character, mirrored ? 0xFF000000 | mix(dim, 0, 0.35F) : dark);
            pose.popPose();
            pose.popPose();
        }
    }

    private static int mix(int from, int to, float amount) {
        int mixed = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int start = from >> shift & 0xFF;
            mixed |= (int) (start + ((to >> shift & 0xFF) - start) * amount) << shift;
        }
        return mixed;
    }

    /** The two lamps a tube pair on a train signal shows in place of digits. */
    private static void renderAsSignal(NixieTubeBlockEntity blockEntity, IBlockState state,
                                       float partialTick, PoseStack pose,
                                       MultiBufferSource buffer, int packedLight) {
        EnumFacing facing = NixieTubeBlock.getConnectedDirection(state);
        if (facing == EnumFacing.DOWN) {
            pose.translate(0.5F, 0.5F, 0.5F);
            pose.mulPose(new Quaternionf().rotateZ((float) Math.PI));
            pose.translate(-0.5F, -0.5F, -0.5F);
        }
        boolean inverted = facing == EnumFacing.DOWN
            || state.getValue(NixieTubeBlock.FACE) == NixieTubeBlock.Face.WALL_REVERSED;
        SuperByteBufferCache.partial(AllPartialModels.SIGNAL_PANEL)
            .light(packedLight)
            .renderInto(pose, buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT));

        SignalBlockEntity.SignalState signal = blockEntity.getSignalState();
        float time = blockEntity.getWorld().getTotalWorldTime() + partialTick;
        boolean near = blockEntity.getDistanceSq(
            Minecraft.getMinecraft().player.posX, Minecraft.getMinecraft().player.posY,
            Minecraft.getMinecraft().player.posZ) < GLOW_DISTANCE * GLOW_DISTANCE;

        pose.pushPose();
        pose.translate(0.5F, 7.5F / 16.0F, 0.5F);
        if (signal == null) {
            renderComputerLamps(blockEntity.getComputerSignal(), inverted,
                facing.getAxis().isHorizontal(), near, time, pose, buffer);
            pose.popPose();
            return;
        }
        for (boolean red : new boolean[] { true, false }) {
            boolean yellow = !red && signal == SignalBlockEntity.SignalState.YELLOW;
            boolean lit = red
                ? signal == SignalBlockEntity.SignalState.RED
                    || signal == SignalBlockEntity.SignalState.INVALID && time % 40 < 3
                : yellow || signal == SignalBlockEntity.SignalState.GREEN;
            if (!lit) {
                continue;
            }
            pose.pushPose();
            pose.translate(red == inverted ? 4 / 16.0F : -4 / 16.0F, 0.0F, 0.0F);
            if (near) {
                boolean upright = red ^ facing.getAxis().isHorizontal();
                float core = yellow ? 1 : 4;
                float halo = yellow ? 2 : 5.125F;
                SuperByteBufferCache.partial(AllPartialModels.SIGNAL_WHITE_CUBE)
                    .light(FULL_BRIGHT)
                    .disableDiffuse()
                    .scale(upright ? core : 1, upright ? 1 : core, 1)
                    .renderInto(pose,
                        buffer.getBuffer(PromptRenderTypes.BLOCK_TRANSLUCENT_LIT));
                SuperByteBufferCache.partial(red ? AllPartialModels.SIGNAL_RED_GLOW
                        : yellow ? AllPartialModels.SIGNAL_YELLOW_GLOW
                            : AllPartialModels.SIGNAL_WHITE_GLOW)
                    .light(FULL_BRIGHT)
                    .disableDiffuse()
                    .scale(upright ? halo : 2, upright ? 2 : halo, 2)
                    .renderInto(pose, buffer.getBuffer(PromptRenderTypes.BLOCK_ADDITIVE_LIT));
            }
            SuperByteBufferCache.partial(red ? AllPartialModels.SIGNAL_RED
                    : yellow ? AllPartialModels.SIGNAL_YELLOW : AllPartialModels.SIGNAL_WHITE)
                .light(FULL_BRIGHT)
                .disableDiffuse()
                .scale(1 + 1 / 16.0F, 1 + 1 / 16.0F, 1 + 1 / 16.0F)
                .renderInto(pose, buffer.getBuffer(PromptRenderTypes.BLOCK_ADDITIVE_LIT));
            pose.popPose();
        }
        pose.popPose();
    }

    /** The two lamps a computer set up, seven bytes each, the first where the red one sits. */
    private static void renderComputerLamps(byte[] lamps, boolean inverted, boolean horizontal,
                                            boolean near, float time, PoseStack pose,
                                            MultiBufferSource buffer) {
        for (int lamp = 0; lamp < 2; lamp++) {
            int at = lamp * 7;
            int period = lamps[at + 3] & 0xFF;
            if (period == 0 || period > 1 && time % period < (lamps[at + 4] & 0xFF)) {
                continue;
            }
            int red = lamps[at] & 0xFF;
            int green = lamps[at + 1] & 0xFF;
            int blue = lamps[at + 2] & 0xFF;
            pose.pushPose();
            pose.translate(lamp == 0 == inverted ? 4 / 16.0F : -4 / 16.0F, 0.0F, 0.0F);
            if (near) {
                float width = lamps[at + (horizontal ? 5 : 6)];
                float height = lamps[at + (horizontal ? 6 : 5)];
                SuperByteBufferCache.partial(AllPartialModels.SIGNAL_COMPUTER_WHITE_CUBE)
                    .light(FULL_BRIGHT)
                    .disableDiffuse()
                    .scale(width, height, 1)
                    .renderInto(pose, buffer.getBuffer(PromptRenderTypes.BLOCK_TRANSLUCENT_LIT));
                SuperByteBufferCache.partial(AllPartialModels.SIGNAL_COMPUTER_WHITE_GLOW)
                    .light(FULL_BRIGHT)
                    .color(glow(red), glow(green), glow(blue), 255)
                    .disableDiffuse()
                    .scale(width + 1.125F, height + 1.125F, 2)
                    .renderInto(pose, buffer.getBuffer(PromptRenderTypes.BLOCK_ADDITIVE_LIT));
            }
            SuperByteBufferCache.partial(AllPartialModels.SIGNAL_COMPUTER_WHITE_BASE)
                .light(FULL_BRIGHT)
                .color(12, 12, 12, 255)
                .disableDiffuse()
                .scale(1 + 1.25F / 16.0F, 1 + 1.25F / 16.0F, 1 + 1.25F / 16.0F)
                .renderInto(pose, buffer.getBuffer(PromptRenderTypes.BLOCK_ADDITIVE_LIT));
            SuperByteBufferCache.partial(AllPartialModels.SIGNAL_COMPUTER_WHITE)
                .light(FULL_BRIGHT)
                .color(red, green, blue, 255)
                .disableDiffuse()
                .scale(1 + 1 / 16.0F, 1 + 1 / 16.0F, 1 + 1 / 16.0F)
                .renderInto(pose, buffer.getBuffer(PromptRenderTypes.BLOCK_ADDITIVE_LIT));
            pose.popPose();
        }
    }

    private static int glow(int channel) {
        return Math.min(channel * 6 + 256 >> 3, 255);
    }

    static void drawString(PoseStack pose, FontRenderer font, String text, int color) {
        MATRIX.clear();
        pose.last().pose().get(MATRIX);

        GlStateManager.pushMatrix();
        GlStateManager.multMatrix(MATRIX);
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        font.drawString(text, 0, 0, color, false);
        GlStateManager.enableLighting();
        GlStateManager.popMatrix();
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}
