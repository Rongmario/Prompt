/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import zone.rong.prompt.content.decoration.copycat.CopycatStepBlock;
import zone.rong.prompt.content.decoration.copycat.CopycatPanelBlock;
import zone.rong.prompt.content.decoration.copycat.CopycatBarsBlock;
import zone.rong.prompt.AllBlocks;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.BlockPane;
import net.minecraft.block.Block;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.block.model.ItemOverrideList;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.client.renderer.vertex.VertexFormatElement;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.client.model.pipeline.LightUtil;
import net.minecraftforge.client.model.pipeline.UnpackedBakedQuad;
import net.minecraftforge.client.model.pipeline.VertexTransformer;
import net.minecraftforge.common.property.IExtendedBlockState;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.decoration.copycat.CopycatBlock;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.Biome;
import zone.rong.prompt.backport.block.Surroundings;

/**
 * Draws a copycat out of the block it wears: that block's own model, cut down to the copycat's
 * shape. Bars keep their frame and only take the material's texture.
 */
public class CopycatModel implements IBakedModel {

    /** The lists a model keeps its quads in, the unculled one included. */
    private static final EnumFacing[] SOURCES =
        { null, EnumFacing.DOWN, EnumFacing.UP, EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.WEST,
            EnumFacing.EAST };

    private final IBakedModel base;

    public CopycatModel(IBakedModel base) {
        this.base = base;
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable IBlockState state, @Nullable EnumFacing side,
                                    long rand) {
        if (!(state instanceof IExtendedBlockState extended)) {
            return this.base.getQuads(state, side, rand);
        }
        // The block asks for every layer, and only the model knows which the material draws in.
        BlockRenderLayer layer = MinecraftForgeClient.getRenderLayer();
        IBlockState material = extended.getValue(CopycatBlock.MATERIAL);
        // A bare copycat wears the copycat base.
        if (material == null) {
            material = AllBlocks.COPYCAT_BASE.getDefaultState();
        }
        if (layer != null && !draws(material, layer)) {
            return List.of();
        }

        BlockRendererDispatcher dispatcher = Minecraft.getMinecraft().getBlockRendererDispatcher();
        IBakedModel model = dispatcher.getModelForState(material);
        if (state.getBlock() instanceof CopycatBarsBlock) {
            return this.bars(state, side, rand, material, model);
        }
        // A material that connects its textures looks round from where the copycat stands.
        IBlockState placed = material;
        Surroundings around = extended.getValue(Surroundings.PROPERTY);
        if (around != null && state.getBlock() instanceof CopycatBlock copycat) {
            placed = Surroundings.fill(material,
                new Reach(around.world(), copycat, extended.getClean(), around.pos()), around.pos());
        }
        if (state.getBlock() instanceof CopycatStepBlock) {
            return cut(model, placed, side, rand, step(state));
        }
        if (material.getBlock() instanceof BlockTrapDoor) {
            return model.getQuads(placed, side, rand);
        }
        if (material.getBlock() instanceof BlockPane) {
            IBlockState bars = AllBlocks.COPYCAT_BARS.getDefaultState()
                .withProperty(CopycatBarsBlock.FACING, state.getValue(CopycatPanelBlock.FACING));
            if (dispatcher.getModelForState(bars) instanceof CopycatModel frame) {
                return frame.bars(bars, side, rand, material, model);
            }
        }
        return cut(model, placed, side, rand, panel(state));
    }

    /** A solid material goes in the mipped cutout layer, because a copycat never asks for solid. */
    private static boolean draws(IBlockState material, BlockRenderLayer layer) {
        Block block = material.getBlock();
        return block.canRenderInLayer(material, layer)
            || layer == BlockRenderLayer.CUTOUT_MIPPED
            && block.canRenderInLayer(material, BlockRenderLayer.SOLID);
    }

    private List<BakedQuad> bars(IBlockState state, @Nullable EnumFacing side, long rand,
                                 IBlockState material, IBakedModel model) {
        List<BakedQuad> source = this.base.getQuads(state, side, rand);
        List<BakedQuad> result = new ArrayList<>(source.size());
        for (BakedQuad quad : source) {
            TextureAtlasSprite sprite = material.getBlock() instanceof BlockPane
                ? model.getParticleTexture() : spriteFor(model, material, quad.getFace(), rand);
            result.add(sprite == null ? quad : swapSprite(quad, sprite, 0, 0, 1));
        }
        return result;
    }

