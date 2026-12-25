/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.processing.burner;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.client.SoulFlameParticle;

/**
 * An empty burner with a plain fire in it. It holds no blaze, takes no fuel and heats nothing. Soul
 * sand turns the fire blue, and a shovel or a splash of water puts it out.
 */
public class LitBlazeBurnerBlock extends BaseBlock {

    public static final PropertyEnum<FlameType> FLAME_TYPE =
        PropertyEnum.create("flame_type", FlameType.class);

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
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return AllBlocks.BLAZE_BURNER.getDefaultState().getBoundingBox(world, pos);
    }

    @Override
    public int getLightValue(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.getValue(FLAME_TYPE) == FlameType.SOUL ? 9 : 12;
    }

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return AllItems.EMPTY_BLAZE_BURNER.get();
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world,
                                  BlockPos pos, EntityPlayer player) {
        return AllItems.EMPTY_BLAZE_BURNER.asStack();
    }

    @Override
    public boolean hasComparatorInputOverride(IBlockState state) {
        return true;
    }

    @Override
    public int getComparatorInputOverride(IBlockState state, World world, BlockPos pos) {
        return state.getValue(FLAME_TYPE) == FlameType.REGULAR ? 1 : 2;
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        ItemStack held = player.getHeldItem(hand);
        if (held.getItem().getToolClasses(held).contains("shovel")) {
            world.playSound(player, pos, SoundEvents.ENTITY_GENERIC_EXTINGUISH_FIRE,
                SoundCategory.BLOCKS, 0.5F, 2.0F);
            if (!world.isRemote) {
                held.damageItem(1, player);
                world.setBlockState(pos, AllBlocks.BLAZE_BURNER.getDefaultState());
            }
            return true;
        }

        if (state.getValue(FLAME_TYPE) == FlameType.REGULAR
            && Block.getBlockFromItem(held.getItem()) == Blocks.SOUL_SAND) {
            world.playSound(player, pos, SoundType.SAND.getPlaceSound(), SoundCategory.BLOCKS,
                1.0F, world.rand.nextFloat() * 0.4F + 0.8F);
            if (!world.isRemote) {
                world.setBlockState(pos, state.withProperty(FLAME_TYPE, FlameType.SOUL));
            }
            return true;
        }
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random random) {
        double x = pos.getX() + 0.5D;
        double z = pos.getZ() + 0.5D;
        world.spawnParticle(EnumParticleTypes.SMOKE_LARGE, true, x + spread(random, 3),
            pos.getY() + random.nextDouble() + random.nextDouble(), z + spread(random, 3),
            0, 0.07D, 0);
        if (random.nextInt(10) == 0) {
            world.playSound(x, pos.getY() + 0.5D, z, SoundEvents.BLOCK_FIRE_AMBIENT,
                SoundCategory.BLOCKS, 0.25F + random.nextFloat() * 0.25F,
                random.nextFloat() * 0.7F + 0.6F, false);
        }
        if (state.getValue(FLAME_TYPE) == FlameType.SOUL) {
            if (random.nextInt(8) == 0) {
                SoulFlameParticle.spawn(world, x + spread(random, 4),
                    pos.getY() + 0.3D + random.nextDouble() / 2, z + spread(random, 4),
                    0, random.nextDouble() * 0.04D + 0.04D, 0);
            }
        } else if (random.nextInt(5) == 0) {
            world.spawnParticle(EnumParticleTypes.LAVA, x, pos.getY() + 0.5D, z, 0, 0, 0);
        }
    }

    private static double spread(Random random, int divisor) {
        return (random.nextDouble() * 2 - 1) / divisor;
    }
}
