/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.api.contraption;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockBanner;
import net.minecraft.block.BlockBasePressurePlate;
import net.minecraft.block.BlockBed;
import net.minecraft.block.BlockButton;
import net.minecraft.block.BlockCake;
import net.minecraft.block.BlockCarpet;
import net.minecraft.block.BlockCocoa;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockFlowerPot;
import net.minecraft.block.BlockLadder;
import net.minecraft.block.BlockLever;
import net.minecraft.block.BlockRailBase;
import net.minecraft.block.BlockRedstoneDiode;
import net.minecraft.block.BlockRedstoneWire;
import net.minecraft.block.BlockSign;
import net.minecraft.block.BlockStandingSign;
import net.minecraft.block.BlockTorch;
import net.minecraft.block.BlockTripWire;
import net.minecraft.block.BlockTripWireHook;
import net.minecraft.block.BlockVine;
import net.minecraft.block.BlockWallSign;
import net.minecraft.block.BlockWeb;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.level.block.PropertyLookup;
import zone.rong.prompt.content.contraptions.actors.AttachedActorBlock;
import zone.rong.prompt.content.contraptions.actors.psi.PortableStorageInterfaceBlock;
import zone.rong.prompt.content.contraptions.actors.roller.RollerBlock;
import zone.rong.prompt.content.contraptions.bearing.ClockworkBearingBlockEntity;
import zone.rong.prompt.content.contraptions.bearing.MechanicalBearingBlock;
import zone.rong.prompt.content.contraptions.bearing.MechanicalBearingBlockEntity;
import zone.rong.prompt.content.contraptions.bearing.SailBlock;
import zone.rong.prompt.content.contraptions.chassis.StickerBlock;
import zone.rong.prompt.content.contraptions.mounted.CartAssemblerBlock;
import zone.rong.prompt.content.contraptions.piston.MechanicalPistonBlock;
import zone.rong.prompt.content.contraptions.pulley.PulleyBlock;
import zone.rong.prompt.content.contraptions.pulley.PulleyBlockEntity;
import zone.rong.prompt.content.decoration.placard.PlacardBlock;
import zone.rong.prompt.content.equipment.bell.AbstractBellBlock;
import zone.rong.prompt.content.equipment.clipboard.ClipboardBlock;
import zone.rong.prompt.content.fluids.tank.FluidTankBlock;
import zone.rong.prompt.content.fluids.tank.FluidTankBlockEntity;
import zone.rong.prompt.content.kinetics.crank.HandCrankBlock;
import zone.rong.prompt.content.kinetics.drill.DrillBlock;
import zone.rong.prompt.content.kinetics.fan.NozzleBlock;
import zone.rong.prompt.content.kinetics.saw.SawBlock;
import zone.rong.prompt.content.kinetics.steamWhistle.WhistleBlock;
import zone.rong.prompt.content.kinetics.steamWhistle.WhistleExtensionBlock;
import zone.rong.prompt.content.logistics.funnel.BeltFunnelBlock;
import zone.rong.prompt.content.logistics.vault.ItemVaultBlock;
import zone.rong.prompt.content.redstone.analogLever.AnalogLeverBlock;
import zone.rong.prompt.content.redstone.diodes.AbstractDiodeBlock;
import zone.rong.prompt.content.redstone.link.RedstoneLinkBlock;
import zone.rong.prompt.content.trains.bogey.AbstractBogeyBlock;
import zone.rong.prompt.content.trains.station.StationBlock;
import zone.rong.prompt.foundation.blockEntity.ConnectivityHandler;

/**
 * The five questions a contraption asks about every block it might take with it.
 *
 * <p>Each question is a list of checks consulted newest first, and the first one to answer
 * anything other than {@link CheckResult#PASS} decides. A fallback answers when none of them do.
 * Create keeps the lists and the fallbacks in separate classes behind an API facade; one class is
 * enough here.
 *
 * <p>The fallbacks are the 1.12.2 shape of Create's. Blocks Prompt has not ported are absent rather
 * than stubbed.
 */
public final class BlockMovementChecks {

    private static final List<MovementNecessaryCheck> MOVEMENT_NECESSARY = new ArrayList<>();
    private static final List<MovementAllowedCheck> MOVEMENT_ALLOWED = new ArrayList<>();
    private static final List<BrittleCheck> BRITTLE = new ArrayList<>();
    private static final List<AttachedCheck> ATTACHED = new ArrayList<>();
    private static final List<NotSupportiveCheck> NOT_SUPPORTIVE = new ArrayList<>();

