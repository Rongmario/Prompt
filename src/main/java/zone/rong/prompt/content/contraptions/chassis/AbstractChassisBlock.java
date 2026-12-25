/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.chassis;

import javax.annotation.Nullable;

import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.contraptions.StructureTransform;
import zone.rong.prompt.content.contraptions.TransformableBlock;
import zone.rong.prompt.foundation.utility.PromptLang;

/**
 * A block a piston or bearing drags its neighbours along with. Which neighbours is the block
 * entity's business; the block's job is the axis it lies on and which of its faces are sticky.
 *
 * <p>Create keeps the sticky faces in the block state. The radial chassis has four of them on top
 * of three axes, which is 48 combinations and does not fit in a metadata byte, so here they live in
 * the block entity and reach the model through {@link #getActualState}. Game logic asks
 * {@link ChassisBlockEntity#isSticky} rather than the state, since only the renderer sees the
 * resolved one.
 */
public abstract class AbstractChassisBlock extends BaseBlock implements TransformableBlock {

    public static final PropertyEnum<EnumFacing.Axis> AXIS =
        PropertyEnum.create("axis", EnumFacing.Axis.class);

    protected AbstractChassisBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(AXIS, EnumFacing.Axis.Y));
    }

    /**
     * The state property a face's stickiness is drawn from, or {@code null} if the face cannot be
     * glued at all.
     */
    public abstract @Nullable PropertyBool getGlueableSide(IBlockState state, EnumFacing face);

    protected boolean glueAllowedOnSide(IBlockAccess world, BlockPos pos, IBlockState state,
                                        EnumFacing side) {
        return true;
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        if (!(world.getTileEntity(pos) instanceof ChassisBlockEntity chassis)) {
            return state;
        }
        for (EnumFacing face : EnumFacing.VALUES) {
            PropertyBool property = this.getGlueableSide(state, face);
            if (property != null) {
                state = state.withProperty(property, chassis.isSticky(face));
            }
        }
        return state;
    }

    /**
     * A slime ball sticks the clicked face. Clicking a face that is already sticky spreads it to
     * every other gluable face, which is Create's shortcut for a whole chassis at once. An empty
     * sneaking hand peels one off, and an empty hand steps the range.
     */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY,
                                    float hitZ) {
        if (!player.capabilities.allowEdit
            || !(world.getTileEntity(pos) instanceof ChassisBlockEntity chassis)) {
            return false;
        }

        ItemStack held = player.getHeldItem(hand);
        boolean slimeBall = held.getItem() == Items.SLIME_BALL;
        PropertyBool clickedSide = this.getGlueableSide(state, facing);

        if (clickedSide == null) {
            return false;
        }

        if (slimeBall && chassis.isSticky(facing)) {
            return this.spreadGlue(world, pos, state, chassis, hitX, hitY, hitZ);
        }

        if (!slimeBall && held.isEmpty() && !player.isSneaking()) {
            if (!world.isRemote) {
                int range = chassis.cycleRange();
                PromptLang.labelled("generic.range", range).sendStatus(player);
            }
            return true;
        }

        if (!slimeBall && !held.isEmpty()) {
            return false;
        }
        if (chassis.isSticky(facing) == slimeBall) {
            return false;
        }
        if (!this.glueAllowedOnSide(world, pos, state, facing)) {
            return false;
        }
        if (world.isRemote) {
            world.spawnParticle(EnumParticleTypes.SLIME, pos.getX() + hitX, pos.getY() + hitY,
                pos.getZ() + hitZ, 0, 0, 0);
            return true;
        }

        chassis.setSticky(facing, slimeBall);
        return true;
    }

    private boolean spreadGlue(World world, BlockPos pos, IBlockState state,
                               ChassisBlockEntity chassis, float hitX, float hitY, float hitZ) {
        if (world.isRemote) {
            world.spawnParticle(EnumParticleTypes.SLIME, pos.getX() + hitX, pos.getY() + hitY,
                pos.getZ() + hitZ, 0, 0, 0);
            return true;
        }
        for (EnumFacing face : EnumFacing.VALUES) {
            if (this.getGlueableSide(state, face) == null || chassis.isSticky(face)) {
                continue;
            }
            if (this.glueAllowedOnSide(world, pos, state, face)) {
                chassis.setSticky(face, true);
            }
        }
        return true;
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta, EntityLivingBase placer,
                                            EnumHand hand) {
        return this.getDefaultState().withProperty(AXIS, facing.getAxis());
    }

    /**
     * Only the axis is in the state, so only the axis turns. The block entity rewrites its own
     * sticky faces through {@link ChassisBlockEntity#transform}.
     */
    @Override
    public IBlockState transform(IBlockState state, StructureTransform transform) {
        if (transform.rotationAxis == null || transform.rotationAxis == EnumFacing.Axis.Y) {
            return state.withRotation(transform.rotation);
        }
        return state.withProperty(AXIS, transform.rotateAxis(state.getValue(AXIS)));
    }

    @Override
    public IBlockState withRotation(IBlockState state, Rotation rotation) {
        EnumFacing.Axis axis = state.getValue(AXIS);
        if (axis.isVertical() || rotation == Rotation.NONE || rotation == Rotation.CLOCKWISE_180) {
            return state;
        }
        return state.withProperty(AXIS,
            axis == EnumFacing.Axis.X ? EnumFacing.Axis.Z : EnumFacing.Axis.X);
    }

    @Override
    public IBlockState withMirror(IBlockState state, Mirror mirror) {
        return state;
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new ChassisBlockEntity();
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, this.stateProperties());
    }

    /**
     * Declared so {@link #createBlockState} can run before a subclass's own fields exist, which is
     * when {@code Block}'s constructor calls it.
     */
    protected IProperty<?>[] stateProperties() {
        return new IProperty<?>[] { AXIS };
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(AXIS,
            EnumFacing.Axis.values()[Math.min(meta, 2)]);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(AXIS).ordinal();
    }
}
