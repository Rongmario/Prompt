/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.signal;

import net.minecraft.block.state.IBlockState;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.content.trains.GlobalRailwayManager;
import zone.rong.prompt.content.trains.graph.EdgePointType;
import zone.rong.prompt.content.trains.graph.TrackGraph;
import zone.rong.prompt.content.trains.graph.TrackNode;
import zone.rong.prompt.content.trains.signal.SignalBlockEntity.OverlayState;
import zone.rong.prompt.content.trains.signal.SignalBlockEntity.SignalState;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;

/**
 * Where one signal block ends and the next begins.
 *
 * <p>A boundary has two sides, and each side names the group a train entering from that side is
 * about to occupy. A signal block entity may stand on either side, and two of them facing opposite
 * ways share one boundary, which is why the per-side state is kept here rather than on the block.
 *
 * <p>Create also has chain signals, which read the signals beyond them before turning green. Its
 * wrench cycles a signal between the two. That is not ported, so every signal here is an entry
 * signal.
 */
public class SignalBoundary extends TrackEdgePoint {

    private final Map<BlockPos, Boolean> blockEntitiesPrimary = new HashMap<>();
    private final Map<BlockPos, Boolean> blockEntitiesSecondary = new HashMap<>();

    private final UUID[] groups = new UUID[2];
    private final boolean[] sidesToUpdate = { true, true };
    private final SignalState[] cachedStates = { SignalState.INVALID, SignalState.INVALID };

    private final SignalType[] types = { SignalType.ENTRY_SIGNAL, SignalType.ENTRY_SIGNAL };
    /** The signals each cross signal side waits on, by the side of them it reads. */
    private final Map<Integer, Map<UUID, Boolean>> chainedSignals = new HashMap<>();

    public SignalType getType(boolean primary) {
        return this.types[index(primary)];
    }

    public void setType(boolean primary, SignalType type) {
        this.types[index(primary)] = type;
    }

    public SignalType getTypeFor(BlockPos pos) {
        return this.getType(this.blockEntitiesPrimary.containsKey(pos));
    }

    public void cycleSignalType(BlockPos pos) {
        this.setType(this.blockEntitiesPrimary.containsKey(pos),
            this.getTypeFor(pos) == SignalType.ENTRY_SIGNAL
                ? SignalType.CROSS_SIGNAL : SignalType.ENTRY_SIGNAL);
    }

    public Map<BlockPos, Boolean> blockEntities(boolean primary) {
        return primary ? this.blockEntitiesPrimary : this.blockEntitiesSecondary;
    }

    private static int index(boolean primary) {
        return primary ? 0 : 1;
    }

    public void setGroup(boolean primary, @Nullable UUID groupId) {
        UUID previous = this.groups[index(primary)];
        this.groups[index(primary)] = groupId;

        Map<UUID, SignalEdgeGroup> groups = GlobalRailwayManager.get().getSignalEdgeGroups();
        UUID opposite = this.groups[index(!primary)];

        SignalEdgeGroup oppositeGroup = opposite == null ? null : groups.get(opposite);
        if (oppositeGroup != null) {
            if (previous != null) {
                oppositeGroup.removeAdjacent(previous);
            }
            if (groupId != null) {
                oppositeGroup.putAdjacent(groupId);
            }
        }

        SignalEdgeGroup group = groupId == null ? null : groups.get(groupId);
        if (group != null && opposite != null) {
            group.putAdjacent(opposite);
        }
    }

    public void setGroupAndUpdate(TrackNode side, UUID groupId) {
        boolean primary = this.isPrimary(side);
        this.setGroup(primary, groupId);
        this.sidesToUpdate[index(primary)] = false;
        this.chainedSignals.remove(index(primary));
    }

    /** Both sides re-spread, which is what a rebuilt graph needs. */
    public void queueUpdateAll() {
        this.sidesToUpdate[0] = true;
        this.sidesToUpdate[1] = true;
    }

    public void queueUpdate(TrackNode side) {
        this.sidesToUpdate[index(this.isPrimary(side))] = true;
    }

    public @Nullable UUID getGroup(TrackNode side) {
        return this.groups[index(this.isPrimary(side))];
    }

    public @Nullable UUID getGroup(boolean primary) {
        return this.groups[index(primary)];
    }

