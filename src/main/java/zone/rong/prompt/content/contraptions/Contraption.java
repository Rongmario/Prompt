/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions;

import zone.rong.prompt.content.contraptions.actors.harvester.HarvesterMovementBehaviour;
import zone.rong.prompt.content.kinetics.base.BlockBreakingMovementBehaviour;
import zone.rong.prompt.content.contraptions.elevator.ElevatorContraption;
import zone.rong.prompt.content.contraptions.actors.contraptionControls.ContraptionControlsMovement;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagLong;
import zone.rong.prompt.content.contraptions.actors.seat.SeatBlock;
import zone.rong.prompt.content.contraptions.actors.seat.SeatEntity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockBed;
import net.minecraft.block.BlockButton;
import net.minecraft.block.BlockChest;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockPistonExtension;
import net.minecraft.block.BlockPressurePlate;
import net.minecraft.block.BlockPressurePlateWeighted;
import net.minecraft.block.BlockSlime;
import net.minecraft.block.BlockTripWire;
import net.minecraft.block.BlockTripWireHook;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3i;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.collision.BoxList;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.api.behaviour.MovementBehaviour;
import zone.rong.prompt.api.behaviour.MovingInteractionBehaviour;
import zone.rong.prompt.api.contraption.BlockMovementChecks;
import zone.rong.prompt.api.contraption.ContraptionType;
import zone.rong.prompt.content.contraptions.actors.controls.ControlsBlock;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.content.contraptions.chassis.AbstractChassisBlock;
import zone.rong.prompt.content.contraptions.chassis.ChassisBlockEntity;
import zone.rong.prompt.content.contraptions.chassis.StickerBlock;
import zone.rong.prompt.content.contraptions.glue.SuperGlueEntity;
import zone.rong.prompt.content.contraptions.bearing.MechanicalBearingBlock;
import zone.rong.prompt.content.contraptions.bearing.StabilizedContraption;
import zone.rong.prompt.content.contraptions.bearing.WindmillBearingBlock;
import zone.rong.prompt.content.contraptions.bearing.WindmillBearingBlockEntity;
import zone.rong.prompt.content.contraptions.gantry.GantryCarriageBlock;
import zone.rong.prompt.content.contraptions.mounted.CartAssemblerBlock;
import zone.rong.prompt.content.contraptions.piston.MechanicalPistonBlock;
import zone.rong.prompt.content.contraptions.piston.MechanicalPistonBlock.PistonState;
import zone.rong.prompt.content.contraptions.piston.MechanicalPistonHeadBlock;
import zone.rong.prompt.content.contraptions.piston.PistonExtensionPoleBlock;
import zone.rong.prompt.content.contraptions.pulley.PulleyBlock;
import zone.rong.prompt.content.contraptions.pulley.PulleyBlockEntity;
import zone.rong.prompt.content.contraptions.storage.MountedStorageManager;
import zone.rong.prompt.content.fluids.tank.CreativeFluidTankBlockEntity;
import zone.rong.prompt.content.fluids.tank.FluidTankBlockEntity;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.content.kinetics.belt.BeltBlock;
import zone.rong.prompt.content.kinetics.gantry.GantryShaftBlock;
import zone.rong.prompt.content.kinetics.simpleRelays.ShaftBlock;
import zone.rong.prompt.content.kinetics.steamEngine.PoweredShaftBlock;
import zone.rong.prompt.content.redstone.contact.RedstoneContactBlock;
import zone.rong.prompt.content.trains.bogey.AbstractBogeyBlock;
import zone.rong.prompt.content.trains.entity.CarriageContraption;
import zone.rong.prompt.foundation.blockEntity.ConnectivityHandler;
import zone.rong.prompt.foundation.blockEntity.IMultiBlockEntityContainer;
import zone.rong.prompt.foundation.utility.BlockFace;
import zone.rong.prompt.foundation.utility.VecHelper;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/**
 * A structure lifted out of the world: every block's state and block entity data, keyed by its
 * position relative to the anchor that lifted it.
 *
 * <p>The search is the interesting half. From the anchor it walks outwards, and at each block asks
 * what else has to come along: a chassis drags its range, a sticker drags what it is stuck to, a
 * slime block drags its neighbours, and super glue drags whatever it spans. A block that refuses to
 * move stops the search, and a block that refuses to move in the direction it is being pushed
 * refuses the whole assembly.
 */
public abstract class Contraption {

    private static final int SEARCH_LIMIT = 100000;
    private static final String BLOCKS_KEY = "Blocks";
    private static final String GLUE_KEY = "Superglue";
    private static final String ANCHOR_KEY = "Anchor";
    private static final String STALLED_KEY = "Stalled";
    private static final String TYPE_KEY = "Type";
    private static final String ACTORS_KEY = "Actors";
    private static final String DISABLED_ACTORS_KEY = "DisabledActors";
    private static final String STORAGE_KEY = "Storage";
    private static final String SUB_CONTRAPTIONS_KEY = "SubContraptions";
    private static final String SEATS_KEY = "Seats";
    private static final String PASSENGERS_KEY = "Passengers";
    private static final String BOUNDS_KEY = "Bounds";
    private static final String CONTROLLER_KEY = "Controller";
    private static final String LAST_KNOWN_POS_KEY = "LastKnownPos";

    private static final int FIRM = 0;

    private static final int HANGING = 1;

    private static final int PAIRED = 2;

    /** Clients told, neighbours not. A block leaving the world must not run its break logic. */
    private static final int REMOVE_FLAGS = 2;

    /** Neighbours told and clients told, which is what a block arriving in the world needs. */
    private static final int PLACE_FLAGS = 3;

    /** Only the server thread takes blocks out of the world, so a plain flag is enough. */
    private static boolean lifting;

    private static boolean placing;

    /** The entity carrying this contraption, set when the two are joined. */
    public @Nullable AbstractContraptionEntity entity;

    public @Nullable BlockPos anchor;
    public AxisAlignedBB bounds = new AxisAlignedBB(BlockPos.ORIGIN);
    public boolean stalled;
    public boolean disassembled;

    protected final Map<BlockPos, StructureBlockInfo> blocks = new HashMap<>();

    /** What the client needs to render a block entity, which is less than its full save data. */
    protected final Map<BlockPos, NBTTagCompound> updateTags = new HashMap<>();

    protected final List<AxisAlignedBB> superglue = new ArrayList<>();

    /** The blocks that do something while the structure moves, in capture order. */
    protected final List<Actor> actors = new ArrayList<>();

    /** The items naming the kinds of actor that are switched off. */
    protected final List<ItemStack> disabledActors = new ArrayList<>();

    protected final Map<BlockPos, MovingInteractionBehaviour> interactors = new HashMap<>();

    /** Local positions of the seats, in the order riders refer to them by. */
    protected final List<BlockPos> seats = new ArrayList<>();
    private final Map<UUID, Integer> seatMapping = new HashMap<>();

    /** Who sat in the world's seats at assembly, until the entity exists to carry them. */
    private final Map<BlockPos, Entity> initialPassengers = new HashMap<>();

    protected final MountedStorageManager storage = new MountedStorageManager();

    /** Bearings the search met, which become structures of their own once the entity exists. */
    private final List<BlockFace> pendingSubContraptions = new ArrayList<>();

    /** Those structures once they exist, by the entity carrying each one. */
    protected final Map<UUID, BlockFace> stabilizedSubContraptions = new HashMap<>();

    /** Glue entities the search walked through, so assembly can take them out of the world. */
    private final Set<SuperGlueEntity> glueToRemove = new HashSet<>();

    private @Nullable ContraptionWorld collisionWorld;

