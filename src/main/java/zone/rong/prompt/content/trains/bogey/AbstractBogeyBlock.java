/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.bogey;

import net.minecraft.util.ResourceLocation;
import zone.rong.prompt.content.trains.track.TrackMaterial;
import java.util.EnumSet;
import java.util.Random;

import javax.annotation.Nullable;

import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.EnumActionResult;
import net.minecraft.nbt.NBTTagCompound;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.trains.bogey.BogeySizes.BogeySize;

/**
 * A pair of wheels a carriage rests on. Where the carriage sits on the track, and how far apart
 * its two points of contact are, comes from here.
 *
 * <p>Its state holds only the axis the track runs along. Create also waterlogs a bogey, which
 * 1.12.2 has no notion of.
 */
public abstract class AbstractBogeyBlock extends BaseBlock implements IWrenchable {

    public static final PropertyEnum<EnumFacing.Axis> AXIS =
        PropertyEnum.create("axis", EnumFacing.Axis.class, EnumFacing.Axis.X, EnumFacing.Axis.Z);

    private static final EnumSet<EnumFacing> STICKY_X =
        EnumSet.of(EnumFacing.EAST, EnumFacing.WEST);
    private static final EnumSet<EnumFacing> STICKY_Z =
        EnumSet.of(EnumFacing.SOUTH, EnumFacing.NORTH);

    private final BogeySize size;

    protected AbstractBogeyBlock(BlockProperties properties, BogeySize size) {
        super(properties);
        this.size = size;
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(AXIS, EnumFacing.Axis.Z));
    }

    public BogeySize getSize() {
        return this.size;
    }

    public abstract BogeyStyle getDefaultStyle();

    /** The distance between the two wheel contact points, along the track. */
    public abstract double getWheelPointSpacing();

    public abstract double getWheelRadius();

    /** Where a coupling to the next carriage attaches, relative to the bogey. */
    public abstract Vec3d getConnectorAnchorOffset();

    public boolean allowsSingleBogeyCarriage() {
        return true;
    }

    /** Create keeps bogey block entities out of a train's captured blocks, and so does Prompt. */
    public boolean captureBlockEntityForTrain() {
        return false;
    }

    public EnumFacing getBogeyUpDirection() {
        return EnumFacing.UP;
    }

    public boolean isTrackAxisAlongFirstCoordinate(IBlockState state) {
        return state.getValue(AXIS) == EnumFacing.Axis.X;
    }

    public @Nullable IBlockState getMatchingBogey(EnumFacing upDirection, boolean axisAlongFirst) {
        if (upDirection != EnumFacing.UP) {
            return null;
        }
        return this.getDefaultState()
            .withProperty(AXIS, axisAlongFirst ? EnumFacing.Axis.X : EnumFacing.Axis.Z);
    }

    /**
     * The faces a structure may be glued to. A bogey holds the carriage along the track, never
     * across it.
     */
    public EnumSet<EnumFacing> getStickySurfaces(IBlockAccess world, BlockPos pos,
                                                 IBlockState state) {
        return state.getValue(AXIS) == EnumFacing.Axis.X ? STICKY_X : STICKY_Z;
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        EnumFacing horizontal = placer == null ? EnumFacing.NORTH : placer.getHorizontalFacing();
        return this.getDefaultState().withProperty(AXIS, horizontal.rotateY().getAxis());
    }

    @Override
    public IBlockState withRotation(IBlockState state, Rotation rotation) {
        return switch (rotation) {
            case CLOCKWISE_90, COUNTERCLOCKWISE_90 -> state.withProperty(AXIS,
                state.getValue(AXIS) == EnumFacing.Axis.X ? EnumFacing.Axis.Z : EnumFacing.Axis.X);
            default -> state;
        };
    }

    /** A wrench swaps the bogey for the next size of its style. */
    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos,
                                       EnumFacing face, EntityPlayer player) {
        if (world.isRemote
            || !(world.getTileEntity(pos) instanceof AbstractBogeyBlockEntity bogey)) {
            return EnumActionResult.SUCCESS;
        }
        AbstractBogeyBlock next = bogey.getStyle().getNextBlock(this.size);
        if (next == this) {
            player.sendStatusMessage(
                new TextComponentTranslation("prompt.bogey.style.no_other_sizes"), true);
            return EnumActionResult.SUCCESS;
        }
        NBTTagCompound data = bogey.getBogeyData();
        world.setBlockState(pos, next.getDefaultState().withProperty(AXIS, state.getValue(AXIS)));
        if (world.getTileEntity(pos) instanceof AbstractBogeyBlockEntity replaced) {
            replaced.setBogeyData(data);
            replaced.notifyUpdate();
        }
        IWrenchable.playRotateSound(world, pos);
        return EnumActionResult.SUCCESS;
    }

    /** Both bogey sizes are built out of one casing, and both give it back. */
    @Override
    public ItemStack getItem(World world, BlockPos pos, IBlockState state) {
        return new ItemStack(AllBlocks.RAILWAY_CASING.get());
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world,
                                  BlockPos pos, EntityPlayer player) {
        return new ItemStack(AllBlocks.RAILWAY_CASING.get());
    }

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return Item.getItemFromBlock(AllBlocks.RAILWAY_CASING.get());
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, AXIS);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(AXIS,
            (meta & 1) == 0 ? EnumFacing.Axis.Z : EnumFacing.Axis.X);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(AXIS) == EnumFacing.Axis.X ? 1 : 0;
    }

    /** Whether a station or casing may hang this bogey under its track. Prompt's own do not. */
    public boolean canBeUpsideDown() {
        return false;
    }

    public boolean isUpsideDown(IBlockState state) {
        return false;
    }

    /** The state to place, hanging or not. */
    public IBlockState getVersion(IBlockState state, boolean upsideDown) {
        return state;
    }

    /** The type of track this bogey's wheels ride. */
    public ResourceLocation getTrackType(BogeyStyle style) {
        return TrackMaterial.STANDARD;
    }
}
