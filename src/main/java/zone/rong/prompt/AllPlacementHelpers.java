/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockDirectional;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.BlockLadder;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import org.jetbrains.annotations.Nullable;
import zone.rong.prompt.content.contraptions.actors.AttachedActorBlock;
import zone.rong.prompt.content.contraptions.bearing.SailBlock;
import zone.rong.prompt.content.contraptions.piston.MechanicalPistonBlock;
import zone.rong.prompt.content.contraptions.piston.PistonExtensionPoleBlock;
import zone.rong.prompt.content.decoration.copycat.CopycatStepBlock;
import zone.rong.prompt.content.decoration.girder.GirderBlock;
import zone.rong.prompt.content.decoration.girder.GirderEncasedShaftBlock;
import zone.rong.prompt.content.decoration.palettes.MetalLadderBlock;
import zone.rong.prompt.content.decoration.palettes.ScaffoldBlock;
import zone.rong.prompt.content.kinetics.base.AbstractSimpleShaftBlock;
import zone.rong.prompt.content.kinetics.base.DirectionalAxisKineticBlock;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.base.HorizontalAxisKineticBlock;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;
import zone.rong.prompt.content.kinetics.base.IRotate;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.content.kinetics.gantry.GantryShaftBlock;
import zone.rong.prompt.content.kinetics.saw.SawBlockEntity;
import zone.rong.prompt.content.kinetics.simpleRelays.CogWheelBlock;
import zone.rong.prompt.content.kinetics.simpleRelays.ICogWheel;
import zone.rong.prompt.content.kinetics.steamEngine.PoweredShaftBlock;
import zone.rong.prompt.content.kinetics.steamEngine.SteamEngineBlock;
import zone.rong.prompt.content.logistics.tableCloth.TableClothBlock;
import zone.rong.prompt.content.trains.display.FlapDisplayBlock;
import zone.rong.prompt.foundation.placement.PlacementHelper;
import zone.rong.prompt.foundation.placement.PlacementHelpers;
import zone.rong.prompt.foundation.placement.PlacementOffset;

/** Every placement helper, in the order a click tries them. */
public final class AllPlacementHelpers {

    /** Half the width of a shaft through a cogwheel, with room for a click on its face. */
    private static final double SHAFT_RADIUS = 2 / 16.0D + 0.001D;

