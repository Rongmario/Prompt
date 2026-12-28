/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.link;

import org.jspecify.annotations.Nullable;
import java.util.Map;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;

/**
 * The redstone link. A transmitter picks up the redstone around it and hands that strength to
 * every receiver tuned to the same two items.
 *
 * <p>Create also keeps a POWERED state for the lit model, which with the facing and the receiver
 * flag is 24 metadata values. The lit model is dropped to stay inside twelve.
 */
public class RedstoneLinkBlock extends BaseBlock implements IWrenchable {

    public static final PropertyDirection FACING = PropertyDirection.create("facing");

    public static final PropertyBool RECEIVER = PropertyBool.create("receiver");

    /** Lights the antenna. The block entity holds the signal, so no metadata goes on it. */
    public static final PropertyBool POWERED = PropertyBool.create("powered");

    private static final Map<EnumFacing, VoxelShape> WALL_SHAPES =
        Shapes.forHorizontal(Shapes.boxPixels(3, 1, 0, 13, 15, 3));

    private static final AxisAlignedBB FLOOR_SHAPE =
        Shapes.boxPixels(2, 0, 2, 14, 3, 14).bounds();

    private static final AxisAlignedBB CEILING_SHAPE =
        Shapes.boxPixels(2, 13, 2, 14, 16, 14).bounds();