    private BlockMovementChecks() {}

    public static void registerMovementNecessaryCheck(MovementNecessaryCheck check) {
        MOVEMENT_NECESSARY.add(check);
    }

    public static void registerMovementAllowedCheck(MovementAllowedCheck check) {
        MOVEMENT_ALLOWED.add(check);
    }

    public static void registerBrittleCheck(BrittleCheck check) {
        BRITTLE.add(check);
    }

    public static void registerAttachedCheck(AttachedCheck check) {
        ATTACHED.add(check);
    }

    public static void registerNotSupportiveCheck(NotSupportiveCheck check) {
        NOT_SUPPORTIVE.add(check);
    }

    /**
     * Whether the block is worth taking at all. A contraption leaves what does not matter behind.
     */
    public static boolean isMovementNecessary(IBlockState state, World world, BlockPos pos) {
        for (int index = MOVEMENT_NECESSARY.size() - 1; index >= 0; index--) {
            CheckResult result = MOVEMENT_NECESSARY.get(index).isMovementNecessary(state, world, pos);
            if (result != CheckResult.PASS) {
                return result.toBoolean();
            }
        }
        return isMovementNecessaryFallback(state, world, pos);
    }

    /**
     * Whether the block may move. An immovable one stops the whole assembly.
     */
    public static boolean isMovementAllowed(IBlockState state, World world, BlockPos pos) {
        for (int index = MOVEMENT_ALLOWED.size() - 1; index >= 0; index--) {
            CheckResult result = MOVEMENT_ALLOWED.get(index).isMovementAllowed(state, world, pos);
            if (result != CheckResult.PASS) {
                return result.toBoolean();
            }
        }
        return isMovementAllowedFallback(state, world, pos);
    }

    /**
     * A block that needs something to hang off. These are collected first, so they do not pop off
     * when whatever holds them is taken away.
     */
    public static boolean isBrittle(IBlockState state) {
        for (int index = BRITTLE.size() - 1; index >= 0; index--) {
            CheckResult result = BRITTLE.get(index).isBrittle(state);
            if (result != CheckResult.PASS) {
                return result.toBoolean();
            }
        }
        return isBrittleFallback(state);
    }

    /**
     * Whether the block is stuck to its neighbour that way, so the two move together.
     */
    public static boolean isBlockAttachedTowards(IBlockState state, World world, BlockPos pos,
                                                 EnumFacing direction) {
        for (int index = ATTACHED.size() - 1; index >= 0; index--) {
            CheckResult result = ATTACHED.get(index).isBlockAttachedTowards(state, world, pos, direction);
            if (result != CheckResult.PASS) {
                return result.toBoolean();
            }
        }
        return isBlockAttachedTowardsFallback(state, world, pos, direction);
    }

    /**
     * Whether the block refuses to carry what sits that way, which stops the search spreading
     * through it.
     */
    public static boolean isNotSupportive(World world, BlockPos pos, EnumFacing facing) {
        return isNotSupportive(world.getBlockState(pos).getActualState(world, pos), facing);
    }

    /**
     * @param state the actual state, because a sticker keeps {@link StickerBlock#EXTENDED} in its
     *              block entity
     */
    public static boolean isNotSupportive(IBlockState state, EnumFacing facing) {
        for (int index = NOT_SUPPORTIVE.size() - 1; index >= 0; index--) {
            CheckResult result = NOT_SUPPORTIVE.get(index).isNotSupportive(state, facing);
            if (result != CheckResult.PASS) {
                return result.toBoolean();
            }
        }
        return isNotSupportiveFallback(state, facing);
    }

    private static boolean isMovementNecessaryFallback(IBlockState state, World world, BlockPos pos) {
        if (isBrittle(state)) {
            return true;
        }
        Block block = state.getBlock();
        if (block instanceof BlockWeb || block instanceof BlockTripWire
            || block instanceof BlockTripWireHook || block instanceof BlockFenceGate) {
            return true;
        }
        if (state.getCollisionBoundingBox(world, pos) == null) {
            return false;
        }
        return !block.isReplaceable(world, pos);
    }

