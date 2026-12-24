/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions.mounted;

import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockRailBase;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityMinecartContainer;
import net.minecraft.entity.item.EntityMinecartFurnace;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * The rail a cart contraption is built on.
 *
 * <p>It stands in for an ordinary rail, so it carries which rail it is replacing and whether that
 * rail is powered. What a cart does when it arrives follows from those two: an activator rail takes
 * the structure apart, a powered rail builds it and pushes the cart on, and so on.
 *
 * <p>Four rail types, two shapes and the powered flag come to exactly sixteen states, which is all
 * 1.12.2's metadata holds. Create also has a backwards flag, which only its own controller rail
 * uses, and the assembler cannot stand in for that rail here.
 */
public class CartAssemblerBlock extends BlockRailBase {

    public static final PropertyEnum<BlockRailBase.EnumRailDirection> RAIL_SHAPE =
        PropertyEnum.create("shape", BlockRailBase.EnumRailDirection.class,
            BlockRailBase.EnumRailDirection.NORTH_SOUTH, BlockRailBase.EnumRailDirection.EAST_WEST);

    public static final PropertyBool POWERED = PropertyBool.create("powered");

    public static final PropertyEnum<CartAssembleRailType> RAIL_TYPE =
        PropertyEnum.create("rail_type", CartAssembleRailType.class);

    private static final Map<EnumFacing.Axis, AxisAlignedBB> OUTLINE = Map.of(
        EnumFacing.Axis.Z, new AxisAlignedBB(-0.125D, 0.0D, 0.0D, 1.125D, 1.0D, 1.0D),
        EnumFacing.Axis.X, new AxisAlignedBB(0.0D, 0.0D, -0.125D, 1.0D, 1.0D, 1.125D));

    private static final Map<EnumFacing.Axis, AxisAlignedBB> PLAYER_COLLISION = Map.of(
        EnumFacing.Axis.Z, new AxisAlignedBB(0.0D, 0.0D, 0.0625D, 1.0D, 1.0D, 0.9375D),
        EnumFacing.Axis.X, new AxisAlignedBB(0.0625D, 0.0D, 0.0D, 0.9375D, 1.0D, 1.0D));

