/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.piston;

import net.minecraft.util.EnumActionResult;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import static zone.rong.prompt.content.contraptions.piston.MechanicalPistonBlock.isExtensionPole;
import static zone.rong.prompt.content.contraptions.piston.MechanicalPistonBlock.isPiston;

import java.util.List;
import java.util.Map;
import java.util.Random;

import net.minecraft.block.BlockPistonExtension;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/**
 * The plate on the end of a piston's poles. It is never placed by hand, only left behind when a
 * piston extends, so it drops a pole and collapses the run when broken.
 */
public class MechanicalPistonHeadBlock extends BaseBlock implements IWrenchable {

    public static final PropertyDirection FACING = PropertyDirection.create("facing");

    /** Vanilla's own property, so a sticky head picks the model Create's blockstate names. */
    public static final PropertyEnum<BlockPistonExtension.EnumPistonType> TYPE =
        BlockPistonExtension.TYPE;

    private static final int STICKY_BIT = 1 << 3;

    private static final Map<EnumFacing, VoxelShape> SHAPES =
        Shapes.forDirectional(Shapes.or(Shapes.boxPixels(0, 12, 0, 16, 16, 16),
            Shapes.boxPixels(6, 0, 6, 10, 12, 10)));

    public MechanicalPistonHeadBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACING, EnumFacing.UP)
            .withProperty(TYPE, BlockPistonExtension.EnumPistonType.DEFAULT));
    }

    @Override
    public EnumPushReaction getPushReaction(IBlockState state) {
        return EnumPushReaction.NORMAL;
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos,
                                  EntityPlayer player) {
        return new ItemStack(AllBlocks.PISTON_EXTENSION_POLE.get());
    }

    /** Breaking the head gives back the pole it was placed from, as upstream's loot table does. */
    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return Item.getItemFromBlock(AllBlocks.PISTON_EXTENSION_POLE.get());
    }

    @Override
    public void onBlockHarvested(World world, BlockPos pos, IBlockState state, EntityPlayer player) {
        EnumFacing direction = state.getValue(FACING);
        BlockPos base = null;

        for (int offset = 1; offset < KineticsConfig.MAX_PISTON_POLES; offset++) {
            BlockPos current = pos.offset(direction.getOpposite(), offset);
            IBlockState found = world.getBlockState(current);

            if (isExtensionPole(found)
                && found.getValue(PistonExtensionPoleBlock.FACING).getAxis() == direction.getAxis()) {
                continue;
            }
            if (isPiston(found) && found.getValue(MechanicalPistonBlock.FACING) == direction) {
                base = current;
            }
            break;
        }

        PistonExtensionPoleBlock.collapse(world, pos, base, pos, player);
        super.onBlockHarvested(world, pos, state, player);
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB area,
                                      List<AxisAlignedBB> boxes, Entity entity, boolean isActualState) {
        SHAPES.get(state.getValue(FACING)).addBoxesTo(pos, area, boxes);
    }

    @Override
    public RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos, Vec3d start,
                                            Vec3d end) {
        return SHAPES.get(state.getValue(FACING)).clip(start, end, pos);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPES.get(state.getValue(FACING)).bounds();
    }

    @Override
    public IBlockState withRotation(IBlockState state, Rotation rotation) {
        return state.withProperty(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public IBlockState withMirror(IBlockState state, Mirror mirror) {
        return state.withProperty(FACING, mirror.mirror(state.getValue(FACING)));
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
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, TYPE);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, EnumFacing.byIndex(meta & 7))
            .withProperty(TYPE, (meta & STICKY_BIT) != 0
                ? BlockPistonExtension.EnumPistonType.STICKY
                : BlockPistonExtension.EnumPistonType.DEFAULT);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getIndex()
            | (state.getValue(TYPE) == BlockPistonExtension.EnumPistonType.STICKY ? STICKY_BIT : 0);
    }

    /** Turning a head would part it from its poles. */
    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos, EnumFacing face,
                                       EntityPlayer player) {
        return EnumActionResult.PASS;
    }
}