    public RedstoneLinkBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACING, EnumFacing.UP)
            .withProperty(RECEIVER, false)
            .withProperty(POWERED, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, RECEIVER, POWERED);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, EnumFacing.byIndex(meta & 7))
            .withProperty(RECEIVER, (meta & 8) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getIndex() | (state.getValue(RECEIVER) ? 8 : 0);
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        return world.getTileEntity(pos) instanceof RedstoneLinkBlockEntity link
            ? state.withProperty(POWERED, link.isLit()) : state;
    }

    /** Dust runs up to a link from every side, as Create's does. */
    @Override
    public boolean canConnectRedstone(IBlockState state, IBlockAccess world, BlockPos pos,
                                      @Nullable EnumFacing side) {
        return side != null;
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new RedstoneLinkBlockEntity();
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return switch (state.getValue(FACING)) {
            case UP -> FLOOR_SHAPE;
            case DOWN -> CEILING_SHAPE;
            default -> WALL_SHAPES.get(state.getValue(FACING)).bounds();
        };
    }

    private static boolean canSurvive(World world, BlockPos pos, EnumFacing facing) {
        BlockPos support = pos.offset(facing.getOpposite());
        return !world.getBlockState(support).getBlock().isReplaceable(world, support);
    }

    @Override
    public boolean canPlaceBlockOnSide(World world, BlockPos pos, EnumFacing side) {
        return super.canPlaceBlockOnSide(world, pos, side) && canSurvive(world, pos, side);
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        return this.getDefaultState().withProperty(FACING, facing);
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        this.updateTransmittedSignal(state, world, pos);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        if (world.isRemote) {
            return;
        }
        EnumFacing facing = state.getValue(FACING);
        if (fromPos.equals(pos.offset(facing.getOpposite())) && !canSurvive(world, pos, facing)) {
            world.destroyBlock(pos, true);
            return;
        }
        if (!world.isUpdateScheduled(pos, this)) {
            world.scheduleUpdate(pos, this, 1);
        }
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        this.updateTransmittedSignal(state, world, pos);
        if (state.getValue(RECEIVER)) {
            return;
        }
        this.updateSelfAndAttached(state, world, pos);
    }

    /** A receiver powers the block it hangs on, so what is around that block has to hear of it. */
    void updateSelfAndAttached(IBlockState state, World world, BlockPos pos) {
        BlockPos attached = pos.offset(state.getValue(FACING).getOpposite());
        world.notifyNeighborsOfStateChange(pos, this, false);
        world.notifyNeighborsOfStateChange(attached, world.getBlockState(attached).getBlock(),
            false);
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        super.breakBlock(world, pos, state);
        if (!Contraption.isLifting()) {
            this.updateSelfAndAttached(state, world, pos);
        }
    }

    public void updateTransmittedSignal(IBlockState state, World world, BlockPos pos) {
        if (world.isRemote || state.getValue(RECEIVER)) {
            return;
        }
        TileEntity blockEntity = world.getTileEntity(pos);
        if (blockEntity instanceof RedstoneLinkBlockEntity link) {
            Boolean panels = link.panelSupport.anyPanelSatisfied();
            if (panels != null) {
                link.transmit(panels ? 15 : getPower(world, state, pos));
            }
        }
    }

    private static int getPower(World world, IBlockState state, BlockPos pos) {
        int power = 0;
        for (EnumFacing side : EnumFacing.VALUES) {
            power = Math.max(world.getRedstonePower(pos.offset(side), side), power);
        }
        for (EnumFacing side : EnumFacing.VALUES) {
            if (state.getValue(FACING).getOpposite() != side) {
                power = Math.max(world.getRedstonePower(pos.offset(side), EnumFacing.UP), power);
            }
        }
        return power;
    }

    @Override
    public boolean canProvidePower(IBlockState state) {
        return state.getValue(RECEIVER);
    }

    @Override
    public int getWeakPower(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        if (!state.getValue(RECEIVER)) {
            return 0;
        }
        TileEntity blockEntity = world.getTileEntity(pos);
        return blockEntity instanceof RedstoneLinkBlockEntity link ? link.getReceivedSignal() : 0;
    }

    @Override
    public int getStrongPower(IBlockState state, IBlockAccess world, BlockPos pos,
                              EnumFacing side) {
        return side == state.getValue(FACING) ? this.getWeakPower(state, world, pos, side) : 0;
    }

    /** Clicking one of the two slots tunes it to the held item, or clears it with an empty hand. */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (!(blockEntity instanceof RedstoneLinkBlockEntity link)) {
            return false;
        }
        ItemStack held = player.getHeldItem(hand);
        if (player.isSneaking()) {
            if (held.isEmpty()) {
                this.toggleMode(state, world, pos);
            }
            return held.isEmpty();
        }
        if (held.getItem() == AllItems.WRENCH.get()
            || held.getItem() == AllItems.LINKED_CONTROLLER.get()) {
            return false;
        }

        Vec3d hit = new Vec3d(hitX, hitY, hitZ);
        boolean second = RedstoneLinkFrequencySlot.isHit(state, true, hit);
        if (player instanceof FakePlayer) {
            // A machine cannot aim, so it gets the nearer slot.
            second = hit.distanceTo(RedstoneLinkFrequencySlot.getLocalOffset(state, true))
                <= hit.distanceTo(RedstoneLinkFrequencySlot.getLocalOffset(state, false));
        } else if (!second && !RedstoneLinkFrequencySlot.isHit(state, false, hit)) {
            return false;
        }
        if (!world.isRemote) {
            link.tuneTo(player, held, second);
            world.playSound(null, pos, SoundEvents.ENTITY_ITEMFRAME_ADD_ITEM, SoundCategory.BLOCKS,
                0.25F, 0.1F);
        }
        return true;
    }

    /** The wrench flips the link between transmitting and receiving. */
    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos,
                                       EnumFacing side, EntityPlayer player) {
        this.toggleMode(state, world, pos);
        return EnumActionResult.SUCCESS;
    }

    private void toggleMode(IBlockState state, World world, BlockPos pos) {
        if (world.isRemote) {
            return;
        }
        boolean receiver = !state.getValue(RECEIVER);
        world.setBlockState(pos, state.withProperty(RECEIVER, receiver));
        TileEntity blockEntity = world.getTileEntity(pos);
        if (blockEntity instanceof RedstoneLinkBlockEntity link) {
            link.onFrequencyModeChanged();
        }
        this.updateTransmittedSignal(world.getBlockState(pos), world, pos);
        this.updateSelfAndAttached(state, world, pos);
        world.playSound(null, pos, SoundEvents.BLOCK_LEVER_CLICK,
            SoundCategory.BLOCKS, 0.3F, receiver ? 0.7F : 0.5F);
    }
}