    /** The pixel against the panel's face, and the two from the far side brought up to meet it. */
    private static List<Slice> panel(IBlockState state) {
        EnumFacing inward = state.getValue(CopycatPanelBlock.FACING).getOpposite();
        Vec3d normal = new Vec3d(inward.getDirectionVec());
        AxisAlignedBB near = Block.FULL_BLOCK_AABB.contract(
            normal.x * 15 / 16, normal.y * 15 / 16, normal.z * 15 / 16);
        AxisAlignedBB far = Block.FULL_BLOCK_AABB.contract(
                normal.x * 14 / 16, normal.y * 14 / 16, normal.z * 14 / 16)
            .offset(normal.scale(14 / 16.0));
        return List.of(new Slice(near, Vec3d.ZERO, EnumSet.of(inward)),
            new Slice(far, normal.scale(-13 / 16.0), EnumSet.of(inward.getOpposite())));
    }

    /** Four corners of the block, pushed together into the step. */
    private static List<Slice> step(IBlockState state) {
        EnumFacing facing = state.getValue(CopycatStepBlock.FACING);
        boolean upper = state.getValue(CopycatStepBlock.TOP);
        Vec3d normal = new Vec3d(facing.getDirectionVec());
        AxisAlignedBB quarter =
            Block.FULL_BLOCK_AABB.contract(-normal.x * 0.75, 0.75, -normal.z * 0.75);
        List<Slice> slices = new ArrayList<>(4);
        for (boolean top : new boolean[] { false, true }) {
            for (boolean front : new boolean[] { false, true }) {
                AxisAlignedBB box = front ? quarter.offset(normal.scale(-0.75)) : quarter;
                Vec3d move = front ? normal.scale(0.5) : Vec3d.ZERO;
                if (top != upper) {
                    move = move.add(0, upper ? 0.5 : -0.5, 0);
                }
                slices.add(new Slice(top ? box.offset(0, 0.75, 0) : box, move,
                    EnumSet.of(front ? facing : facing.getOpposite(),
                        top ? EnumFacing.DOWN : EnumFacing.UP)));
            }
        }
        return slices;
    }

    /**
     * The material's quads cut into the slices. One that no longer lies on the block's side joins
     * the unculled list, or a neighbour there would hide it.
     */
    private static List<BakedQuad> cut(IBakedModel model, IBlockState material,
                                       @Nullable EnumFacing side, long rand, List<Slice> slices) {
        List<BakedQuad> result = new ArrayList<>();
        for (EnumFacing from : SOURCES) {
            if (side != null && from != side) {
                continue;
            }
            for (BakedQuad quad : model.getQuads(material, from, rand)) {
                for (Slice slice : slices) {
                    if (slice.skipped.contains(quad.getFace())) {
                        continue;
                    }
                    BakedQuad piece = crop(quad, slice.box, slice.move);
                    if ((from != null && isFlush(piece, from) ? from : null) == side) {
                        result.add(piece);
                    }
                }
            }
        }
        return result;
    }

    /** The part of a quad inside the box, moved, with the texture staying put on it. */
    private static BakedQuad crop(BakedQuad quad, AxisAlignedBB box, Vec3d move) {
        VertexFormat format = quad.getFormat();
        int stride = format.getIntegerSize();
        int uv = format.getUvOffsetById(0) / 4;
        int[] source = quad.getVertexData();
        int[] data = source.clone();
        // The first corner and the two edges out of it, which the texture runs along.
        Vec3d origin = corner(source, 0);
        Vec3d along = corner(source, stride).subtract(origin);
        Vec3d across = corner(source, 3 * stride).subtract(origin);
        for (int at = 0; at < data.length; at += stride) {
            Vec3d from = corner(source, at);
            Vec3d clamped = new Vec3d(MathHelper.clamp(from.x, box.minX, box.maxX),
                MathHelper.clamp(from.y, box.minY, box.maxY),
                MathHelper.clamp(from.z, box.minZ, box.maxZ));
            double a = clamped.subtract(origin).dotProduct(along) / along.lengthSquared();
            double b = clamped.subtract(origin).dotProduct(across) / across.lengthSquared();
            for (int axis = 0; axis < 2; axis++) {
                float start = Float.intBitsToFloat(source[uv + axis]);
                float end = Float.intBitsToFloat(source[stride + uv + axis]);
                float side = Float.intBitsToFloat(source[3 * stride + uv + axis]);
                data[at + uv + axis] = Float.floatToRawIntBits(
                    (float) (start + a * (end - start) + b * (side - start)));
            }
            data[at] = Float.floatToRawIntBits((float) (clamped.x + move.x));
            data[at + 1] = Float.floatToRawIntBits((float) (clamped.y + move.y));
            data[at + 2] = Float.floatToRawIntBits((float) (clamped.z + move.z));
        }
        return new BakedQuad(data, quad.getTintIndex(), quad.getFace(), quad.getSprite(),
            quad.shouldApplyDiffuseLighting(), format);
    }

    private static Vec3d corner(int[] data, int at) {
        return new Vec3d(Float.intBitsToFloat(data[at]), Float.intBitsToFloat(data[at + 1]),
            Float.intBitsToFloat(data[at + 2]));
    }

