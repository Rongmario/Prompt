/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.clipboard;

import javax.annotation.Nullable;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * A clipboard on a floor, wall or ceiling. What is written on it lives in the block entity, and
 * goes back into the item when the board is taken down.
 */
public class ClipboardBlock extends BaseBlock {

    public static final PropertyEnum<Face> FACE = PropertyEnum.create("face", Face.class);

    public static final PropertyDirection FACING = BlockHorizontal.FACING;

    public static final PropertyBool WRITTEN = PropertyBool.create("written");

    private static final AxisAlignedBB FLOOR_SHAPE =
        new AxisAlignedBB(0.125D, 0.0D, 0.125D, 0.875D, 0.0625D, 0.875D);

    private static final AxisAlignedBB CEILING_SHAPE =
        new AxisAlignedBB(0.125D, 0.9375D, 0.125D, 0.875D, 1.0D, 0.875D);

    public ClipboardBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACE, Face.WALL)
            .withProperty(FACING, EnumFacing.NORTH)
            .withProperty(WRITTEN, false));
    }

    /** The block the board hangs on. */
    public static EnumFacing attachedTo(IBlockState state) {
        return switch (state.getValue(FACE)) {
            case FLOOR -> EnumFacing.DOWN;
            case CEILING -> EnumFacing.UP;
            case WALL -> state.getValue(FACING).getOpposite();
        };
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACE, FACING, WRITTEN);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3))
            .withProperty(FACE, Face.values()[(meta >> 2) & 3]);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex()
            | state.getValue(FACE).ordinal() << 2;
    }

    /**
     * Facing and face already fill the four bits of metadata, so whether anything is written comes
     * from the block entity at render time.
     */
    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        return world.getTileEntity(pos) instanceof ClipboardBlockEntity clipboard
            ? state.withProperty(WRITTEN,
                ClipboardEntry.isWritten(clipboard.toItem(new ItemStack(AllBlocks.CLIPBOARD.get()))))
            : state;
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        Face face = switch (facing) {
            case UP -> Face.FLOOR;
            case DOWN -> Face.CEILING;
            default -> Face.WALL;
        };
        EnumFacing horizontal =
            face == Face.WALL ? facing : placer.getHorizontalFacing().getOpposite();
        return this.getDefaultState()
            .withProperty(FACE, face)
            .withProperty(FACING, horizontal)
            .withProperty(WRITTEN, false);
    }

    @Override
    public boolean canPlaceBlockOnSide(World world, BlockPos pos, EnumFacing side) {
        return super.canPlaceBlockOnSide(world, pos, side)
            && holds(world, pos.offset(side.getOpposite()));
    }

    /** Anything that a placed block would not replace can hold a board. */
    private static boolean holds(World world, BlockPos support) {
        return !world.getBlockState(support).getBlock().isReplaceable(world, support);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos,
                                net.minecraft.block.Block block, BlockPos from) {
        if (!world.isRemote && !holds(world, pos.offset(attachedTo(state)))) {
            world.destroyBlock(pos, true);
        }
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return switch (state.getValue(FACE)) {
            case FLOOR -> FLOOR_SHAPE;
            case CEILING -> CEILING_SHAPE;
            case WALL -> wallShape(state.getValue(FACING));
        };
    }

    private static AxisAlignedBB wallShape(EnumFacing facing) {
        double thickness = 0.0625D;
        return switch (facing) {
            case NORTH -> new AxisAlignedBB(0.125D, 0.125D, 1.0D - thickness, 0.875D, 0.875D, 1.0D);
            case SOUTH -> new AxisAlignedBB(0.125D, 0.125D, 0.0D, 0.875D, 0.875D, thickness);
            case WEST -> new AxisAlignedBB(1.0D - thickness, 0.125D, 0.125D, 1.0D, 0.875D, 0.875D);
            default -> new AxisAlignedBB(0.0D, 0.125D, 0.125D, thickness, 0.875D, 0.875D);
        };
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
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new ClipboardBlockEntity();
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        if (player.isSneaking()) {
            if (!world.isRemote) {
                this.breakAndCollect(world, pos, state, player);
            }
            return true;
        }
        if (world.isRemote) {
            ClipboardScreens.open(player, pos);
        }
        return true;
    }

    @Override
    public void onBlockClicked(World world, BlockPos pos, EntityPlayer player) {
        if (!world.isRemote) {
            this.breakAndCollect(world, pos, world.getBlockState(pos), player);
        }
    }

    /** Hands the board to the player, in the selected slot when that is free. */
    private void breakAndCollect(World world, BlockPos pos, IBlockState state, EntityPlayer player) {
        if (player instanceof FakePlayer) {
            return;
        }
        ItemStack stack = asItem(world, pos);
        world.destroyBlock(pos, false);
        if (world.getBlockState(pos) != state) {
            ItemHandlerHelper.giveItemToPlayer(player, stack, player.inventory.currentItem);
        }
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, net.minecraft.util.math.RayTraceResult target,
                                  World world, BlockPos pos, EntityPlayer player) {
        return asItem(world, pos);
    }

    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos,
                         IBlockState state, int fortune) {
        drops.add(asItem(world, pos));
    }

    /** The drop is read off the block entity, so a harvested board goes only after dropping. */
    @Override
    public boolean removedByPlayer(IBlockState state, World world, BlockPos pos,
                                   EntityPlayer player, boolean willHarvest) {
        return willHarvest || super.removedByPlayer(state, world, pos, player, false);
    }

    @Override
    public void harvestBlock(World world, EntityPlayer player, BlockPos pos, IBlockState state,
                             @Nullable TileEntity blockEntity, ItemStack tool) {
        super.harvestBlock(world, player, pos, state, blockEntity, tool);
        world.setBlockToAir(pos);
    }

    private static ItemStack asItem(IBlockAccess world, BlockPos pos) {
        ItemStack stack = new ItemStack(AllBlocks.CLIPBOARD.get());
        return world.getTileEntity(pos) instanceof ClipboardBlockEntity clipboard
            ? clipboard.toItem(stack) : stack;
    }

    public enum Face implements IStringSerializable {

        FLOOR, WALL, CEILING;

        @Override
        public String getName() {
            return this.name().toLowerCase(java.util.Locale.ROOT);
        }
    }
}
