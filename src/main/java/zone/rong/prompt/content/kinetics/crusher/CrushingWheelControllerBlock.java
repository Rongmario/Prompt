/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.crusher;

import java.util.List;
import java.util.Map;
import java.util.Random;

import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import zone.rong.prompt.foundation.item.ItemHelper;
import zone.rong.prompt.foundation.utility.AxisHelper;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/**
 * The gap between two crushing wheels. Placed and removed by the wheels themselves, never by a
 * player, which is why it drops nothing and has no item.
 *
 * <p>{@code VALID} says the two wheels turn into each other. {@code FACING} is the direction
 * output is thrown, which is also the direction an entity is dragged through the gap.
 */
public class CrushingWheelControllerBlock extends BaseBlock {

    public static final PropertyBool VALID = PropertyBool.create("valid");

    public static final PropertyDirection FACING = PropertyDirection.create("facing");

    /**
     * Authored facing down, as Create writes it, so the solid part sits under a gap that throws
     * downwards.
     */
    private static final Map<EnumFacing, VoxelShape> SHAPES =
        Shapes.forDirectional(Shapes.rotate(Shapes.boxPixels(0, 0, 0, 16, 13, 16),
            EnumFacing.Axis.X, 2));

    public CrushingWheelControllerBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(VALID, false)
            .withProperty(FACING, EnumFacing.DOWN));
    }

    /**
     * An entity in a working gap is held still by the collision shape and handed to the block
     * entity, which drags and damages it from there.
     */
    @Override
    public void onEntityCollision(World world, BlockPos pos, IBlockState state, Entity entity) {
        if (!state.getValue(VALID)) {
            return;
        }
        if (!(world.getTileEntity(pos) instanceof CrushingWheelControllerBlockEntity controller)) {
            return;
        }
        if (controller.crushingspeed == 0 || controller.isOccupied()) {
            return;
        }
        if (entity instanceof EntityPlayer player
            && (player.isCreative() || world.getDifficulty() == EnumDifficulty.PEACEFUL)) {
            return;
        }
        if (controller.isBypassing(entity, pos)) {
            return;
        }
        controller.startCrushing(entity);
    }

    /**
     * Re-reads the speed of whichever wheel sits beside this gap.
     */
    public void updateSpeed(IBlockState state, World world, BlockPos pos) {
        if (!(world.getTileEntity(pos) instanceof CrushingWheelControllerBlockEntity controller)) {
            return;
        }

        if (!state.getValue(VALID)) {
            if (controller.crushingspeed != 0) {
                controller.crushingspeed = 0;
                controller.sendData();
            }
            return;
        }

        for (EnumFacing side : AxisHelper.DIRECTIONS) {
            IBlockState neighbour = world.getBlockState(pos.offset(side));
            if (neighbour.getBlock() != AllBlocks.CRUSHING_WHEEL.get()) {
                continue;
            }
            if (neighbour.getValue(RotatedPillarKineticBlock.AXIS) == side.getAxis()) {
                continue;
            }
            if (!(world.getTileEntity(pos.offset(side)) instanceof CrushingWheelBlockEntity wheel)) {
                continue;
            }
            controller.crushingspeed = Math.abs(wheel.getSpeed() / 50.0F);
            controller.sendData();
            wheel.award(AllAdvancements.CRUSHING_WHEEL);
            if (Math.abs(wheel.getSpeed()) > KineticsConfig.MAX_ROTATION_SPEED - 1) {
                wheel.award(AllAdvancements.CRUSHER_MAXED);
            }
            return;
        }
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos,
                                net.minecraft.block.Block block, BlockPos fromPos) {
        this.updateSpeed(state, world, pos);
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (world.getTileEntity(pos) instanceof CrushingWheelControllerBlockEntity controller) {
            ItemHelper.dropContents(world, pos, controller.inventory);
        }
        super.breakBlock(world, pos, state);
    }

    @Override
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random random) {
        if (!state.getValue(VALID)) {
            return;
        }
        world.spawnParticle(EnumParticleTypes.CRIT, pos.getX() + random.nextFloat(),
            pos.getY() + random.nextFloat(), pos.getZ() + random.nextFloat(), 0, 0, 0);
    }

    /**
     * The gap is solid except to whatever it is currently crushing, and except to the item it has
     * just thrown out, so that item is not caught again on its way past.
     */
    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB area,
                                      List<AxisAlignedBB> boxes, Entity entity, boolean isActualState) {
        VoxelShape shape = SHAPES.get(state.getValue(FACING));
        if (!state.getValue(VALID) || entity == null) {
            shape.addBoxesTo(pos, area, boxes);
            return;
        }

        TileEntity blockEntity = world.getTileEntity(pos);
        if (blockEntity instanceof CrushingWheelControllerBlockEntity controller) {
            if (controller.processingEntity == entity) {
                return;
            }
            if (controller.isBypassing(entity, pos) && state.getValue(FACING) != EnumFacing.UP) {
                return;
            }
        }
        shape.addBoxesTo(pos, area, boxes);
    }

    @Override
    public boolean isReplaceable(IBlockAccess world, BlockPos pos) {
        return false;
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new CrushingWheelControllerBlockEntity();
    }

    /**
     * No geometry of its own. The wheels either side are what is seen.
     */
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
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return null;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, VALID, FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, EnumFacing.byIndex(meta & 7))
            .withProperty(VALID, (meta & 8) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getIndex() | (state.getValue(VALID) ? 8 : 0);
    }
}
