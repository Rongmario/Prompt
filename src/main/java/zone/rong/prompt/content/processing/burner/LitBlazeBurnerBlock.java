/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.processing.burner;

import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * A blaze burner that comes already lit. Placing it leaves an ordinary burner behind, already
 * burning.
 */
public class LitBlazeBurnerBlock extends BaseBlock {

    public static final PropertyEnum<FlameType> FLAME_TYPE =
        PropertyEnum.create("flame_type", FlameType.class);

    /** Create's two flames. Prompt draws neither, so this only keeps the states apart. */
    public enum FlameType implements IStringSerializable {
        REGULAR, SOUL;

        @Override
        public String getName() {
            return this.name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public LitBlazeBurnerBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FLAME_TYPE, FlameType.REGULAR));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FLAME_TYPE);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FLAME_TYPE, FlameType.values()[meta & 1]);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FLAME_TYPE).ordinal();
    }

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state,
                                EntityLivingBase placer, ItemStack stack) {
        if (world.isRemote) {
            return;
        }
        world.setBlockState(pos, AllBlocks.BLAZE_BURNER.get().getDefaultState()
            .withProperty(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.SMOULDERING), 3);
    }
}