    public static final List<PlacementHelper> ALL = List.of(
        new PlacementHelper(held -> held instanceof TableClothBlock,
            state -> state.getBlock() instanceof TableClothBlock,
            PlacementHelpers.beside(state -> EnumFacing.Axis.Y)),
        cog(false),
        cog(true),
        new PlacementHelper(
            held -> held instanceof AbstractSimpleShaftBlock,
            state -> AllBlocks.SHAFT.has(state) || AllBlocks.POWERED_SHAFT.has(state),
            AllPlacementHelpers::extendShaft),
        new PlacementHelper(
            held -> held == AllBlocks.SHAFT.get(),
            state -> state.getBlock() instanceof SteamEngineBlock,
            AllPlacementHelpers::shaftForEngine),
        new PlacementHelper(
            held -> held == AllBlocks.LARGE_COGWHEEL.get(),
            AllBlocks.ROTATION_SPEED_CONTROLLER::has,
            AllPlacementHelpers::cogOnController),
        same(AllBlocks.PISTON_EXTENSION_POLE::get, PlacementHelpers.pole(MechanicalPistonBlock::isExtensionPole,
            state -> state.getValue(PistonExtensionPoleBlock.FACING).getAxis(), PistonExtensionPoleBlock.FACING)),
        same(AllBlocks.GANTRY_SHAFT::get, PlacementHelpers.pole(AllBlocks.GANTRY_SHAFT::has,
            state -> state.getValue(DirectionalKineticBlock.FACING).getAxis(),
            DirectionalKineticBlock.FACING, GantryShaftBlock.POWERED)),
        same(AllBlocks.MECHANICAL_ROLLER::get, PlacementHelpers.pole(AllBlocks.MECHANICAL_ROLLER::has,
            state -> state.getValue(AttachedActorBlock.FACING).rotateY().getAxis(), AttachedActorBlock.FACING)),
        same(AllBlocks.COPYCAT_STEP::get, PlacementHelpers.pole(AllBlocks.COPYCAT_STEP::has,
            state -> state.getValue(CopycatStepBlock.FACING).rotateY().getAxis(),
            CopycatStepBlock.FACING, CopycatStepBlock.TOP)),
        same(AllBlocks.COPYCAT_PANEL::get, PlacementHelpers.beside(
            state -> state.getValue(BlockDirectional.FACING).getAxis(), BlockDirectional.FACING)),
        new PlacementHelper(
            held -> held instanceof SailBlock,
            state -> state.getBlock() instanceof SailBlock,
            PlacementHelpers.beside(state -> state.getValue(SailBlock.FACING).getAxis(), SailBlock.FACING)),
        same(AllBlocks.MECHANICAL_DRILL::get, PlacementHelpers.beside(
            state -> state.getValue(DirectionalKineticBlock.FACING).getAxis(), DirectionalKineticBlock.FACING)),
        same(AllBlocks.DEPLOYER::get, PlacementHelpers.beside(
            state -> state.getValue(DirectionalKineticBlock.FACING).getAxis(),
            DirectionalKineticBlock.FACING, DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE)),
        same(AllBlocks.MECHANICAL_SAW::get, AllPlacementHelpers::saw),
        new PlacementHelper(
            held -> held instanceof TableClothBlock,
            state -> state.getBlock() instanceof TableClothBlock,
            PlacementHelpers.beside(state -> EnumFacing.Axis.Y)),
        same(AllBlocks.DISPLAY_BOARD::get, AllPlacementHelpers::displayBoard),
        new PlacementHelper(
            held -> held instanceof GirderBlock,
            state -> state.getBlock() instanceof GirderBlock || state.getBlock() instanceof GirderEncasedShaftBlock,
            AllPlacementHelpers::girder),
        new PlacementHelper(
            held -> held instanceof ScaffoldBlock,
            state -> state.getBlock() instanceof ScaffoldBlock,
            AllPlacementHelpers::scaffold),
        new PlacementHelper(
            held -> held instanceof MetalLadderBlock,
            state -> state.getBlock() instanceof BlockLadder,
            AllPlacementHelpers::ladder));

    private AllPlacementHelpers() {}

    /** A helper for extending a block with more of itself. */
    private static PlacementHelper same(java.util.function.Supplier<? extends Block> block,
                                        PlacementHelper.Finder finder) {
        return new PlacementHelper(held -> held == block.get(), state -> state.getBlock() == block.get(), finder);
    }

    private static PlacementHelper cog(boolean large) {
        return new PlacementHelper(
            held -> held instanceof CogWheelBlock cog && cog.isLargeCog() == large,
            state -> state.getBlock() instanceof ICogWheel,
            (click, held) -> large ? largeCog(click, held) : smallCog(click, held));
    }

    /** A small cogwheel goes straight beside another small one. */
    private static @Nullable PlacementOffset smallCog(PlacementHelper.Click click, Block held) {
        if (hitsShaft(click)) {
            return null;
        }
        if (ICogWheel.isLargeCog(click.state())) {
            return diagonalCog(click, held);
        }
        EnumFacing.Axis axis = axisOf(click.state());
        for (EnumFacing side : click.sides(side -> side.getAxis() != axis)) {
            BlockPos target = click.pos().offset(side);
            if (click.isFree(target) && CogWheelBlock.isValidPosition(false, click.world(), target, axis)) {
                return new PlacementOffset(target, held.getDefaultState()
                    .withProperty(RotatedPillarKineticBlock.AXIS, axis));
            }
        }
        return null;
    }

    /** A large cogwheel meets another large one at a right angle, one block off to the side. */
    private static @Nullable PlacementOffset largeCog(PlacementHelper.Click click, Block held) {
        if (hitsShaft(click)) {
            return null;
        }
        if (!ICogWheel.isLargeCog(click.state())) {
            return diagonalCog(click, held);
        }
        EnumFacing.Axis axis = axisOf(click.state());
        EnumFacing along = click.sides(side -> side.getAxis() == axis).get(0);
        for (EnumFacing side : click.sides(side -> side.getAxis() != axis)) {
            BlockPos target = click.pos().offset(side).offset(along);
            if (click.isFree(target) && CogWheelBlock.isValidPosition(true, click.world(), target, side.getAxis())) {
                return new PlacementOffset(target, held.getDefaultState()
                    .withProperty(RotatedPillarKineticBlock.AXIS, side.getAxis()));
            }
        }
        return null;
    }

