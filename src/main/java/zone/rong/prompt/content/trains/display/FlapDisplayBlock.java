/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.trains.display;

import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;
import zone.rong.prompt.content.kinetics.base.IRotate;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;

/**
 * A display board. UP and DOWN say whether the board carries on that way, which is what hides the
 * frame between two of them.
 */
public class FlapDisplayBlock extends HorizontalKineticBlock implements IRotate, IWrenchable {

    public static final PropertyBool UP = PropertyBool.create("up");

    public static final PropertyBool DOWN = PropertyBool.create("down");

    public FlapDisplayBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(HORIZONTAL_FACING, EnumFacing.NORTH)
            .withProperty(UP, false)
            .withProperty(DOWN, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, HORIZONTAL_FACING, UP, DOWN);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(HORIZONTAL_FACING, EnumFacing.byHorizontalIndex(meta & 3))
            .withProperty(UP, (meta & 4) != 0)
            .withProperty(DOWN, (meta & 8) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(HORIZONTAL_FACING).getHorizontalIndex()
            | (state.getValue(UP) ? 4 : 0)
            | (state.getValue(DOWN) ? 8 : 0);
    }

    @Override
    public EnumFacing.Axis getRotationAxis(IBlockState state) {
        return state.getValue(HORIZONTAL_FACING).rotateY().getAxis();
    }

    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state,
                                   EnumFacing face) {
        return face.getAxis() == this.getRotationAxis(state);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new FlapDisplayBlockEntity();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        EnumFacing blockFacing = placer == null ? EnumFacing.NORTH
            : placer.getHorizontalFacing().getOpposite();
        if (facing.getAxis().isHorizontal()) {
            blockFacing = facing.getOpposite();
        }
        return this.withNeighbours(world, pos,
            this.getDefaultState().withProperty(HORIZONTAL_FACING, blockFacing));
    }

    /** A board joins the ones above and below that face the same way. */
    private IBlockState withNeighbours(World world, BlockPos pos, IBlockState state) {
        EnumFacing facing = state.getValue(HORIZONTAL_FACING);
        return state
            .withProperty(UP, this.isBoard(world, pos.up(), facing))
            .withProperty(DOWN, this.isBoard(world, pos.down(), facing));
    }

    private boolean isBoard(World world, BlockPos pos, EnumFacing facing) {
        IBlockState state = world.getBlockState(pos);
        return state.getBlock() == this && state.getValue(HORIZONTAL_FACING) == facing;
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos,
                                net.minecraft.block.Block block, BlockPos fromPos) {
        if (world.isRemote) {
            return;
        }
        IBlockState updated = this.withNeighbours(world, pos, state);
        if (updated != state) {
            world.setBlockState(pos, updated, 2);
        }
    }

    /** A dye sets a line's colour, a name tag writes it, an empty hand clears it. */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (!(blockEntity instanceof FlapDisplayBlockEntity board)
            || facing != state.getValue(HORIZONTAL_FACING)) {
            return false;
        }
        FlapDisplayBlockEntity controller = board.getController();
        int line = lineAt(controller, pos, hitY);
        ItemStack held = player.getHeldItem(hand);

        if (world.isRemote) {
            return true;
        }
        if (held.getItem() == Items.DYE) {
            controller.setColour(line, EnumDyeColor.byDyeDamage(held.getMetadata()));
            return true;
        }
        if (held.getItem() == Items.NAME_TAG && held.hasDisplayName()) {
            controller.setLine(line, held.getDisplayName());
            return true;
        }
        if (held.isEmpty()) {
            controller.setLine(line, "");
            player.sendStatusMessage(new TextComponentString("Line " + (line + 1) + " cleared"),
                true);
            return true;
        }
        return false;
    }

    /** Which line of the whole board the click landed on. */
    private static int lineAt(FlapDisplayBlockEntity controller, BlockPos pos, float hitY) {
        int rowsDown = controller.getPos().getY() - pos.getY();
        int withinBlock = hitY > 0.5F ? 0 : 1;
        return rowsDown * FlapDisplayBlockEntity.LINES_PER_BLOCK + withinBlock;
    }

    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos,
                                       EnumFacing side, EntityPlayer player) {
        if (!world.isRemote) {
            KineticBlockEntity.switchToBlockState(world, pos, this.withNeighbours(world, pos,
                state.withProperty(HORIZONTAL_FACING,
                    state.getValue(HORIZONTAL_FACING).rotateY())));
        }
        return EnumActionResult.SUCCESS;
    }
}
