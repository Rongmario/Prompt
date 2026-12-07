/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions.piston;

import static zone.rong.prompt.content.contraptions.piston.MechanicalPistonBlock.isExtensionPole;
import static zone.rong.prompt.content.contraptions.piston.MechanicalPistonBlock.isPiston;
import static zone.rong.prompt.content.contraptions.piston.MechanicalPistonBlock.isPistonHead;
import static zone.rong.prompt.content.contraptions.piston.MechanicalPistonBlock.isStickyPiston;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.block.BlockCarpet;
import net.minecraft.block.BlockPistonExtension;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllContraptionTypes;
import zone.rong.prompt.api.contraption.BlockMovementChecks;
import zone.rong.prompt.api.contraption.ContraptionType;
import zone.rong.prompt.content.contraptions.AssemblyException;
import zone.rong.prompt.content.contraptions.StructureBlockInfo;
import zone.rong.prompt.content.contraptions.TranslatingContraption;
import zone.rong.prompt.content.contraptions.chassis.ChassisBlockEntity;
import zone.rong.prompt.content.contraptions.piston.MechanicalPistonBlock.PistonState;
import zone.rong.prompt.foundation.utility.VecHelper;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/**
 * What a mechanical piston carries: its own poles and head, plus whatever the leading pole is
 * pushing.
 *
 * <p>The poles are collected first, because they decide where the anchor is. The anchor sits one
 * block past the base, so a structure the piston pushes is always in front of the extension, and
 * the extension itself occupies the local positions behind it.
 */
public class PistonContraption extends TranslatingContraption {

    private int extensionLength;
    private int initialExtensionProgress;
    private @Nullable EnumFacing orientation;

    private AxisAlignedBB pistonExtensionCollisionBox = new AxisAlignedBB(BlockPos.ORIGIN);
    private boolean retract;

    public PistonContraption() {}

    public PistonContraption(EnumFacing direction, boolean retract) {
        this.orientation = direction;
        this.retract = retract;
    }

    @Override
    public ContraptionType getType() {
        return AllContraptionTypes.PISTON;
    }

    public int getExtensionLength() {
        return this.extensionLength;
    }

    public int getInitialExtensionProgress() {
        return this.initialExtensionProgress;
    }

    public EnumFacing getOrientation() {
        return this.orientation;
    }

    @Override
    public boolean assemble(World world, BlockPos pos) throws AssemblyException {
        if (this.orientation == null || !this.collectExtensions(world, pos, this.orientation)) {
            return false;
        }

        int poleCount = this.blocks.size();
        EnumFacing pushed = this.retract ? this.orientation.getOpposite() : this.orientation;
        if (!this.searchMovedStructure(world, this.anchor, pushed)) {
            return false;
        }

        // Nothing came along, so the extension's own box is the whole structure.
        this.bounds = poleCount == this.blocks.size() ? this.pistonExtensionCollisionBox
            : this.bounds.union(this.pistonExtensionCollisionBox);
        this.startMoving(world);
        return true;
    }

