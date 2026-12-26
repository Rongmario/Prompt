/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.factoryBoard;

import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.content.logistics.packagerLink.LogisticallyLinkedBlockItem;
import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;

/**
 * The factory gauge. It sits flat on a surface, and restocks when that surface is a packager.
 */
public class FactoryPanelBlock extends BaseBlock implements IWrenchable {

    public static final PropertyDirection FACING = PropertyDirection.create("facing");

    public static final PropertyBool POWERED = PropertyBool.create("powered");

    private static final AxisAlignedBB[] SHAPES = new AxisAlignedBB[6];

    static {
        double thickness = 2 / 16.0D;
        SHAPES[EnumFacing.DOWN.getIndex()] = new AxisAlignedBB(0, 0, 0, 1, thickness, 1);
        SHAPES[EnumFacing.UP.getIndex()] = new AxisAlignedBB(0, 1 - thickness, 0, 1, 1, 1);
        SHAPES[EnumFacing.NORTH.getIndex()] = new AxisAlignedBB(0, 0, 0, 1, 1, thickness);
        SHAPES[EnumFacing.SOUTH.getIndex()] = new AxisAlignedBB(0, 0, 1 - thickness, 1, 1, 1);
        SHAPES[EnumFacing.WEST.getIndex()] = new AxisAlignedBB(0, 0, 0, thickness, 1, 1);
        SHAPES[EnumFacing.EAST.getIndex()] = new AxisAlignedBB(1 - thickness, 0, 0, 1, 1, 1);
    }

    public FactoryPanelBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACING, EnumFacing.NORTH)
            .withProperty(POWERED, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, POWERED);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, EnumFacing.byIndex(meta & 7))
            .withProperty(POWERED, (meta & 8) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getIndex() | (state.getValue(POWERED) ? 8 : 0);
    }

    /** One box around whichever panels the gauge has. */
    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        EnumFacing back = state.getValue(FACING);
        AxisAlignedBB bounds = null;
        if (world.getTileEntity(pos) instanceof FactoryPanelBlockEntity gauge) {
            for (PanelSlot slot : PanelSlot.values()) {
                if (!gauge.getPanel(slot).active) {
                    continue;
                }
                Vec3d centre = slot.centre(back.getOpposite(), 1 / 16.0);
                double wide = 3 / 16.0;
                double thin = 1 / 16.0;
                double x = back.getAxis() == EnumFacing.Axis.X ? thin : wide;
                double y = back.getAxis() == EnumFacing.Axis.Y ? thin : wide;
                double z = back.getAxis() == EnumFacing.Axis.Z ? thin : wide;
                AxisAlignedBB panel = new AxisAlignedBB(centre.x - x, centre.y - y, centre.z - z,
                    centre.x + x, centre.y + y, centre.z + z);
                bounds = bounds == null ? panel : bounds.union(panel);
            }
        }
        return bounds == null ? SHAPES[back.getIndex()] : bounds;
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world,
                                                 BlockPos pos) {
        return NULL_AABB;
    }

    /** The panels are drawn by the block entity renderer. */
    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.INVISIBLE;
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
        return new FactoryPanelBlockEntity();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        return this.getDefaultState().withProperty(FACING, facing.getOpposite());
    }

    /** A powered panel stops ordering, the way Create's does. */
    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        if (world.isRemote) {
            return;
        }
        boolean powered = world.isBlockPowered(pos);
        if (state.getValue(POWERED) != powered) {
            world.setBlockState(pos, state.withProperty(POWERED, powered), 2);
        }
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        if (!(world.getTileEntity(pos) instanceof FactoryPanelBlockEntity gauge)) {
            return false;
        }
        PanelSlot slot = PanelSlot.at(state.getValue(FACING).getOpposite(),
            new Vec3d(hitX, hitY, hitZ));
        ItemStack held = player.getHeldItem(hand);
        FactoryPanelBehaviour panel = gauge.getPanel(slot);
        if (world.isRemote) {
            return true;
        }
        if (held.getItem() instanceof FactoryPanelBlockItem && !panel.active) {
            gauge.addPanel(slot, LogisticallyLinkedBlockItem.getFrequency(held));
            if (!player.isCreative()) {
                held.shrink(1);
            }
        } else if (panel.active && held.isEmpty() && player.isSneaking()) {
            panel.setFilter(ItemStack.EMPTY);
        } else if (panel.active) {
            panel.onShortInteract(player, hand, facing);
        }
        return true;
    }

    /** A gauge with more than one panel loses the one aimed at, and stays. */
    @Override
    public boolean removedByPlayer(IBlockState state, World world, BlockPos pos,
                                   EntityPlayer player, boolean willHarvest) {
        if (this.removeAimedPanel(state, world, pos, player)) {
            return false;
        }
        return super.removedByPlayer(state, world, pos, player, willHarvest);
    }

    private boolean removeAimedPanel(IBlockState state, World world, BlockPos pos,
                                     EntityPlayer player) {
        if (!(world.getTileEntity(pos) instanceof FactoryPanelBlockEntity gauge)
            || gauge.activePanels() < 2) {
            return false;
        }
        Vec3d eyes = player.getPositionEyes(1);
        double reach =
            player.getEntityAttribute(EntityPlayer.REACH_DISTANCE).getAttributeValue() + 1;
        Vec3d look = player.getLook(1);
        RayTraceResult hit = state.collisionRayTrace(world, pos, eyes,
            eyes.add(look.x * reach, look.y * reach, look.z * reach));
        if (hit == null || !gauge.removePanel(PanelSlot.at(state.getValue(FACING).getOpposite(),
            hit.hitVec.subtract(pos.getX(), pos.getY(), pos.getZ())))) {
            return false;
        }
        if (!world.isRemote && !player.isCreative()) {
            spawnAsEntity(world, pos, new ItemStack(this));
        }
        return true;
    }

    @Override
    public EnumActionResult onSneakWrenched(IBlockState state, World world, BlockPos pos,
                                            EntityPlayer player) {
        if (this.removeAimedPanel(state, world, pos, player)) {
            return EnumActionResult.SUCCESS;
        }
        return IWrenchable.super.onSneakWrenched(state, world, pos, player);
    }

    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos,
                                       EnumFacing side, EntityPlayer player) {
        if (!world.isRemote) {
            world.setBlockState(pos, state.withProperty(FACING,
                EnumFacing.byIndex((state.getValue(FACING).getIndex() + 1) % 6)));
        }
        return EnumActionResult.SUCCESS;
    }
}
