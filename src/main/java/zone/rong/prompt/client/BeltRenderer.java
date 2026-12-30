/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.Random;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.WorldVertexBufferUploader;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import zone.rong.prompt.backport.animation.AnimationTickHolder;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PartialModel;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SpriteShift;
import zone.rong.prompt.backport.render.VertexConsumer;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;
import zone.rong.prompt.content.kinetics.belt.BeltBlock;
import zone.rong.prompt.content.kinetics.belt.BeltBlockEntity;
import zone.rong.prompt.content.kinetics.belt.BeltPart;
import zone.rong.prompt.content.kinetics.belt.BeltSlope;
import zone.rong.prompt.content.kinetics.belt.transport.BeltInventory;
import zone.rong.prompt.content.kinetics.belt.transport.TransportedItemStack;
import zone.rong.prompt.content.logistics.box.PackageItem;

/**
 * Draws a belt segment, its pulley and the items the run carries.
 *
 * <p>An uncased belt's blockstate points at an empty particle model, so every visible part of a
 * belt comes from here. Create does the same, through Flywheel; this emits the same partial models
 * through {@link ModelBuffer} instead.
 *
 * <p>Items go through vanilla's item renderer in immediate mode rather than the batched buffer,
 * because an item model can live on either atlas and carries its own display transform. The belt
 * geometry is still batched.
 */
@SideOnly(Side.CLIENT)
public final class BeltRenderer extends BlockEntityRenderer<BeltBlockEntity> {

    private static final ResourceLocation SHADOW = new ResourceLocation("textures/misc/shadow.png");
    private static final BufferBuilder SHADOWS = new BufferBuilder(0x400);
    private static final WorldVertexBufferUploader UPLOADER = new WorldVertexBufferUploader();
    private static final Vector3f CORNER = new Vector3f();

    @Override
    public void render(BeltBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        IBlockState state = blockEntity.getBlockState();
        if (!BeltBlock.isBelt(state)) {
            return;
        }

        BeltSlope slope = BeltBlock.getSlope(state);
        BeltPart part = state.getValue(BeltBlock.PART);
        EnumFacing facing = state.getValue(HorizontalKineticBlock.HORIZONTAL_FACING);
        int axisStep = facing.getAxisDirection().getOffset();

        boolean downward = slope == BeltSlope.DOWNWARD;
        boolean upward = slope == BeltSlope.UPWARD;
        boolean diagonal = downward || upward;
        boolean sideways = slope == BeltSlope.SIDEWAYS;
        boolean alongX = facing.getAxis() == EnumFacing.Axis.X;
        boolean start = part == BeltPart.START;
        boolean end = part == BeltPart.END;

        if (downward || slope == BeltSlope.VERTICAL && axisStep > 0) {
            boolean swap = start;
            start = end;
            end = swap;
        }

        double renderTime = AnimationTickHolder.getRenderTime(partialTick);

        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf()
            .rotateY(radians(facing.getHorizontalAngle() + (upward ? 180 : 0) + (sideways ? 270 : 0)))
            .rotateZ(radians(sideways ? 90 : 0))
            .rotateX(radians(!diagonal && slope != BeltSlope.HORIZONTAL ? 90 : 0)));
        pose.translate(-0.5F, -0.5F, -0.5F);

        // Top first, then the offset bottom strip. A diagonal belt has no separate bottom model.
        for (int pass = 0; pass < 2; pass++) {
            boolean bottom = pass == 0;
            PartialModel model = beltPartial(diagonal, start, end, bottom);
            EnumDyeColor dye = blockEntity.color;
            SpriteShift shift = diagonal
                ? dye == null ? AllSpriteShifts.BELT_DIAGONAL : AllSpriteShifts.DYED_DIAGONAL_BELTS.get(dye)
                : bottom ? dye == null ? AllSpriteShifts.BELT_OFFSET : AllSpriteShifts.DYED_OFFSET_BELTS.get(dye)
                : dye == null ? AllSpriteShifts.BELT : AllSpriteShifts.DYED_BELTS.get(dye);

            float speed = blockEntity.getSpeed();
            if (diagonal && (downward ^ alongX) || !sideways && !diagonal && alongX
                || sideways && axisStep < 0) {
                speed = -speed;
            }
            float scrollMultiplier = diagonal ? 3.0F / 8.0F : 0.5F;
            double scroll = speed * renderTime * axisStep / (31.5 * 16) + (bottom ? 0.5 : 0.0);
            scroll -= Math.floor(scroll);

            VertexConsumer consumer = buffer.getBuffer(PromptRenderTypes.sheet(shift.sheetTexture()));
            ModelBuffer.emit(model.get(), pose, consumer, packedLight, packedOverlay, 0xFFFFFFFF,
                shift.scrolling((float) (scroll * scrollMultiplier)));

            if (diagonal) {
                break;
            }
        }

