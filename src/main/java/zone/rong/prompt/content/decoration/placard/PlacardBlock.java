/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.decoration.placard;

import java.util.Map;
import org.apache.commons.lang3.ArrayUtils;

import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.content.logistics.filter.FilterItem;
import zone.rong.prompt.content.logistics.filter.FilterItemStack;
import zone.rong.prompt.content.redstone.analogLever.AnalogLeverBlock;

/**
 * A placard. It holds one item as a lock, and pulses when that item or one its filter lets through
 * is used on it.
 *
 * <p>The way it hangs fills the metadata, so whether it is powered comes from the block entity.
 */
public class PlacardBlock extends BaseBlock implements IWrenchable {

    public static final PropertyEnum<AnalogLeverBlock.Face> FACE = AnalogLeverBlock.FACE;

    public static final PropertyDirection FACING = AnalogLeverBlock.FACING;

    /** In metadata order. Walls come first because older saves only have those. */
    private static final AnalogLeverBlock.Face[] FACES = {
        AnalogLeverBlock.Face.WALL, AnalogLeverBlock.Face.FLOOR, AnalogLeverBlock.Face.CEILING
    };

    private static final Map<EnumFacing, VoxelShape> SHAPES =
        Shapes.forDirectional(Shapes.boxPixels(2, 0, 2, 14, 3, 14));

    public PlacardBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACE, AnalogLeverBlock.Face.WALL)
            .withProperty(FACING, EnumFacing.NORTH));
    }

    /** Which way the placard looks, away from the block it hangs on. */
    public static EnumFacing getConnectedDirection(IBlockState state) {
        return AnalogLeverBlock.getConnectedDirection(state);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACE, FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3))
            .withProperty(FACE, FACES[(meta >> 2) % 3]);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex()
            | ArrayUtils.indexOf(FACES, state.getValue(FACE)) << 2;
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new PlacardBlockEntity();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        EnumFacing looking = placer == null ? EnumFacing.NORTH : placer.getHorizontalFacing();
        return switch (facing) {
            case UP -> this.getDefaultState().withProperty(FACE, AnalogLeverBlock.Face.FLOOR)
                .withProperty(FACING, looking.getOpposite());
            case DOWN -> this.getDefaultState().withProperty(FACE, AnalogLeverBlock.Face.CEILING)
                .withProperty(FACING, looking);
            default -> this.getDefaultState().withProperty(FACING, facing);
        };
    }

    /** Anything with a collision box can hold a placard. */
    private static boolean canSurvive(World world, BlockPos pos, EnumFacing connected) {
        BlockPos support = pos.offset(connected.getOpposite());
        return world.getBlockState(support).getCollisionBoundingBox(world, support) != NULL_AABB;
    }

    @Override
    public boolean canPlaceBlockOnSide(World world, BlockPos pos, EnumFacing side) {
        return super.canPlaceBlockOnSide(world, pos, side) && canSurvive(world, pos, side);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        super.neighborChanged(state, world, pos, block, fromPos);
        if (!world.isRemote && !canSurvive(world, pos, getConnectedDirection(state))) {
            world.destroyBlock(pos, true);
        }
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPES.get(getConnectedDirection(state)).bounds();
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    /** An empty placard takes the held item, a full one compares it with its own. */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        if (player.isSneaking()) {
            return false;
        }
        if (world.isRemote || !(world.getTileEntity(pos) instanceof PlacardBlockEntity placard)) {
            return true;
        }
        ItemStack inHand = player.getHeldItem(hand);
        ItemStack inBlock = placard.getHeldItem();
        if (inHand.isEmpty()) {
            return true;
        }

        if (!inBlock.isEmpty()) {
            if (placard.isPowered()) {
                return true;
            }
            boolean matches = FilterItem.isFilter(inBlock)
                ? FilterItemStack.of(inBlock).test(inHand)
                : ItemHandlerHelper.canItemStacksStack(inHand, inBlock);
            if (matches) {
                world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BELL, SoundCategory.PLAYERS, 0.5F,
                    0.8F);
                placard.pulse();
            } else {
                world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BASS, SoundCategory.PLAYERS, 1.0F,
                    0.5F);
            }
            return true;
        }

        if (player.capabilities.allowEdit) {
            world.playSound(null, pos, SoundEvents.ENTITY_ITEMFRAME_ADD_ITEM, SoundCategory.BLOCKS,
                1.0F, 1.0F);
            placard.setHeldItem(ItemHandlerHelper.copyStackWithSize(inHand, 1));
            if (!player.capabilities.isCreativeMode) {
                inHand.shrink(1);
            }
        }
        return true;
    }

    /** A punch takes the item out. */
    @Override
    public void onBlockClicked(World world, BlockPos pos, EntityPlayer player) {
        if (world.isRemote || !(world.getTileEntity(pos) instanceof PlacardBlockEntity placard)
            || placard.getHeldItem().isEmpty()) {
            return;
        }
        ItemHandlerHelper.giveItemToPlayer(player, placard.getHeldItem());
        world.playSound(null, pos, SoundEvents.ENTITY_ITEMFRAME_REMOVE_ITEM, SoundCategory.BLOCKS,
            1.0F, 1.0F);
        placard.setHeldItem(ItemStack.EMPTY);
    }

    @Override
    public boolean canProvidePower(IBlockState state) {
        return true;
    }

    @Override
    public int getWeakPower(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        return world.getTileEntity(pos) instanceof PlacardBlockEntity placard && placard.isPowered()
            ? 15 : 0;
    }

    @Override
    public int getStrongPower(IBlockState state, IBlockAccess world, BlockPos pos,
                              EnumFacing side) {
        return getConnectedDirection(state) == side
            ? this.getWeakPower(state, world, pos, side) : 0;
    }

    static void updateNeighbours(IBlockState state, World world, BlockPos pos) {
        world.notifyNeighborsOfStateChange(pos, state.getBlock(), true);
        world.notifyNeighborsOfStateChange(pos.offset(getConnectedDirection(state).getOpposite()),
            state.getBlock(), false);
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        PlacardBlockEntity placard =
            world.getTileEntity(pos) instanceof PlacardBlockEntity found ? found : null;
        super.breakBlock(world, pos, state);
        if (placard == null) {
            return;
        }
        InventoryHelper.spawnItemStack(world, pos.getX() + 0.5, pos.getY() + 0.5,
            pos.getZ() + 0.5, placard.getHeldItem());
        if (placard.isPowered()) {
            updateNeighbours(state, world, pos);
        }
    }
}