    /** Every captured block's collision boxes, in the structure's own space. */
    private final BoxList entityColliders = new BoxList();

    /** The revision the collider list was built from, so a block change rebuilds it once. */
    private int colliderRevision = -1;

    private int revision;

    /**
     * Does whatever assembling this kind of contraption means: pick the anchor, run the search, and
     * refuse if what it found is not valid for this mover.
     */
    public abstract boolean assemble(World world, BlockPos pos) throws AssemblyException;

    /**
     * Whether the block being broken right now is leaving on a contraption, which modern Minecraft
     * tells a block through {@code isMoving}.
     */
    public static boolean isLifting() {
        return lifting;
    }

    /** Whether a structure is setting a block down right now. */
    public static boolean isPlacing() {
        return placing;
    }

    /** Which subclass this is, so {@link #fromNBT} can rebuild it. */
    public abstract ContraptionType getType();

    /**
     * Whether a bearing pointing that way, at that local position, holds its own structure level
     * instead of coming along as blocks.
     */
    public boolean canBeStabilized(EnumFacing facing, BlockPos localPos) {
        return false;
    }

    /**
     * Rebuilds a saved contraption, picking the subclass out of the tag.
     *
     * @param spawnPacket true when the tag came off the wire, where a block entity's data is its
     *                    update tag rather than its full save data
     */
    public static @Nullable Contraption fromNBT(World world, NBTTagCompound tag,
                                                boolean spawnPacket) {
        ContraptionType type = ContraptionType.get(tag.getString(TYPE_KEY));
        if (type == null) {
            return null;
        }
        Contraption contraption = type.create();
        contraption.readNBT(world, tag, spawnPacket);
        return contraption;
    }

    /**
     * The contraption's own blocks as a world, for anything that wants to ask a block a question at
     * the position it has inside the structure.
     */
    public ContraptionWorld getContraptionWorld(World world) {
        if (this.collisionWorld == null) {
            this.collisionWorld = new ContraptionWorld(world, this);
        }
        return this.collisionWorld;
    }

    /** Bumped on every change, so a renderer can tell whether its cached geometry still holds. */
    public int getRevision() {
        return this.revision;
    }

    public void bumpRevision() {
        this.revision++;
    }

    public Map<BlockPos, StructureBlockInfo> getBlocks() {
        return this.blocks;
    }

    /** Has clients bake the structure again. */
    public void redraw() {
        this.revision++;
    }

    public Map<BlockPos, NBTTagCompound> getUpdateTags() {
        return this.updateTags;
    }

    public List<AxisAlignedBB> getSuperglue() {
        return this.superglue;
    }

    public Set<SuperGlueEntity> getGlueToRemove() {
        return this.glueToRemove;
    }

    /**
     * Walks out from {@code pos} collecting everything that moves with it.
     *
     * @param forcedDirection the way the structure is about to be pushed, or null when it only
     *                        turns. A block that cannot be pushed that way fails the assembly
     *                        rather than merely stopping the search.
     * @return false when a mover's own rule refused part of the structure
     */
    public boolean searchMovedStructure(World world, BlockPos pos,
                                        @Nullable EnumFacing forcedDirection)
        throws AssemblyException {
        this.anchor = pos;
        // Insertion ordered and duplicate free, so a position queued twice is still visited once.
        Set<BlockPos> frontier = new LinkedHashSet<>();
        Set<BlockPos> visited = new HashSet<>();

        if (!BlockMovementChecks.isBrittle(world.getBlockState(pos))) {
            frontier.add(pos);
        }
        if (!this.addToInitialFrontier(world, pos, forcedDirection, frontier)) {
            return false;
        }

        for (int limit = SEARCH_LIMIT; limit > 0; limit--) {
            if (frontier.isEmpty()) {
                return true;
            }
            if (!this.moveBlock(world, forcedDirection, frontier, visited)) {
                return false;
            }
        }
        throw AssemblyException.structureTooLarge(KineticsConfig.MAX_BLOCKS_MOVED);
    }

    /**
     * A mover's chance to seed the search with something other than the anchor, which is how a
     * piston starts from the far end of its poles.
     */
    protected boolean addToInitialFrontier(World world, BlockPos pos,
                                           @Nullable EnumFacing forcedDirection,
                                           Set<BlockPos> frontier) throws AssemblyException {
        return true;
    }

    protected boolean customBlockPlacement(World world, BlockPos pos, IBlockState state) {
        return false;
    }

    protected boolean customBlockRemoval(World world, BlockPos pos, IBlockState state) {
        return false;
    }

    /** The anchor itself stays in the world, since it is the thing doing the moving. */
    /**
     * A block the search walks past without taking. The clockwork bearing's second hand uses this
     * to skip the blocks the first hand already claimed.
     */
    protected boolean shouldIgnore(BlockPos pos) {
        return false;
    }

    protected boolean isAnchoringBlockAt(BlockPos pos) {
        return pos.equals(this.anchor);
    }

    /** As above, for a structure whose anchoring depends on what the world holds there. */
    protected boolean isAnchoringBlockAt(World world, BlockPos pos) {
        return this.isAnchoringBlockAt(pos);
    }

    protected boolean movementAllowed(IBlockState state, World world, BlockPos pos) {
        return BlockMovementChecks.isMovementAllowed(state, world, pos);
    }

    public BlockPos toLocalPos(BlockPos globalPos) {
        return globalPos.subtract(this.anchor);
    }

    private boolean moveBlock(World world, @Nullable EnumFacing forcedDirection,
                              Set<BlockPos> frontier, Set<BlockPos> visited)
        throws AssemblyException {
        BlockPos pos = poll(frontier);
        if (pos == null) {
            return false;
        }
        visited.add(pos);

        if (pos.getY() < 0 || pos.getY() >= world.getHeight()) {
            return true;
        }
        if (!world.isBlockLoaded(pos)) {
            throw AssemblyException.unloadedChunk(pos);
        }
        if (this.isAnchoringBlockAt(world, pos) || this.shouldIgnore(pos)) {
            return true;
        }

        IBlockState state = world.getBlockState(pos);
        if (!BlockMovementChecks.isMovementNecessary(state, world, pos)) {
            return true;
        }
        if (!this.movementAllowed(state, world, pos)) {
            throw AssemblyException.unmovableBlock(pos, state);
        }

        if (state.getBlock() instanceof AbstractChassisBlock
            && !moveChassis(world, pos, forcedDirection, frontier, visited)) {
            return false;
        }

        moveBelt(pos, state, frontier, visited);
        this.moveBearing(world, pos, state, frontier, visited);
        this.moveSticker(world, pos, state, frontier, visited);
        this.moveChestHalf(world, pos, state, frontier, visited);
        moveBogey(world, pos, state, frontier, visited);
        moveGantry(world, pos, state, frontier, visited);
        this.movePulley(world, pos, state, frontier, visited);
        if (!movePiston(world, pos, state, frontier, visited)) {
            return false;
        }
        if (!visited.contains(pos.down())
            && world.getBlockState(pos.down()).getBlock() instanceof CartAssemblerBlock) {
            frontier.add(pos.down());
        }
        this.spreadThroughNeighbours(world, pos, state, forcedDirection, frontier, visited);

        StructureBlockInfo captured = this.capture(world, pos);
        this.addBlock(pos, captured);
        TileEntity blockEntity = world.getTileEntity(pos);
        if (blockEntity != null && captured.nbt() != null) {
            this.updateTags.put(this.toLocalPos(pos), blockEntity.getUpdateTag());
            if (blockEntity instanceof IMultiBlockEntityContainer part) {
                this.captureMultiblock(part, captured.nbt());
            }
        }
        this.storage.capture(world, world.getBlockState(pos), pos, this.toLocalPos(pos), blockEntity);
        if (this.blocks.size() > KineticsConfig.MAX_BLOCKS_MOVED) {
            throw AssemblyException.structureTooLarge(KineticsConfig.MAX_BLOCKS_MOVED);
        }
        return true;
    }

