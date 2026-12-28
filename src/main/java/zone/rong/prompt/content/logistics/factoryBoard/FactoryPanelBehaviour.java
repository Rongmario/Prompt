/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.factoryBoard;

import zone.rong.prompt.foundation.advancement.AllAdvancements;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.logistics.packager.PackagingRequest;
import zone.rong.prompt.content.logistics.packager.InventorySummary;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.backport.animation.LerpedFloat.Chaser;
import zone.rong.prompt.infrastructure.gui.PromptGuiHandler;
import zone.rong.prompt.infrastructure.network.PromptNetwork;
import net.minecraft.nbt.NBTTagList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.MathHelper;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.packager.PackagerBlockEntity;
import zone.rong.prompt.content.logistics.packagerLink.GlobalLogisticsManager;
import zone.rong.prompt.content.logistics.packagerLink.LogisticallyLinkedBlockItem;
import zone.rong.prompt.content.logistics.packagerLink.LogisticsManager;
import zone.rong.prompt.content.logistics.packagerLink.LogisticsNetwork;
import zone.rong.prompt.content.logistics.packagerLink.RequestPromise;
import zone.rong.prompt.content.logistics.packagerLink.RequestPromiseQueue;
import zone.rong.prompt.content.logistics.stockTicker.PackageOrderWithCrafts;
import zone.rong.prompt.content.logistics.stockTicker.StockCheckingBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BehaviourType;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueSettings;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueSettingsBoard;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.config.LogisticsConfig;

/**
 * One panel of a factory gauge, with its own item, amount, network and promises. A panel on a
 * packager restocks what the packager is attached to. Elsewhere it watches its whole network.
 */
public class FactoryPanelBehaviour extends FilteringBehaviour {

    private static final List<BehaviourType<FilteringBehaviour>> TYPES = List.of(
        new BehaviourType<>(), new BehaviourType<>(), new BehaviourType<>(),
        new BehaviourType<>());

    private static final int MAX_DEMAND = 100;

    public final PanelSlot slot;

    public boolean active;

    public boolean satisfied;

    public boolean promisedSatisfied;

    public boolean waitingForNetwork;

    public UUID network = UUID.randomUUID();

    /** Where the restocked packages go. A sign on the gauge is read when this is empty. */
    public String recipeAddress = "";

    /** Minutes before a promise is given up on, 0 for half a minute, -1 to wait forever. */
    public int promiseClearingInterval = -1;

    public final RequestPromiseQueue restockerPromises;

    /** The panels and links that feed this one. */
    public final Map<FactoryPanelPosition, FactoryPanelConnection> targetedBy =
        new LinkedHashMap<>();

    public final Map<BlockPos, FactoryPanelConnection> targetedByLinks = new LinkedHashMap<>();

    /** The panels this one feeds. */
    public final Set<FactoryPanelPosition> targeting = new LinkedHashSet<>();

    /** How many of this item one request to the inputs is expected to make. */
    public int recipeOutput = 1;

    /** The crafting grid each request is laid out in, or empty. */
    public List<ItemStack> craftingArrangement = new ArrayList<>();

    public boolean redstonePowered;

    public boolean forceClearPromises;

    /** Lit for a moment by each request. Client only. */
    public final LerpedFloat bulb = LerpedFloat.linear().startWithValue(0);

    private int timer;

    private int lastReportedLevel;

    private int lastReportedPromises;

    public FactoryPanelBehaviour(FactoryPanelBlockEntity blockEntity, PanelSlot slot) {
        super(blockEntity, new FactoryPanelSlotPositioning(slot));
        this.slot = slot;
        this.count = 0;
        this.restockerPromises = new RequestPromiseQueue(blockEntity::markDirty);
        this.onlyActiveWhen(() -> this.active);
        this.withLabel("prompt.block.factory_gauge");
        this.bulb.chase(0, 0.175F, Chaser.EXP);
    }

    private FactoryPanelBlockEntity gauge() {
        return (FactoryPanelBlockEntity) this.blockEntity;
    }