    /** A cogwheel of the other size meshes diagonally. */
    private static @Nullable PlacementOffset diagonalCog(PlacementHelper.Click click, Block held) {
        EnumFacing.Axis axis = axisOf(click.state());
        EnumFacing closest = click.sides(side -> side.getAxis() != axis).get(0);
        for (EnumFacing side : click.sides(side -> side.getAxis() != axis && side.getAxis() != closest.getAxis())) {
            BlockPos target = click.pos().offset(side).offset(closest);
            if (click.isFree(target) && CogWheelBlock.isValidPosition(ICogWheel.isLargeCog(click.state()),
                click.world(), target, axis)) {
                return new PlacementOffset(target, held.getDefaultState()
                    .withProperty(RotatedPillarKineticBlock.AXIS, axis));
            }
        }
        return null;
    }

    /** A click on the shaft through a cogwheel extends the shaft line and not the gear train. */
    private static boolean hitsShaft(PlacementHelper.Click click) {
        EnumFacing.Axis axis = axisOf(click.state());
        Vec3d hit = click.hit().subtract(click.pos().getX() + 0.5, click.pos().getY() + 0.5,
            click.pos().getZ() + 0.5);
        return (axis == EnumFacing.Axis.X || Math.abs(hit.x) <= SHAFT_RADIUS)
            && (axis == EnumFacing.Axis.Y || Math.abs(hit.y) <= SHAFT_RADIUS)
            && (axis == EnumFacing.Axis.Z || Math.abs(hit.z) <= SHAFT_RADIUS);
    }

    private static EnumFacing.Axis axisOf(IBlockState state) {
        return ((IRotate) state.getBlock()).getRotationAxis(state);
    }

    private static @Nullable PlacementOffset extendShaft(PlacementHelper.Click click, Block held) {
        PlacementOffset offset = PlacementHelpers.pole(
            state -> state.getBlock() instanceof AbstractSimpleShaftBlock,
            state -> state.getValue(RotatedPillarKineticBlock.AXIS), RotatedPillarKineticBlock.AXIS)
            .find(click, held);
        if (offset == null || held instanceof CogWheelBlock cog && !CogWheelBlock.isValidPosition(cog.isLargeCog(),
            click.world(), offset.pos(), offset.state().getValue(RotatedPillarKineticBlock.AXIS))) {
            return null;
        }
        if (held == AllBlocks.SHAFT.get()
            && PoweredShaftBlock.stillValid(offset.state(), click.world(), offset.pos())) {
            return new PlacementOffset(offset.pos(), PoweredShaftBlock.getEquivalent(offset.state()));
        }
        return offset;
    }

    private static @Nullable PlacementOffset shaftForEngine(PlacementHelper.Click click, Block held) {
        BlockPos target = SteamEngineBlock.getShaftPos(click.state(), click.pos());
        if (!click.isFree(target)) {
            return null;
        }
        Vec3d look = click.player().getLookVec();
        EnumFacing.Axis engine = click.state().getValue(SteamEngineBlock.FACING).getAxis();
        EnumFacing.Axis axis = Arrays.stream(EnumFacing.VALUES)
            .filter(side -> side.getAxis() != engine)
            .max(Comparator.comparingDouble(side -> look.dotProduct(new Vec3d(side.getDirectionVec()))))
            .orElseThrow()
            .getAxis();
        IBlockState shaft = held.getDefaultState().withProperty(RotatedPillarKineticBlock.AXIS, axis);
        return new PlacementOffset(target, PoweredShaftBlock.getEquivalent(shaft));
    }

    private static @Nullable PlacementOffset cogOnController(PlacementHelper.Click click, Block held) {
        BlockPos target = click.pos().up();
        EnumFacing.Axis axis = click.state().getValue(HorizontalAxisKineticBlock.HORIZONTAL_AXIS)
            == EnumFacing.Axis.X ? EnumFacing.Axis.Z : EnumFacing.Axis.X;
        if (!click.isFree(target) || !CogWheelBlock.isValidPosition(true, click.world(), target, axis)) {
            return null;
        }
        return new PlacementOffset(target, held.getDefaultState()
            .withProperty(RotatedPillarKineticBlock.AXIS, axis));
    }

