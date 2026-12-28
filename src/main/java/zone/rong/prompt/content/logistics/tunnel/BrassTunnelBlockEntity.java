/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.tunnel;

import net.minecraft.util.text.ITextComponent;
import zone.rong.prompt.content.equipment.goggles.IHaveGoggleInformation;
import net.minecraft.util.text.TextFormatting;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueBoxTransform;
import zone.rong.prompt.foundation.blockEntity.behaviour.INamedIconOptions;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.SidedFilteringBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.scrollValue.ScrollOptionBehaviour;
import zone.rong.prompt.foundation.gui.AllIcons;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import zone.rong.prompt.content.kinetics.belt.BeltBlockEntity;
import zone.rong.prompt.content.kinetics.belt.BeltHelper;
import zone.rong.prompt.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import zone.rong.prompt.content.logistics.funnel.AbstractFunnelBlock;
import zone.rong.prompt.content.logistics.funnel.BeltFunnelBlock;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import zone.rong.prompt.infrastructure.config.LogisticsConfig;

/**
 * The brass tunnel's distribution. An item that enters is held back, every output the tunnel's
 * group can reach is gathered, and the item is then split or handed round between them according
 * to the selection mode.
 *
 * <p>Create gives each side of a tunnel its own filter through a sided value box, and scrolls the
 * selection mode in one. Prompt has one filter for the whole tunnel, set by right-clicking it, and
 * the wrench cycles the selection mode.
 */