    /** A gauge holds four panels, which one copied value could not tell apart. */
    @Override
    public boolean writeToClipboard(NBTTagCompound tag, EnumFacing side) {
        return false;
    }

    @Override
    public boolean readFromClipboard(NBTTagCompound tag, EntityPlayer player, EnumFacing side,
                                     boolean simulate) {
        return false;
    }

    @Override
    public BehaviourType<?> getType() {
        return TYPES.get(this.slot.ordinal());
    }

    public static @Nullable FactoryPanelBehaviour at(World world, FactoryPanelPosition position) {
        if (!world.isBlockLoaded(position.pos())
            || !(world.getTileEntity(position.pos()) instanceof FactoryPanelBlockEntity gauge)) {
            return null;
        }
        FactoryPanelBehaviour panel = gauge.getPanel(position.slot());
        return panel.active ? panel : null;
    }

    public FactoryPanelPosition position() {
        return new FactoryPanelPosition(this.getPos(), this.slot);
    }

    public EnumFacing front() {
        return this.blockEntity.getBlockState().getValue(FactoryPanelBlock.FACING).getOpposite();
    }

    public boolean isRestocker() {
        return this.gauge().restocker;
    }

    /** Why {@code source} cannot feed this panel, as a lang key, or null when it can. */
    public @Nullable String connectionIssue(FactoryPanelBehaviour source) {
        if (this.targetedBy.containsKey(source.position())) {
            return "factory_panel.already_connected";
        }
        if (this.targetedBy.size() >= 9) {
            return "factory_panel.cannot_add_more_inputs";
        }
        if (this.front() != source.front()) {
            return "factory_panel.same_orientation";
        }
        String reach = this.reachIssue(source.getPos());
        if (reach != null) {
            return reach;
        }
        if (this.isRestocker()) {
            return "factory_panel.input_in_restock_mode";
        }
        return this.isEmpty() || source.isEmpty() ? "factory_panel.no_item" : null;
    }

    public @Nullable String linkIssue(BlockPos link) {
        IBlockState state = this.getWorld().getBlockState(link);
        for (Entry<IProperty<?>, Comparable<?>> property : state.getProperties().entrySet()) {
            if (property.getKey().getName().equals("facing")
                && property.getValue() != this.front()) {
                return "factory_panel.same_orientation";
            }
        }
        return this.reachIssue(link);
    }

    private @Nullable String reachIssue(BlockPos other) {
        BlockPos diff = other.subtract(this.getPos());
        EnumFacing.Axis axis = this.front().getAxis();
        int depth = axis == EnumFacing.Axis.X ? diff.getX()
            : axis == EnumFacing.Axis.Y ? diff.getY() : diff.getZ();
        if (depth != 0) {
            return "factory_panel.same_surface";
        }
        return this.getPos().distanceSq(other) < 16 * 16 ? null : "factory_panel.too_far_apart";
    }

    /** Wires a link or another panel into this one. */
    public void addConnection(FactoryPanelPosition from) {
        FactoryPanelSupportBehaviour link =
            FactoryPanelSupportBehaviour.at(this.getWorld(), from.pos());
        if (link != null) {
            if (this.linkIssue(from.pos()) != null) {
                return;
            }
            this.targetedByLinks.put(from.pos(), new FactoryPanelConnection(from, 1));
            link.connect(this.position());
            this.checkForRedstoneInput();
            this.blockEntity.notifyUpdate();
            return;
        }
        FactoryPanelBehaviour source = at(this.getWorld(), from);
        if (source == null || source == this || this.connectionIssue(source) != null) {
            return;
        }
        source.targeting.add(this.position());
        this.targetedBy.put(from, new FactoryPanelConnection(from, 1));
        source.blockEntity.notifyUpdate();
        this.blockEntity.notifyUpdate();
    }

    public void removeConnection(FactoryPanelPosition from) {
        if (this.targetedBy.remove(from) == null) {
            return;
        }
        FactoryPanelBehaviour source = at(this.getWorld(), from);
        if (source != null) {
            source.targeting.remove(this.position());
            source.blockEntity.notifyUpdate();
        }
    }

