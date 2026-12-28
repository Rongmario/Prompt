/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.simpleRelays.encased;

import zone.rong.prompt.backport.block.Surroundings;
import net.minecraft.util.EnumActionResult;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import java.util.function.Supplier;

import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.kinetics.base.IRotate;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.content.kinetics.base.SimpleKineticBlockEntity;
import zone.rong.prompt.content.kinetics.simpleRelays.ICogWheel;
import zone.rong.prompt.foundation.utility.AxisHelper;

/**
 * A cogwheel inside a casing. It still meshes sideways like a bare cogwheel, and each end only
 * relays rotation when that end has a shaft.
 */
public class EncasedCogwheelBlock extends RotatedPillarKineticBlock implements ICogWheel {

    public static final PropertyBool TOP_SHAFT = PropertyBool.create("top_shaft");
    public static final PropertyBool BOTTOM_SHAFT = PropertyBool.create("bottom_shaft");

    protected final boolean large;

    private final Supplier<Block> casing;

    public EncasedCogwheelBlock(BlockProperties properties, boolean large, Supplier<Block> casing) {
        super(properties);
        this.large = large;
        this.casing = casing;
        this.setDefaultState(this.getDefaultState()
            .withProperty(TOP_SHAFT, false)
            .withProperty(BOTTOM_SHAFT, false));
    }

    public Block getCasing() {
        return this.casing.get();
    }

    @Override
    public boolean isLargeCog() {
        return this.large;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return Surroundings.container(this, AXIS, TOP_SHAFT, BOTTOM_SHAFT);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(AXIS, AxisHelper.AXES[(meta & 3) % AxisHelper.AXES.length])
            .withProperty(TOP_SHAFT, (meta & 4) != 0)
            .withProperty(BOTTOM_SHAFT, (meta & 8) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(AXIS).ordinal()
            | (state.getValue(TOP_SHAFT) ? 4 : 0)
            | (state.getValue(BOTTOM_SHAFT) ? 8 : 0);
    }

    /**
     * Only the end that has a shaft connects, which is what the two properties are for.
     */
    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing face) {
        return face.getAxis() == state.getValue(AXIS) && state.getValue(shaftFor(face));
    }

    @Override
    public boolean areStatesKineticallyEquivalent(IBlockState oldState, IBlockState newState) {
        if (oldState.getBlock() instanceof EncasedCogwheelBlock
            && newState.getBlock() instanceof EncasedCogwheelBlock) {
            if (oldState.getValue(TOP_SHAFT) != newState.getValue(TOP_SHAFT)
                || oldState.getValue(BOTTOM_SHAFT) != newState.getValue(BOTTOM_SHAFT)) {
                return false;
            }
        }
        return super.areStatesKineticallyEquivalent(oldState, newState);
    }

    /**
     * Lines up with a small cogwheel it was placed against, so the two mesh instead of sitting at
     * right angles.
     */
    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta, EntityLivingBase placer,
                                            EnumHand hand) {
        IBlockState placedOn = world.getBlockState(pos.offset(facing.getOpposite()));
        IBlockState state = super.getStateForPlacement(world, pos, facing, hitX, hitY, hitZ, meta, placer, hand);
        if (ICogWheel.isSmallCog(placedOn)) {
            return state.withProperty(AXIS, ((IRotate) placedOn.getBlock()).getRotationAxis(placedOn));
        }
        return state;
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos,
                                  EntityPlayer player) {
        if (target.sideHit.getAxis() == this.getRotationAxis(state)) {
            return new ItemStack(this.getCasing());
        }
        return (this.large ? AllBlocks.LARGE_COGWHEEL : AllBlocks.COGWHEEL).asStack();
    }

    @Override
    public IBlockState withRotation(IBlockState state, Rotation rotation) {
        return super.withRotation(swapShaftsForRotation(state, rotation, EnumFacing.Axis.Y), rotation);
    }

    @Override
    public IBlockState withMirror(IBlockState state, Mirror mirror) {
        EnumFacing.Axis axis = state.getValue(AXIS);
        if (axis == EnumFacing.Axis.X && mirror == Mirror.FRONT_BACK
            || axis == EnumFacing.Axis.Z && mirror == Mirror.LEFT_RIGHT) {
            return swapShafts(state);
        }
        return state;
    }

    /** Takes the casing off and leaves the cogwheel turning. */
    @Override
    public EnumActionResult onSneakWrenched(IBlockState state, World world, BlockPos pos,
                                            EntityPlayer player) {
        if (!world.isRemote) {
            world.playEvent(2001, pos, Block.getStateId(state));
            KineticBlockEntity.switchToBlockState(world, pos,
                (this.large ? AllBlocks.LARGE_COGWHEEL : AllBlocks.COGWHEEL).getDefaultState().withProperty(AXIS, state.getValue(AXIS)));
        }
        return EnumActionResult.SUCCESS;
    }

    /** A wrench on either end opens or closes the shaft there. */
    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos, EnumFacing face,
                                       EntityPlayer player) {
        if (face.getAxis() != state.getValue(AXIS)) {
            return super.onWrenched(state, world, pos, face, player);
        }
        if (!world.isRemote) {
            KineticBlockEntity.switchToBlockState(world, pos, state.cycleProperty(shaftFor(face)));
            IWrenchable.playRotateSound(world, pos);
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    public IBlockState getRotatedBlockState(IBlockState state, EnumFacing face) {
        return super.getRotatedBlockState(
            swapShaftsForRotation(state, Rotation.CLOCKWISE_90, face.getAxis()), face);
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new SimpleKineticBlockEntity();
    }

    public static IBlockState swapShafts(IBlockState state) {
        boolean top = state.getValue(TOP_SHAFT);
        return state.withProperty(TOP_SHAFT, state.getValue(BOTTOM_SHAFT))
            .withProperty(BOTTOM_SHAFT, top);
    }

    /**
     * Turning about an axis the cogwheel does not point along can put its top end at the bottom,
     * so the two shaft flags change places.
     */
    public static IBlockState swapShaftsForRotation(IBlockState state, Rotation rotation,
                                                    EnumFacing.Axis rotationAxis) {
        EnumFacing.Axis axis = state.getValue(AXIS);
        if (rotation == Rotation.NONE || axis == rotationAxis) {
            return state;
        }
        if (rotation == Rotation.CLOCKWISE_180) {
            return swapShafts(state);
        }
        boolean clockwise = rotation == Rotation.CLOCKWISE_90;
        boolean swap = switch (rotationAxis) {
            case X -> axis == EnumFacing.Axis.Z && !clockwise || axis == EnumFacing.Axis.Y && clockwise;
            case Y -> axis == EnumFacing.Axis.X && !clockwise || axis == EnumFacing.Axis.Z && clockwise;
            case Z -> axis == EnumFacing.Axis.Y && !clockwise || axis == EnumFacing.Axis.X && clockwise;
        };
        return swap ? swapShafts(state) : state;
    }

    public static PropertyBool shaftFor(EnumFacing face) {
        return face.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE ? TOP_SHAFT : BOTTOM_SHAFT;
    }
}
