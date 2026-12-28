/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.tank;

import java.util.Locale;

import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.content.fluids.bucket.FluidBucketItem;
import zone.rong.prompt.foundation.blockEntity.ConnectivityHandler;
import zone.rong.prompt.foundation.utility.PromptLang;

/**
 * A fluid tank. The shape says which window this block shows, and TOP and BOTTOM hide the rim
 * between two tanks of a multiblock. Metadata only keeps whether there is a window, and which
 * one follows from where the block sits.
 */
public class FluidTankBlock extends BaseBlock implements IWrenchable {

    public enum Shape implements IStringSerializable {
        PLAIN, WINDOW, WINDOW_NW, WINDOW_SW, WINDOW_NE, WINDOW_SE;

        @Override
        public String getName() {
            return this.name().toLowerCase(Locale.ROOT);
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
        return (state.getValue(SHAPE) == Shape.PLAIN ? 0 : 1)
            | (state.getValue(TOP) ? 2 : 0)
            | (state.getValue(BOTTOM) ? 4 : 0);
    }

    public static boolean hasWindow(IBlockState state) {
        return state.getBlock() instanceof FluidTankBlock && state.getValue(SHAPE) != Shape.PLAIN;
    }

    static void setWindow(World world, BlockPos pos, boolean window) {
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof FluidTankBlock && hasWindow(state) != window) {
            world.setBlockState(pos, state.withProperty(SHAPE, window ? Shape.WINDOW : Shape.PLAIN), 2);
        }
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        if (!(world.getTileEntity(pos) instanceof FluidTankBlockEntity tank)
            || !(world.getTileEntity(tank.getController()) instanceof FluidTankBlockEntity source)) {
            return state;
        }
        BlockPos offset = pos.subtract(source.getPos());
        state = state
            .withProperty(TOP, offset.getY() == source.getHeight() - 1)
            .withProperty(BOTTOM, offset.getY() == 0);
        if (!hasWindow(state)) {
            return state;
        }
        // Two wide shows a window at each corner, and three wide one in the middle of each side.
        return state.withProperty(SHAPE, switch (source.getWidth()) {
            case 2 -> offset.getX() == 0 ? offset.getZ() == 0 ? Shape.WINDOW_NW : Shape.WINDOW_SW
                : offset.getZ() == 0 ? Shape.WINDOW_NE : Shape.WINDOW_SE;
            case 3 -> Math.abs(offset.getX() - offset.getZ()) == 1 ? Shape.WINDOW : Shape.PLAIN;
            default -> Shape.WINDOW;
        });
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
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        // A structure being set down brings its own controllers, so it forms nothing here.
        if (!world.isRemote && !Contraption.isPlacing()
            && world.getTileEntity(pos) instanceof FluidTankBlockEntity tank) {
            ConnectivityHandler.formMulti(tank);
        }
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote && !Contraption.isLifting()
            && world.getTileEntity(pos) instanceof FluidTankBlockEntity tank) {
            world.removeTileEntity(pos);
            ConnectivityHandler.splitMulti(tank);
        }
        super.breakBlock(world, pos, state);
    }

    @Override
    public boolean hasComparatorInputOverride(IBlockState state) {
        return true;
    }

    @Override
    public int getComparatorInputOverride(IBlockState state, World world, BlockPos pos) {
        if (!(world.getTileEntity(pos) instanceof FluidTankBlockEntity tank)
            || !(world.getTileEntity(tank.getController()) instanceof FluidTankBlockEntity source)) {
            return 0;
        }
        float level = source.getFillLevel();
        return level <= 0 ? 0 : 1 + (int) (level * 14);
    }

    /**
     * Buckets work for a creative player or on a creative tank. An empty hand reports what is in
     * the tank.
     */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        if (!(world.getTileEntity(pos) instanceof FluidTankBlockEntity tank)) {
            return false;
        }
        FluidTankBlockEntity controller = tank.getControllerBlockEntity();
        if (controller == null) {
            return false;
        }
        ItemStack held = player.getHeldItem(hand);
        if (!held.isEmpty() && (player.isCreative() || this.creative)) {
            if (this.creative && player.isCreative()
                && held.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_ITEM_CAPABILITY, null)) {
                if (!world.isRemote) {
                    controller.getTank().setFluid(FluidUtil.getFluidContained(held));
                }
                return true;
            }
            if (FluidBucketItem.interact(player, hand, controller.getTank())) {
                return true;
            }
        }
        if (!held.isEmpty() && held.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_ITEM_CAPABILITY, null)) {
            return false;
        }
        if (!world.isRemote) {
            FluidStack contents = controller.getTank().getFluid();
            (contents == null ? PromptLang.translate("generic.empty")
                : PromptLang.translate("fluid_tank.contents", contents.amount,
                    controller.getTank().getCapacity(), PromptLang.fluidName(contents)))
                .sendStatus(player);
        }
        return true;
    }

    /** Whether the two blocks are parts of one tank. */
    public static boolean isJoined(IBlockAccess world, BlockPos pos, BlockPos other) {
        return world.getTileEntity(pos) instanceof FluidTankBlockEntity tank
            && world.getTileEntity(other) instanceof FluidTankBlockEntity part
            && tank.getController().equals(part.getController());
    }

    /** The walls between the parts of one tank are left out, so it is one room inside. */
    @Override
    public boolean shouldSideBeRendered(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        if (side.getAxis().isHorizontal() && world.getBlockState(pos.offset(side)).getBlock() == this
            && isJoined(world, pos, pos.offset(side))) {
            return false;
        }
        return super.shouldSideBeRendered(state, world, pos, side);
    }

    @Override
    public int getLightValue(IBlockState state, IBlockAccess world, BlockPos pos) {
        return world.getTileEntity(pos) instanceof FluidTankBlockEntity tank ? tank.getLuminosity() : 0;
    }

    /** A wrench switches the windows on and off. */
    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos,
                                       EnumFacing side, EntityPlayer player) {
        if (!world.isRemote && world.getTileEntity(pos) instanceof FluidTankBlockEntity tank) {
            tank.toggleWindows();
        }
        return EnumActionResult.SUCCESS;
    }
}