    public void disconnectLinks() {
        for (BlockPos pos : this.targetedByLinks.keySet()) {
            FactoryPanelSupportBehaviour link =
                FactoryPanelSupportBehaviour.at(this.getWorld(), pos);
            if (link != null) {
                link.disconnect(this.position());
            }
        }
        this.targetedByLinks.clear();
        this.redstonePowered = false;
    }

    void forgetLink(BlockPos pos) {
        if (this.targetedByLinks.remove(pos) != null) {
            this.checkForRedstoneInput();
            this.blockEntity.notifyUpdate();
        }
    }

    public void disconnectAll() {
        this.disconnectLinks();
        for (FactoryPanelPosition from : List.copyOf(this.targetedBy.keySet())) {
            this.removeConnection(from);
        }
        for (FactoryPanelPosition to : List.copyOf(this.targeting)) {
            FactoryPanelBehaviour target = at(this.getWorld(), to);
            if (target != null) {
                target.targetedBy.remove(this.position());
                target.blockEntity.notifyUpdate();
            }
        }
        this.targeting.clear();
    }

    @Override
    public void destroy() {
        this.disconnectAll();
        super.destroy();
    }

    /** Takes this panel, with its wiring, to another place on the same surface. */
    public boolean moveTo(FactoryPanelPosition to) {
        World world = this.getWorld();
        IBlockState state = this.blockEntity.getBlockState();
        IBlockState there = world.getBlockState(to.pos());
        if (at(world, to) != null || this.isRestocker()) {
            return false;
        }
        boolean shared = there.getBlock() == state.getBlock();
        if (shared ? there.getValue(FactoryPanelBlock.FACING) != state.getValue(FactoryPanelBlock.FACING)
            : !there.getMaterial().isReplaceable() || !world.isSideSolid(
                to.pos().offset(this.front().getOpposite()), this.front())
                || world.getTileEntity(to.pos().offset(this.front().getOpposite()))
                    instanceof PackagerBlockEntity) {
            return false;
        }
        Stream<BlockPos> others = Stream.concat(this.targetedByLinks.keySet().stream(),
            Stream.concat(this.targetedBy.keySet().stream(), this.targeting.stream())
                .map(FactoryPanelPosition::pos));
        if (others.anyMatch(other -> other.distanceSq(to.pos()) >= 24 * 24)) {
            return false;
        }

        FactoryPanelPosition from = this.position();
        NBTTagCompound saved = new NBTTagCompound();
        this.write(saved, false);
        NBTTagCompound moving = new NBTTagCompound();
        moving.setTag(to.slot().id(), saved.getCompoundTag(this.slot.id()));
        List<BlockPos> links = List.copyOf(this.targetedByLinks.keySet());
        this.disconnectLinks();
        if (!shared) {
            world.setBlockState(to.pos(), state.withProperty(FactoryPanelBlock.POWERED, false));
        }
        if (!(world.getTileEntity(to.pos()) instanceof FactoryPanelBlockEntity gauge)) {
            return false;
        }
        FactoryPanelBehaviour moved = gauge.getPanel(to.slot());
        moved.read(moving, false);

        for (FactoryPanelPosition target : this.targeting) {
            FactoryPanelBehaviour consumer = at(world, target);
            FactoryPanelConnection connection =
                consumer == null ? null : consumer.targetedBy.remove(from);
            if (connection != null) {
                connection.from = to;
                consumer.targetedBy.put(to, connection);
                consumer.blockEntity.notifyUpdate();
            }
        }
        for (FactoryPanelPosition source : this.targetedBy.keySet()) {
            FactoryPanelBehaviour input = at(world, source);
            if (input != null) {
                input.targeting.remove(from);
                input.targeting.add(to);
                input.blockEntity.notifyUpdate();
            }
        }
        for (BlockPos pos : links) {
            FactoryPanelSupportBehaviour link = FactoryPanelSupportBehaviour.at(world, pos);
            if (link != null) {
                moved.targetedByLinks.put(pos, new FactoryPanelConnection(
                    new FactoryPanelPosition(pos, to.slot()), 1));
                link.connect(to);
            }
        }
        this.targeting.clear();
        this.targetedBy.clear();
        this.gauge().removePanel(this.slot);
        gauge.notifyUpdate();
        return true;
    }