    private static boolean isFlush(BakedQuad quad, EnumFacing side) {
        int[] data = quad.getVertexData();
        float edge = side.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE ? 1 : 0;
        for (int at = 0; at < data.length; at += quad.getFormat().getIntegerSize()) {
            if (Math.abs(Float.intBitsToFloat(data[at + side.getAxis().ordinal()]) - edge) > 1.0E-4F) {
                return false;
            }
        }
        return true;
    }

    /**
     * The sprite the material shows on that face, so grass keeps its green top. Its own
     * side-less quads stand in when the face has none of its own.
     */
    private static @Nullable TextureAtlasSprite spriteFor(IBakedModel model, IBlockState material,
                                                          EnumFacing face, long rand) {
        List<BakedQuad> quads = model.getQuads(material, face, rand);
        if (quads.isEmpty()) {
            quads = model.getQuads(material, null, rand);
        }
        for (BakedQuad quad : quads) {
            if (quad.getFace() == face) {
                return quad.getSprite();
            }
        }
        return quads.isEmpty() ? model.getParticleTexture() : quads.get(0).getSprite();
    }

    /**
     * Moves a quad onto another sprite, taken as a grid {@code size} tiles each way, keeping its
     * place within the tile.
     */
    public static BakedQuad swapSprite(BakedQuad quad, TextureAtlasSprite to, int tileX, int tileY,
                                       int size) {
        TextureAtlasSprite from = quad.getSprite();
        if (from == to) {
            return quad;
        }

        VertexFormat format = quad.getFormat();
        UnpackedBakedQuad.Builder builder = new UnpackedBakedQuad.Builder(format);
        VertexTransformer transformer = new VertexTransformer(builder) {

            @Override
            public void setTexture(TextureAtlasSprite texture) {
                super.setTexture(to);
            }

            @Override
            public void put(int element, float... data) {
                VertexFormatElement.EnumUsage usage = format.getElement(element).getUsage();
                if (usage == VertexFormatElement.EnumUsage.UV
                    && format.getElement(element).getIndex() == 0 && data.length >= 2) {
                    float u = to.getInterpolatedU((from.getUnInterpolatedU(data[0]) + 16 * tileX) / size);
                    float v = to.getInterpolatedV((from.getUnInterpolatedV(data[1]) + 16 * tileY) / size);
                    super.put(element, u, v, 0.0F, 1.0F);
                    return;
                }
                super.put(element, data);
            }
        };
        LightUtil.putBakedQuad(transformer, quad);
        return builder.build();
    }

    @Override
    public boolean isAmbientOcclusion() {
        return this.base.isAmbientOcclusion();
    }

    @Override
    public boolean isGui3d() {
        return this.base.isGui3d();
    }

    @Override
    public boolean isBuiltInRenderer() {
        return this.base.isBuiltInRenderer();
    }

    @Override
    public TextureAtlasSprite getParticleTexture() {
        return this.base.getParticleTexture();
    }

    @Override
    public ItemCameraTransforms getItemCameraTransforms() {
        return this.base.getItemCameraTransforms();
    }

    @Override
    public ItemOverrideList getOverrides() {
        return this.base.getOverrides();
    }

    /** A part of the material's block, where it goes, and the faces it does not bring. */
    private record Slice(AxisAlignedBB box, Vec3d move, Set<EnumFacing> skipped) {}

    /** The world as the material of a copycat sees it, with what it may not connect to left out. */
    private record Reach(IBlockAccess world, CopycatBlock copycat, IBlockState state, BlockPos from)
        implements IBlockAccess {

        @Override
        public IBlockState getBlockState(BlockPos pos) {
            return this.copycat.connectsTexturesToward(this.world, this.from, pos, this.state)
                ? this.world.getBlockState(pos) : Blocks.AIR.getDefaultState();
        }

        @Override
        public @Nullable TileEntity getTileEntity(BlockPos pos) {
            return this.world.getTileEntity(pos);
        }

        @Override
        public int getCombinedLight(BlockPos pos, int lightValue) {
            return this.world.getCombinedLight(pos, lightValue);
        }

        @Override
        public boolean isAirBlock(BlockPos pos) {
            return this.getBlockState(pos).getBlock().isAir(this.getBlockState(pos), this, pos);
        }

        @Override
        public Biome getBiome(BlockPos pos) {
            return this.world.getBiome(pos);
        }

        @Override
        public int getStrongPower(BlockPos pos, EnumFacing direction) {
            return this.world.getStrongPower(pos, direction);
        }

        @Override
        public WorldType getWorldType() {
            return this.world.getWorldType();
        }

        @Override
        public boolean isSideSolid(BlockPos pos, EnumFacing side, boolean otherwise) {
            return this.getBlockState(pos).isSideSolid(this, pos, side);
        }
    }
}
