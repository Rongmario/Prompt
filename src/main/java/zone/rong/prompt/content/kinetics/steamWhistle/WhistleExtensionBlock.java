/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.steamWhistle;

import java.util.List;
import java.util.Locale;

import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;
import org.jspecify.annotations.Nullable;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;

/**
 * The pipe on top of a steam whistle. Each half block of it lowers the note.
 */
public class WhistleExtensionBlock extends BaseBlock implements IWrenchable {

    public static final PropertyEnum<Shape> SHAPE = PropertyEnum.create("shape", Shape.class);

    private static final int[] HEIGHTS = { 10, 18, 16 };
    private static final VoxelShape[][] SHAPES = shapes();

    private static VoxelShape[][] shapes() {
        VoxelShape[][] shapes = new VoxelShape[3][3];
        for (int shape = 0; shape < 3; shape++) {
            for (int size = 0; size < 3; size++) {
                int inset = 4 - size;
                shapes[shape][size] = Shapes.boxPixels(inset, 0, inset, 16 - inset, HEIGHTS[shape], 16 - inset);
            }
        }
        return shapes;
    }

    public WhistleExtensionBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(SHAPE, Shape.SINGLE)
            .withProperty(WhistleBlock.SIZE, WhistleBlock.WhistleSize.MEDIUM));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, SHAPE, WhistleBlock.SIZE);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(SHAPE, Shape.values()[(meta & 3) % 3])
            .withProperty(WhistleBlock.SIZE, WhistleBlock.WhistleSize.values()[(meta >> 2) % 3]);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(SHAPE).ordinal() | state.getValue(WhistleBlock.SIZE).ordinal() << 2;
    }

    public static BlockPos findRoot(World world, BlockPos pos) {
        BlockPos current = pos.down();
        while (world.getBlockState(current).getBlock() == AllBlocks.STEAM_WHISTLE_EXTENSION.get()) {
            current = current.down();
        }
        return current;
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        WhistleBlock.queuePitchUpdate(world, findRoot(world, pos));
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        super.breakBlock(world, pos, state);
        WhistleBlock.queuePitchUpdate(world, findRoot(world, pos));
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos fromPos) {
        if (world.isRemote) {
            return;
        }
        IBlockState below = world.getBlockState(pos.down());
        boolean onExtension = below.getBlock() == this && below.getValue(SHAPE) != Shape.SINGLE;
        if (!onExtension && !(below.getBlock() instanceof WhistleBlock)) {
            world.setBlockToAir(pos);
            return;
        }
        IBlockState next = state.withProperty(WhistleBlock.SIZE,
            below.getActualState(world, pos.down()).getValue(WhistleBlock.SIZE));
        boolean above = world.getBlockState(pos.up()).getBlock() == this;
        if (next.getValue(SHAPE) == Shape.DOUBLE && above) {
            next = next.withProperty(SHAPE, Shape.DOUBLE_CONNECTED);
        } else if (next.getValue(SHAPE) == Shape.DOUBLE_CONNECTED && !above) {
            next = next.withProperty(SHAPE, Shape.DOUBLE);
        }
        if (next != state) {
            world.setBlockState(pos, next, 3);
        }
    }

    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos, EnumFacing face,
                                       EntityPlayer player) {
        BlockPos root = findRoot(world, pos);
        IBlockState whistle = world.getBlockState(root);
        return whistle.getBlock() instanceof WhistleBlock block
            ? block.onWrenched(whistle, world, root, face, player) : EnumActionResult.PASS;
    }

    /** Sneak wrenching the upper half takes off that half alone. */
    @Override
    public EnumActionResult onSneakWrenched(IBlockState state, World world, BlockPos pos, EntityPlayer player) {
        RayTraceResult hit = ForgeHooks.rayTraceEyes(player,
            player.getEntityAttribute(EntityPlayer.REACH_DISTANCE).getAttributeValue() + 1);
        if (hit == null || hit.hitVec.y < pos.getY() + 0.5 || state.getValue(SHAPE) == Shape.SINGLE) {
            return IWrenchable.super.onSneakWrenched(state, world, pos, player);
        }
        if (!world.isRemote) {
            world.setBlockState(pos, state.withProperty(SHAPE, Shape.SINGLE), 3);
            WhistleBlock.queuePitchUpdate(world, findRoot(world, pos));
            IWrenchable.playRemoveSound(world, pos);
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (player.getHeldItem(hand).getItem() != Item.getItemFromBlock(AllBlocks.STEAM_WHISTLE.get())) {
            return false;
        }
        if (!world.isRemote) {
            WhistleBlock.incrementSize(world, findRoot(world, pos));
        }
        return true;
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos,
                                  EntityPlayer player) {
        return new ItemStack(AllBlocks.STEAM_WHISTLE.get());
    }

    private static VoxelShape shape(IBlockState state) {
        return SHAPES[state.getValue(SHAPE).ordinal()][state.getValue(WhistleBlock.SIZE).ordinal()];
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return shape(state).bounds();
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB area,
                                      List<AxisAlignedBB> boxes, @Nullable Entity entity,
                                      boolean isActualState) {
        shape(state).addBoxesTo(pos, area, boxes);
    }

    @Override
    public @Nullable RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos,
                                                      Vec3d start, Vec3d end) {
        return shape(state).clip(start, end, pos);
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    public enum Shape implements IStringSerializable {
        SINGLE, DOUBLE, DOUBLE_CONNECTED;

        @Override
        public String getName() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }
}
