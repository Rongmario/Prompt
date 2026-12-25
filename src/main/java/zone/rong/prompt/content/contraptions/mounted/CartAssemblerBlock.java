/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.mounted;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.Rotation;
import net.minecraftforge.common.ForgeHooks;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import net.minecraft.nbt.NBTTagCompound;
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
public class CartAssemblerBlock extends BlockRailBase implements IWrenchable {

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
            case CONTROLLER_RAIL -> powered ? CartAssemblerAction.ASSEMBLE_ACCELERATE_DIRECTIONAL
                : CartAssemblerAction.DISASSEMBLE_BRAKE;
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

    /** Holding a rail swaps which one the assembler stands in for. */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        ItemStack held = player.getHeldItem(hand);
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
        this.swapRail(world, pos, state, replacement);
        if (!player.capabilities.isCreativeMode) {
            held.shrink(1);
            player.inventory.addItemStackToInventory(new ItemStack(previous));
        }
        return true;
    }

    /** A change of block takes the block entity with it, so its settings are carried over. */
    private void swapRail(World world, BlockPos pos, IBlockState state, CartAssembleRailType type) {
        IBlockState next = stateFor(type, state.getValue(RAIL_SHAPE))
            .withProperty(POWERED, state.getValue(POWERED));
        if (next.getBlock() == this) {
            world.setBlockState(pos, next, 2);
            return;
        }
        NBTTagCompound kept = world.getTileEntity(pos).writeToNBT(new NBTTagCompound());
        world.setBlockState(pos, next, 2);
        world.getTileEntity(pos).readFromNBT(kept);
    }

    /** The assembler standing in for this rail. */
    public static IBlockState stateFor(CartAssembleRailType type,
                                       BlockRailBase.EnumRailDirection shape) {
        Block block = type == CartAssembleRailType.CONTROLLER_RAIL
            ? AllBlocks.CONTROLLER_CART_ASSEMBLER.get() : AllBlocks.CART_ASSEMBLER.get();
        return block.getDefaultState()
            .withProperty(RAIL_SHAPE, shape)
            .withProperty(RAIL_TYPE, type);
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
            // Every state needs a meta below 16, the unused controller rail one included.
            | (state.getValue(RAIL_TYPE).ordinal() & 3) << 2;
    }

    /** What a cart arriving on this rail should do. */
    public enum CartAssemblerAction {

        ASSEMBLE,
        ASSEMBLE_ACCELERATE,
        /** Leaves the way the controller rail points, whatever way it came in. */
        ASSEMBLE_ACCELERATE_DIRECTIONAL,
        DISASSEMBLE,
        DISASSEMBLE_BRAKE,
        PASS;

        public boolean shouldAssemble() {
            return this == ASSEMBLE || this == ASSEMBLE_ACCELERATE
                || this == ASSEMBLE_ACCELERATE_DIRECTIONAL;
        }

        public boolean shouldDisassemble() {
            return this == DISASSEMBLE || this == DISASSEMBLE_BRAKE;
        }
    }

    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos, EnumFacing face,
                                       EntityPlayer player) {
        if (!world.isRemote) {
            world.setBlockState(pos, state.withRotation(Rotation.CLOCKWISE_90), 3);
            IWrenchable.playRotateSound(world, pos);
        }
        return EnumActionResult.SUCCESS;
    }

    /** Takes the assembler off and leaves the rail it stood in for. */
    @Override
    public EnumActionResult onSneakWrenched(IBlockState state, World world, BlockPos pos,
                                            EntityPlayer player) {
        if (world.isRemote || !(player instanceof EntityPlayerMP serverPlayer)
            || ForgeHooks.onBlockBreakEvent(world, serverPlayer.interactionManager.getGameType(),
                serverPlayer, pos) == -1) {
            return EnumActionResult.SUCCESS;
        }
        if (!player.isCreative()) {
            ItemStack assembler = new ItemStack(AllBlocks.CART_ASSEMBLER.get());
            if (!player.inventory.addItemStackToInventory(assembler)) {
                Block.spawnAsEntity(world, pos, assembler);
            }
        }
        world.setBlockState(pos, this.getRailState(state), 3);
        IWrenchable.playRemoveSound(world, pos);
        return EnumActionResult.SUCCESS;
    }

    protected IBlockState getRailState(IBlockState state) {
        return state.getValue(RAIL_TYPE).getRailState(state.getValue(RAIL_SHAPE));
    }

    @Override
    public IBlockState withRotation(IBlockState state, Rotation rotation) {
        if (rotation != Rotation.CLOCKWISE_90 && rotation != Rotation.COUNTERCLOCKWISE_90) {
            return state;
        }
        return state.withProperty(RAIL_SHAPE,
            state.getValue(RAIL_SHAPE) == BlockRailBase.EnumRailDirection.NORTH_SOUTH
                ? BlockRailBase.EnumRailDirection.EAST_WEST
                : BlockRailBase.EnumRailDirection.NORTH_SOUTH);
    }
}
