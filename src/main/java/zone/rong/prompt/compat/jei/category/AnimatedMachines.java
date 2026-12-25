/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.jei.category;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.animation.AnimationTickHolder;
import zone.rong.prompt.backport.render.PartialModel;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.client.AllPartialModels;
import zone.rong.prompt.client.FluidCuboid;
import zone.rong.prompt.content.kinetics.base.DirectionalAxisKineticBlock;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.processing.burner.LitBlazeBurnerBlock;
import zone.rong.prompt.foundation.gui.AllGuiTextures;

/** The machines at work, drawn as Create draws them beside its recipes. */
final class AnimatedMachines {

    private static final int FULL_BRIGHT = 0xF000F0;

    private AnimatedMachines() {}

    /** The {@code step} keeps two machines beside each other from moving as one. */
    static void press(int x, int y, boolean basin, int step) {
        int scale = basin ? 23 : 24;
        float cycle = cycle(step);
        float head = cycle < 10 ? cycle * cycle * cycle / 1000 : cycle < 15 ? 1
            : cycle < 20 ? (20 - cycle) / 5 : 0;
        scene(x, y, -15.5F, 22.5F, () -> {
            part(AllPartialModels.SHAFT).turn(90, 0, angle()).draw(scale);
            part(AllBlocks.MECHANICAL_PRESS.getDefaultState()).draw(scale);
            part(AllPartialModels.MECHANICAL_PRESS_HEAD).at(0, head, 0).draw(scale);
            if (basin) {
                part(AllBlocks.BASIN.getDefaultState()).at(0, 1.65F, 0).draw(scale);
            }
        });
    }

    static void mixer(int x, int y) {
        float depth = (MathHelper.sin(time() / 32) + 1) / 5 + 0.5F;
        scene(x, y, -15.5F, 22.5F, () -> {
            part(AllPartialModels.SHAFTLESS_COGWHEEL).turn(0, angle() * 2, 0).draw(23);
            part(AllBlocks.MECHANICAL_MIXER.getDefaultState()).draw(23);
            part(AllPartialModels.MECHANICAL_MIXER_POLE).at(0, depth, 0).draw(23);
            part(AllPartialModels.MECHANICAL_MIXER_HEAD).at(0, depth, 0).turn(0, angle() * 4, 0).draw(23);
            part(AllBlocks.BASIN.getDefaultState()).at(0, 1.65F, 0).draw(23);
        });
    }

    /** The item's model, because the block alone is an empty cage. */
    static void blazeBurner(int x, int y) {
        IBakedModel burner = Minecraft.getMinecraft().getRenderItem().getItemModelMesher()
            .getItemModel(AllBlocks.BLAZE_BURNER.asStack());
        scene(x, y, -15.5F, 22.5F, () -> new Part(null, burner).at(0, 1.65F, 0).draw(23));
    }

    static void millstone(int x, int y) {
        AllGuiTextures.JEI_SHADOW.render(x - 16, y + 13);
        scene(x - 2, y + 18, 0, 0, () -> {
            part(AllPartialModels.MILLSTONE_COG).turn(22.5F, angle() * 2, 0).draw(22);
            part(AllBlocks.MILLSTONE.getDefaultState()).turn(22.5F, 22.5F, 0).draw(22);
        });
    }

    static void crushingWheels(int x, int y) {
        scene(x, y, 0, -22.5F, () -> {
            part(AllPartialModels.CRUSHING_WHEEL).turn(90, 0, -angle()).draw(22);
            part(AllPartialModels.CRUSHING_WHEEL).turn(90, 0, angle()).at(2, 0, 0).draw(22);
        });
    }

    static void saw(int x, int y) {
        scene(x + 2, y + 22, -15.5F, 112.5F, () -> {
            part(AllPartialModels.SHAFT).turn(0, -angle(), 90).draw(25);
            part(AllBlocks.MECHANICAL_SAW.getDefaultState()
                .withProperty(DirectionalAxisKineticBlock.FACING, EnumFacing.UP)).draw(25);
            part(AllPartialModels.SAW_BLADE_VERTICAL_ACTIVE).turn(0, -90, -90).draw(25);
        });
    }

    static void deployer(int x, int y, int step) {
        float cycle = cycle(step);
        float reach = (cycle < 10 ? cycle / 10 : cycle < 20 ? (20 - cycle) / 10 : 0) * 17 / 20;
        scene(x, y, -15.5F, 22.5F, () -> {
            part(AllPartialModels.SHAFT).turn(90, 0, angle()).draw(20);
            part(AllBlocks.DEPLOYER.getDefaultState()
                .withProperty(DirectionalAxisKineticBlock.FACING, EnumFacing.DOWN)
                .withProperty(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, false)).draw(20);
            part(AllPartialModels.DEPLOYER_POLE).at(0, reach, 0).turn(90, 0, 0).draw(20);
            part(AllPartialModels.DEPLOYER_HAND_HOLDING).at(0, reach, 0).turn(90, 0, 0).draw(20);
            part(AllBlocks.DEPOT.getDefaultState()).at(0, 2, 0).draw(20);
        });
    }

    static void spout(int x, int y, FluidStack fluid, int step) {
        float cycle = cycle(step);
        float stream = cycle < 20 ? MathHelper.sin(cycle / 20 * (float) Math.PI) / 16 : 0;
        scene(x, y, -15.5F, 22.5F, () -> {
            part(AllBlocks.SPOUT.getDefaultState()).draw(20);
            part(AllBlocks.DEPOT.getDefaultState()).at(0, 2, 0).draw(20);
            fluid(fluid, 20, 0, 0.15F, 0.15F, 0.15F, 0.85F, 0.85F, 0.85F);
            if (stream > 0) {
                fluid(fluid, 20, 0, 0.5F - stream, -1.5F, 0.5F - stream, 0.5F + stream, 0.1F, 0.5F + stream);
            }
        });
    }