    public CartAssemblerBlock(BlockProperties properties) {
        super(true);
        properties.applyTo(this);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(RAIL_SHAPE, BlockRailBase.EnumRailDirection.NORTH_SOUTH)
            .withProperty(POWERED, false)
            .withProperty(RAIL_TYPE, CartAssembleRailType.POWERED_RAIL));
    }

    /** The invisible block the assembler turns into while the structure is in the air. */
    public static IBlockState createAnchor(IBlockState state) {
        return AllBlocks.MINECART_ANCHOR.getDefaultState().withProperty(
            MinecartAnchorBlock.HORIZONTAL_AXIS, MountedContraption.railAxis(state));
    }

    /** A cart that could carry a structure. An empty hopper or TNT cart could not. */
    public static boolean canAssembleTo(EntityMinecart cart) {
        return cart.canBeRidden() || cart instanceof EntityMinecartFurnace
            || cart instanceof EntityMinecartContainer;
    }

    public static CartAssemblerAction getActionForCart(IBlockState state, EntityMinecart cart) {
        boolean powered = state.getValue(POWERED);
        return switch (state.getValue(RAIL_TYPE)) {
            case ACTIVATOR_RAIL -> powered ? CartAssemblerAction.DISASSEMBLE
                : CartAssemblerAction.PASS;
            case DETECTOR_RAIL -> cart.getPassengers().isEmpty()
                ? CartAssemblerAction.ASSEMBLE_ACCELERATE : CartAssemblerAction.DISASSEMBLE;
            case POWERED_RAIL -> powered ? CartAssemblerAction.ASSEMBLE_ACCELERATE
                : CartAssemblerAction.DISASSEMBLE_BRAKE;
            case REGULAR -> powered ? CartAssemblerAction.ASSEMBLE
                : CartAssemblerAction.DISASSEMBLE;
        };
    }

    @Override
    public IProperty<BlockRailBase.EnumRailDirection> getShapeProperty() {
        return RAIL_SHAPE;
    }

    /** Never a slope, because a structure is built square on the rail. */
    @Override
    public boolean canMakeSlopes(IBlockAccess world, BlockPos pos) {
        return false;
    }

    @Override
    public void onMinecartPass(World world, EntityMinecart cart, BlockPos pos) {
        if (world.isRemote || !canAssembleTo(cart)) {
            return;
        }
        if (world.getTileEntity(pos) instanceof CartAssemblerBlockEntity assembler) {
            assembler.assembleNextTick(cart);
        }
    }

    /**
     * Holding a rail swaps which one the assembler stands in for. Create picks the movement mode
     * out of a value box, which Prompt has no equivalent of, so sneaking with an empty hand steps
     * it instead.
     */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        ItemStack held = player.getHeldItem(hand);
        if (player.isSneaking() && held.isEmpty()) {
            if (world.isRemote) {
                return true;
            }
            if (!(world.getTileEntity(pos) instanceof CartAssemblerBlockEntity assembler)) {
                return false;
            }
            player.sendStatusMessage(
                new TextComponentString(assembler.cycleMovementMode().description()), true);
            return true;
        }

        Item previous = state.getValue(RAIL_TYPE).getItem();
        if (held.getItem() == previous) {
            return false;
        }

        CartAssembleRailType replacement = CartAssembleRailType.forItem(held.getItem());
        if (replacement == null) {
            return false;
        }
        if (world.isRemote) {
            return true;
        }

        world.playSound(null, pos, SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, 1.0F, 1.0F);
        world.setBlockState(pos, state.withProperty(RAIL_TYPE, replacement), 2);
        if (!player.capabilities.isCreativeMode) {
            held.shrink(1);
            player.inventory.addItemStackToInventory(new ItemStack(previous));
        }
        return true;
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block from,
                                BlockPos fromPos) {
        if (!world.isRemote && state.getValue(POWERED) != world.isBlockPowered(pos)) {
            world.setBlockState(pos, state.cycleProperty(POWERED), 2);
        }
        super.neighborChanged(state, world, pos, from, fromPos);
    }

    /** The shape was taken from the rail this replaced, so nothing here may turn it again. */
    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote) {
            state.neighborChanged(world, pos, this, pos);
        }
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world,
                                                 BlockPos pos) {
        return FULL_BLOCK_AABB;
    }

    /** Only carts pass through. A player's box stops a pixel short of either end of the rail. */
    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB area,
                                      List<AxisAlignedBB> boxes, @Nullable Entity entity,
                                      boolean isActualState) {
        if (entity instanceof EntityMinecart) {
            return;
        }
        addCollisionBoxToList(pos, area, boxes, entity instanceof EntityPlayer
            ? PLAYER_COLLISION.get(MountedContraption.railAxis(state)) : FULL_BLOCK_AABB);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return OUTLINE.get(MountedContraption.railAxis(state));
    }

    /** Pistons leave it alone, because moving the rail out from under a cart makes no sense. */
    @Override
    public EnumPushReaction getPushReaction(IBlockState state) {
        return EnumPushReaction.BLOCK;
    }

    /** Unlike a rail, it does not need a block under it: a structure may be in the way. */
    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        return true;
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new CartAssemblerBlockEntity();
    }

    /** The rail it stands in for drops alongside it, since both were consumed to place it. */
    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world,
                         BlockPos pos, IBlockState state, int fortune) {
        super.getDrops(drops, world, pos, state, fortune);
        drops.add(new ItemStack(state.getValue(RAIL_TYPE).getItem()));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, RAIL_SHAPE, POWERED, RAIL_TYPE);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(RAIL_SHAPE, (meta & 1) == 0
                ? BlockRailBase.EnumRailDirection.NORTH_SOUTH
                : BlockRailBase.EnumRailDirection.EAST_WEST)
            .withProperty(POWERED, (meta & 2) != 0)
            .withProperty(RAIL_TYPE, CartAssembleRailType.values()[(meta >> 2) & 3]);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return (state.getValue(RAIL_SHAPE) == BlockRailBase.EnumRailDirection.NORTH_SOUTH ? 0 : 1)
            | (state.getValue(POWERED) ? 2 : 0)
            | state.getValue(RAIL_TYPE).ordinal() << 2;
    }

    /** What a cart arriving on this rail should do. */
    public enum CartAssemblerAction {

        ASSEMBLE,
        ASSEMBLE_ACCELERATE,
        DISASSEMBLE,
        DISASSEMBLE_BRAKE,
        PASS;

        public boolean shouldAssemble() {
            return this == ASSEMBLE || this == ASSEMBLE_ACCELERATE;
        }

        public boolean shouldDisassemble() {
            return this == DISASSEMBLE || this == DISASSEMBLE_BRAKE;
        }
    }
}