    /**
     * Walks the poles on both sides of the base. The ones in front only exist when the piston is
     * already extended, and they say how far along its travel it starts.
     */
    private boolean collectExtensions(World world, BlockPos pos, EnumFacing direction)
        throws AssemblyException {
        IBlockState base = world.getBlockState(pos);
        if (!isPiston(base)) {
            return false;
        }

        List<StructureBlockInfo> poles = new ArrayList<>();
        boolean sticky = isStickyPiston(base);
        int inFront = 0;

        BlockPos cursor = pos;
        IBlockState next = world.getBlockState(cursor.offset(direction));

        if (MechanicalPistonBlock.stateOf(world, pos) == PistonState.EXTENDED) {
            while (isPoleAlong(next, direction.getAxis())
                || isPistonHead(next)
                && next.getValue(MechanicalPistonHeadBlock.FACING) == direction) {

                cursor = cursor.offset(direction);
                poles.add(new StructureBlockInfo(cursor, facing(next, direction), null));
                inFront++;

                if (isPistonHead(next)) {
                    break;
                }
                next = world.getBlockState(cursor.offset(direction));
                if (inFront > KineticsConfig.MAX_PISTON_POLES) {
                    throw AssemblyException.tooManyPistonPoles();
                }
            }
        }

        // The base's own local position becomes a head when the piston starts retracted, since
        // that is the plate it is about to push out, and another pole when it is already extended.
        poles.add(new StructureBlockInfo(pos, inFront == 0
            ? AllBlocks.MECHANICAL_PISTON_HEAD.getDefaultState()
                .withProperty(MechanicalPistonHeadBlock.FACING, direction)
                .withProperty(MechanicalPistonHeadBlock.TYPE, sticky
                    ? BlockPistonExtension.EnumPistonType.STICKY
                    : BlockPistonExtension.EnumPistonType.DEFAULT)
            : AllBlocks.PISTON_EXTENSION_POLE.getDefaultState()
                .withProperty(PistonExtensionPoleBlock.FACING, direction), null));

        cursor = pos;
        next = world.getBlockState(cursor.offset(direction.getOpposite()));
        int behind = 0;

        while (isPoleAlong(next, direction.getAxis())) {
            cursor = cursor.offset(direction.getOpposite());
            poles.add(new StructureBlockInfo(cursor, facing(next, direction), null));
            behind++;
            next = world.getBlockState(cursor.offset(direction.getOpposite()));
            if (inFront + behind > KineticsConfig.MAX_PISTON_POLES) {
                throw AssemblyException.tooManyPistonPoles();
            }
        }

        this.anchor = pos.offset(direction, inFront + 1);
        this.extensionLength = behind + inFront;
        this.initialExtensionProgress = inFront;
        this.pistonExtensionCollisionBox = new AxisAlignedBB(
            BlockPos.ORIGIN.offset(direction, -1),
            BlockPos.ORIGIN.offset(direction, -this.extensionLength - 1)).expand(1, 1, 1);

        if (this.extensionLength == 0) {
            throw AssemblyException.noPistonPoles();
        }

        this.bounds = new AxisAlignedBB(0, 0, 0, 0, 0, 0);

        for (StructureBlockInfo pole : poles) {
            BlockPos local = pole.pos().offset(direction, -inFront).subtract(this.anchor);
            this.blocks.put(local, new StructureBlockInfo(local, pole.state(), null));
        }
        this.bumpRevision();
        return true;
    }

    private static boolean isPoleAlong(IBlockState state, EnumFacing.Axis axis) {
        return isExtensionPole(state)
            && state.getValue(PistonExtensionPoleBlock.FACING).getAxis() == axis;
    }

    /** Both poles and heads carry a facing, and both are rewritten to the piston's own. */
    private static IBlockState facing(IBlockState state, EnumFacing direction) {
        return isPistonHead(state)
            ? state.withProperty(MechanicalPistonHeadBlock.FACING, direction)
            : state.withProperty(PistonExtensionPoleBlock.FACING, direction);
    }

    /** The base and its poles stay in the world; only what they push leaves it. */
    @Override
    protected boolean isAnchoringBlockAt(BlockPos pos) {
        return this.pistonExtensionCollisionBox.contains(
            VecHelper.getCenterOf(pos.subtract(this.anchor)));
    }