    private static boolean isMovementAllowedFallback(IBlockState state, World world, BlockPos pos) {
        if (state.getBlockHardness(world, pos) == -1 || state.getBlock() instanceof StationBlock) {
            return false;
        }
        // A mover that is carrying something of its own stays where it is.
        TileEntity mover = world.getTileEntity(pos);
        if (state.getBlock() instanceof MechanicalBearingBlock
            && mover instanceof MechanicalBearingBlockEntity bearing && bearing.isRunning()
            || mover instanceof ClockworkBearingBlockEntity clockwork && clockwork.isRunning()
            || state.getBlock() instanceof PulleyBlock
            && mover instanceof PulleyBlockEntity pulley && pulley.running) {
            return false;
        }
        return state.getBlock().getPushReaction(state) != EnumPushReaction.BLOCK;
    }

    private static boolean isBrittleFallback(IBlockState state) {
        Block block = state.getBlock();
        if (block instanceof CartAssemblerBlock) {
            return false;
        }
        return block instanceof BlockLadder
            || block instanceof BlockTorch
            || block instanceof BlockSign
            || block instanceof BlockBasePressurePlate
            || block instanceof BlockLever
            || block instanceof BlockButton
            || block instanceof BlockRailBase
            || block instanceof BlockRedstoneDiode
            || block instanceof BlockRedstoneWire
            || block instanceof BlockCarpet
            || block instanceof BlockDoor
            || block instanceof BlockBed
            || block instanceof BlockBanner
            || block instanceof BlockFlowerPot
            || block instanceof BlockCake
            || block instanceof BlockVine
            || block instanceof BlockCocoa
            || block instanceof HandCrankBlock
            || block instanceof NozzleBlock
            || block instanceof WhistleBlock
            || block instanceof WhistleExtensionBlock
            || block instanceof BeltFunnelBlock
            || block instanceof AbstractBellBlock
            || block instanceof AbstractDiodeBlock
            || block instanceof AnalogLeverBlock
            || block instanceof RedstoneLinkBlock
            || block instanceof ClipboardBlock
            || block instanceof PlacardBlock
            || PulleyBlock.isRope(block);
    }

    private static boolean isBlockAttachedTowardsFallback(IBlockState state, World world, BlockPos pos,
                                                          EnumFacing direction) {
        Block block = state.getBlock();

        if (block instanceof BlockLadder) {
            return state.getValue(BlockLadder.FACING) == direction.getOpposite();
        }
        if (block instanceof BlockWallSign) {
            return state.getValue(BlockWallSign.FACING) == direction.getOpposite();
        }
        if (block instanceof BlockStandingSign || block instanceof BlockBasePressurePlate
            || block instanceof BlockFlowerPot || block instanceof BlockRedstoneDiode
            || block instanceof BlockRedstoneWire || block instanceof BlockCarpet
            || block instanceof BlockRailBase || block instanceof AbstractDiodeBlock
            || block instanceof WhistleBlock || block instanceof WhistleExtensionBlock) {
            return direction == EnumFacing.DOWN;
        }
        if (block instanceof BlockDoor) {
            return state.getValue(BlockDoor.HALF) == BlockDoor.EnumDoorHalf.LOWER
                && direction == EnumFacing.UP || direction == EnumFacing.DOWN;
        }
        if (block instanceof BlockBed) {
            EnumFacing facing = state.getValue(BlockBed.FACING);
            if (state.getValue(BlockBed.PART) == BlockBed.EnumPartType.HEAD) {
                facing = facing.getOpposite();
            }
            return direction == facing;
        }

        // A torch's FACING points at the block it leans on, except DOWN, which means standing.
        if (block instanceof BlockTorch) {
            return state.getValue(BlockTorch.FACING).getOpposite() == direction;
        }

        // 1.12.2 spells a lever's attachment as one of eight orientations rather than a face plus
        // a facing, so the face it is on is read off the orientation.
        if (block instanceof BlockLever) {
            return direction == leverSupport(state.getValue(BlockLever.FACING));
        }
        if (block instanceof BlockButton) {
            PropertyDirection facing = PropertyLookup.direction(state, "facing");
            return facing != null && state.getValue(facing).getOpposite() == direction;
        }

        if (block instanceof HandCrankBlock || block instanceof AttachedActorBlock
            || block instanceof NozzleBlock) {
            PropertyDirection facing = PropertyLookup.direction(state, "facing");
            return facing != null && direction == state.getValue(facing).getOpposite();
        }
        if (block instanceof AbstractBellBlock) {
            return direction == switch (state.getValue(AbstractBellBlock.ATTACHMENT)) {
                case FLOOR -> EnumFacing.DOWN;
                case CEILING -> EnumFacing.UP;
                case SINGLE_WALL, DOUBLE_WALL -> state.getValue(AbstractBellBlock.FACING).getOpposite();
            };
        }
        if (block instanceof AnalogLeverBlock || block instanceof PlacardBlock) {
            return direction == AnalogLeverBlock.getConnectedDirection(state).getOpposite();
        }
        if (block instanceof RedstoneLinkBlock) {
            return direction == state.getValue(RedstoneLinkBlock.FACING).getOpposite();
        }
        if (block instanceof ClipboardBlock) {
            return direction == ClipboardBlock.attachedTo(state);
        }
        if (block instanceof SailBlock) {
            return direction.getAxis() != state.getValue(SailBlock.FACING).getAxis();
        }
        if (block instanceof FluidTankBlock) {
            return world.getTileEntity(pos) instanceof FluidTankBlockEntity tank
                && world.getTileEntity(pos.offset(direction)) instanceof FluidTankBlockEntity other
                && tank.getController().equals(other.getController());
        }
        if (block instanceof ItemVaultBlock) {
            return ConnectivityHandler.isConnected(world, pos, pos.offset(direction));
        }
        if (block instanceof StickerBlock && StickerBlock.isExtended(world, pos)) {
            return direction == state.getValue(StickerBlock.FACING)
                && !isNotSupportive(world, pos.offset(direction), direction.getOpposite());
        }
        if (block instanceof AbstractBogeyBlock bogey) {
            return bogey.getStickySurfaces(world, pos, state).contains(direction);
        }

        return false;
    }