        if (blockEntity.hasPulley()) {
            EnumFacing pulleyFacing = sideways ? EnumFacing.UP : facing.rotateY();
            float angle = KineticBlockEntityRenderer.angle(blockEntity, partialTick, blockEntity.getSpeed());

            pose.pushPose();
            pose.translate(0.5F, 0.5F, 0.5F);
            Quaternionf rotation = KineticBlockEntityRenderer.spin(pulleyFacing.getAxis(), angle);
            if (pulleyFacing.getAxis() == EnumFacing.Axis.X) {
                rotation.rotateY(radians(90));
            }
            if (pulleyFacing.getAxis() == EnumFacing.Axis.Y) {
                rotation.rotateX(radians(90));
            }
            rotation.rotateX(radians(90));
            pose.mulPose(rotation);
            pose.translate(-0.5F, -0.5F, -0.5F);
            ModelBuffer.emit(AllPartialModels.BELT_PULLEY.get(), pose,
                buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);
            pose.popPose();
        }

        pose.popPose();

        if (blockEntity.casing != BeltBlockEntity.CasingType.NONE) {
            renderCasing(blockEntity, slope, part, facing, pose,
                buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);
        }

        this.renderItems(blockEntity, partialTick, pose);
    }

    /** The casing under a belt, turned as Create's blockstate turns it, and its cover. */
    private static void renderCasing(BeltBlockEntity belt, BeltSlope slope, BeltPart part, EnumFacing facing,
                                     PoseStack pose, VertexConsumer consumer, int packedLight, int packedOverlay) {
        boolean negative = facing.getAxisDirection() == EnumFacing.AxisDirection.NEGATIVE;
        boolean swapped = slope == BeltSlope.DOWNWARD
            || negative && (slope == BeltSlope.SIDEWAYS || slope == BeltSlope.VERTICAL);
        BeltPart shown = !swapped ? part
            : part == BeltPart.START ? BeltPart.END : part == BeltPart.END ? BeltPart.START : part;
        String run = switch (slope) {
            case HORIZONTAL -> "horizontal";
            case UPWARD, DOWNWARD -> "diagonal";
            case SIDEWAYS, VERTICAL -> "sideways";
        };
        float yaw = facing.getHorizontalAngle()
            + (slope == BeltSlope.UPWARD ? 180 : slope == BeltSlope.VERTICAL ? 90 : 0);
        float pitch = slope == BeltSlope.VERTICAL ? 90 : slope == BeltSlope.SIDEWAYS && negative ? 180 : 0;
        boolean brass = belt.casing == BeltBlockEntity.CasingType.BRASS;

        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf().rotateY(radians(-yaw)).rotateX(radians(-pitch)));
        pose.translate(-0.5F, -0.5F, -0.5F);
        ModelBuffer.emit((brass ? AllPartialModels.BRASS_BELT_CASINGS : AllPartialModels.ANDESITE_BELT_CASINGS)
            .get(run + "_" + shown.getName()).get(), pose, consumer, packedLight, packedOverlay);
        pose.popPose();

        if (belt.covered) {
            PartialModel cover = facing.getAxis() == EnumFacing.Axis.X
                ? brass ? AllPartialModels.BRASS_BELT_COVER_X : AllPartialModels.ANDESITE_BELT_COVER_X
                : brass ? AllPartialModels.BRASS_BELT_COVER_Z : AllPartialModels.ANDESITE_BELT_COVER_Z;
            ModelBuffer.emit(cover.get(), pose, consumer, packedLight, packedOverlay);
        }
    }

    static PartialModel beltPartial(boolean diagonal, boolean start, boolean end, boolean bottom) {
        if (diagonal) {
            return start ? AllPartialModels.BELT_DIAGONAL_START
                : end ? AllPartialModels.BELT_DIAGONAL_END : AllPartialModels.BELT_DIAGONAL_MIDDLE;
        }
        if (bottom) {
            return start ? AllPartialModels.BELT_START_BOTTOM
                : end ? AllPartialModels.BELT_END_BOTTOM : AllPartialModels.BELT_MIDDLE_BOTTOM;
        }
        return start ? AllPartialModels.BELT_START
            : end ? AllPartialModels.BELT_END : AllPartialModels.BELT_MIDDLE;
    }

    /**
     * Only the controller holds the run's items, so only the controller draws them, from its own
     * position outwards along the run.
     */
    private void renderItems(BeltBlockEntity blockEntity, float partialTick, PoseStack pose) {
        if (!blockEntity.isController() || blockEntity.beltLength == 0) {
            return;
        }
        BeltInventory inventory = blockEntity.getInventory();
        if (inventory == null || inventory.getTransportedItems().isEmpty()) {
            return;
        }

        EnumFacing beltFacing = blockEntity.getBeltFacing();
        BeltSlope slope = BeltBlock.getSlope(blockEntity.getBlockState());
        int verticality = slope == BeltSlope.DOWNWARD ? -1 : slope == BeltSlope.UPWARD ? 1 : 0;
        boolean slopeAlongX = beltFacing.getAxis() == EnumFacing.Axis.X;
        int directionX = beltFacing.getXOffset();
        int directionZ = beltFacing.getZOffset();

        GlStateManager.pushMatrix();
        RenderHelper.enableStandardItemLighting();
        GlStateManager.enableRescaleNormal();

        float lightmapX = OpenGlHelper.lastBrightnessX;
        float lightmapY = OpenGlHelper.lastBrightnessY;
        SHADOWS.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);

        for (TransportedItemStack transported : inventory.getTransportedItems()) {
            this.renderItem(blockEntity, partialTick, pose, transported, beltFacing, slope, verticality,
                slopeAlongX, directionX, directionZ);
        }

        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightmapX, lightmapY);
        drawShadows();

        GlStateManager.disableRescaleNormal();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
    }

    private void renderItem(BeltBlockEntity blockEntity, float partialTick, PoseStack pose,
                            TransportedItemStack transported, EnumFacing beltFacing, BeltSlope slope,
                            int verticality, boolean slopeAlongX, int directionX, int directionZ) {
        float offset = transported.prevBeltPosition
            + (transported.beltPosition - transported.prevBeltPosition) * partialTick;
        float sideOffset = transported.prevSideOffset
            + (transported.sideOffset - transported.prevSideOffset) * partialTick;
        if (blockEntity.getSpeed() == 0) {
            offset = transported.beltPosition;
            sideOffset = transported.sideOffset;
        }

        float verticalMovement = offset < 0.5F
            ? 0.0F
            : verticality * (Math.min(offset, blockEntity.beltLength - 0.5F) - 0.5F);
        boolean onSlope = slope != BeltSlope.HORIZONTAL
            && MathHelper.clamp(offset, 0.5F, blockEntity.beltLength - 0.5F) == offset;
        boolean tiltForward = (slope == BeltSlope.DOWNWARD
            ^ beltFacing.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE)
            == (beltFacing.getAxis() == EnumFacing.Axis.Z);
        float slopeAngle = onSlope ? tiltForward ? -45.0F : 45.0F : 0.0F;

        boolean alongX = beltFacing.rotateY().getAxis() == EnumFacing.Axis.X;
        if (!alongX) {
            sideOffset *= -1;
        }

        pose.pushPose();
        // The run starts half a block back from the controller's centre, on the belt's surface.
        pose.translate(-directionX * 0.5F + 0.5F, 15.0F / 16.0F, -directionZ * 0.5F + 0.5F);
        pose.translate(directionX * offset, verticalMovement, directionZ * offset);
        pose.translate(alongX ? sideOffset : 0.0F, 0.0F, alongX ? 0.0F : sideOffset);
        ItemStack stack = transported.stack;
        Minecraft minecraft = Minecraft.getMinecraft();
        IBakedModel model = minecraft.getRenderItem()
            .getItemModelWithOverrides(stack, blockEntity.getWorld(), null);
        boolean blockItem = model.isGui3d();
        boolean upright = TransportedItemStack.isUpright(stack);

        int segment = (int) Math.floor(offset);
        BlockPos lightPos = blockEntity.getPos()
            .add(directionX * segment, verticality * segment, directionZ * segment);
        int stackLight = blockEntity.getWorld().getCombinedLight(lightPos, 0);

        Vec3d at = new Vec3d(blockEntity.getPos())
            .add(0.5D + directionX * offset, 1 + verticalMovement, 0.5D + directionZ * offset);
        // A tall stack is drawn as a few copies, which is what makes a loaded belt read as loaded.
        int copies = minecraft.getRenderViewEntity().getDistanceSq(at.x, at.y, at.z) < 256
            ? MathHelper.log2(Math.max(1, stack.getCount())) / 2 : 0;
        Random jitter = new Random(transported.angle);

        // The shadow lies along a slope even under an item that stands.
        pose.pushPose();
        tilt(pose, slopeAlongX, slopeAngle);
        pose.translate(0.0F, -1.0F / 8.0F + 0.005F, 0.0F);
        addShadow(pose);
        pose.popPose();
        if (!upright) {
            tilt(pose, slopeAlongX, slopeAngle);
        }
        if (slopeAngle != 0) {
            pose.translate(0.0F, 1.0F / 8.0F, 0.0F);
        }
        if (upright) {
            DepotRenderer.faceCamera(pose, at);
        }

        for (int i = 0; i <= copies; i++) {
            pose.pushPose();
            pose.mulPose(new Quaternionf().rotateY(radians(transported.angle)));
            if (!blockItem && !upright) {
                pose.translate(0.0F, -0.09375F, 0.0F);
                pose.mulPose(new Quaternionf().rotateX(radians(90)));
            }
            if (PackageItem.isPackage(stack)) {
                pose.translate(0.0F, 4.0F / 16.0F, 0.0F);
                pose.scale(1.5F, 1.5F, 1.5F);
            } else {
                if (blockItem) {
                    pose.translate(jitter.nextFloat() * 0.0625F * i, 0.0F, jitter.nextFloat() * 0.0625F * i);
                }
                pose.scale(0.5F, 0.5F, 0.5F);
            }

            DepotRenderer.drawItem(pose, stack, stackLight);
            pose.popPose();

            if (upright) {
                pose.translate(0.0F, 0.0F, -1.0F / 16.0F);
            } else {
                if (!blockItem) {
                    pose.mulPose(new Quaternionf().rotateY(radians(10)));
                }
                pose.translate(0.0F, blockItem ? 1.0F / 64.0F : 1.0F / 16.0F, 0.0F);
            }
        }

        pose.popPose();
    }

    private static void tilt(PoseStack pose, boolean alongX, float degrees) {
        if (degrees != 0) {
            pose.mulPose(alongX
                ? new Quaternionf().rotateZ(radians(degrees))
                : new Quaternionf().rotateX(radians(degrees)));
        }
    }

    /** The soft round shadow vanilla puts under entities, one quad of the batch a belt draws. */
    private static void addShadow(PoseStack pose) {
        Matrix4f matrix = pose.last().pose();
        shadowCorner(matrix, -0.2F, -0.2F, 0, 0);
        shadowCorner(matrix, -0.2F, 0.2F, 0, 1);
        shadowCorner(matrix, 0.2F, 0.2F, 1, 1);
        shadowCorner(matrix, 0.2F, -0.2F, 1, 0);
    }

    private static void shadowCorner(Matrix4f matrix, float x, float z, float u, float v) {
        matrix.transformPosition(x, 0, z, CORNER);
        SHADOWS.pos(CORNER.x, CORNER.y, CORNER.z).tex(u, v).color(1, 1, 1, 0.375F).endVertex();
    }

    private static void drawShadows() {
        SHADOWS.finishDrawing();
        if (SHADOWS.getVertexCount() > 0) {
            GlStateManager.disableLighting();
            GlStateManager.enableBlend();
            GlStateManager.depthMask(false);
            Minecraft.getMinecraft().getTextureManager().bindTexture(SHADOW);
            UPLOADER.draw(SHADOWS);
            GlStateManager.depthMask(true);
            GlStateManager.disableBlend();
            GlStateManager.enableLighting();
        }
    }

    private static float radians(float degrees) {
        return (float) Math.toRadians(degrees);
    }

    @Override
    public boolean shouldRenderOffScreen(BeltBlockEntity blockEntity) {
        // The controller draws every item on its run, which can reach well past its own block.
        return blockEntity.isController();
    }
}
