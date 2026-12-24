/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.fluids.tank;

import java.util.Locale;

import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.content.fluids.bucket.FluidBucketItem;
import zone.rong.prompt.foundation.utility.PromptLang;

/**
 * A fluid tank. The shape says whether this block shows a window, and TOP and BOTTOM hide the rim
 * between two tanks of a column.
 *
 * <p>Create also has the four corner window shapes for a wide tank, which with top and bottom is
 * 24 blockstates. Prompt keeps the plain and window shapes for sixteen metadata values.
 */
public class FluidTankBlock extends BaseBlock implements IWrenchable {

    public enum Shape implements IStringSerializable {
        PLAIN, WINDOW;

        @Override
        public String getName() {
            return this.name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final PropertyEnum<Shape> SHAPE =
        PropertyEnum.create("shape", Shape.class);

    public static final PropertyBool TOP = PropertyBool.create("top");

    public static final PropertyBool BOTTOM = PropertyBool.create("bottom");

    private final boolean creative;

    public FluidTankBlock(BlockProperties properties) {
        this(properties, false);
    }

    public FluidTankBlock(BlockProperties properties, boolean creative) {
        super(properties);
        this.creative = creative;
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(SHAPE, Shape.WINDOW)
            .withProperty(TOP, true)
            .withProperty(BOTTOM, true));
    }

    public boolean isCreative() {
        return this.creative;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, SHAPE, TOP, BOTTOM);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(SHAPE, (meta & 1) == 0 ? Shape.PLAIN : Shape.WINDOW)
            .withProperty(TOP, (meta & 2) != 0)
            .withProperty(BOTTOM, (meta & 4) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return (state.getValue(SHAPE) == Shape.WINDOW ? 1 : 0)
            | (state.getValue(TOP) ? 2 : 0)
            | (state.getValue(BOTTOM) ? 4 : 0);
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state
            .withProperty(TOP, !isTank(world, pos.up()))
            .withProperty(BOTTOM, !isTank(world, pos.down()));
    }

    private static boolean isTank(IBlockAccess world, BlockPos pos) {
        return world.getBlockState(pos).getBlock() instanceof FluidTankBlock;
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return this.creative ? new CreativeFluidTankBlockEntity() : new FluidTankBlockEntity();
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        if (!world.isRemote && (fromPos.equals(pos.up()) || fromPos.equals(pos.down()))) {
            TileEntity blockEntity = world.getTileEntity(pos);
            if (blockEntity instanceof FluidTankBlockEntity tank) {
                tank.lazyTick();
            }
        }
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote && !Contraption.isLifting()
            && world.getTileEntity(pos) instanceof FluidTankBlockEntity tank) {
            tank.splitColumn();
        }
        super.breakBlock(world, pos, state);
    }

    /** A bucket or a tank item fills or drains the column, an empty hand reports what is in it. */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (!(blockEntity instanceof FluidTankBlockEntity tank)) {
            return false;
        }
        FluidTankBlockEntity controller = tank.getController();
        if (!player.getHeldItem(hand).isEmpty() && FluidBucketItem.interact(player, hand,
            controller.getTank())) {
            return true;
        }
        if (!world.isRemote) {
            FluidStack held = controller.getTank().getFluid();
            (held == null ? PromptLang.translate("generic.empty")
                : PromptLang.translate("fluid_tank.contents", held.amount,
                    controller.getTank().getCapacity(), PromptLang.fluidName(held))).sendStatus(player);
        }
        return true;
    }

    /** A wrench switches the window on and off. */
    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos,
                                       EnumFacing side, EntityPlayer player) {
        if (!world.isRemote) {
            world.setBlockState(pos, state.withProperty(SHAPE,
                state.getValue(SHAPE) == Shape.WINDOW ? Shape.PLAIN : Shape.WINDOW));
        }
        return EnumActionResult.SUCCESS;
    }
}