    public void checkForRedstoneInput() {
        if (!this.active) {
            return;
        }
        boolean powered = false;
        for (BlockPos pos : this.targetedByLinks.keySet()) {
            FactoryPanelSupportBehaviour link =
                FactoryPanelSupportBehaviour.at(this.getWorld(), pos);
            if (link == null) {
                return;
            }
            powered |= link.shouldPanelBePowered();
        }
        if (powered != this.redstonePowered) {
            this.redstonePowered = powered;
            this.timer = 1;
            this.blockEntity.notifyUpdate();
        }
    }

    /** Tells the links this panel feeds that its stock has changed. */
    private void notifyOutputs() {
        for (BlockPos pos : this.targetedByLinks.keySet()) {
            FactoryPanelSupportBehaviour link =
                FactoryPanelSupportBehaviour.at(this.getWorld(), pos);
            if (link != null && !link.isOutput()) {
                link.notifyLink();
            }
        }
    }

    /** The colour of the arrows into this panel. */
    public int statusColor() {
        return this.getAmount() == 0 || this.redstonePowered ? 0x888898
            : this.waitingForNetwork ? 0x5B3B3B : this.satisfied ? 0x9EFF7F
            : this.promisedSatisfied ? 0x22AFAF : 0x3D6EBD;
    }

    /** Where this panel's packages go: what was typed, or else a sign on the gauge. */
    public String address() {
        return this.recipeAddress.isEmpty()
            ? StockCheckingBlockEntity.readSignAddress(this.getWorld(), this.getPos())
            : this.recipeAddress;
    }

    public boolean isMissingAddress() {
        return !this.targetedBy.isEmpty() && this.getAmount() != 0 && this.recipeAddress.isEmpty();
    }

    @Override
    public int netId() {
        return 2 + this.slot.ordinal();
    }

    /** Takes the panel off the gauge, forgetting everything set on it. */
    public void disable() {
        this.destroy();
        this.active = false;
        this.clear();
    }

    /** Takes the item off the panel and forgets its settings. */
    void clear() {
        this.setFilter(ItemStack.EMPTY);
        this.count = 0;
        this.upTo = true;
        this.satisfied = false;
        this.promisedSatisfied = false;
        this.waitingForNetwork = false;
        this.recipeAddress = "";
        this.recipeOutput = 1;
        this.promiseClearingInterval = -1;
        this.craftingArrangement = new ArrayList<>();
        this.restockerPromises.read(new NBTTagList());
    }