    /**
     * Points a part at its controller inside the structure. A part of a formed multiblock forgets
     * where it stood, because one that remembers forms again wherever it lands.
     */
    private void captureMultiblock(IMultiBlockEntityContainer part, NBTTagCompound nbt) {
        NBTTagCompound controller = NBTUtil.createPosTag(this.toLocalPos(part.getController()));
        nbt.setTag(CONTROLLER_KEY, controller);
        // Mounted storage carries what a tank holds, so it must not land with its save data too.
        if (part instanceof FluidTankBlockEntity && !(part instanceof CreativeFluidTankBlockEntity)) {
            nbt.removeTag("Tank");
        }
        if (part.isController() && part.getWidth() <= 1 && part.getHeight() <= 1) {
            nbt.setTag(LAST_KNOWN_POS_KEY, controller);
        } else {
            nbt.removeTag(LAST_KNOWN_POS_KEY);
        }
    }

    /** A chassis brings the chasses it is joined to, plus everything within its range. */
    private static boolean moveChassis(World world, BlockPos pos,
                                       @Nullable EnumFacing movementDirection,
                                       Set<BlockPos> frontier, Set<BlockPos> visited) {
        if (!(world.getTileEntity(pos) instanceof ChassisBlockEntity chassis)) {
            return false;
        }
        chassis.addAttachedChasses(frontier, visited);
        for (BlockPos included : chassis.getIncludedBlockPositions(movementDirection)) {
            if (!visited.contains(included)) {
                frontier.add(included);
            }
        }
        return true;
    }

    /** A belt run is one machine, so every segment brings the next one either way. */
    private static void moveBelt(BlockPos pos, IBlockState state, Set<BlockPos> frontier,
                                 Set<BlockPos> visited) {
        if (!BeltBlock.isBelt(state)) {
            return;
        }
        for (boolean forward : new boolean[] { true, false }) {
            BlockPos segment = BeltBlock.nextSegmentPosition(state, pos, forward);
            if (segment != null && !visited.contains(segment)) {
                frontier.add(segment);
            }
        }
    }

    /** An extended sticker holds whatever is in front of it. */
    /**
     * A bearing either comes along as blocks, or holds what is in front of it level. Which one it
     * is depends on the structure being assembled, so the decision is the contraption's. A running
     * windmill puts its sails down first, and assembles again where it lands.
     */
    private void moveBearing(World world, BlockPos pos, IBlockState state, Set<BlockPos> frontier,
                             Set<BlockPos> visited) {
        if (state.getBlock() instanceof WindmillBearingBlock) {
            if (world.getTileEntity(pos) instanceof WindmillBearingBlockEntity windmill) {
                windmill.disassembleForMovement();
            }
            BlockPos offset = pos.offset(state.getValue(WindmillBearingBlock.FACING));
            if (!visited.contains(offset)) {
                frontier.add(offset);
            }
            return;
        }
        if (!(state.getBlock() instanceof MechanicalBearingBlock)) {
            return;
        }

        EnumFacing facing = state.getValue(MechanicalBearingBlock.FACING);
        if (!this.canBeStabilized(facing, pos.subtract(this.anchor))) {
            BlockPos offset = pos.offset(facing);
            if (!visited.contains(offset)) {
                frontier.add(offset);
            }
            return;
        }
        this.pendingSubContraptions.add(new BlockFace(pos, facing));
    }

    private void moveSticker(World world, BlockPos pos, IBlockState state, Set<BlockPos> frontier,
                             Set<BlockPos> visited) {
        if (!(state.getBlock() instanceof StickerBlock) || !StickerBlock.isExtended(world, pos)) {
            return;
        }
        EnumFacing facing = state.getValue(StickerBlock.FACING);
        BlockPos attached = pos.offset(facing);
        if (!visited.contains(attached)
            && !BlockMovementChecks.isNotSupportive(world, attached, facing.getOpposite())) {
            frontier.add(attached);
        }
    }

    /** A bogey holds the carriage along the track, so its two track faces come along with it. */
    private static void moveBogey(World world, BlockPos pos, IBlockState state,
                                  Set<BlockPos> frontier, Set<BlockPos> visited) {
        if (!(state.getBlock() instanceof AbstractBogeyBlock bogey)) {
            return;
        }
        for (EnumFacing facing : bogey.getStickySurfaces(world, pos, state)) {
            BlockPos attached = pos.offset(facing);
            if (!visited.contains(attached)) {
                frontier.add(attached);
            }
        }
    }

    /** A carriage holds what is mounted on it and a run of shaft its pinion meshes with. */
    private static void moveGantry(World world, BlockPos pos, IBlockState state,
                                   Set<BlockPos> frontier, Set<BlockPos> visited) {
        if (state.getBlock() instanceof GantryCarriageBlock carriage) {
            EnumFacing.Axis pinion = carriage.getRotationAxis(state);
            for (EnumFacing side : EnumFacing.VALUES) {
                BlockPos offset = pos.offset(side);
                IBlockState neighbour = world.getBlockState(offset);
                boolean meshes = side.getAxis() == pinion && GantryShaftBlock.isGantryShaft(neighbour)
                    && neighbour.getValue(GantryShaftBlock.FACING).getAxis() == pinion;
                if ((meshes || side == state.getValue(GantryCarriageBlock.FACING))
                    && !visited.contains(offset)) {
                    frontier.add(offset);
                }
            }
            return;
        }
        if (!GantryShaftBlock.isGantryShaft(state)) {
            return;
        }
        EnumFacing facing = state.getValue(GantryShaftBlock.FACING);
        for (EnumFacing side : EnumFacing.VALUES) {
            BlockPos offset = pos.offset(side);
            IBlockState neighbour = world.getBlockState(offset);
            boolean run = side.getAxis() == facing.getAxis()
                && GantryShaftBlock.isGantryShaft(neighbour)
                && neighbour.getValue(GantryShaftBlock.FACING) == facing;
            boolean carriage = neighbour.getBlock() instanceof GantryCarriageBlock
                && neighbour.getValue(GantryCarriageBlock.FACING) == side;
            if ((run || carriage) && !visited.contains(offset)) {
                frontier.add(offset);
            }
        }
    }

    /** A pulley brings the rope it has let out, and whatever hangs on the end of it. */
    private void movePulley(World world, BlockPos pos, IBlockState state, Set<BlockPos> frontier,
                            Set<BlockPos> visited) {
        if (!(state.getBlock() instanceof PulleyBlock)) {
            return;
        }
        BlockPos rope = pos.down();
        for (int length = 0; length <= KineticsConfig.MAX_ROPE_LENGTH; length++) {
            if (!world.isBlockLoaded(rope)) {
                return;
            }
            if (!PulleyBlock.isRope(world.getBlockState(rope).getBlock())) {
                if (!visited.contains(rope)) {
                    frontier.add(rope);
                }
                return;
            }
            // The rope refuses to move for anything but its own pulley, so it skips the search.
            this.addBlock(rope, this.capture(world, rope));
            rope = rope.down();
        }
    }