    /** Which way up a sideways saw cuts is kept by its block entity, so it is copied there. */
    private static @Nullable PlacementOffset saw(PlacementHelper.Click click, Block held) {
        PlacementOffset offset = PlacementHelpers.beside(
            state -> state.getValue(DirectionalKineticBlock.FACING).getAxis(),
            DirectionalKineticBlock.FACING, DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE)
            .find(click, held);
        if (offset == null) {
            return null;
        }
        boolean flipped = click.world().getTileEntity(click.pos()) instanceof SawBlockEntity saw && saw.isFlipped();
        return new PlacementOffset(offset.pos(), offset.state(), world -> {
            if (world.getTileEntity(offset.pos()) instanceof SawBlockEntity saw) {
                saw.setFlipped(flipped);
            }
        });
    }

    /** Extends a girder the way it runs. A pole grows up and down, a crossing whichever way was clicked. */
    private static @Nullable PlacementOffset girder(PlacementHelper.Click click, Block held) {
        for (EnumFacing side : click.sides(side -> runsTowards(click.world(), click.pos(), side))) {
            BlockPos end = click.pos().offset(side);
            int length = 0;
            while (runsTowards(click.world(), end, side)) {
                length++;
                end = end.offset(side);
            }
            if (length < PlacementHelpers.range(click.player()) && click.isFree(end)) {
                return new PlacementOffset(end,
                    ((GirderBlock) held).placed(click.world(), end, side.getAxis()));
            }
        }
        return null;
    }

    private static boolean runsTowards(IBlockAccess world, BlockPos pos, EnumFacing side) {
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof GirderEncasedShaftBlock) {
            return side.getAxis().isHorizontal()
                && side.getAxis() != state.getValue(GirderEncasedShaftBlock.AXIS);
        }
        if (!(state.getBlock() instanceof GirderBlock)) {
            return false;
        }
        IBlockState actual = state.getActualState(world, pos);
        boolean x = actual.getValue(GirderBlock.X);
        boolean z = actual.getValue(GirderBlock.Z);
        return switch (side.getAxis()) {
            case X -> x;
            case Y -> x == z;
            case Z -> z;
        };
    }

    /** The end of the column above, or, from the top of one, the end of the walkway ahead. */
    private static @Nullable PlacementOffset scaffold(PlacementHelper.Click click, Block held) {
        if (click.state().getBlock() != held) {
            return null;
        }
        EnumFacing side = click.face() == EnumFacing.UP ? click.player().getHorizontalFacing() : EnumFacing.UP;
        BlockPos end = click.pos().offset(side);
        for (int length = 0; click.world().getBlockState(end).getBlock() == held; length++) {
            if (length >= PlacementHelpers.range(click.player())) {
                return null;
            }
            end = end.offset(side);
        }
        return click.isFree(end) ? new PlacementOffset(end, held.getDefaultState()) : null;
    }

    /** The end of the ladder above or below, whichever way the player looks. */
    private static @Nullable PlacementOffset ladder(PlacementHelper.Click click, Block held) {
        EnumFacing side = click.player().rotationPitch < 0 ? EnumFacing.UP : EnumFacing.DOWN;
        EnumFacing facing = click.state().getValue(BlockLadder.FACING);
        BlockPos end = click.pos().offset(side);
        for (int length = 0; click.world().getBlockState(end).getBlock() instanceof BlockLadder; length++) {
            if (length >= PlacementHelpers.range(click.player())) {
                return null;
            }
            end = end.offset(side);
        }
        MetalLadderBlock ladder = (MetalLadderBlock) held;
        return click.isFree(end) && ladder.isSupported(click.world(), end, facing)
            ? new PlacementOffset(end, ladder.getDefaultState().withProperty(BlockLadder.FACING, facing)) : null;
    }

    private static @Nullable PlacementOffset displayBoard(PlacementHelper.Click click, Block held) {
        PlacementOffset offset = PlacementHelpers.beside(
            state -> state.getValue(BlockHorizontal.FACING).getAxis(), BlockHorizontal.FACING)
            .find(click, held);
        return offset == null ? null : new PlacementOffset(offset.pos(),
            ((FlapDisplayBlock) held).withNeighbours(click.world(), offset.pos(), offset.state()));
    }
}
