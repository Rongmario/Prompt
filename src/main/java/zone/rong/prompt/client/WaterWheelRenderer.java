/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemBlock;
import net.minecraft.init.Blocks;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.BakedQuadRetextured;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.Minecraft;
import java.util.Map;
import java.util.List;
import java.util.HashMap;
import java.util.ArrayList;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import net.minecraft.block.state.IBlockState;
import zone.rong.prompt.backport.render.PartialModel;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.waterwheel.LargeWaterWheelBlock;
import zone.rong.prompt.content.kinetics.waterwheel.WaterWheelBlockEntity;

/**
 * Draws a turning wheel, small or large. The small wheel's housing is an ordinary block model the
 * chunk renderer handles, so only the wheel itself comes from here; the large wheel has no chunk
 * geometry at all.
 *
 * <p>The wheel is modelled in oak. Its oak textures are swapped for those of the planks it was
 * given and of the log those planks are sawn from.
 */
@SideOnly(Side.CLIENT)
public final class WaterWheelRenderer extends BlockEntityRenderer<WaterWheelBlockEntity> {

    /** Keyed by the baked oak wheel, so a resource reload starts over. */
    private static final Map<IBakedModel, Map<IBlockState, IBakedModel>> RETEXTURED = new HashMap<>();

    @Override
    public void render(WaterWheelBlockEntity blockEntity, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        IBlockState state = blockEntity.getBlockState();
        PartialModel model;
        EnumFacing.Axis axis;
        if (state.getBlock() instanceof LargeWaterWheelBlock) {
            axis = state.getValue(LargeWaterWheelBlock.AXIS);
            model = state.getValue(LargeWaterWheelBlock.EXTENSION)
                ? AllPartialModels.LARGE_WATER_WHEEL_EXTENSION : AllPartialModels.LARGE_WATER_WHEEL;
        } else {
            axis = state.getValue(DirectionalKineticBlock.FACING).getAxis();
            model = AllPartialModels.WATER_WHEEL;
        }
        float angle = KineticBlockEntityRenderer.angle(blockEntity, partialTick, blockEntity.getSpeed());

        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        // The wheel is modelled standing on the Y axis, so it is first laid onto the block's own.
        pose.mulPose(faceVertical(axis).rotateY(radians(angle)));
        pose.translate(-0.5F, -0.5F, -0.5F);

        ModelBuffer.emit(RETEXTURED.computeIfAbsent(model.get(), oak -> new HashMap<>())
                .computeIfAbsent(blockEntity.material, planks -> retexture(model.get(), planks)), pose,
            buffer.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), packedLight, packedOverlay);

        pose.popPose();
    }

    private static IBakedModel retexture(IBakedModel oak, IBlockState planks) {
        IBlockState log = logOf(planks);
        Map<String, TextureAtlasSprite> swaps = Map.of(
            "minecraft:block/oak_planks", sprite(planks, EnumFacing.UP),
            "minecraft:block/oak_log", sprite(log, EnumFacing.NORTH),
            "minecraft:block/oak_log_top", sprite(log, EnumFacing.UP));
        List<BakedQuad> quads = new ArrayList<>(oak.getQuads(null, null, 0L));
        for (EnumFacing side : EnumFacing.values()) {
            quads.addAll(oak.getQuads(null, side, 0L));
        }
        quads.replaceAll(quad -> {
            TextureAtlasSprite swap = swaps.get(quad.getSprite().getIconName());
            return swap == null ? quad : new BakedQuadRetextured(quad, swap);
        });
        return new BakedModelWrapper<>(oak) {
            @Override
            public List<BakedQuad> getQuads(IBlockState state, EnumFacing side, long rand) {
                return side == null ? quads : List.of();
            }
        };
    }

    /** The log that a recipe saws into these planks, or oak where none does. */
    private static IBlockState logOf(IBlockState planks) {
        ItemStack wanted = new ItemStack(planks.getBlock(), 1, planks.getBlock().damageDropped(planks));
        for (IRecipe recipe : CraftingManager.REGISTRY) {
            List<Ingredient> ingredients = recipe.getIngredients().stream()
                .filter(ingredient -> ingredient != Ingredient.EMPTY)
                .toList();
            if (ingredients.size() != 1 || !ItemStack.areItemsEqual(recipe.getRecipeOutput(), wanted)) {
                continue;
            }
            for (ItemStack stack : ingredients.getFirst().getMatchingStacks()) {
                if (stack.getItem() instanceof ItemBlock item) {
                    int meta = stack.getMetadata() == OreDictionary.WILDCARD_VALUE ? 0 : stack.getMetadata();
                    return item.getBlock().getStateFromMeta(item.getMetadata(meta));
                }
            }
        }
        return Blocks.LOG.getDefaultState();
    }

    private static TextureAtlasSprite sprite(IBlockState state, EnumFacing side) {
        IBakedModel model = Minecraft.getMinecraft().getBlockRendererDispatcher().getModelForState(state);
        List<BakedQuad> quads = model.getQuads(state, side, 0L);
        return quads.isEmpty() ? model.getParticleTexture() : quads.getFirst().getSprite();
    }

    private static Quaternionf faceVertical(EnumFacing.Axis axis) {
        return switch (axis) {
            case X -> new Quaternionf().rotateZ(radians(90));
            case Y -> new Quaternionf();
            case Z -> new Quaternionf().rotateX(radians(90));
        };
    }

    private static float radians(float degrees) {
        return (float) Math.toRadians(degrees);
    }

    @Override
    public boolean shouldRenderOffScreen(WaterWheelBlockEntity blockEntity) {
        return true;
    }
}
