/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.schematics.cannon;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.infrastructure.gui.PromptGuiHandler;

/** Builds a schematic by firing its blocks into place. */
public class SchematicannonBlock extends BaseBlock {

    private static final AxisAlignedBB SHAPE =
        new AxisAlignedBB(1 / 32.0D, 0, 1 / 32.0D, 31 / 32.0D, 11 / 16.0D, 31 / 32.0D);

    public SchematicannonBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new SchematicannonBlockEntity();
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (!world.isRemote) {
            player.openGui(Prompt.INSTANCE, PromptGuiHandler.SCHEMATICANNON, world,
                pos.getX(), pos.getY(), pos.getZ());
        }
        return true;
    }

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase placer,
                                ItemStack stack) {
        if (world.getTileEntity(pos) instanceof SchematicannonBlockEntity cannon) {
            cannon.placedBy(placer, stack);
        }
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from) {
        if (world.getTileEntity(pos) instanceof SchematicannonBlockEntity cannon) {
            cannon.neighbourCheckCooldown = 0;
        }
    }

    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state,
                         int fortune) {
        ItemStack stack = new ItemStack(this);
        if (world.getTileEntity(pos) instanceof SchematicannonBlockEntity cannon) {
            cannon.writeOptions(stack);
        }
        drops.add(stack);
    }

    /** The options are read off the block entity, so a harvested block goes only after dropping. */
    @Override
    public boolean removedByPlayer(IBlockState state, World world, BlockPos pos, EntityPlayer player,
                                   boolean willHarvest) {
        return willHarvest || super.removedByPlayer(state, world, pos, player, false);
    }

    @Override
    public void harvestBlock(World world, EntityPlayer player, BlockPos pos, IBlockState state,
                             @Nullable TileEntity blockEntity, ItemStack tool) {
        super.harvestBlock(world, player, pos, state, blockEntity, tool);
        world.setBlockToAir(pos);
    }
}