    /**
     * Keeps a piston, its poles and its head in one piece, and brings what a sticky or an extended
     * one holds.
     *
     * @return false for a piston that is moving something itself, which cannot be moved
     */
    private static boolean movePiston(World world, BlockPos pos, IBlockState state,
                                      Set<BlockPos> frontier, Set<BlockPos> visited) {
        if (MechanicalPistonBlock.isPiston(state)) {
            PistonState pistonState = MechanicalPistonBlock.stateOf(world, pos);
            if (pistonState == PistonState.MOVING) {
                return false;
            }
            EnumFacing facing = state.getValue(MechanicalPistonBlock.FACING);
            BlockPos behind = pos.offset(facing.getOpposite());
            if (isPoleAlong(world.getBlockState(behind), facing.getAxis())
                && !visited.contains(behind)) {
                frontier.add(behind);
            }
            if ((pistonState == PistonState.EXTENDED || MechanicalPistonBlock.isStickyPiston(state))
                && !visited.contains(pos.offset(facing))) {
                frontier.add(pos.offset(facing));
            }
            return true;
        }

        if (MechanicalPistonBlock.isPistonHead(state)) {
            EnumFacing facing = state.getValue(MechanicalPistonHeadBlock.FACING);
            BlockPos behind = pos.offset(facing.getOpposite());
            IBlockState neighbour = world.getBlockState(behind);
            if ((isPoleAlong(neighbour, facing.getAxis())
                || isExtendedPiston(world, behind, neighbour, facing)) && !visited.contains(behind)) {
                frontier.add(behind);
            }
            if (state.getValue(MechanicalPistonHeadBlock.TYPE)
                == BlockPistonExtension.EnumPistonType.STICKY && !visited.contains(pos.offset(facing))) {
                frontier.add(pos.offset(facing));
            }
            return true;
        }

        if (MechanicalPistonBlock.isExtensionPole(state)) {
            EnumFacing.Axis axis = state.getValue(PistonExtensionPoleBlock.FACING).getAxis();
            for (EnumFacing side : EnumFacing.VALUES) {
                if (side.getAxis() != axis) {
                    continue;
                }
                BlockPos offset = pos.offset(side);
                IBlockState neighbour = world.getBlockState(offset);
                boolean head = MechanicalPistonBlock.isPistonHead(neighbour)
                    && neighbour.getValue(MechanicalPistonHeadBlock.FACING).getAxis() == axis;
                boolean base = MechanicalPistonBlock.isPiston(neighbour)
                    && neighbour.getValue(MechanicalPistonBlock.FACING) == side;
                if ((head || base || isPoleAlong(neighbour, axis)
                    || isExtendedPiston(world, offset, neighbour, side.getOpposite()))
                    && !visited.contains(offset)) {
                    frontier.add(offset);
                }
            }
        }
        return true;
    }

    private static boolean isPoleAlong(IBlockState state, EnumFacing.Axis axis) {
        return MechanicalPistonBlock.isExtensionPole(state)
            && state.getValue(PistonExtensionPoleBlock.FACING).getAxis() == axis;
    }

    private static boolean isExtendedPiston(World world, BlockPos pos, IBlockState state,
                                            EnumFacing facing) {
        return MechanicalPistonBlock.isPiston(state)
            && state.getValue(MechanicalPistonBlock.FACING) == facing
            && MechanicalPistonBlock.stateOf(world, pos) == PistonState.EXTENDED;
    }

    /** Half a double chest without the other half is a different block, so the halves travel together. */
    private void moveChestHalf(World world, BlockPos pos, IBlockState state, Set<BlockPos> frontier,
                               Set<BlockPos> visited) {
        if (!(state.getBlock() instanceof BlockChest chest)) {
            return;
        }
        for (EnumFacing facing : EnumFacing.HORIZONTALS) {
            BlockPos neighbour = pos.offset(facing);
            if (world.getBlockState(neighbour).getBlock() == chest && !visited.contains(neighbour)) {
                frontier.add(neighbour);
            }
        }
    }

    /**
     * The general rule: a neighbour comes along if one of the pair is sticky, if it is attached to
     * this face, if glue spans the face, or if it is simply being pushed from behind.
     */
    private void spreadThroughNeighbours(World world, BlockPos pos, IBlockState state,
                                         @Nullable EnumFacing forcedDirection,
                                         Set<BlockPos> frontier, Set<BlockPos> visited)
        throws AssemblyException {
        for (EnumFacing offset : EnumFacing.VALUES) {
            BlockPos neighbourPos = pos.offset(offset);
            if (this.isAnchoringBlockAt(world, neighbourPos)) {
                continue;
            }

            IBlockState neighbour = world.getBlockState(neighbourPos);
            if (!this.movementAllowed(neighbour, world, neighbourPos)) {
                if (offset == forcedDirection) {
                    throw AssemblyException.unmovableBlock(pos, state);
                }
                continue;
            }
            if (visited.contains(neighbourPos)) {
                continue;
            }

            boolean glued = SuperGlueEntity.isGlued(world, pos, offset, this.glueToRemove);
            boolean attached = BlockMovementChecks.isBlockAttachedTowards(neighbour, world,
                neighbourPos, offset.getOpposite());
            boolean pushed = offset == forcedDirection
                && !BlockMovementChecks.isNotSupportive(world, pos, forcedDirection);

            if (glued || attached || pushed || sticks(world, pos, state, neighbour, offset)) {
                frontier.add(neighbourPos);
            }
        }
    }

    /**
     * Whether two adjacent blocks hold each other. One of them has to be sticky, neither may be
     * push-only, and neither may refuse to carry across that face.
     */
    private static boolean sticks(World world, BlockPos pos, IBlockState state,
                                  IBlockState neighbour, EnumFacing offset) {
        if (BlockMovementChecks.isBrittle(neighbour)) {
            return false;
        }
        if (!isSticky(state) && !isSticky(neighbour)) {
            return false;
        }
        if (pushOnly(state) || pushOnly(neighbour)) {
            return false;
        }
        return !BlockMovementChecks.isNotSupportive(world, pos, offset)
            && !BlockMovementChecks.isNotSupportive(world, pos.offset(offset), offset.getOpposite());
    }

    /** 1.12.2 has slime but no honey, so there is nothing a slime block refuses to stick to. */
    private static boolean isSticky(IBlockState state) {
        return state.getBlock() instanceof BlockSlime;
    }

    private static boolean pushOnly(IBlockState state) {
        return state.getBlock().getPushReaction(state) == EnumPushReaction.PUSH_ONLY;
    }

    /**
     * Reads a block out of the world, with the state adjustments that only make sense once it is no
     * longer wired into anything: a pressed button is released, since nothing will release it.
     */
    protected StructureBlockInfo capture(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);

        if (state.getBlock() instanceof BlockButton) {
            state = state.withProperty(BlockButton.POWERED, false);
        } else if (state.getBlock() instanceof BlockPressurePlate) {
            state = state.withProperty(BlockPressurePlate.POWERED, false);
        } else if (state.getBlock() instanceof BlockPressurePlateWeighted) {
            state = state.withProperty(BlockPressurePlateWeighted.POWER, 0);
        } else if (state.getBlock() instanceof RedstoneContactBlock) {
            state = state.withProperty(RedstoneContactBlock.POWERED, true);
        } else if (state.getBlock() instanceof PoweredShaftBlock) {
            state = AllBlocks.SHAFT.getDefaultState().withProperty(RotatedPillarKineticBlock.AXIS,
                state.getValue(RotatedPillarKineticBlock.AXIS));
        } else if (state.getBlock() instanceof ControlsBlock && this instanceof CarriageContraption) {
            state = state.withProperty(ControlsBlock.OPEN, true);
        }