    private static boolean isNotSupportiveFallback(IBlockState state, EnumFacing facing) {
        Block block = state.getBlock();

        if (block instanceof DrillBlock || block instanceof SawBlock
            || block instanceof MechanicalBearingBlock
            || block instanceof PortableStorageInterfaceBlock) {
            PropertyDirection direction = PropertyLookup.direction(state, "facing");
            return direction != null && state.getValue(direction) == facing;
        }
        if (block instanceof AttachedActorBlock && !(block instanceof RollerBlock)) {
            PropertyDirection direction = PropertyLookup.direction(state, "facing");
            return direction != null && state.getValue(direction) == facing;
        }
        if (block instanceof CartAssemblerBlock || block instanceof PulleyBlock) {
            return facing == EnumFacing.DOWN;
        }
        if (MechanicalPistonBlock.isExtensionPole(state) || MechanicalPistonBlock.isPistonHead(state)) {
            PropertyDirection direction = PropertyLookup.direction(state, "facing");
            return direction != null && facing.getAxis() != state.getValue(direction).getAxis();
        }
        if (block instanceof BlockCarpet) {
            return facing == EnumFacing.UP;
        }
        if (block instanceof SailBlock) {
            return facing.getAxis() == state.getValue(SailBlock.FACING).getAxis();
        }
        if (block instanceof StickerBlock && !state.getValue(StickerBlock.EXTENDED)) {
            return facing == state.getValue(StickerBlock.FACING);
        }

        return isBrittle(state);
    }

    /**
     * Which face a lever in the given orientation is mounted on.
     */
    private static EnumFacing leverSupport(BlockLever.EnumOrientation orientation) {
        return switch (orientation) {
            case DOWN_X, DOWN_Z -> EnumFacing.UP;
            case UP_X, UP_Z -> EnumFacing.DOWN;
            case NORTH -> EnumFacing.SOUTH;
            case SOUTH -> EnumFacing.NORTH;
            case WEST -> EnumFacing.EAST;
            case EAST -> EnumFacing.WEST;
        };
    }

    @FunctionalInterface
    public interface MovementNecessaryCheck {
        CheckResult isMovementNecessary(IBlockState state, World world, BlockPos pos);
    }

    @FunctionalInterface
    public interface MovementAllowedCheck {
        CheckResult isMovementAllowed(IBlockState state, World world, BlockPos pos);
    }

    @FunctionalInterface
    public interface BrittleCheck {
        CheckResult isBrittle(IBlockState state);
    }

    @FunctionalInterface
    public interface AttachedCheck {
        CheckResult isBlockAttachedTowards(IBlockState state, World world, BlockPos pos,
                                           EnumFacing direction);
    }

    @FunctionalInterface
    public interface NotSupportiveCheck {
        CheckResult isNotSupportive(IBlockState state, EnumFacing direction);
    }

    public enum CheckResult {

        SUCCESS, FAIL, PASS;

        public boolean toBoolean() {
            if (this == PASS) {
                throw new IllegalStateException("PASS has no boolean value");
            }
            return this == SUCCESS;
        }

        public static CheckResult of(boolean value) {
            return value ? SUCCESS : FAIL;
        }
    }
}
