/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.decoration.copycat;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.property.ExtendedBlockState;
import net.minecraftforge.common.property.IExtendedBlockState;
import net.minecraftforge.common.property.IUnlistedProperty;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * What every copycat shares: a block it wears, taken from whatever you click it with.
 *
 * <p>The material is held by the block entity and handed to the model through an unlisted
 * property, which is how a 1.12.2 block feeds the baker something that is not in its state.
 */
public abstract class CopycatBlock extends BaseBlock {

    public static final IUnlistedProperty<IBlockState> MATERIAL = new MaterialProperty();

    protected CopycatBlock(BlockProperties properties) {
        super(properties);
    }

    /** The copycat's own properties, with the material slot added. */
    protected BlockStateContainer extendedState(IProperty<?>... listed) {
        return new ExtendedBlockState(this, listed, new IUnlistedProperty<?>[] { MATERIAL });
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new CopycatBlockEntity();
    }

    @Override
    public IBlockState getExtendedState(IBlockState state, IBlockAccess world, BlockPos pos) {
        if (!(state instanceof IExtendedBlockState)) {
            return state;
        }
        TileEntity entity = world.getTileEntity(pos);
        IBlockState material = entity instanceof CopycatBlockEntity copycat
            && copycat.hasMaterial() ? copycat.getMaterial() : null;
        return ((IExtendedBlockState) state).withProperty(MATERIAL, material);
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        ItemStack held = player.getHeldItem(hand);
        IBlockState material = materialOf(held);
        if (material == null) {
            return false;
        }

        TileEntity entity = world.getTileEntity(pos);
        if (!(entity instanceof CopycatBlockEntity copycat)) {
            return false;
        }
        if (copycat.getMaterial() == material) {
            return false;
        }

        if (!world.isRemote) {
            IBlockState previous = copycat.getMaterial();
            copycat.setMaterial(material);
            if (!player.capabilities.isCreativeMode) {
                held.shrink(1);
                giveBack(world, pos, player, previous);
            }
        }
        return true;
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity entity = world.getTileEntity(pos);
        if (entity instanceof CopycatBlockEntity copycat && copycat.hasMaterial()) {
            spawnAsEntity(world, pos, stackOf(copycat.getMaterial()));
        }
        super.breakBlock(world, pos, state);
    }

    /**
     * A material has to be a plain cube: anything with a block entity of its own, or a shape that
     * is not a full block, would leave holes once its quads are cut down to the copycat's slice.
     */
    public static @Nullable IBlockState materialOf(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemBlock)) {
            return null;
        }
        Block block = ((ItemBlock) stack.getItem()).getBlock();
        if (block instanceof CopycatBlock) {
            return null;
        }
        IBlockState state = block.getStateFromMeta(stack.getMetadata());
        return block.isFullCube(state) && !block.hasTileEntity(state) ? state : null;
    }

    private static ItemStack stackOf(IBlockState state) {
        Block block = state.getBlock();
        return new ItemStack(block, 1, block.damageDropped(state));
    }

    private static void giveBack(World world, BlockPos pos, EntityPlayer player,
                                 IBlockState previous) {
        if (previous.getBlock() == Blocks.AIR) {
            return;
        }
        ItemStack stack = stackOf(previous);
        if (!player.addItemStackToInventory(stack)) {
            spawnAsEntity(world, pos, stack);
        }
    }

    /** Carries the worn block to the baker, which is the only thing that reads it. */
    private static final class MaterialProperty implements IUnlistedProperty<IBlockState> {

        @Override
        public String getName() {
            return "material";
        }

        @Override
        public boolean isValid(IBlockState value) {
            return true;
        }

        @Override
        public Class<IBlockState> getType() {
            return IBlockState.class;
        }

        @Override
        public String valueToString(IBlockState value) {
            return String.valueOf(Block.getStateId(value));
        }
    }
}
