/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.crafter;

import zone.rong.prompt.backport.block.Surroundings;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import zone.rong.prompt.AllItems;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.content.kinetics.simpleRelays.ICogWheel;
import zone.rong.prompt.foundation.utility.AngleHelper;
import zone.rong.prompt.foundation.utility.Pointing;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * The mechanical crafter. Its facing is the side it is worked from, and POINTING says which
 * neighbour it passes its items to. It is a cogwheel all round, so crafters side by side drive each
 * other.
 */
public class MechanicalCrafterBlock extends HorizontalKineticBlock implements ICogWheel, IWrenchable {

    public static final PropertyEnum<Pointing> POINTING =
        PropertyEnum.create("pointing", Pointing.class);

    public MechanicalCrafterBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(HORIZONTAL_FACING, EnumFacing.NORTH)
            .withProperty(POINTING, Pointing.UP));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return Surroundings.container(this, HORIZONTAL_FACING, POINTING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(HORIZONTAL_FACING, EnumFacing.byHorizontalIndex(meta & 3))
            .withProperty(POINTING, Pointing.values()[flipSideways((meta >> 2) & 3)]);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(HORIZONTAL_FACING).getHorizontalIndex()
            | flipSideways(state.getValue(POINTING).ordinal()) << 2;
    }

    /**
     * The metadata counts clockwise from up, and {@link Pointing} the other way. This keeps the
     * crafters of existing worlds pointing where they did.
     */
    private static int flipSideways(int pointing) {
        return (4 - pointing) % 4;
    }

    @Override
    public EnumFacing.Axis getRotationAxis(IBlockState state) {
        return state.getValue(HORIZONTAL_FACING).getAxis();
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new MechanicalCrafterBlockEntity();
    }

    /** Placed against another crafter it joins that one's facing and points along the face. */
    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        IBlockState placedOn = world.getBlockState(pos.offset(facing.getOpposite()));
        boolean sneaking = placer != null && placer.isSneaking();

        if (placedOn.getBlock() == this && !sneaking) {
            EnumFacing otherFacing = placedOn.getValue(HORIZONTAL_FACING);
            return this.getDefaultState()
                .withProperty(HORIZONTAL_FACING, otherFacing)
                .withProperty(POINTING, pointingFromFacing(facing, otherFacing));
        }

        EnumFacing preferred = getPreferredHorizontalFacing(world, pos);
        EnumFacing blockFacing = preferred != null ? preferred
            : placer == null ? EnumFacing.NORTH : placer.getHorizontalFacing().getOpposite();
        IBlockState state = this.getDefaultState().withProperty(HORIZONTAL_FACING, blockFacing);
        return facing == blockFacing ? state
            : state.withProperty(POINTING, pointingFromFacing(facing, blockFacing));
    }

    public static Pointing pointingFromFacing(EnumFacing pointingFace, EnumFacing blockFacing) {
        boolean positive =
            blockFacing.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE;
        Pointing pointing = pointingFace == EnumFacing.DOWN ? Pointing.UP : Pointing.DOWN;
        if (pointingFace == EnumFacing.EAST) {
            pointing = positive ? Pointing.LEFT : Pointing.RIGHT;
        }
        if (pointingFace == EnumFacing.WEST) {
            pointing = positive ? Pointing.RIGHT : Pointing.LEFT;
        }
        if (pointingFace == EnumFacing.NORTH) {
            pointing = positive ? Pointing.LEFT : Pointing.RIGHT;
        }
        if (pointingFace == EnumFacing.SOUTH) {
            pointing = positive ? Pointing.RIGHT : Pointing.LEFT;
        }
        return pointing;
    }

    /** Which neighbour the crafter hands its grid to. */
    public static EnumFacing getTargetDirection(IBlockState state) {
        if (!(state.getBlock() instanceof MechanicalCrafterBlock)) {
            return EnumFacing.UP;
        }
        EnumFacing facing = state.getValue(HORIZONTAL_FACING);
        Pointing pointing = state.getValue(POINTING);
        Vec3d target = new Vec3d(0, 1, 0);
        target = VecHelper.rotate(target, -pointing.getXRotation(), EnumFacing.Axis.Z);
        target = VecHelper.rotate(target, AngleHelper.horizontalAngle(facing),
            EnumFacing.Axis.Y);
        return EnumFacing.getFacingFromVector((float) target.x, (float) target.y,
            (float) target.z);
    }

    /** A wrench on the working face steps where the crafter points. */
    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos,
                                       EnumFacing side, EntityPlayer player) {
        if (side != state.getValue(HORIZONTAL_FACING)) {
            return EnumActionResult.PASS;
        }
        if (!world.isRemote) {
            KineticBlockEntity.switchToBlockState(world, pos, state.cycleProperty(POINTING));
        }
        return EnumActionResult.SUCCESS;
    }

    /**
     * The working face takes ingredients for every joined slot, gives one back, or ejects the grid
     * when the chain is running. A slot cover goes on and comes off here too.
     */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (!(blockEntity instanceof MechanicalCrafterBlockEntity crafter)
            || facing != state.getValue(HORIZONTAL_FACING)) {
            return false;
        }
        ItemStack held = player.getHeldItem(hand);
        boolean wrench = held.getItem() == AllItems.WRENCH.get();
        boolean bareHand = held.isEmpty() && hand == EnumHand.MAIN_HAND;

        if (!crafter.isIdle() && !wrench) {
            if (!world.isRemote) {
                crafter.ejectWholeGrid();
            }
            return true;
        }

        if (crafter.isIdle() && !held.isEmpty() && !wrench) {
            if (held.getItem() == AllItems.CRAFTER_SLOT_COVER.get()) {
                if (crafter.covered || crafter.craftingItemPresent()) {
                    return false;
                }
                if (!world.isRemote) {
                    crafter.covered = true;
                    crafter.notifyUpdate();
                    if (!player.isCreative()) {
                        held.shrink(1);
                    }
                }
                return true;
            }
            if (!world.isRemote) {
                IItemHandler slots =
                    crafter.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, facing);
                ItemStack remainder = ItemHandlerHelper.insertItem(slots, held.copy(), false);
                if (remainder.getCount() != held.getCount()) {
                    world.playSound(null, pos, SoundEvents.ENTITY_ITEMFRAME_ADD_ITEM,
                        SoundCategory.BLOCKS, 0.25F, 0.5F);
                    if (!player.isCreative()) {
                        player.setHeldItem(hand, remainder);
                    }
                }
            }
            return true;
        }

        ItemStack slotted = crafter.getInventory().getStackInSlot(0);
        if (slotted.isEmpty()) {
            if (!crafter.covered || wrench) {
                return false;
            }
            if (!world.isRemote) {
                crafter.covered = false;
                crafter.notifyUpdate();
                if (!player.isCreative()) {
                    ItemHandlerHelper.giveItemToPlayer(player,
                        new ItemStack(AllItems.CRAFTER_SLOT_COVER.get()));
                }
            }
            return true;
        }
        if (!bareHand && !ItemHandlerHelper.canItemStacksStack(held, slotted)) {
            return false;
        }
        if (!world.isRemote) {
            crafter.getInventory().setStackInSlot(0, ItemStack.EMPTY);
            ItemHandlerHelper.giveItemToPlayer(player, slotted);
        }
        return true;
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (!world.isRemote && blockEntity instanceof MechanicalCrafterBlockEntity crafter) {
            if (crafter.covered) {
                spawnAsEntity(world, pos, new ItemStack(AllItems.CRAFTER_SLOT_COVER.get()));
            }
            crafter.eject();
            for (EnumFacing side : EnumFacing.VALUES) {
                MechanicalCrafterBlockEntity other =
                    RecipeGridHandler.getCrafter(world, pos.offset(side));
                if (other != null && other.getConnectedInput().controllerOf(other.getPos())
                    .equals(crafter.getConnectedInput().controllerOf(pos))) {
                    ConnectedInput.toggleConnection(world, pos, other.getPos());
                }
            }
        }
        super.breakBlock(world, pos, state);
    }

    @Override
    public float getParticleInitialRadius(IBlockState state) {
        return 0.75F;
    }

    @Override
    public float getParticleTargetRadius(IBlockState state) {
        return 0.85F;
    }
}