    @Override
    public boolean canMerge() {
        return true;
    }

    @Override
    public boolean canCoexistWith(EdgePointType<?> otherType, boolean front) {
        return otherType == this.getType();
    }

    @Override
    public void invalidate(World world) {
        for (boolean primary : new boolean[] { true, false }) {
            for (BlockPos pos : new HashMap<>(this.blockEntities(primary)).keySet()) {
                this.invalidateAt(world, pos);
            }
        }
        for (UUID group : this.groups) {
            if (group != null) {
                GlobalRailwayManager.get().getSignalEdgeGroups().remove(group);
            }
        }
    }

    @Override
    public void blockEntityAdded(SmartBlockEntity blockEntity, boolean front) {
        if (this.blockEntities(front).isEmpty()) {
            IBlockState state = blockEntity.getWorld().getBlockState(blockEntity.getPos());
            if (state.getBlock() instanceof SignalBlock) {
                this.setType(front, state.getValue(SignalBlock.TYPE));
            }
        }
        this.blockEntities(front).put(blockEntity.getPos(),
            blockEntity instanceof SignalBlockEntity signal && signal.getReportedPower());
    }

    public void updateBlockEntityPower(SignalBlockEntity blockEntity) {
        for (boolean primary : new boolean[] { true, false }) {
            Map<BlockPos, Boolean> map = this.blockEntities(primary);
            if (map.containsKey(blockEntity.getPos())) {
                map.put(blockEntity.getPos(), blockEntity.getReportedPower());
            }
        }
    }

    @Override
    public void blockEntityRemoved(BlockPos blockEntityPos, boolean front) {
        this.blockEntitiesPrimary.remove(blockEntityPos);
        this.blockEntitiesSecondary.remove(blockEntityPos);
        if (this.blockEntitiesPrimary.isEmpty() && this.blockEntitiesSecondary.isEmpty()) {
            this.removeFromAllGraphs();
        }
    }

    @Override
    public void onRemoved(TrackGraph graph) {
        super.onRemoved(graph);
        SignalPropagator.onSignalRemoved(graph, this);
    }

    @Override
    public boolean canNavigateVia(TrackNode side) {
        return !this.blockEntities(this.isPrimary(side)).isEmpty();
    }

    /** Whether the block entity at {@code pos} should draw the marker on its target track. */
    public OverlayState getOverlayFor(BlockPos pos) {
        for (boolean primary : new boolean[] { true, false }) {
            if (!this.blockEntities(primary).containsKey(pos)) {
                continue;
            }
            return this.blockEntities(!primary).isEmpty() ? OverlayState.RENDER : OverlayState.DUAL;
        }
        return OverlayState.SKIP;
    }

    public SignalState getStateFor(BlockPos pos) {
        for (boolean primary : new boolean[] { true, false }) {
            if (this.blockEntities(primary).containsKey(pos)) {
                return this.cachedStates[index(primary)];
            }
        }
        return SignalState.INVALID;
    }

    /** A powered signal block is held red whatever the track beyond it is doing. */
    public boolean isForcedRed(TrackNode side) {
        return this.isForcedRed(this.isPrimary(side));
    }