    /** Loads an item and amount from an older save, before there is a world to tell. */
    void setFilterSilently(ItemStack stack, int amount) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("Filter", stack.writeToNBT(new NBTTagCompound()));
        tag.setInteger("FilterAmount", Math.min(MAX_DEMAND, amount));
        tag.setBoolean("UpTo", true);
        super.read(tag, false);
    }

    public int getDemand() {
        ItemStack filter = this.getFilter();
        return this.getAmount() * (this.isUpTo() ? 1 : filter.getMaxStackSize());
    }

    public int getLevelInStorage() {
        ItemStack filter = this.getFilter();
        if (this.getWorld().isRemote) {
            return this.lastReportedLevel;
        }
        if (filter.isEmpty()) {
            return 0;
        }
        if (!this.gauge().restocker) {
            return LogisticsManager.getCachedSummaryOfNetwork(this.network).getCountOf(filter);
        }
        PackagerBlockEntity packager = this.gauge().getRestockedPackager();
        return packager == null ? 0 : packager.getAvailableItems().getCountOf(filter);
    }

    public int getPromised() {
        ItemStack filter = this.getFilter();
        if (this.getWorld().isRemote) {
            return this.lastReportedPromises;
        }
        if (filter.isEmpty()) {
            return 0;
        }
        RequestPromiseQueue promises = this.restockerPromises;
        if (!this.gauge().restocker) {
            LogisticsNetwork saved = GlobalLogisticsManager.get(this.network);
            if (saved == null) {
                return 0;
            }
            promises = saved.panelPromises;
        }
        if (this.forceClearPromises) {
            promises.forceClear(filter);
            this.forceClearPromises = false;
            this.timer = LogisticsConfig.FACTORY_GAUGE_TIMER / 2;
        }
        int expiry = this.promiseClearingInterval == -1 ? -1
            : this.promiseClearingInterval == 0 ? 20 * 30 : this.promiseClearingInterval * 20 * 60;
        return promises.getTotalPromisedAndRemoveExpired(filter, expiry);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.active) {
            return;
        }
        if (this.getWorld().isRemote) {
            this.bulb.updateChaseTarget(this.redstonePowered || this.satisfied ? 1 : 0);
            this.bulb.tickChaser();
            return;
        }
        this.monitor();
        if (this.gauge().restocker) {
            this.restockerPromises.tick();
        }
        if (this.gauge().restocker || !this.targetedBy.isEmpty()) {
            this.tickRequests();
        }
    }

    private void monitor() {
        boolean empty = this.getFilter().isEmpty();
        int level = this.getLevelInStorage();
        int promised = this.getPromised();
        int demand = empty ? 0 : this.getDemand();
        boolean satisfied = empty || level >= demand;
        boolean promisedSatisfied = empty || level + promised >= demand;
        boolean waiting = this.gauge().restocker ? this.gauge().getRestockedPackager() == null
            : GlobalLogisticsManager.getUnloadedLinkCount(this.network) > 0;
        if (level == this.lastReportedLevel && promised == this.lastReportedPromises
            && satisfied == this.satisfied && promisedSatisfied == this.promisedSatisfied
            && waiting == this.waitingForNetwork) {
            return;
        }
        if (!this.satisfied && satisfied && demand > 0) {
            AllSoundEvents.CONFIRM.playOnServer(this.getWorld(), this.getPos(), 0.075F, 1);
        }
        boolean flipped = this.satisfied != satisfied;
        this.lastReportedLevel = level;
        this.lastReportedPromises = promised;
        this.satisfied = satisfied;
        this.promisedSatisfied = promisedSatisfied;
        this.waitingForNetwork = waiting;
        this.blockEntity.sendData();
        if (flipped) {
            this.notifyOutputs();
        }
    }

    private void tickRequests() {
        if (this.satisfied || this.promisedSatisfied || this.waitingForNetwork
            || this.redstonePowered || this.blockEntity.getBlockState().getValue(FactoryPanelBlock.POWERED)) {
            return;
        }
        if (this.timer > 0) {
            this.timer = Math.min(this.timer, LogisticsConfig.FACTORY_GAUGE_TIMER) - 1;
            return;
        }
        this.timer = LogisticsConfig.FACTORY_GAUGE_TIMER;
        if (this.gauge().restocker) {
            this.restock();
        } else {
            this.requestIngredients();
        }
    }

    /** Orders what is missing and not already on its way, or as much of it as there is. */
    private void restock() {
        ItemStack item = this.getFilter();
        PackagerBlockEntity packager = this.gauge().getRestockedPackager();
        if (packager == null || packager.getTargetHandler() == null) {
            return;
        }
        int available = LogisticsManager.getStockOf(this.network, item, packager);
        int missing = this.getDemand() - this.getPromised() - this.getLevelInStorage();
        int amount = Math.min(available,
            MathHelper.clamp(missing, 0, item.getMaxStackSize() * 9));
        if (amount <= 0) {
            this.sendEffect(this.position(), false);
            return;
        }
        this.sendEffect(this.position(), true);
        BigItemStack ordered = new BigItemStack(item.copy(), amount);
        if (LogisticsManager.broadcastPackageRequest(this.network,
            LogisticsManager.RequestType.RESTOCK,
            PackageOrderWithCrafts.simple(List.of(ordered)), this.address(), packager)) {
            this.restockerPromises.add(new RequestPromise(new BigItemStack(item.copy(), amount)));
        }
    }

    /**
     * Orders one round of every input, to be made into this panel's item. Nothing is sent unless
     * all of them are in stock and every packager has room.
     */
    private void requestIngredients() {
        String address = this.address();
        if (address.isEmpty()) {
            return;
        }
        Map<UUID, InventorySummary> wanted = new LinkedHashMap<>();
        for (FactoryPanelConnection connection : this.targetedBy.values()) {
            FactoryPanelBehaviour source = at(this.getWorld(), connection.from);
            if (source == null) {
                return;
            }
            if (!source.isEmpty() && connection.amount > 0) {
                wanted.computeIfAbsent(source.network, $ -> new InventorySummary())
                    .add(source.getFilter(), connection.amount);
            }
        }

        Set<UUID> short_ = new HashSet<>();
        wanted.forEach((from, items) -> {
            InventorySummary stock = LogisticsManager.getSummaryOfNetwork(from);
            if (items.getStacks().stream()
                .anyMatch(entry -> stock.getCountOf(entry.stack) < entry.count)) {
                short_.add(from);
            }
        });
        for (FactoryPanelConnection connection : this.targetedBy.values()) {
            FactoryPanelBehaviour source = at(this.getWorld(), connection.from);
            this.sendEffect(connection.from,
                source != null && !source.isEmpty() && !short_.contains(source.network));
        }
        if (!short_.isEmpty() || wanted.isEmpty()) {
            return;
        }

        List<PackageOrderWithCrafts.CraftingEntry> crafts = this.craftingArrangement.isEmpty()
            ? List.of()
            : PackageOrderWithCrafts.singleRecipe(this.craftingArrangement.stream()
                .map(stack -> new BigItemStack(stack.copy(), 1))
                .toList()).crafts();
        List<Map<PackagerBlockEntity, List<PackagingRequest>>> requests = new ArrayList<>();
        wanted.forEach((from, items) -> requests.add(LogisticsManager.findPackagersForRequest(from,
            new PackageOrderWithCrafts(items.getStacks(), crafts), address, null)));
        if (requests.stream().anyMatch(request ->
            LogisticsManager.isTooBusy(request, LogisticsManager.RequestType.RESTOCK))) {
            return;
        }
        requests.forEach(LogisticsManager::performPackageRequests);

        LogisticsNetwork saved = GlobalLogisticsManager.get(this.network);
        if (saved != null) {
            ItemStack made = this.getFilter().copy();
            saved.panelPromises.add(
                new RequestPromise(new BigItemStack(made, this.recipeOutput)));
            GlobalLogisticsManager.markDirty();
        }

        this.blockEntity.award(AllAdvancements.FACTORY_GAUGE);
    }

    private void sendEffect(FactoryPanelPosition from, boolean success) {
        PromptNetwork.sendToClientsTracking(this.getWorld(), this.getPos(),
            new FactoryPanelEffectPacket(from, this.position(), success));
    }

    @Override
    public boolean bypassesInput(ItemStack held) {
        return super.bypassesInput(held)
            && this.targeting.isEmpty() && this.targetedByLinks.isEmpty();
    }

    @Override
    public boolean clientShortInteract(EntityPlayer player, EnumHand hand) {
        return FactoryPanelScreens.click(this, player.getHeldItem(hand));
    }

    /** Bends every arrow leaving this panel the next way. */
    private void cycleArrows(EntityPlayer player) {
        int mode = -2;
        for (FactoryPanelPosition target : this.targeting) {
            FactoryPanelBehaviour consumer = at(this.getWorld(), target);
            FactoryPanelConnection connection =
                consumer == null ? null : consumer.targetedBy.get(this.position());
            if (connection != null) {
                mode = mode == -2 ? (connection.arrowBendMode + 1) % 4 : mode;
                connection.arrowBendMode = mode;
                consumer.blockEntity.notifyUpdate();
            }
        }
        for (FactoryPanelConnection connection : this.targetedByLinks.values()) {
            mode = mode == -2 ? (connection.arrowBendMode + 1) % 4 : mode;
            connection.arrowBendMode = mode;
            this.blockEntity.notifyUpdate();
        }
        if (mode != -2) {
            StringBuilder boxes = new StringBuilder("\u25a1\u25a1\u25a1\u25a1");
            boxes.setCharAt(mode, '\u25a0');
            PromptLang.translate("factory_panel.cycled_arrow_path", boxes.toString())
                .sendStatus(player);
        }
    }

    @Override
    public void onShortInteract(EntityPlayer player, EnumHand hand, EnumFacing side) {
        ItemStack held = player.getHeldItem(hand);
        if (!GlobalLogisticsManager.mayInteract(this.network, player)) {
            PromptLang.translate("logistically_linked.protected").sendStatus(player);
            return;
        }
        if (held.getItem() == AllItems.WRENCH.get()) {
            this.cycleArrows(player);
            return;
        }
        if (this.isEmpty()) {
            if (held.isEmpty()) {
                player.openGui(Prompt.INSTANCE,
                    PromptGuiHandler.FACTORY_PANEL_ITEM + this.slot.ordinal(), this.getWorld(),
                    this.getPos().getX(), this.getPos().getY(), this.getPos().getZ());
                return;
            }
            super.onShortInteract(player, hand, side);
            return;
        }
        if (held.getItem() instanceof LogisticallyLinkedBlockItem) {
            if (!this.getWorld().isRemote) {
                LogisticallyLinkedBlockItem.tune(held, this.network, player);
            }
        }
    }

    @Override
    public boolean isCountVisible() {
        return !this.isEmpty();
    }

    @Override
    public String getCountLabel() {
        if (this.isEmpty()) {
            return "";
        }
        if (this.waitingForNetwork) {
            return "?";
        }
        String unit = this.isUpTo() ? "" : "\u25A4";
        int level = this.getLevelInStorage()
            / (this.isUpTo() ? 1 : this.getFilter().getMaxStackSize());
        if (this.getAmount() == 0) {
            return level + unit;
        }
        TextFormatting colour = this.satisfied ? TextFormatting.GREEN
            : this.promisedSatisfied ? TextFormatting.GOLD : TextFormatting.RED;
        return colour.toString() + level + unit + (this.getPromised() == 0 ? "" : "\u23F6")
            + TextFormatting.WHITE + "/" + this.getAmount() + unit;
    }

    @Override
    public ValueSettingsBoard createBoard() {
        return new ValueSettingsBoard("prompt.factory_panel.target_amount", MAX_DEMAND, 10,
            List.of("prompt.schedule.condition.threshold.items",
                "prompt.schedule.condition.threshold.stacks"),
            settings -> settings.value() + (settings.row() == 0 ? "" : "\u25A4"));
    }

    @Override
    public void setValueSettings(EntityPlayer player, ValueSettings settings, boolean ctrlDown) {
        if (this.getValueSettings().equals(settings)) {
            return;
        }
        this.count = MathHelper.clamp(settings.value(), 0, MAX_DEMAND);
        this.upTo = settings.row() == 0;
        this.notifyOutputs();
        this.timer = LogisticsConfig.FACTORY_GAUGE_TIMER / 2;
        this.blockEntity.markDirty();
        this.blockEntity.sendData();
        this.playFeedbackSound(this);
    }

    @Override
    public ValueSettings getValueSettings() {
        return new ValueSettings(this.isUpTo() ? 0 : 1, this.getAmount());
    }

    @Override
    public void write(NBTTagCompound tag, boolean clientPacket) {
        if (!this.active) {
            return;
        }
        NBTTagCompound panel = new NBTTagCompound();
        super.write(panel, clientPacket);
        panel.setUniqueId("Freq", this.network);
        panel.setString("Address", this.recipeAddress);
        panel.setInteger("Expiry", this.promiseClearingInterval);
        panel.setInteger("Timer", this.timer);
        panel.setInteger("Level", this.lastReportedLevel);
        panel.setInteger("Promised", this.lastReportedPromises);
        panel.setBoolean("Satisfied", this.satisfied);
        panel.setBoolean("PromisedSatisfied", this.promisedSatisfied);
        panel.setBoolean("Waiting", this.waitingForNetwork);
        panel.setBoolean("Powered", this.redstonePowered);
        panel.setInteger("Output", this.recipeOutput);
        NBTTagList craft = new NBTTagList();
        this.craftingArrangement.forEach(
            stack -> craft.appendTag(stack.writeToNBT(new NBTTagCompound())));
        panel.setTag("Craft", craft);
        NBTTagList inputs = new NBTTagList();
        this.targetedBy.values().forEach(connection -> inputs.appendTag(connection.write()));
        panel.setTag("TargetedBy", inputs);
        NBTTagList links = new NBTTagList();
        this.targetedByLinks.values().forEach(connection -> links.appendTag(connection.write()));
        panel.setTag("TargetedByLinks", links);
        NBTTagList outputs = new NBTTagList();
        this.targeting.forEach(position -> outputs.appendTag(position.write()));
        panel.setTag("Targeting", outputs);
        if (!clientPacket) {
            panel.setTag("Promises", this.restockerPromises.write());
        }
        tag.setTag(this.slot.id(), panel);
    }

    @Override
    public void read(NBTTagCompound tag, boolean clientPacket) {
        this.active = tag.hasKey(this.slot.id());
        if (!this.active) {
            return;
        }
        NBTTagCompound panel = tag.getCompoundTag(this.slot.id());
        super.read(panel, clientPacket);
        // The base reads an amount of zero as unset, which for a gauge is a real amount
        this.count = panel.getInteger("FilterAmount");
        this.upTo = panel.getBoolean("UpTo");
        this.network = panel.getUniqueId("Freq");
        this.recipeAddress = panel.getString("Address");
        this.promiseClearingInterval = panel.getInteger("Expiry");
        this.timer = panel.getInteger("Timer");
        this.lastReportedLevel = panel.getInteger("Level");
        this.lastReportedPromises = panel.getInteger("Promised");
        this.satisfied = panel.getBoolean("Satisfied");
        this.promisedSatisfied = panel.getBoolean("PromisedSatisfied");
        this.waitingForNetwork = panel.getBoolean("Waiting");
        this.redstonePowered = panel.getBoolean("Powered");
        this.recipeOutput = Math.max(1, panel.getInteger("Output"));
        this.craftingArrangement = new ArrayList<>();
        NBTTagList craft = panel.getTagList("Craft", 10);
        for (int index = 0; index < craft.tagCount(); index++) {
            this.craftingArrangement.add(new ItemStack(craft.getCompoundTagAt(index)));
        }
        this.targetedBy.clear();
        NBTTagList inputs = panel.getTagList("TargetedBy", 10);
        for (int index = 0; index < inputs.tagCount(); index++) {
            FactoryPanelConnection connection =
                FactoryPanelConnection.read(inputs.getCompoundTagAt(index));
            this.targetedBy.put(connection.from, connection);
        }
        this.targetedByLinks.clear();
        NBTTagList links = panel.getTagList("TargetedByLinks", 10);
        for (int index = 0; index < links.tagCount(); index++) {
            FactoryPanelConnection connection =
                FactoryPanelConnection.read(links.getCompoundTagAt(index));
            this.targetedByLinks.put(connection.from.pos(), connection);
        }
        this.targeting.clear();
        NBTTagList outputs = panel.getTagList("Targeting", 10);
        for (int index = 0; index < outputs.tagCount(); index++) {
            this.targeting.add(FactoryPanelPosition.read(outputs.getCompoundTagAt(index)));
        }
        if (!clientPacket) {
            this.restockerPromises.read(panel.getTagList("Promises", 10));
        }
    }
}