        return new StructureBlockInfo(pos, state, getBlockEntityNBT(world, pos));
    }

    protected void addBlock(BlockPos pos, StructureBlockInfo captured) {
        BlockPos localPos = this.toLocalPos(pos);
        StructureBlockInfo local = captured.at(localPos);

        if (this.blocks.put(localPos, local) != null) {
            return;
        }
        this.bounds = this.bounds.union(new AxisAlignedBB(localPos));
        this.revision++;

        if (local.state().getBlock() instanceof SeatBlock) {
            this.seats.add(localPos);
        }
        if (MovementBehaviour.get(local.state()) != null) {
            this.actors.add(new Actor(local));
        }
        MovingInteractionBehaviour interaction = MovingInteractionBehaviour.get(local.state());
        if (interaction != null) {
            this.interactors.put(localPos, interaction);
        }
    }

    public List<BlockPos> getSeats() {
        return this.seats;
    }

    /** Which seat each rider is in. */
    public Map<UUID, Integer> getSeatMapping() {
        return this.seatMapping;
    }

    public void setSeatMapping(Map<UUID, Integer> mapping) {
        this.seatMapping.clear();
        this.seatMapping.putAll(mapping);
    }

    public @Nullable BlockPos getSeatOf(UUID entityId) {
        Integer seat = this.seatMapping.get(entityId);
        return seat == null || seat >= this.seats.size() ? null : this.seats.get(seat);
    }

    public MountedStorageManager getStorage() {
        return this.storage;
    }

    /** The block a stabilized sub-structure starts from, which is the one its bearing faces. */
    public @Nullable BlockPos getBearingPosOf(UUID subContraptionEntityId) {
        BlockFace face = this.stabilizedSubContraptions.get(subContraptionEntityId);
        return face == null ? null : face.connectedPos();
    }

    public Map<UUID, BlockFace> getStabilizedSubContraptions() {
        return this.stabilizedSubContraptions;
    }

    /**
     * Run once the entity carrying this structure exists. Each bearing the search set aside now
     * assembles a structure of its own, which rides this one as a passenger.
     */
    public void onEntityCreated(AbstractContraptionEntity entity) {
        this.entity = entity;
        World world = entity.world;

        for (BlockFace face : this.pendingSubContraptions) {
            StabilizedContraption sub = new StabilizedContraption(face.face());
            try {
                if (!sub.assemble(world, face.pos())) {
                    continue;
                }
            } catch (AssemblyException ignored) {
                continue;
            }
            sub.removeBlocksFromWorld(world, BlockPos.ORIGIN);

            OrientedContraptionEntity subEntity =
                OrientedContraptionEntity.create(world, sub, face.face());
            BlockPos at = face.connectedPos();
            subEntity.setPosition(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D);
            world.spawnEntity(subEntity);
            this.stabilizedSubContraptions.put(subEntity.getUniqueID(),
                new BlockFace(this.toLocalPos(face.pos()), face.face()));
        }
        this.pendingSubContraptions.clear();
    }

    /**
     * Run on the first tick the entity has a world. A structure read back out of NBT has to find
     * its sub-structures again, because riding is not saved with either of them.
     */
    public void onEntityInitialize(World world, AbstractContraptionEntity entity) {
        if (world.isRemote) {
            return;
        }
        this.initialPassengers.forEach((seat, passenger) -> {
            if (!passenger.isDead) {
                entity.addSittingPassenger(passenger, this.seats.indexOf(seat));
            }
        });
        this.initialPassengers.clear();
        for (OrientedContraptionEntity sub : world.getEntitiesWithinAABB(
            OrientedContraptionEntity.class, entity.getEntityBoundingBox().grow(1))) {
            if (this.stabilizedSubContraptions.containsKey(sub.getUniqueID())) {
                sub.startRiding(entity);
            }
        }
    }

    /** Whether anything aboard digs or harvests. */
    public boolean containsBlockBreakers() {
        return this.actors.stream()
            .map(actor -> MovementBehaviour.get(actor.info.state()))
            .anyMatch(behaviour -> behaviour instanceof BlockBreakingMovementBehaviour
                || behaviour instanceof HarvesterMovementBehaviour);
    }

    public List<Actor> getActors() {
        return this.actors;
    }

    public Map<BlockPos, MovingInteractionBehaviour> getInteractors() {
        return this.interactors;
    }

    /**
     * Every block's collision boxes as one flat list, which is what an entity is swept against.
     *
     * <p>Rebuilt when a block changes and not before. Create falls back to scanning the blocks
     * around the entity for a structure too big to keep this for; a contraption here is capped at
     * {@link KineticsConfig#MAX_BLOCKS_MOVED}, so one list always fits.
     */
    public BoxList getEntityColliders(World world) {
        if (this.colliderRevision == this.revision) {
            return this.entityColliders;
        }

        ContraptionWorld structure = this.getContraptionWorld(world);
        AxisAlignedBB everything = new AxisAlignedBB(-1, -1, -1, 1, 1, 1);
        BoxList.Populate populate = new BoxList.Populate(this.entityColliders);
        List<AxisAlignedBB> boxes = new ArrayList<>();

        this.entityColliders.size = 0;
        for (Map.Entry<BlockPos, StructureBlockInfo> entry : this.blocks.entrySet()) {
            BlockPos localPos = entry.getKey();
            boxes.clear();
            // The area argument is a filter, and every box of the block is wanted, so it is the
            // block's own cube grown by one in each direction.
            entry.getValue().state().addCollisionBoxToList(structure, localPos,
                everything.offset(localPos), boxes, null, false);

            // The boxes come back in world space already, so the offset stays at zero.
            for (AxisAlignedBB box : boxes) {
                populate.accept(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
            }
        }

        this.colliderRevision = this.revision;
        return this.entityColliders;
    }

    /**
     * Swaps a block inside the structure, which is how an interaction opens a door that is already
     * in the air. The actor at that position, if any, is pointed at the new state too.
     */
    public void setBlock(BlockPos localPos, StructureBlockInfo info) {
        if (!this.blocks.containsKey(localPos)) {
            return;
        }
        this.blocks.put(localPos, info);
        for (Actor actor : this.actors) {
            if (!actor.info.pos().equals(localPos)) {
                continue;
            }
            actor.info = info;
            if (actor.context != null) {
                actor.context.state = info.state();
            }
        }
        this.revision++;
    }

    /**
     * Gives every actor a fresh context. Called by a mover once its search has settled, which is
     * the last moment the blocks are still where they were captured from.
     */
    public void startMoving(World world) {
        this.disabledActors.clear();
        for (Actor actor : this.actors) {
            actor.context = new MovementContext(world, actor.info, this);
            MovementBehaviour behaviour = MovementBehaviour.get(actor.info.state());
            if (behaviour != null) {
                behaviour.startMoving(actor.context);
            }
        }
        for (Actor actor : this.actors) {
            if (this instanceof ElevatorContraption || actor.context.blockEntityData == null
                || !(MovementBehaviour.get(actor.info.state()) instanceof ContraptionControlsMovement)
                || !actor.context.blockEntityData.getBoolean("Disabled")) {
                continue;
            }
            ItemStack kind = ContraptionControlsMovement.getFilter(actor.context);
            if (!this.isActorTypeDisabled(kind)) {
                this.disabledActors.add(kind);
                this.setActorsActive(kind, false);
            }
        }
    }

    /**
     * Switches every actor of one kind on or off.
     *
     * @param reference the item naming the kind, or empty for all of them
     */
    public void setActorsActive(ItemStack reference, boolean enable) {
        this.forEachActor((behaviour, context) -> {
            ItemStack kind = behaviour.canBeDisabledVia(context);
            if (kind == null || !reference.isEmpty() && !isSameKind(kind, reference)) {
                return;
            }
            context.disabled = !enable;
            if (!enable) {
                behaviour.onDisabledByControls(context);
            }
        });
    }

    public boolean isActorTypeDisabled(ItemStack reference) {
        return this.disabledActors.stream().anyMatch(kind -> isSameKind(kind, reference));
    }

    private static boolean isSameKind(ItemStack kind, ItemStack other) {
        return kind.isEmpty() && other.isEmpty() || ItemHandlerHelper.canItemStacksStack(kind, other);
    }

    /** Saved with the structure, and applied to its actors again when it is read back. */
    public List<ItemStack> getDisabledActors() {
        return this.disabledActors;
    }

    public void forEachActor(BiConsumer<MovementBehaviour, MovementContext> action) {
        for (Actor actor : this.actors) {
            MovementBehaviour behaviour = MovementBehaviour.get(actor.info.state());
            if (behaviour != null && actor.context != null) {
                action.accept(behaviour, actor.context);
            }
        }
    }

    /** The position is dropped, because the block entity is about to live somewhere else. */
    protected static @Nullable NBTTagCompound getBlockEntityNBT(World world, BlockPos pos) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (blockEntity == null) {
            return null;
        }
        NBTTagCompound tag = blockEntity.writeToNBT(new NBTTagCompound());
        tag.removeTag("x");
        tag.removeTag("y");
        tag.removeTag("z");
        return tag;
    }

    /**
     * @param spawnPacket true when the tag is headed for a client, which only needs each block
     *                    entity's update tag rather than its whole save data, and needs neither the
     *                    glue nor what the inventories hold
     */
    public NBTTagCompound writeNBT(NBTTagCompound tag, boolean spawnPacket) {
        tag.setString(TYPE_KEY, this.getType().id().toString());

        NBTTagList blockList = new NBTTagList();
        for (StructureBlockInfo info : this.blocks.values()) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setLong("Pos", info.pos().toLong());
            entry.setInteger("State", Block.getStateId(info.state()));

            NBTTagCompound updateTag = this.updateTags.get(info.pos());
            if (spawnPacket) {
                if (updateTag != null) {
                    entry.setTag("Data", updateTag);
                }
            } else {
                if (info.nbt() != null) {
                    entry.setTag("Data", info.nbt());
                }
                if (updateTag != null) {
                    entry.setTag("Update", updateTag);
                }
            }
            blockList.appendTag(entry);
        }
        tag.setTag(BLOCKS_KEY, blockList);

        if (!spawnPacket) {
            NBTTagList glueList = new NBTTagList();
            for (AxisAlignedBB box : this.superglue) {
                NBTTagCompound entry = new NBTTagCompound();
                SuperGlueEntity.writeBox(entry, box);
                glueList.appendTag(entry);
            }
            tag.setTag(GLUE_KEY, glueList);
        }

        NBTTagList actorList = new NBTTagList();
        for (Actor actor : this.actors) {
            MovementBehaviour behaviour = MovementBehaviour.get(actor.info.state());
            if (behaviour == null || actor.context == null) {
                continue;
            }
            NBTTagCompound entry = new NBTTagCompound();
            entry.setLong("Pos", actor.info.pos().toLong());
            behaviour.writeExtraData(actor.context);
            actor.context.writeToNBT(entry);
            actorList.appendTag(entry);
        }
        tag.setTag(ACTORS_KEY, actorList);

        NBTTagList disabledList = new NBTTagList();
        for (ItemStack kind : this.disabledActors) {
            disabledList.appendTag(kind.writeToNBT(new NBTTagCompound()));
        }
        tag.setTag(DISABLED_ACTORS_KEY, disabledList);

        if (this.anchor != null) {
            tag.setLong(ANCHOR_KEY, this.anchor.toLong());
        }
        tag.setBoolean(STALLED_KEY, this.stalled);

        NBTTagCompound storageTag = new NBTTagCompound();
        this.storage.write(storageTag, spawnPacket);
        tag.setTag(STORAGE_KEY, storageTag);

        // Widened past the blocks at assembly, so the blocks alone cannot bring them back.
        NBTTagCompound boundsTag = new NBTTagCompound();
        SuperGlueEntity.writeBox(boundsTag, this.bounds);
        tag.setTag(BOUNDS_KEY, boundsTag);

        NBTTagList subList = new NBTTagList();
        for (Map.Entry<UUID, BlockFace> entry : this.stabilizedSubContraptions.entrySet()) {
            NBTTagCompound subEntry = new NBTTagCompound();
            subEntry.setUniqueId("Id", entry.getKey());
            subEntry.setTag("Location", entry.getValue().write());
            subList.appendTag(subEntry);
        }
        tag.setTag(SUB_CONTRAPTIONS_KEY, subList);

        NBTTagList seatList = new NBTTagList();
        for (BlockPos seat : this.seats) {
            seatList.appendTag(new NBTTagLong(seat.toLong()));
        }
        tag.setTag(SEATS_KEY, seatList);

        NBTTagList passengerList = new NBTTagList();
        this.seatMapping.forEach((id, seat) -> {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setUniqueId("Id", id);
            entry.setInteger("Seat", seat);
            passengerList.appendTag(entry);
        });
        tag.setTag(PASSENGERS_KEY, passengerList);
        return tag;
    }

    public void readNBT(World world, NBTTagCompound tag, boolean spawnPacket) {
        this.blocks.clear();
        this.updateTags.clear();
        this.superglue.clear();
        this.actors.clear();
        this.interactors.clear();
        this.bounds = new AxisAlignedBB(BlockPos.ORIGIN);

        NBTTagList blockList = tag.getTagList(BLOCKS_KEY, 10);
        for (int index = 0; index < blockList.tagCount(); index++) {
            NBTTagCompound entry = blockList.getCompoundTagAt(index);
            BlockPos pos = BlockPos.fromLong(entry.getLong("Pos"));
            IBlockState state = Block.getStateById(entry.getInteger("State"));
            NBTTagCompound data = entry.hasKey("Data") ? entry.getCompoundTag("Data") : null;

            this.blocks.put(pos, new StructureBlockInfo(pos, state, data));
            if (spawnPacket) {
                // The client was sent the update tag as the data, and that is also all it renders
                // from, so both maps point at it.
                if (data != null) {
                    this.updateTags.put(pos, data);
                }
            } else if (entry.hasKey("Update")) {
                this.updateTags.put(pos, entry.getCompoundTag("Update"));
            }
            this.bounds = this.bounds.union(new AxisAlignedBB(pos));
        }
        if (tag.hasKey(BOUNDS_KEY)) {
            this.bounds = SuperGlueEntity.readBox(tag.getCompoundTag(BOUNDS_KEY));
        }

        NBTTagList glueList = tag.getTagList(GLUE_KEY, 10);
        for (int index = 0; index < glueList.tagCount(); index++) {
            this.superglue.add(SuperGlueEntity.readBox(glueList.getCompoundTagAt(index)));
        }

        // Rebuilt from the blocks rather than saved, since the registry is the only thing that
        // decides which block is an actor.
        for (StructureBlockInfo info : this.blocks.values()) {
            if (MovementBehaviour.get(info.state()) != null) {
                this.actors.add(new Actor(info));
            }
            MovingInteractionBehaviour interaction = MovingInteractionBehaviour.get(info.state());
            if (interaction != null) {
                this.interactors.put(info.pos(), interaction);
            }
        }

        NBTTagList actorList = tag.getTagList(ACTORS_KEY, 10);
        for (int index = 0; index < actorList.tagCount(); index++) {
            NBTTagCompound entry = actorList.getCompoundTagAt(index);
            StructureBlockInfo info = this.blocks.get(BlockPos.fromLong(entry.getLong("Pos")));
            if (info == null) {
                continue;
            }
            for (Actor actor : this.actors) {
                if (actor.info.pos().equals(info.pos())) {
                    actor.context = MovementContext.readNBT(world, info, entry, this);
                }
            }
        }

        this.storage.read(tag.getCompoundTag(STORAGE_KEY));

        this.disabledActors.clear();
        NBTTagList disabledList = tag.getTagList(DISABLED_ACTORS_KEY, 10);
        for (int index = 0; index < disabledList.tagCount(); index++) {
            ItemStack kind = new ItemStack(disabledList.getCompoundTagAt(index));
            this.disabledActors.add(kind);
            this.setActorsActive(kind, false);
        }

        this.stabilizedSubContraptions.clear();
        NBTTagList subList = tag.getTagList(SUB_CONTRAPTIONS_KEY, 10);
        for (int index = 0; index < subList.tagCount(); index++) {
            NBTTagCompound subEntry = subList.getCompoundTagAt(index);
            this.stabilizedSubContraptions.put(subEntry.getUniqueId("Id"),
                BlockFace.read(subEntry.getCompoundTag("Location")));
        }
        this.seats.clear();
        for (NBTBase seat : tag.getTagList(SEATS_KEY, 4)) {
            this.seats.add(BlockPos.fromLong(((NBTTagLong) seat).getLong()));
        }
        this.seatMapping.clear();
        NBTTagList passengerList = tag.getTagList(PASSENGERS_KEY, 10);
        for (int index = 0; index < passengerList.tagCount(); index++) {
            NBTTagCompound entry = passengerList.getCompoundTagAt(index);
            this.seatMapping.put(entry.getUniqueId("Id"), entry.getInteger("Seat"));
        }
        this.anchor = tag.hasKey(ANCHOR_KEY) ? BlockPos.fromLong(tag.getLong(ANCHOR_KEY)) : null;
        this.stalled = tag.getBoolean(STALLED_KEY);
        this.collisionWorld = new ContraptionWorld(world, this);
        this.revision++;
    }

    /**
     * Takes every captured block out of the world, which is what turns a structure into an entity.
     *
     * <p>Brittle blocks go first, so nothing they hang off is gone before they are. Glue entities
     * the search walked through are collected and shrunk to the blocks that actually came along,
     * since a span reaching outside the structure says nothing about what moves together.
     *
     * @param offset where the structure is leaving from, relative to the anchor. Zero for an
     *               assembly standing still; a mover that starts mid-step passes its own offset.
     */
    public void removeBlocksFromWorld(World world, BlockPos offset) {
        BlockPos origin = offset.add(this.anchor == null ? BlockPos.ORIGIN : this.anchor);

        for (BlockPos seat : this.seats) {
            for (SeatEntity occupied : SeatBlock.seatsAt(world, origin.add(seat))) {
                if (occupied.isBeingRidden()) {
                    this.initialPassengers.put(seat, occupied.getPassengers().get(0));
                }
            }
        }

        for (SuperGlueEntity glue : this.glueToRemove) {
            this.superglue.add(glue.getEntityBoundingBox()
                .offset(-origin.getX(), -origin.getY(), -origin.getZ()));
            glue.setDead();
        }
        this.glueToRemove.clear();

        List<AxisAlignedBB> cropped = new ArrayList<>(this.superglue.size());
        for (int index = 0; index < this.superglue.size(); index++) {
            cropped.add(null);
        }

        for (int stage : new int[] { HANGING, PAIRED, FIRM }) {
            for (var iterator = this.blocks.values().iterator(); iterator.hasNext(); ) {
                StructureBlockInfo block = iterator.next();
                if (stage != stageOf(block.state())) {
                    continue;
                }

                for (int index = 0; index < this.superglue.size(); index++) {
                    AxisAlignedBB box = this.superglue.get(index);
                    if (box == null || !box.contains(VecHelper.getCenterOf(block.pos()))) {
                        continue;
                    }
                    AxisAlignedBB grown = new AxisAlignedBB(block.pos());
                    AxisAlignedBB existing = cropped.get(index);
                    cropped.set(index, existing == null ? grown : existing.union(grown));
                }

                BlockPos target = block.pos().add(origin);
                if (this.customBlockRemoval(world, target, block.state())) {
                    continue;
                }
                if (world.getBlockState(target).getBlock() != block.state().getBlock()) {
                    // Something replaced the block between the search and now, so it is no longer
                    // ours to take.
                    iterator.remove();
                    continue;
                }
                world.removeTileEntity(target);
                lifting = true;
                try {
                    world.setBlockState(target, Blocks.AIR.getDefaultState(), REMOVE_FLAGS);
                } finally {
                    lifting = false;
                }
            }
        }

        this.superglue.clear();
        for (AxisAlignedBB box : cropped) {
            if (box == null) {
                continue;
            }
            // A span that shrank to one block holds nothing together, so it is dropped.
            if ((box.maxX - box.minX) * (box.maxY - box.minY) * (box.maxZ - box.minZ) > 1.01D) {
                this.superglue.add(box);
            }
        }

        for (StructureBlockInfo block : this.blocks.values()) {
            world.notifyNeighborsRespectDebug(block.pos().add(origin), Blocks.AIR, false);
        }
    }

    /**
     * When a block is taken and put back, among the rest. A door or a bed breaks if a neighbour
     * speaks up while only one half stands, and dust and levers speak up as they come and go, so
     * the halves never share a pass with those. A tripwire hook drops the moment it hears of a
     * neighbour while the block behind it is gone.
     */
    private static int stageOf(IBlockState state) {
        if (state.getBlock() instanceof BlockTripWireHook || state.getBlock() instanceof BlockTripWire) {
            return HANGING;
        }
        if (!BlockMovementChecks.isBrittle(state)) {
            return FIRM;
        }
        return state.getBlock() instanceof BlockDoor || state.getBlock() instanceof BlockBed
            ? PAIRED : HANGING;
    }

    /**
     * Puts the structure back, transformed to wherever the entity ended up.
     *
     * <p>Non-brittle blocks go first, so what hangs off them has something to hang off by the time
     * it lands. A block whose target is occupied by something unbreakable is dropped on the floor
     * instead, because the alternative is losing it.
     */
    public void addBlocksToWorld(World world, StructureTransform transform) {
        if (this.disassembled) {
            return;
        }
        this.disassembled = true;
        boolean shouldDropBlocks = !KineticsConfig.NO_DROP_WHEN_CONTRAPTION_REPLACE_BLOCKS;

        boolean verticalRotation = transform.rotation != Rotation.NONE
            && (transform.rotationAxis == null || transform.rotationAxis.isHorizontal());
        if (!verticalRotation) {
            this.moveMultiblocks(transform);
        }

        for (int stage : new int[] { FIRM, HANGING, PAIRED }) {
            for (StructureBlockInfo block : this.blocks.values()) {
                if (stage != stageOf(block.state())) {
                    continue;
                }

                BlockPos target = transform.apply(block.pos());
                IBlockState state = transform.apply(block.state());

                if (this.customBlockPlacement(world, target, state)) {
                    continue;
                }

                // What cannot be broken stays, and so does a solid block in the way of one that
                // takes no room.
                IBlockState existing = world.getBlockState(target);
                if (existing.getBlockHardness(world, target) == -1.0F
                    || state.getCollisionBoundingBox(world, target) == Block.NULL_AABB
                    && existing.getCollisionBoundingBox(world, target) != Block.NULL_AABB) {
                    if (shouldDropBlocks) {
                        state.getBlock().dropBlockAsItem(world, target, state, 0);
                    }
                    continue;
                }

                world.destroyBlock(target, shouldDropBlocks);
                if (state.getBlock() instanceof ShaftBlock
                    && PoweredShaftBlock.stillValid(state, world, target)) {
                    state = PoweredShaftBlock.getEquivalent(state);
                }
                // A door missing its other half breaks when it hears of a neighbour, so what hangs
                // off something stays quiet until all of it stands.
                placing = true;
                try {
                    world.setBlockState(target, state, stage == FIRM ? PLACE_FLAGS : REMOVE_FLAGS);
                } finally {
                    placing = false;
                }

                // A door or a rope would point somewhere it cannot exist, so it drops instead.
                if (verticalRotation && (state.getBlock() instanceof BlockDoor
                    || PulleyBlock.isRope(state.getBlock()))) {
                    world.destroyBlock(target, shouldDropBlocks);
                    continue;
                }

                TileEntity blockEntity = world.getTileEntity(target);
                NBTTagCompound data = block.nbt();
                if (blockEntity != null && data != null) {
                    data = data.copy();
                    data.setInteger("x", target.getX());
                    data.setInteger("y", target.getY());
                    data.setInteger("z", target.getZ());
                    if (blockEntity instanceof IMultiBlockEntityContainer
                        && (verticalRotation || data.hasKey(LAST_KNOWN_POS_KEY))) {
                        data.removeTag(CONTROLLER_KEY);
                        if (blockEntity instanceof FluidTankBlockEntity) {
                            data.removeTag("Size");
                            data.removeTag("Height");
                            data.removeTag(LAST_KNOWN_POS_KEY);
                        } else {
                            data.setTag(LAST_KNOWN_POS_KEY, NBTUtil.createPosTag(target.down()));
                        }
                    }
                    if (verticalRotation && blockEntity instanceof PulleyBlockEntity) {
                        data.removeTag("Offset");
                        data.removeTag("InitialOffset");
                    }
                    blockEntity.readFromNBT(data);
                    transform.apply(blockEntity);
                }
                if (blockEntity != null) {
                    this.storage.unmount(block.pos(), blockEntity);
                }
            }
        }
        for (StructureBlockInfo block : this.blocks.values()) {
            BlockPos target = transform.apply(block.pos());
            if (BlockMovementChecks.isBrittle(block.state()) && !world.isAirBlock(target)) {
                world.notifyNeighborsRespectDebug(target, world.getBlockState(target).getBlock(), true);
            }
        }
        this.storage.unmountFluids(world, transform);
        // Tanks that landed loose form once they hold their fluid, so unlike fluids stay apart.
        for (StructureBlockInfo block : this.blocks.values()) {
            if (!world.isRemote && world.getTileEntity(transform.apply(block.pos()))
                instanceof FluidTankBlockEntity tank) {
                ConnectivityHandler.formMulti(tank);
            }
        }

        for (AxisAlignedBB box : this.superglue) {
            if (world.isRemote) {
                continue;
            }
            Vec3d min = transform.apply(new Vec3d(box.minX, box.minY, box.minZ));
            Vec3d max = transform.apply(new Vec3d(box.maxX, box.maxY, box.maxZ));
            world.spawnEntity(new SuperGlueEntity(world, new AxisAlignedBB(min, max)));
        }
    }

    /**
     * Points every part of a vault or tank at where its controller lands. The controller is the
     * corner with the lowest coordinates, so a turn can hand that role, and what it holds, to
     * another part.
     */
    private void moveMultiblocks(StructureTransform transform) {
        Map<BlockPos, List<StructureBlockInfo>> multiblocks = new HashMap<>();
        for (StructureBlockInfo block : this.blocks.values()) {
            if (block.nbt() != null && block.nbt().hasKey(CONTROLLER_KEY)
                && !block.nbt().hasKey(LAST_KNOWN_POS_KEY)) {
                multiblocks.computeIfAbsent(
                    NBTUtil.getPosFromTag(block.nbt().getCompoundTag(CONTROLLER_KEY)),
                    controller -> new ArrayList<>()).add(block);
            }
        }

        multiblocks.forEach((controller, parts) -> {
            BlockPos corner = parts.stream().map(part -> transform.apply(part.pos()))
                .reduce((a, b) -> new BlockPos(Math.min(a.getX(), b.getX()),
                    Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()))).get();
            StructureBlockInfo from = this.blocks.get(controller);
            StructureBlockInfo to = this.blocks.get(transform.unapply(corner));
            NBTTagCompound cornerTag = NBTUtil.createPosTag(corner);
            if (from == null || to == null) {
                // Part of it was left behind, so what landed has to form again.
                parts.forEach(part -> part.nbt().setTag(LAST_KNOWN_POS_KEY, cornerTag));
                return;
            }
            parts.forEach(part -> part.nbt().setTag(CONTROLLER_KEY, cornerTag));
            for (String key : new String[] { "Size", "Length", "Height", "Tank" }) {
                if (from.nbt().hasKey(key)) {
                    to.nbt().setTag(key, from.nbt().getTag(key));
                }
            }
        });
    }

    /**
     * Grows the bounds to a cylinder around {@code axis}, so a structure that turns is never culled
     * at the angle it happens to be baked at.
     */
    public void expandBoundsAroundAxis(EnumFacing.Axis axis) {
        int radius = (int) Math.ceil(radius(this.blocks.keySet(), axis));

        int maxX = radius + 2;
        int maxY = radius + 2;
        int maxZ = radius + 2;
        int minX = -radius - 1;
        int minY = -radius - 1;
        int minZ = -radius - 1;

        switch (axis) {
            case X -> {
                maxX = (int) this.bounds.maxX;
                minX = (int) this.bounds.minX;
            }
            case Y -> {
                maxY = (int) this.bounds.maxY;
                minY = (int) this.bounds.minY;
            }
            case Z -> {
                maxZ = (int) this.bounds.maxZ;
                minZ = (int) this.bounds.minZ;
            }
        }

        this.bounds = new AxisAlignedBB(minX, minY, minZ, maxX, maxY, maxZ);
    }

    /** How far the furthest block sits from the axis, measured in the plane across it. */
    public static double radius(Iterable<? extends Vec3i> blocks, EnumFacing.Axis axis) {
        int maxDistanceSquared = 0;
        for (Vec3i vec : blocks) {
            int a = axis == EnumFacing.Axis.X ? vec.getY() : vec.getX();
            int b = axis == EnumFacing.Axis.Z ? vec.getY() : vec.getZ();
            maxDistanceSquared = Math.max(maxDistanceSquared, a * a + b * b);
        }
        return Math.sqrt(maxDistanceSquared);
    }

    /**
     * Called when the entity holding this contraption goes away for any reason. Every actor gets a
     * chance to tidy up after itself.
     */
    public void stop(World world) {
        this.forEachActor((behaviour, context) -> {
            behaviour.stopMoving(context);
            context.position = null;
            context.motion = Vec3d.ZERO;
            context.relativeMotion = Vec3d.ZERO;
            context.rotation = vec -> vec;
        });
    }

    /**
     * One actor: the block as captured, and its live state while the structure moves. The context
     * is null until a mover calls {@link #startMoving}.
     */
    public static final class Actor {

        public StructureBlockInfo info;
        public @Nullable MovementContext context;

        private Actor(StructureBlockInfo info) {
            this.info = info;
        }
    }

    private static @Nullable BlockPos poll(Set<BlockPos> frontier) {
        var iterator = frontier.iterator();
        if (!iterator.hasNext()) {
            return null;
        }
        BlockPos next = iterator.next();
        iterator.remove();
        return next;
    }
}