    public boolean isForcedRed(boolean primary) {
        for (Boolean powered : this.blockEntities(primary).values()) {
            if (powered) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void tick(TrackGraph graph, boolean preTrains) {
        super.tick(graph, preTrains);
        if (!preTrains) {
            this.tickState(graph);
            return;
        }
        for (boolean primary : new boolean[] { true, false }) {
            if (!this.sidesToUpdate[index(primary)]) {
                continue;
            }
            this.sidesToUpdate[index(primary)] = false;
            SignalPropagator.propagateSignalGroup(graph, this, primary);
            this.chainedSignals.remove(index(primary));
        }
    }

    private void tickState(TrackGraph graph) {
        Map<UUID, SignalEdgeGroup> groups = GlobalRailwayManager.get().getSignalEdgeGroups();
        for (boolean primary : new boolean[] { true, false }) {
            if (this.blockEntities(primary).isEmpty()) {
                continue;
            }

            UUID group = this.groups[index(primary)];
            // Both sides naming one group means no signal block was split off, so there is
            // nothing for this side to report.
            if (group == null || group.equals(this.groups[index(!primary)])) {
                this.cachedStates[index(primary)] = SignalState.INVALID;
                continue;
            }

            SignalEdgeGroup edgeGroup = groups.get(group);
            if (edgeGroup == null) {
                this.cachedStates[index(primary)] = SignalState.INVALID;
                continue;
            }

            boolean occupied = this.isForcedRed(primary) || edgeGroup.isOccupiedUnless(this);
            this.cachedStates[index(primary)] =
                occupied ? SignalState.RED : this.resolveSignalChain(graph, primary);
        }
    }

    /** Yellow means some of the ways on from a cross signal are free and others are not. */
    private SignalState resolveSignalChain(TrackGraph graph, boolean primary) {
        if (this.getType(primary) != SignalType.CROSS_SIGNAL) {
            return SignalState.GREEN;
        }
        Map<UUID, Boolean> chain = this.chainedSignals.computeIfAbsent(index(primary),
            key -> SignalPropagator.collectChainedSignals(graph, this, primary));

        boolean allFree = true;
        boolean noneFree = true;
        for (Map.Entry<UUID, Boolean> entry : chain.entrySet()) {
            SignalBoundary other = graph.getPoint(EdgePointType.SIGNAL, entry.getKey());
            if (other == null) {
                this.chainedSignals.remove(index(primary));
                return SignalState.INVALID;
            }
            if (other.blockEntities(entry.getValue()).isEmpty()) {
                continue;
            }
            SignalState state = other.cachedStates[index(entry.getValue())];
            allFree &= state == SignalState.GREEN || state == SignalState.INVALID;
            noneFree &= state == SignalState.RED;
        }
        if (allFree) {
            return SignalState.GREEN;
        }
        return noneFree ? SignalState.RED : SignalState.YELLOW;
    }

    @Override
    public void read(NBTTagCompound tag, boolean migration) {
        super.read(tag, migration);
        if (migration) {
            return;
        }
        this.blockEntitiesPrimary.clear();
        this.blockEntitiesSecondary.clear();

        for (boolean primary : new boolean[] { true, false }) {
            String key = primary ? "Tiles1" : "Tiles2";
            NBTTagList list = tag.getTagList(key, 10);
            for (int i = 0; i < list.tagCount(); i++) {
                NBTTagCompound entry = list.getCompoundTagAt(i);
                this.blockEntities(primary).put(
                    NBTUtil.getPosFromTag(entry.getCompoundTag("Pos")), entry.getBoolean("Power"));
            }

            this.types[index(primary)] = SignalType.values()[Math.min(
                tag.getInteger(primary ? "Type1" : "Type2"), SignalType.values().length - 1)];
            String groupKey = primary ? "Group1" : "Group2";
            this.groups[index(primary)] =
                tag.hasUniqueId(groupKey) ? tag.getUniqueId(groupKey) : null;
            this.sidesToUpdate[index(primary)] = tag.getBoolean(primary ? "Update1" : "Update2");
            this.cachedStates[index(primary)] = SignalState.values()[Math.min(
                tag.getInteger(primary ? "State1" : "State2"), SignalState.values().length - 1)];
        }
    }

    @Override
    public void write(NBTTagCompound tag) {
        super.write(tag);
        for (boolean primary : new boolean[] { true, false }) {
            Map<BlockPos, Boolean> map = this.blockEntities(primary);
            if (!map.isEmpty()) {
                NBTTagList list = new NBTTagList();
                map.forEach((pos, powered) -> {
                    NBTTagCompound entry = new NBTTagCompound();
                    entry.setTag("Pos", NBTUtil.createPosTag(pos));
                    entry.setBoolean("Power", powered);
                    list.appendTag(entry);
                });
                tag.setTag(primary ? "Tiles1" : "Tiles2", list);
            }
            if (this.groups[index(primary)] != null) {
                tag.setUniqueId(primary ? "Group1" : "Group2", this.groups[index(primary)]);
            }
            tag.setInteger(primary ? "Type1" : "Type2", this.types[index(primary)].ordinal());
            tag.setBoolean(primary ? "Update1" : "Update2", this.sidesToUpdate[index(primary)]);
            tag.setInteger(primary ? "State1" : "State2",
                this.cachedStates[index(primary)].ordinal());
        }
    }
}