public class BrassTunnelBlockEntity extends BeltTunnelBlockEntity
    implements IHaveGoggleInformation {

    private static final Map<Target, ItemStack> DISTRIBUTED = new IdentityHashMap<>();

    private static final Set<Target> FULL = new HashSet<>();

    private SidedFilteringBehaviour filtering;

    private ScrollOptionBehaviour<SelectionMode> selectionMode;

    private boolean connectedLeft;

    private boolean connectedRight;

    private ItemStack stackToDistribute = ItemStack.EMPTY;

    @Nullable
    private EnumFacing stackEnteredFrom;

    private float distributionProgress;

    private int previousOutputIndex;

    private boolean newItemArrived;

    private boolean syncedOutputActive;

    private final Set<BrassTunnelBlockEntity> syncSet = new HashSet<>();

    /** Filtered targets first, then unfiltered ones, so a filtered output is served first. */
    private final List<List<Target>> distributionTargets =
        List.of(new ArrayList<>(), new ArrayList<>());

    private final BrassTunnelItemHandler tunnelCapability = new BrassTunnelItemHandler(this);

    private IItemHandler beltCapability;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        behaviours.add(this.filtering = new SidedFilteringBehaviour(this,
            new ValueBoxTransform.Sided(8, 13, 15.5) {
                @Override
                public boolean isSideActive(IBlockState state, EnumFacing side) {
                    return BrassTunnelBlockEntity.this.sides.contains(side);
                }
            }));
        this.selectionMode = new ScrollOptionBehaviour<>(SelectionMode.class,
            "prompt.logistics.when_multiple_outputs_available", this,
            new ValueBoxTransform.Sided(8, 8, 15.5) {
                @Override
                public boolean isSideActive(IBlockState state, EnumFacing side) {
                    return side == EnumFacing.UP;
                }
            });
        this.selectionMode.onlyActiveWhen(this::hasDistributionBehaviour);
        this.selectionMode.withCallback(this::shareSelectionMode);
        behaviours.add(this.selectionMode);
    }

    /** Connected tunnels hand items out the same way. */
    private void shareSelectionMode(int mode) {
        this.syncedOutputActive = false;
        for (boolean left : new boolean[] {true, false}) {
            BrassTunnelBlockEntity adjacent = this.isConnected(left) ? this.getAdjacent(left) : null;
            if (adjacent != null) {
                adjacent.selectionMode.setValue(mode);
            }
        }
    }

    public ScrollOptionBehaviour<SelectionMode> getSelectionMode() {
        return this.selectionMode;
    }

    public SidedFilteringBehaviour getFiltering() {
        return this.filtering;
    }

    public ItemStack getStackToDistribute() {
        return this.stackToDistribute;
    }

    public void setStackToDistribute(ItemStack stack, @Nullable EnumFacing enteredFrom) {
        this.stackToDistribute = stack;
        this.stackEnteredFrom = enteredFrom;
        this.distributionProgress = -1;
        if (!stack.isEmpty()) {
            this.newItemArrived = true;
        }
        this.sendData();
        this.markDirty();
    }

    public boolean canTakeItems() {
        return this.stackToDistribute.isEmpty() && !this.syncedOutputActive;
    }

    @Override
    public void tick() {
        super.tick();
        BeltBlockEntity belt = BeltHelper.getSegmentBE(this.world, this.pos.down());

        if (this.distributionProgress > 0) {
            this.distributionProgress--;
        }
        if (belt == null || belt.getSpeed() == 0) {
            return;
        }
        if (this.stackToDistribute.isEmpty() && !this.syncedOutputActive) {
            return;
        }
        if (this.world.isRemote) {
            return;
        }

        if (this.distributionProgress == -1) {
            this.distributionTargets.forEach(List::clear);
            this.syncSet.clear();

            List<Target> validOutputs = this.gatherValidOutputs();
            if (this.selectionMode.get() == SelectionMode.SYNCHRONIZE) {
                boolean allEmpty = true;
                boolean allFull = true;
                for (BrassTunnelBlockEntity tunnel : this.syncSet) {
                    boolean hasStack = !tunnel.stackToDistribute.isEmpty();
                    allEmpty &= !hasStack;
                    allFull &= hasStack;
                }
                boolean notifySyncedOut = !allEmpty;
                if (allFull || allEmpty) {
                    this.syncSet.forEach(tunnel -> tunnel.syncedOutputActive = notifySyncedOut);
                }
            }

            if (validOutputs == null || this.stackToDistribute.isEmpty()) {
                return;
            }
            for (Target target : validOutputs) {
                if (insertIntoTunnel(target, this.stackToDistribute, true) == null) {
                    continue;
                }
                this.distributionTargets
                    .get(target.tunnel.flapFilterEmpty(target.side) ? 1 : 0)
                    .add(target);
            }
            if (this.distributionTargets.get(0).isEmpty()
                && this.distributionTargets.get(1).isEmpty()) {
                return;
            }

            if (this.newItemArrived) {
                this.newItemArrived = false;
                this.distributionProgress = 2;
            } else {
                if (this.selectionMode.get() != SelectionMode.SYNCHRONIZE || this.syncedOutputActive) {
                    this.distributionProgress = LogisticsConfig.BRASS_TUNNEL_TIMER;
                    this.sendData();
                }
                return;
            }
        }

        if (this.distributionProgress != 0) {
            return;
        }
        for (List<Target> targets : this.distributionTargets) {
            if (this.stackToDistribute.isEmpty()) {
                break;
            }
            List<Target> validTargets = new ArrayList<>();
            for (Target target : targets) {
                if (target.tunnel == this && target.side == this.stackEnteredFrom) {
                    continue;
                }
                if (!target.tunnel.isInvalid()) {
                    validTargets.add(target);
                }
            }
            this.distribute(validTargets);
            this.distributionProgress = -1;
        }
    }

    private void distribute(List<Target> validTargets) {
        int amountTargets = validTargets.size();
        if (amountTargets == 0) {
            return;
        }
        DISTRIBUTED.clear();
        FULL.clear();

        int indexStart = this.previousOutputIndex % amountTargets;
        SelectionMode mode = this.selectionMode.get();
        boolean force = mode == SelectionMode.FORCED_ROUND_ROBIN
            || mode == SelectionMode.FORCED_SPLIT;
        boolean split = mode == SelectionMode.FORCED_SPLIT || mode == SelectionMode.SPLIT;
        boolean robin = mode == SelectionMode.FORCED_ROUND_ROBIN
            || mode == SelectionMode.ROUND_ROBIN;

        if (mode == SelectionMode.RANDOMIZE) {
            indexStart = this.world.rand.nextInt(amountTargets);
        }
        if (mode == SelectionMode.PREFER_NEAREST || mode == SelectionMode.SYNCHRONIZE) {
            indexStart = 0;
        }

        ItemStack toDistribute = this.stackToDistribute.copy();
        for (boolean distributeAgain : new boolean[] {true, false}) {
            ItemStack toDistributeThisCycle = null;
            int remainingOutputs = amountTargets;
            int leftovers = 0;

            // A split pass is simulated first, so a full output does not get a share.
            for (boolean simulate : new boolean[] {true, false}) {
                if (remainingOutputs == 0) {
                    break;
                }
                leftovers = 0;
                int index = indexStart;
                int stackSize = toDistribute.getCount();
                int splitStackSize = stackSize / remainingOutputs;
                int splitRemainder = stackSize % remainingOutputs;
                int visited = 0;

                toDistributeThisCycle = toDistribute.copy();
                if (!(force || split) && simulate) {
                    continue;
                }

                while (visited < amountTargets) {
                    Target target = validTargets.get(index);
                    index = (index + 1) % amountTargets;
                    visited++;

                    if (FULL.contains(target)) {
                        if (split && simulate) {
                            remainingOutputs--;
                        }
                        continue;
                    }

                    int count = split ? splitStackSize + (splitRemainder > 0 ? 1 : 0) : stackSize;
                    ItemStack toOutput = toDistributeThisCycle.copy();
                    toOutput.setCount(count);

                    boolean alreadyGiven = DISTRIBUTED.containsKey(target);
                    if (alreadyGiven) {
                        toOutput.grow(DISTRIBUTED.get(target).getCount());
                    }

                    ItemStack remainder = insertIntoTunnel(target, toOutput, true);
                    if (remainder == null
                        || remainder.getCount() == (alreadyGiven ? count + 1 : count)) {
                        if (force) {
                            return;
                        }
                        if (split && simulate) {
                            remainingOutputs--;
                        }
                        if (!simulate) {
                            FULL.add(target);
                        }
                        if (robin) {
                            break;
                        }
                        continue;
                    } else if (!remainder.isEmpty() && !simulate) {
                        FULL.add(target);
                    }

                    if (!simulate) {
                        toOutput.shrink(remainder.getCount());
                        DISTRIBUTED.put(target, toOutput);
                    }

                    leftovers += remainder.getCount();
                    toDistributeThisCycle.shrink(count);
                    if (toDistributeThisCycle.isEmpty()) {
                        break;
                    }
                    splitRemainder--;
                    if (!split) {
                        break;
                    }
                }
            }

            toDistribute.setCount(toDistributeThisCycle.getCount() + leftovers);
            if (leftovers == 0 && distributeAgain || !split) {
                break;
            }
        }

        int failed = 0;
        for (Map.Entry<Target, ItemStack> entry : DISTRIBUTED.entrySet()) {
            failed += insertIntoTunnel(entry.getKey(), entry.getValue(), false).getCount();
        }

        toDistribute.grow(failed);
        this.stackToDistribute.setCount(toDistribute.getCount());
        if (this.stackToDistribute.isEmpty()) {
            this.stackToDistribute = ItemStack.EMPTY;
            this.stackEnteredFrom = null;
        }
        this.previousOutputIndex = (this.previousOutputIndex + 1) % amountTargets;
        this.markDirty();
        this.sendData();
    }

    /**
     * Returns what the output would not take, or null when it cannot be used at all.
     */
    @Nullable
    private ItemStack insertIntoTunnel(Target target, ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) {
            return stack;
        }
        BrassTunnelBlockEntity tunnel = target.tunnel;
        EnumFacing side = target.side;
        if (!tunnel.testFlapFilter(side, stack)) {
            return null;
        }

        BeltBlockEntity below = BeltHelper.getSegmentBE(this.world, tunnel.pos.down());
        if (below == null) {
            return null;
        }
        BlockPos offset = tunnel.pos.down().offset(side);
        DirectBeltInputBehaviour sideOutput =
            BlockEntityBehaviour.get(this.world, offset, DirectBeltInputBehaviour.TYPE);
        if (sideOutput != null) {
            if (!sideOutput.canInsertFromSide(side)) {
                return null;
            }
            ItemStack result = sideOutput.handleInsertion(stack, side, simulate);
            if (result.isEmpty() && !simulate) {
                tunnel.flap(side, false);
            }
            return result;
        }

        // Nothing to insert into, so the item is thrown off the end of the belt.
        if (side != below.getMovementFacing()
            || this.world.getBlockState(offset)
                .isSideSolid(this.world, offset, side.getOpposite())) {
            return null;
        }
        BeltBlockEntity controller = below.getControllerBE();
        if (controller == null) {
            return null;
        }
        if (!simulate) {
            tunnel.flap(side, true);
            float beltSpeed = below.getDirectionAwareBeltMovementSpeed();
            float movementSpeed = Math.max(Math.abs(beltSpeed), 1 / 8.0F);
            int additionalOffset = beltSpeed > 0 ? 1 : 0;
            Vec3d outPos =
                BeltHelper.getVectorForOffset(controller, below.index + additionalOffset);
            Vec3d outMotion = new Vec3d(side.getDirectionVec())
                .scale(movementSpeed).add(0, 1 / 8.0, 0);
            EntityItem dropped = new EntityItem(this.world, outPos.x,
                outPos.y + 6 / 16.0, outPos.z, stack.copy());
            dropped.motionX = outMotion.x;
            dropped.motionY = outMotion.y;
            dropped.motionZ = outMotion.z;
            dropped.velocityChanged = true;
            dropped.setDefaultPickupDelay();
            this.world.spawnEntity(dropped);
        }
        return ItemStack.EMPTY;
    }

    /** A closed side answers with whatever filter stands beside the tunnel. */
    public boolean testFlapFilter(EnumFacing side, ItemStack stack) {
        if (this.sides.contains(side)) {
            return this.filtering.test(side, stack);
        }
        FilteringBehaviour adjacent = this.adjacentFilter(side);
        return adjacent == null || adjacent.test(stack);
    }

    public boolean flapFilterEmpty(EnumFacing side) {
        if (this.sides.contains(side)) {
            return this.filtering.getFilter(side).isEmpty();
        }
        FilteringBehaviour adjacent = this.adjacentFilter(side);
        return adjacent == null || adjacent.getFilter().isEmpty();
    }

    private @Nullable FilteringBehaviour adjacentFilter(EnumFacing side) {
        return BlockEntityBehaviour.get(this.world, this.pos.offset(side), FilteringBehaviour.TYPE);
    }

    public boolean canInsert(EnumFacing side, ItemStack stack) {
        if (!this.filtering.test(side, stack)) {
            return false;
        }
        return !this.hasDistributionBehaviour() || this.stackToDistribute.isEmpty();
    }

    public boolean hasDistributionBehaviour() {
        if (this.flaps.isEmpty()) {
            return false;
        }
        if (this.connectedLeft || this.connectedRight) {
            return true;
        }
        IBlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof BrassTunnelBlock)) {
            return false;
        }
        EnumFacing.Axis axis = state.getValue(BeltTunnelBlock.HORIZONTAL_AXIS);
        return this.flaps.keySet().stream().anyMatch(side -> side.getAxis() != axis);
    }

    /**
     * Every output this tunnel and the ones beside it can reach, or null while the group is
     * waiting for a synchronised release.
     */
    @Nullable
    private List<Target> gatherValidOutputs() {
        List<Target> validOutputs = new ArrayList<>();
        this.addValidOutputsOf(this, validOutputs);
        for (boolean left : new boolean[] {true, false}) {
            BrassTunnelBlockEntity adjacent = this.getAdjacent(left);
            while (adjacent != null) {
                this.addValidOutputsOf(adjacent, validOutputs);
                adjacent = adjacent.getAdjacent(left);
            }
        }
        if (!this.syncedOutputActive && this.selectionMode.get() == SelectionMode.SYNCHRONIZE) {
            return null;
        }
        return validOutputs;
    }

    private void addValidOutputsOf(BrassTunnelBlockEntity tunnel, List<Target> validOutputs) {
        this.syncSet.add(tunnel);
        BeltBlockEntity below = BeltHelper.getSegmentBE(this.world, tunnel.pos.down());
        if (below == null || !(this.getBlockState().getBlock() instanceof BrassTunnelBlock)) {
            return;
        }
        EnumFacing movementFacing = below.getMovementFacing();
        boolean prioritizeSides = tunnel == this;

        // The tunnel's own side outputs come before the ones further along the belt.
        for (boolean sidePass : new boolean[] {true, false}) {
            if (!prioritizeSides && sidePass) {
                continue;
            }
            for (EnumFacing direction : EnumFacing.Plane.HORIZONTAL) {
                if (direction == movementFacing && below.getSpeed() == 0
                    || direction == movementFacing.getOpposite()
                    || !tunnel.sides.contains(direction)
                    || prioritizeSides
                        && sidePass == (direction.getAxis() == movementFacing.getAxis())) {
                    continue;
                }

                BlockPos offset = tunnel.pos.down().offset(direction);
                IBlockState potentialFunnel = this.world.getBlockState(offset.up());
                if (potentialFunnel.getBlock() instanceof BeltFunnelBlock
                    && potentialFunnel.getValue(BeltFunnelBlock.SHAPE)
                        == BeltFunnelBlock.Shape.PULLING
                    && AbstractFunnelBlock.getFunnelFacing(potentialFunnel) == direction) {
                    continue;
                }

                DirectBeltInputBehaviour input =
                    BlockEntityBehaviour.get(this.world, offset, DirectBeltInputBehaviour.TYPE);
                if (input == null) {
                    if (direction == movementFacing && !this.world.getBlockState(offset)
                        .isSideSolid(this.world, offset, direction.getOpposite())) {
                        validOutputs.add(new Target(tunnel, direction));
                    }
                } else if (input.canInsertFromSide(direction)) {
                    validOutputs.add(new Target(tunnel, direction));
                }
            }
        }
    }

    public List<ItemStack> grabAllStacksOfGroup(boolean simulate) {
        List<ItemStack> list = new ArrayList<>();
        if (!this.stackToDistribute.isEmpty()) {
            list.add(this.stackToDistribute);
            if (!simulate) {
                this.setStackToDistribute(ItemStack.EMPTY, null);
            }
        }
        for (boolean left : new boolean[] {true, false}) {
            BrassTunnelBlockEntity adjacent = this.getAdjacent(left);
            while (adjacent != null) {
                if (!adjacent.stackToDistribute.isEmpty()) {
                    list.add(adjacent.stackToDistribute);
                    if (!simulate) {
                        adjacent.setStackToDistribute(ItemStack.EMPTY, null);
                    }
                }
                adjacent = adjacent.getAdjacent(left);
            }
        }
        return list;
    }

    @Override
    public void updateTunnelConnections() {
        super.updateTunnelConnections();
        boolean nowConnectedLeft = this.determineIfConnected(true);
        boolean nowConnectedRight = this.determineIfConnected(false);
        boolean changed = this.connectedLeft != nowConnectedLeft
            || this.connectedRight != nowConnectedRight;

        this.connectedLeft = nowConnectedLeft;
        this.connectedRight = nowConnectedRight;
        if (!changed) {
            return;
        }
        for (boolean left : new boolean[] {true, false}) {
            BrassTunnelBlockEntity adjacent = this.getAdjacent(left);
            if (adjacent != null && !this.world.isRemote) {
                adjacent.updateTunnelConnections();
                adjacent.selectionMode.setValue(this.selectionMode.getValue());
            }
        }
        this.sendData();
    }

    private boolean determineIfConnected(boolean leftSide) {
        if (this.flaps.isEmpty()) {
            return false;
        }
        BrassTunnelBlockEntity adjacent = this.getAdjacent(leftSide);
        return adjacent != null && !adjacent.flaps.isEmpty();
    }

    public boolean isConnected(boolean leftSide) {
        return leftSide ? this.connectedLeft : this.connectedRight;
    }

    @Nullable
    private BrassTunnelBlockEntity getAdjacent(boolean leftSide) {
        IBlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof BrassTunnelBlock)) {
            return null;
        }
        EnumFacing.Axis axis = state.getValue(BeltTunnelBlock.HORIZONTAL_AXIS);
        EnumFacing base =
            EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, axis);
        EnumFacing direction = leftSide ? base.rotateYCCW() : base.rotateY();
        BlockPos adjacentPos = this.pos.offset(direction);
        IBlockState adjacentState = this.world.getBlockState(adjacentPos);

        if (!(adjacentState.getBlock() instanceof BrassTunnelBlock)
            || adjacentState.getValue(BeltTunnelBlock.HORIZONTAL_AXIS) != axis) {
            return null;
        }
        TileEntity adjacent = this.world.getTileEntity(adjacentPos);
        return adjacent instanceof BrassTunnelBlockEntity tunnel && !tunnel.isInvalid()
            ? tunnel : null;
    }

    public IItemHandler getBeltCapability() {
        if (this.beltCapability == null) {
            TileEntity belt = this.world.getTileEntity(this.pos.down());
            if (belt != null) {
                this.beltCapability =
                    belt.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null);
            }
        }
        return this.beltCapability;
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing side) {
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY
            || super.hasCapability(capability, side);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing side) {
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY
            ? (T) this.tunnelCapability : super.getCapability(capability, side);
    }

    @Override
    public void destroy() {
        super.destroy();
        if (!this.stackToDistribute.isEmpty()) {
            Block.spawnAsEntity(this.world, this.pos, this.stackToDistribute);
            this.stackToDistribute = ItemStack.EMPTY;
            this.stackEnteredFrom = null;
        }
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setBoolean("SyncedOutput", this.syncedOutputActive);
        tag.setBoolean("ConnectedLeft", this.connectedLeft);
        tag.setBoolean("ConnectedRight", this.connectedRight);
        tag.setTag("StackToDistribute", this.stackToDistribute.writeToNBT(new NBTTagCompound()));
        if (this.stackEnteredFrom != null) {
            tag.setInteger("StackEnteredFrom", this.stackEnteredFrom.getIndex());
        }
        tag.setFloat("DistributionProgress", this.distributionProgress);
        tag.setInteger("PreviousIndex", this.previousOutputIndex);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.syncedOutputActive = tag.getBoolean("SyncedOutput");
        boolean left = tag.getBoolean("ConnectedLeft");
        boolean right = tag.getBoolean("ConnectedRight");
        boolean joined = left != this.connectedLeft || right != this.connectedRight;
        this.connectedLeft = left;
        this.connectedRight = right;
        if (clientPacket && this.world != null && joined) {
            this.world.markBlockRangeForRenderUpdate(this.pos, this.pos);
        }
        this.stackToDistribute = new ItemStack(tag.getCompoundTag("StackToDistribute"));
        this.stackEnteredFrom = tag.hasKey("StackEnteredFrom")
            ? EnumFacing.byIndex(tag.getInteger("StackEnteredFrom")) : null;
        this.distributionProgress = tag.getFloat("DistributionProgress");
        this.previousOutputIndex = tag.getInteger("PreviousIndex");

        // Targets are not saved, the next distribution pass gathers them again.
        this.distributionTargets.forEach(List::clear);
    }

    /** One output side of one tunnel in the group. */
    private record Target(BrassTunnelBlockEntity tunnel, EnumFacing side) {}

    public enum SelectionMode implements INamedIconOptions {
        SPLIT,
        FORCED_SPLIT,
        ROUND_ROBIN,
        FORCED_ROUND_ROBIN,
        PREFER_NEAREST,
        RANDOMIZE,
        SYNCHRONIZE;

        /** The tunnel icons sit in one row of the atlas, in this order. */
        @Override
        public int iconColumn() {
            return AllIcons.I_TUNNEL_SPLIT.iconX / AllIcons.ICON_SIZE + this.ordinal();
        }

        @Override
        public int iconRow() {
            return AllIcons.I_TUNNEL_SPLIT.iconY / AllIcons.ICON_SIZE;
        }

        @Override
        public String getTranslationKey() {
            return "prompt.tunnel.selection_mode." + this.name().toLowerCase(Locale.ROOT);
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<ITextComponent> tooltip, boolean sneaking) {
        List<ItemStack> stacks = this.grabAllStacksOfGroup(true);
        if (stacks.isEmpty()) {
            return false;
        }
        PromptLang.translate("tooltip.brass_tunnel.contains")
            .style(TextFormatting.WHITE)
            .forGoggles(tooltip);
        for (ItemStack stack : stacks) {
            PromptLang.translate("tooltip.brass_tunnel.contains_entry", stack.getDisplayName(),
                    stack.getCount())
                .style(TextFormatting.GRAY)
                .forGoggles(tooltip);
        }
        PromptLang.translate("tooltip.brass_tunnel.retrieve")
            .style(TextFormatting.DARK_GRAY)
            .forGoggles(tooltip);
        return true;
    }
}
