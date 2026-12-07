/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockButton;
import net.minecraft.block.BlockChest;
import net.minecraft.block.BlockSlime;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.api.contraption.BlockMovementChecks;
import zone.rong.prompt.content.contraptions.chassis.AbstractChassisBlock;
import zone.rong.prompt.content.contraptions.chassis.ChassisBlockEntity;
import zone.rong.prompt.content.contraptions.chassis.StickerBlock;
import zone.rong.prompt.content.contraptions.glue.SuperGlueEntity;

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

    public static final int MAX_BLOCKS = 2048;

    private static final int SEARCH_LIMIT = 100000;
    private static final String BLOCKS_KEY = "Blocks";
    private static final String GLUE_KEY = "Superglue";
    private static final String ANCHOR_KEY = "Anchor";
    private static final String STALLED_KEY = "Stalled";

    public @Nullable BlockPos anchor;
    public AxisAlignedBB bounds = new AxisAlignedBB(BlockPos.ORIGIN);
    public boolean stalled;
    public boolean disassembled;

    protected final Map<BlockPos, StructureBlockInfo> blocks = new HashMap<>();

    /** What the client needs to render a block entity, which is less than its full save data. */
    protected final Map<BlockPos, NBTTagCompound> updateTags = new HashMap<>();

    protected final List<AxisAlignedBB> superglue = new ArrayList<>();

    /** Glue entities the search walked through, so assembly can take them out of the world. */
    private final Set<SuperGlueEntity> glueToRemove = new HashSet<>();

    private @Nullable ContraptionWorld collisionWorld;

    private int revision;

    /**
     * Does whatever assembling this kind of contraption means: pick the anchor, run the search, and
     * refuse if what it found is not valid for this mover.
     */
    public abstract boolean assemble(World world, BlockPos pos) throws AssemblyException;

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
        throw AssemblyException.structureTooLarge(MAX_BLOCKS);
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
    protected boolean isAnchoringBlockAt(BlockPos pos) {
        return pos.equals(this.anchor);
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
        if (this.isAnchoringBlockAt(pos)) {
            return true;
        }

        IBlockState state = world.getBlockState(pos);
        if (!BlockMovementChecks.isMovementNecessary(state, world, pos)) {
            return true;
        }
        if (!this.movementAllowed(state, world, pos)) {
            throw AssemblyException.unmovableBlock(pos, blockName(state));
        }

        if (state.getBlock() instanceof AbstractChassisBlock
            && !moveChassis(world, pos, forcedDirection, frontier, visited)) {
            return false;
        }

        this.moveSticker(world, pos, state, frontier, visited);
        this.moveChestHalf(world, pos, state, frontier, visited);
        this.spreadThroughNeighbours(world, pos, state, forcedDirection, frontier, visited);

        this.addBlock(pos, this.capture(world, pos));
        if (this.blocks.size() > MAX_BLOCKS) {
            throw AssemblyException.structureTooLarge(MAX_BLOCKS);
        }
        return true;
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

    /** An extended sticker holds whatever is in front of it. */
    private void moveSticker(World world, BlockPos pos, IBlockState state, Set<BlockPos> frontier,
                             Set<BlockPos> visited) {
        if (!(state.getBlock() instanceof StickerBlock) || !StickerBlock.isExtended(world, pos)) {
            return;
        }
        EnumFacing facing = state.getValue(StickerBlock.FACING);
        BlockPos attached = pos.offset(facing);
        if (!visited.contains(attached)
            && !BlockMovementChecks.isNotSupportive(world.getBlockState(attached),
                facing.getOpposite())) {
            frontier.add(attached);
        }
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
            if (this.isAnchoringBlockAt(neighbourPos)) {
                continue;
            }

            IBlockState neighbour = world.getBlockState(neighbourPos);
            if (!this.movementAllowed(neighbour, world, neighbourPos)) {
                if (offset == forcedDirection) {
                    throw AssemblyException.unmovableBlock(pos, blockName(state));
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
                && !BlockMovementChecks.isNotSupportive(state, forcedDirection);

            if (glued || attached || pushed || sticks(state, neighbour, offset)) {
                frontier.add(neighbourPos);
            }
        }
    }

    /**
     * Whether two adjacent blocks hold each other. One of them has to be sticky, neither may be
     * push-only, and neither may refuse to carry across that face.
     */
    private static boolean sticks(IBlockState state, IBlockState neighbour, EnumFacing offset) {
        if (BlockMovementChecks.isBrittle(neighbour)) {
            return false;
        }
        if (!isSticky(state) && !isSticky(neighbour)) {
            return false;
        }
        if (pushOnly(state) || pushOnly(neighbour)) {
            return false;
        }
        return !BlockMovementChecks.isNotSupportive(state, offset)
            && !BlockMovementChecks.isNotSupportive(neighbour, offset.getOpposite());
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

        if (captured.nbt() != null) {
            this.updateTags.put(localPos, captured.nbt().copy());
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

    public NBTTagCompound writeNBT(NBTTagCompound tag) {
        NBTTagList blockList = new NBTTagList();
        for (StructureBlockInfo info : this.blocks.values()) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setLong("Pos", info.pos().toLong());
            entry.setInteger("State", Block.getStateId(info.state()));
            if (info.nbt() != null) {
                entry.setTag("Data", info.nbt());
            }
            NBTTagCompound updateTag = this.updateTags.get(info.pos());
            if (updateTag != null) {
                entry.setTag("Update", updateTag);
            }
            blockList.appendTag(entry);
        }
        tag.setTag(BLOCKS_KEY, blockList);

        NBTTagList glueList = new NBTTagList();
        for (AxisAlignedBB box : this.superglue) {
            NBTTagCompound entry = new NBTTagCompound();
            SuperGlueEntity.writeBox(entry, box);
            glueList.appendTag(entry);
        }
        tag.setTag(GLUE_KEY, glueList);

        if (this.anchor != null) {
            tag.setLong(ANCHOR_KEY, this.anchor.toLong());
        }
        tag.setBoolean(STALLED_KEY, this.stalled);
        return tag;
    }

    public void readNBT(NBTTagCompound tag) {
        this.blocks.clear();
        this.updateTags.clear();
        this.superglue.clear();
        this.bounds = new AxisAlignedBB(BlockPos.ORIGIN);

        NBTTagList blockList = tag.getTagList(BLOCKS_KEY, 10);
        for (int index = 0; index < blockList.tagCount(); index++) {
            NBTTagCompound entry = blockList.getCompoundTagAt(index);
            BlockPos pos = BlockPos.fromLong(entry.getLong("Pos"));
            IBlockState state = Block.getStateById(entry.getInteger("State"));
            NBTTagCompound data = entry.hasKey("Data") ? entry.getCompoundTag("Data") : null;

            this.blocks.put(pos, new StructureBlockInfo(pos, state, data));
            if (entry.hasKey("Update")) {
                this.updateTags.put(pos, entry.getCompoundTag("Update"));
            }
            this.bounds = this.bounds.union(new AxisAlignedBB(pos));
        }

        NBTTagList glueList = tag.getTagList(GLUE_KEY, 10);
        for (int index = 0; index < glueList.tagCount(); index++) {
            this.superglue.add(SuperGlueEntity.readBox(glueList.getCompoundTagAt(index)));
        }

        this.anchor = tag.hasKey(ANCHOR_KEY) ? BlockPos.fromLong(tag.getLong(ANCHOR_KEY)) : null;
        this.stalled = tag.getBoolean(STALLED_KEY);
        this.revision++;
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

    private static String blockName(IBlockState state) {
        return String.valueOf(state.getBlock().getRegistryName());
    }
}
