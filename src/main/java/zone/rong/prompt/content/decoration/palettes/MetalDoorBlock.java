/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.decoration.palettes;

import net.minecraft.block.Block;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.translation.I18n;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.contraptions.ContraptionWorld;
import zone.rong.prompt.content.decoration.slidingDoor.SlidingDoorBlockEntity;
import zone.rong.prompt.content.decoration.slidingDoor.SlidingDoorShapes;
import zone.rong.prompt.foundation.block.IHaveBigOutline;

/**
 * One of Create's doors. It slides into its frame or folds against it, and the other half of a
 * double door goes with it.
 */
public class MetalDoorBlock extends BlockDoor implements IHaveBigOutline {

    /** False while the renderer draws the door. Worked out on the client, never stored. */
    public static final PropertyBool VISIBLE = PropertyBool.create("visible");

    private final boolean folds;

    public MetalDoorBlock(BlockProperties properties, boolean folds) {
        super(properties.material());
        this.folds = folds;
        this.setDefaultState(this.getDefaultState().withProperty(VISIBLE, true));
        this.setSoundType(properties.soundValue());
        properties.applyTo(this);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, HALF, FACING, OPEN, HINGE, POWERED, VISIBLE);
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        state = super.getActualState(state, world, pos);
        BlockPos lower = state.getValue(HALF) == EnumDoorHalf.LOWER ? pos : pos.down();
        boolean moving = world.getTileEntity(lower) instanceof SlidingDoorBlockEntity door && door.hidesModel();
        // A carried door is drawn by its movement behaviour.
        return state.withProperty(VISIBLE, !(world instanceof ContraptionWorld || state.getValue(OPEN) || moving));
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return state.getValue(HALF) == EnumDoorHalf.LOWER;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new SlidingDoorBlockEntity();
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        IBlockState actual = state.getActualState(world, pos);
        return actual.getValue(OPEN)
            ? SlidingDoorShapes.get(actual.getValue(FACING), actual.getValue(HINGE) == EnumHingePosition.RIGHT,
                this.folds)
            : super.getBoundingBox(state, world, pos);
    }

    @Override
    public void toggleDoor(World world, BlockPos pos, boolean open) {
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() != this) {
            return;
        }
        BlockPos lower = state.getValue(HALF) == EnumDoorHalf.LOWER ? pos : pos.down();
        if (this.setOpen(world, lower, open)) {
            BlockPos partner = this.partnerOf(world, lower);
            if (partner != null) {
                this.setOpen(world, partner, open);
            }
        }
    }

    private boolean setOpen(World world, BlockPos lower, boolean open) {
        IBlockState state = world.getBlockState(lower);
        if (state.getValue(OPEN) == open) {
            return false;
        }
        world.setBlockState(lower, state.withProperty(OPEN, open), 10);
        world.markBlockRangeForRenderUpdate(lower, lower.up());
        world.playEvent(open ? 1005 : 1011, lower, 0);
        return true;
    }

    /** The lower half of the door that makes a pair with this one, or null. */
    private @Nullable BlockPos partnerOf(IBlockAccess world, BlockPos lower) {
        IBlockState state = world.getBlockState(lower).getActualState(world, lower);
        EnumFacing facing = state.getValue(FACING);
        BlockPos beside = lower.offset(state.getValue(HINGE) == EnumHingePosition.LEFT
            ? facing.rotateY() : facing.rotateYCCW());
        IBlockState other = world.getBlockState(beside);
        if (other.getBlock() != this) {
            return null;
        }
        other = other.getActualState(world, beside);
        return other.getValue(HALF) == EnumDoorHalf.LOWER && other.getValue(FACING) == facing
            && other.getValue(HINGE) != state.getValue(HINGE) ? beside : null;
    }

    /** A signal at either leaf of a double door moves both. */
    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos fromPos) {
        if (state.getValue(HALF) != EnumDoorHalf.LOWER || block == this
            || world.getBlockState(pos.up()).getBlock() != this
            || !world.getBlockState(pos.down()).isSideSolid(world, pos.down(), EnumFacing.UP)) {
            super.neighborChanged(state, world, pos, block, fromPos);
            return;
        }
        BlockPos partner = this.partnerOf(world, pos);
        boolean powered = world.isBlockPowered(pos) || world.isBlockPowered(pos.up())
            || partner != null && (world.isBlockPowered(partner) || world.isBlockPowered(partner.up()));
        if (powered == world.getBlockState(pos.up()).getValue(POWERED)) {
            return;
        }
        this.setPowered(world, pos, powered);
        if (partner != null) {
            this.setPowered(world, partner, powered);
        }
        this.toggleDoor(world, pos, powered);
    }

    private void setPowered(World world, BlockPos lower, boolean powered) {
        world.setBlockState(lower.up(), world.getBlockState(lower.up()).withProperty(POWERED, powered), 2);
    }

    /** {@link BlockDoor} asks for the name of a door item. */
    @Override
    public String getLocalizedName() {
        return I18n.translateToLocal(this.getTranslationKey() + ".name");
    }

    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT_MIPPED;
    }

    @Override
    public Item getItemDropped(IBlockState state, java.util.Random random, int fortune) {
        return state.getValue(HALF) == EnumDoorHalf.UPPER ? Items.AIR
            : Item.getItemFromBlock(this);
    }

    @Override
    public ItemStack getItem(World world, BlockPos pos, IBlockState state) {
        return new ItemStack(this);
    }

    /** {@link BlockDoor} turns a hand away from anything made of iron. */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        if (!world.isRemote) {
            this.toggleDoor(world, pos, !isOpen(world, pos));
        }
        return true;
    }

    private static final class Items {

        static final Item AIR = net.minecraft.init.Items.AIR;

        private Items() {}
    }
}