    static void itemDrain(int x, int y, FluidStack fluid) {
        scene(x, y, -15.5F, 22.5F, () -> {
            part(AllBlocks.ITEM_DRAIN.getDefaultState()).draw(20);
            fluid(fluid, 20, 0, 0.125F, 0.125F, 0.125F, 0.875F, 0.75F, 0.875F);
        });
    }

    static void crafter(int x, int y) {
        AllGuiTextures.JEI_SHADOW.render(x - 16, y + 13);
        scene(x + 3, y + 16, -12.5F, -22.5F, () -> {
            part(AllPartialModels.SHAFTLESS_COGWHEEL).turn(90, 0, angle()).draw(22);
            part(AllBlocks.MECHANICAL_CRAFTER.getDefaultState()).turn(0, 180, 0).draw(22);
        });
    }

    static void washingFan(int x, int y) {
        scene(x, y, -12.5F, 22.5F, () -> {
            fan();
            fluid(new FluidStack(FluidRegistry.WATER, Fluid.BUCKET_VOLUME), 24, 2, 0, 0, 0, 1, 0.9F, 1);
        });
    }

    static void hauntingFan(int x, int y) {
        scene(x, y, -12.5F, 22.5F, () -> {
            fan();
            part(AllBlocks.LIT_BLAZE_BURNER.getDefaultState().withProperty(LitBlazeBurnerBlock.FLAME_TYPE,
                LitBlazeBurnerBlock.FlameType.SOUL)).at(0, 0, 2).draw(24);
        });
    }

    private static void fan() {
        part(AllPartialModels.ENCASED_FAN_INNER).turn(180, 0, angle() * 16).draw(24);
        part(AllBlocks.ENCASED_FAN.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.NORTH)).turn(0, 180, 0).draw(24);
    }

    static void block(int x, int y, IBlockState state) {
        scene(x, y, -15.5F, 22.5F, () -> part(state).draw(20));
    }

    private static float time() {
        return (float) AnimationTickHolder.getRenderTime(Minecraft.getMinecraft().getRenderPartialTicks());
    }

    private static float angle() {
        return time() * 4 % 360;
    }

    private static float cycle(int step) {
        return Math.floorMod(AnimationTickHolder.getTicks() - step * 8, 30)
            + Minecraft.getMinecraft().getRenderPartialTicks();
    }

    private static void scene(int x, int y, float pitch, float yaw, Runnable parts) {
        TextureMap blocks = Minecraft.getMinecraft().getTextureMapBlocks();
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 100);
        GlStateManager.bindTexture(blocks.getGlTextureId());
        blocks.setBlurMipmap(false, false);
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.enableDepth();
        GlStateManager.enableRescaleNormal();
        RenderHelper.enableGUIStandardItemLighting();
        GlStateManager.rotate(pitch, 1, 0, 0);
        GlStateManager.rotate(yaw, 0, 1, 0);

        parts.run();

        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
        GlStateManager.disableDepth();
        // Drawing a fluid turns this off, and the textures that follow need it.
        GlStateManager.enableBlend();
        GlStateManager.bindTexture(blocks.getGlTextureId());
        blocks.restoreLastBlurMipmap();
        GlStateManager.popMatrix();
    }

    private static void fluid(FluidStack fluid, int scale, int z, float minX, float minY, float minZ,
                              float maxX, float maxY, float maxZ) {
        GlStateManager.pushMatrix();
        GlStateManager.scale(scale, -scale, scale);
        GlStateManager.translate(0, 0, z);
        FluidCuboid.render(new PoseStack(), fluid, FULL_BRIGHT, minX, minY, minZ, maxX, maxY, maxZ);
        GlStateManager.popMatrix();
    }

    private static Part part(IBlockState state) {
        return new Part(state,
            Minecraft.getMinecraft().getBlockRendererDispatcher().getModelForState(state));
    }

    private static Part part(PartialModel model) {
        return new Part(null, model.get());
    }

    /** One model, moved in blocks with Y downwards and turned about its own middle. */
    private static final class Part {

        private final IBlockState state;
        private final IBakedModel model;

        private float x;
        private float y;
        private float z;
        private float xRot;
        private float yRot;
        private float zRot;

        private Part(IBlockState state, IBakedModel model) {
            this.state = state;
            this.model = model;
        }

        private Part at(float x, float y, float z) {
            this.x = x;
            this.y = y;
            this.z = z;
            return this;
        }

        private Part turn(float xRot, float yRot, float zRot) {
            this.xRot = xRot;
            this.yRot = yRot;
            this.zRot = zRot;
            return this;
        }

        private void draw(int scale) {
            GlStateManager.pushMatrix();
            GlStateManager.scale(scale, scale, scale);
            GlStateManager.translate(this.x, this.y, this.z);
            GlStateManager.scale(1, -1, 1);
            GlStateManager.translate(0.5F, 0.5F, 0.5F);
            GlStateManager.rotate(this.zRot, 0, 0, 1);
            GlStateManager.rotate(this.xRot, 1, 0, 0);
            GlStateManager.rotate(this.yRot, 0, 1, 0);
            GlStateManager.translate(-0.5F, -0.5F, -0.5F);
            Minecraft.getMinecraft().getBlockRendererDispatcher().getBlockModelRenderer()
                .renderModelBrightnessColor(this.state, this.model, 1, 1, 1, 1);
            GlStateManager.popMatrix();
        }
    }
}
