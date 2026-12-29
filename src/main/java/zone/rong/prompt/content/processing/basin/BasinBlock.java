/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.processing.basin;

import net.minecraft.util.SoundCategory;
import net.minecraft.init.SoundEvents;
import net.minecraftforge.items.ItemHandlerHelper;
import java.util.List;

import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.shape.BooleanOp;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;
import zone.rong.prompt.content.fluids.bucket.FluidBucketItem;

/**
 * An open container for the items and fluids a machine above works on.
 *
 * <p>The facing is the side its spout pours towards, or down when it has none and keeps results.
 */
public class BasinBlock extends BaseBlock implements IWrenchable {

    public static final PropertyDirection FACING =
        PropertyDirection.create("facing", side -> side != EnumFacing.UP);

    /** Walls and a floor, hollow from two pixels up. */
    private static final VoxelShape SHAPE = Shapes.join(Shapes.block(),
        Shapes.boxPixels(2, 2, 2, 14, 16, 14), BooleanOp.ONLY_FIRST);

    public BasinBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.DOWN));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getIndex();
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        EnumFacing side = EnumFacing.byIndex(meta);
        return this.getDefaultState().withProperty(FACING, side == EnumFacing.UP ? EnumFacing.DOWN : side);
    }

    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos, EnumFacing face,
                                       EntityPlayer player) {
        if (!world.isRemote && world.getTileEntity(pos) instanceof BasinBlockEntity basin) {
            basin.onWrenched(face);
        }
        return EnumActionResult.SUCCESS;
    }

    public static boolean isBasin(IBlockAccess world, BlockPos pos) {
        return world.getTileEntity(pos) instanceof BasinBlockEntity;
    }

    /**
     * A bucket fills or empties the tanks. An empty hand takes the results, then the ingredients.
     */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (!(world.getTileEntity(pos) instanceof BasinBlockEntity basin)) {
            return false;
        }

        ItemStack held = player.getHeldItem(hand);
        if (!held.isEmpty()) {
            IFluidHandler tanks = FluidUtil.getFluidHandler(world, pos, facing);
            if (tanks != null && FluidBucketItem.interact(player, hand, tanks)) {
                return true;
            }
            return false;
        }

        if (world.isRemote) {
            return true;
        }

        boolean empty = emptyInto(player, basin.getOutputInventory());
        if (empty) {
            empty = emptyInto(player, basin.getInputInventory());
        }
        if (!empty) {
            world.playSound(null, pos, SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, 0.2F,
                1 + world.rand.nextFloat());
        }
        basin.notifyChangeOfContents();
        basin.sendData();
        return true;
    }

    private static boolean emptyInto(EntityPlayer player, IItemHandlerModifiable inventory) {
        boolean wasEmpty = true;
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            wasEmpty = false;
            if (!player.inventory.addItemStackToInventory(stack)) {
                player.dropItem(stack, false);
            }
            inventory.setStackInSlot(slot, ItemStack.EMPTY);
        }
        return wasEmpty;
    }

    /**
     * An item landing in the basin goes into the input.
     */
    @Override
    public void onEntityCollision(World world, BlockPos pos, IBlockState state, Entity entity) {
        if (world.isRemote || !(entity instanceof EntityItem itemEntity) || !entity.isEntityAlive()) {
            return;
        }
        if (!(world.getTileEntity(pos) instanceof BasinBlockEntity basin)) {
            return;
        }

        ItemStack remainder = itemEntity.getItem();
        for (int slot = 0; slot < basin.getInputInventory().getSlots() && !remainder.isEmpty(); slot++) {
            remainder = basin.getInputInventory().insertItem(slot, remainder, false);
        }

        if (remainder.isEmpty()) {
            itemEntity.setDead();
        } else {
            itemEntity.setItem(remainder);
        }
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (blockEntity instanceof BasinBlockEntity basin) {
            basin.dropContents();
        }
        super.breakBlock(world, pos, state);
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB area,
                                      List<AxisAlignedBB> boxes, Entity entity, boolean isActualState) {
        SHAPE.addBoxesTo(pos, area, boxes);
    }

    @Override
    public RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos, Vec3d start,
                                            Vec3d end) {
        return Shapes.block().clip(start, end, pos);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE.bounds();
    }

    @Override
    public boolean hasComparatorInputOverride(IBlockState state) {
        return true;
    }

    @Override
    public int getComparatorInputOverride(IBlockState state, World world, BlockPos pos) {
        return world.getTileEntity(pos) instanceof BasinBlockEntity basin
            ? ItemHandlerHelper.calcRedstoneFromInventory(basin.getInputInventory()) : 0;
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

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new BasinBlockEntity();
    }
}
