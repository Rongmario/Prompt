/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.decoration.palettes;

import net.minecraft.world.IBlockAccess;
import zone.rong.prompt.backport.block.Surroundings;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * A slab of one of Create's stones.
 *
 * <p>1.12.2 slabs come in pairs, a half block and a hidden double block that the half turns into
 * when a second one is placed on it, and {@link BlockSlab} insists on a variant property even when
 * there is only one variant. {@link Variant} is that single value.
 */
public abstract class PaletteSlabBlock extends BlockSlab {

    public enum Variant implements IStringSerializable {

        DEFAULT;

        @Override
        public String getName() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }

    public static final PropertyEnum<Variant> VARIANT =
        PropertyEnum.create("variant", Variant.class);

    private final BlockProperties properties;

    protected PaletteSlabBlock(BlockProperties properties) {
        super(properties.material(), properties.mapColorValue());
        this.properties = properties;
        this.setDefaultState(this.blockState.getBaseState().withProperty(VARIANT, Variant.DEFAULT));
        this.useNeighborBrightness = !this.isDouble();
        this.setSoundType(properties.soundValue());
        properties.applyTo(this);
    }

    public BlockProperties getProperties() {
        return this.properties;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return this.isDouble()
            ? Surroundings.container(this, VARIANT)
            : Surroundings.container(this, HALF, VARIANT);
    }

    @Override
    public IBlockState getExtendedState(IBlockState state, IBlockAccess world, BlockPos pos) {
        return Surroundings.fill(state, world, pos);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        IBlockState state = this.getDefaultState();
        return this.isDouble() ? state
            : state.withProperty(HALF, (meta & 8) == 0 ? EnumBlockHalf.BOTTOM : EnumBlockHalf.TOP);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return !this.isDouble() && state.getValue(HALF) == EnumBlockHalf.TOP ? 8 : 0;
    }

    @Override
    public String getTranslationKey(int meta) {
        return this.getTranslationKey();
    }

    @Override
    public IProperty<?> getVariantProperty() {
        return VARIANT;
    }

    @Override
    public Comparable<?> getTypeForItem(ItemStack stack) {
        return Variant.DEFAULT;
    }

    public static class Half extends PaletteSlabBlock {

        public Half(BlockProperties properties) {
            super(properties);
        }

        @Override
        public boolean isDouble() {
            return false;
        }
    }

    /**
     * The block a pair of slabs becomes. It has no item, and breaking it gives two halves.
     */
    public static class Double extends PaletteSlabBlock {

        private final Block half;

        public Double(BlockProperties properties, Block half) {
            super(properties);
            this.half = half;
        }

        @Override
        public boolean isDouble() {
            return true;
        }

        @Override
        public Item getItemDropped(IBlockState state, java.util.Random random, int fortune) {
            return Item.getItemFromBlock(this.half);
        }

        @Override
        public int quantityDropped(java.util.Random random) {
            return 2;
        }

        @Override
        public ItemStack getItem(World world, BlockPos pos, IBlockState state) {
            return new ItemStack(this.half);
        }

        @Nullable
        public Block getHalf() {
            return this.half;
        }
    }
}