    /**
     * A piston starts from the block in front of its head rather than from the anchor, and walks
     * forwards until something stops it. Retracting, it only takes the one block the sticky face
     * holds.
     */
    @Override
    protected boolean addToInitialFrontier(World world, BlockPos pos,
                                           @Nullable EnumFacing forcedDirection,
                                           Set<BlockPos> frontier) throws AssemblyException {
        frontier.clear();
        boolean sticky = isStickyPiston(world.getBlockState(pos.offset(this.orientation, -1)));
        boolean retracting = forcedDirection != this.orientation;
        if (retracting && !sticky) {
            return true;
        }

        for (int offset = 0; offset <= ChassisBlockEntity.MAX_RANGE; offset++) {
            if (offset == 1 && retracting) {
                return true;
            }
            BlockPos current = pos.offset(this.orientation, offset + this.initialExtensionProgress);
            if (retracting && (current.getY() < 0 || current.getY() >= world.getHeight())) {
                return true;
            }
            if (!world.isBlockLoaded(current)) {
                throw AssemblyException.unloadedChunk(current);
            }

            IBlockState state = world.getBlockState(current);
            if (!BlockMovementChecks.isMovementNecessary(state, world, current)) {
                return true;
            }
            // A carpet is brittle but still gets pushed, because it is the one brittle block a
            // piston platform is routinely built out of.
            if (BlockMovementChecks.isBrittle(state) && !(state.getBlock() instanceof BlockCarpet)) {
                return true;
            }
            if (isPistonHead(state) && state.getValue(MechanicalPistonHeadBlock.FACING)
                == forcedDirection.getOpposite()) {
                return true;
            }
            if (!BlockMovementChecks.isMovementAllowed(state, world, current)) {
                if (retracting) {
                    return true;
                }
                throw AssemblyException.unmovableBlock(current,
                    String.valueOf(state.getBlock().getRegistryName()));
            }
            if (retracting && state.getBlock().getPushReaction(state) == EnumPushReaction.PUSH_ONLY) {
                return true;
            }

            frontier.add(current);
            if (BlockMovementChecks.isNotSupportive(state, this.orientation)) {
                return true;
            }
        }
        return true;
    }

    /**
     * The extension's local positions start behind the anchor, so everything the search captures is
     * shifted back by however far the piston had already travelled.
     */
    @Override
    public BlockPos toLocalPos(BlockPos globalPos) {
        return globalPos.subtract(this.anchor).offset(this.orientation,
            -this.initialExtensionProgress);
    }

    /**
     * The base itself is not placed back. It never left, and the only thing to do at its position
     * is let it know the extension has landed.
     */
    @Override
    protected boolean customBlockPlacement(World world, BlockPos pos, IBlockState state) {
        BlockPos basePos = this.anchor.offset(this.orientation, -1);
        if (!pos.equals(basePos)) {
            return false;
        }

        TileEntity blockEntity = world.getTileEntity(basePos);
        if (!(blockEntity instanceof MechanicalPistonBlockEntity piston) || piston.isInvalid()) {
            return true;
        }
        if (!isExtensionPole(state) && isPiston(world.getBlockState(basePos))) {
            piston.setPistonState(PistonState.RETRACTED);
        }
        return true;
    }

    @Override
    protected boolean customBlockRemoval(World world, BlockPos pos, IBlockState state) {
        BlockPos basePos = this.anchor.offset(this.orientation, -1);
        if (!pos.equals(basePos) || !isPiston(world.getBlockState(pos))) {
            return false;
        }
        if (world.getTileEntity(pos) instanceof MechanicalPistonBlockEntity piston) {
            piston.setPistonState(PistonState.MOVING);
        }
        return true;
    }

    @Override
    public NBTTagCompound writeNBT(NBTTagCompound tag, boolean spawnPacket) {
        NBTTagCompound written = super.writeNBT(tag, spawnPacket);
        written.setInteger("InitialLength", this.initialExtensionProgress);
        written.setInteger("ExtensionLength", this.extensionLength);
        written.setInteger("Orientation", this.orientation.getIndex());
        return written;
    }

    @Override
    public void readNBT(World world, NBTTagCompound tag, boolean spawnPacket) {
        super.readNBT(world, tag, spawnPacket);
        this.initialExtensionProgress = tag.getInteger("InitialLength");
        this.extensionLength = tag.getInteger("ExtensionLength");
        this.orientation = EnumFacing.byIndex(tag.getInteger("Orientation"));
    }
}
