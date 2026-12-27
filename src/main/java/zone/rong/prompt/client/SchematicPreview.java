/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import zone.rong.level.LightSource;
import zone.rong.level.MapBlockStore;
import zone.rong.level.ReadThrough;
import zone.rong.level.VirtualWorld;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.BlockEntityRenderers;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.OverlayTexture;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.StructureBuffer;
import zone.rong.prompt.content.contraptions.StructureBlockInfo;
import zone.rong.prompt.content.schematics.Schematic;
import zone.rong.prompt.content.schematics.SchematicItem.Placement;

/** A schematic standing in the world where its item says, as it will be built. */
@SideOnly(Side.CLIENT)
final class SchematicPreview {

    private static final int FULL_BRIGHT = 0xF000F0;

    private final BlockPos anchor;
    private final StructureBuffer opaque;
    private final StructureBuffer translucent;
    private final List<TileEntity> blockEntities = new ArrayList<>();

    SchematicPreview(World world, Schematic schematic, Placement placement) {
        this.anchor = placement.anchor();
        VirtualWorld structure = new VirtualWorld(world, new MapBlockStore(), ReadThrough.AIR,
            LightSource.constant(FULL_BRIGHT));
        List<BlockPos> positions = new ArrayList<>();
        for (StructureBlockInfo info : schematic.blocks()) {
            if (info.state().getBlock() == Blocks.AIR) {
                continue;
            }
            BlockPos local = placement.toWorld(info.pos()).subtract(this.anchor);
            structure.setBlockState(local, placement.turn(info.state()), 2);
            positions.add(local);
        }
        // Block entities are read once every block is down, since some look at their neighbours.
        for (StructureBlockInfo info : schematic.blocks()) {
            BlockPos local = placement.toWorld(info.pos()).subtract(this.anchor);
            IBlockState state = structure.getBlockState(local);
            if (!state.getBlock().hasTileEntity(state)) {
                continue;
            }
            try {
                TileEntity blockEntity = state.getBlock().createTileEntity(world, state);
                if (blockEntity == null) {
                    continue;
                }
                blockEntity.setWorld(structure);
                blockEntity.setPos(local);
                if (info.nbt() != null) {
                    NBTTagCompound tag = info.nbt().copy();
                    tag.setInteger("x", local.getX());
                    tag.setInteger("y", local.getY());
                    tag.setInteger("z", local.getZ());
                    blockEntity.readFromNBT(tag);
                }
                structure.setTileEntity(local, blockEntity);
                this.blockEntities.add(blockEntity);
            } catch (RuntimeException e) {
                Prompt.LOGGER.warn("Could not preview {}", state, e);
            }
        }
        this.opaque = StructureBuffer.bake(structure, positions, BlockRenderLayer.SOLID,
            BlockRenderLayer.CUTOUT_MIPPED, BlockRenderLayer.CUTOUT);
        this.translucent = StructureBuffer.bake(structure, positions, BlockRenderLayer.TRANSLUCENT);
    }

    void render(Vec3d camera, float partialTick) {
        PoseStack pose = BlockEntityRenderers.pose();
        MultiBufferSource buffers = BlockEntityRenderers.buffers();
        pose.pushPose();
        pose.translate(this.anchor.getX() - camera.x, this.anchor.getY() - camera.y, this.anchor.getZ() - camera.z);
        this.opaque.emit(pose, buffers.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), StructureBuffer.LightProbe.BAKED);
        this.translucent.emit(pose, buffers.getBuffer(PromptRenderTypes.BLOCK_TRANSLUCENT_LIT),
            StructureBuffer.LightProbe.BAKED);
        // A schematic from a file can hold a state its renderer cannot draw, so one that fails is dropped.
        this.blockEntities.removeIf(blockEntity -> {
            BlockEntityRenderer<TileEntity> renderer = BlockEntityRenderers.rendererFor(blockEntity);
            BlockPos local = blockEntity.getPos();
            if (renderer == null) {
                return !this.renderVanilla(blockEntity, local, camera, partialTick);
            }
            pose.pushPose();
            pose.translate(local.getX(), local.getY(), local.getZ());
            try {
                renderer.render(blockEntity, partialTick, pose, buffers, FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                return false;
            } catch (RuntimeException e) {
                Prompt.LOGGER.warn("Could not preview {}", blockEntity.getClass(), e);
                return true;
            } finally {
                pose.popPose();
            }
        });
        pose.popPose();
    }

    /** Chests, signs and the like are drawn at once by the game's own renderers. */
    private boolean renderVanilla(TileEntity blockEntity, BlockPos local, Vec3d camera, float partialTick) {
        TileEntitySpecialRenderer<TileEntity> renderer = TileEntityRendererDispatcher.instance.getRenderer(blockEntity);
        if (renderer == null) {
            return true;
        }
        GlStateManager.color(1, 1, 1, 1);
        RenderHelper.enableStandardItemLighting();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        try {
            TileEntityRendererDispatcher.instance.render(blockEntity, this.anchor.getX() + local.getX() - camera.x,
                this.anchor.getY() + local.getY() - camera.y, this.anchor.getZ() + local.getZ() - camera.z,
                partialTick);
            return true;
        } catch (RuntimeException e) {
            Prompt.LOGGER.warn("Could not preview {}", blockEntity.getClass(), e);
            return false;
        } finally {
            RenderHelper.disableStandardItemLighting();
        }
    }
}
