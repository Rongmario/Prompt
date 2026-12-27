/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.schematics.cannon;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.content.contraptions.StructureBlockInfo;
import zone.rong.prompt.content.kinetics.belt.BeltBlock;
import zone.rong.prompt.content.schematics.PrintedEntity;
import zone.rong.prompt.content.schematics.SchematicItem;
import zone.rong.prompt.content.schematics.SchematicPrinter;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.item.ExtractionCountMode;
import zone.rong.prompt.foundation.item.ItemHelper;
import zone.rong.prompt.infrastructure.config.SchematicsConfig;

/**
 * Reads a placed schematic and fires its blocks at it, one shot at a time, paying for each out of
 * the inventories beside it and burning gunpowder.
 */
public class SchematicannonBlockEntity extends SmartBlockEntity {

    public static final int NEIGHBOUR_CHECKING = 100;
    public static final int MAX_ANCHOR_DISTANCE = 256;

    public static final int BLUEPRINT = 0;
    public static final int BLUEPRINT_OUT = 1;
    public static final int BOOK = 2;
    public static final int BOOK_OUT = 3;
    public static final int GUNPOWDER = 4;

    public static final int DONT_REPLACE = 0;
    public static final int REPLACE_SOLID = 1;
    public static final int REPLACE_ANY = 2;
    public static final int REPLACE_EMPTY = 3;

    public enum State {
        STOPPED, PAUSED, RUNNING
    }

    public final ItemStackHandler inventory = new ItemStackHandler(5) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case BLUEPRINT -> stack.getItem() == AllItems.SCHEMATIC.get();
                case BOOK -> stack.getItem() == Item.getItemFromBlock(AllBlocks.CLIPBOARD.get())
                    || stack.getItem() == Items.BOOK || stack.getItem() == Items.WRITTEN_BOOK;
                case GUNPOWDER -> stack.getItem() == Items.GUNPOWDER;
                default -> false;
            };
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return this.isItemValid(slot, stack) ? super.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        protected void onContentsChanged(int slot) {
            SchematicannonBlockEntity.this.markDirty();
        }
    };

    public State state = State.STOPPED;
    public String statusMsg = "idle";
    public @Nullable ItemStack missingItem;
    public boolean positionNotLoaded;
    public boolean hasCreativeCrate;
    public int neighbourCheckCooldown;
    public int remainingFuel;
    public float bookPrintingProgress;
    public float schematicProgress;
    public int blocksPlaced;
    public int blocksToPlace;
    public int replaceMode = REPLACE_ANY;
    public boolean skipMissing;
    public boolean replaceBlockEntities;
    public float defaultYaw;
    public final List<LaunchedItem> flyingBlocks = new ArrayList<>();
    /** Where the barrel points, and where it pointed a tick ago. */
    public @Nullable BlockPos target;
    public @Nullable BlockPos previousTarget;
    public final MaterialChecklist checklist = new MaterialChecklist();

    private @Nullable SchematicPrinter printer;
    private int index;
    private int printerCooldown;
    private boolean blockSkipped;
    private boolean sendUpdate;
    private boolean dontUpdateChecklist;
    private final List<IItemHandler> attached = new ArrayList<>();

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        this.setLazyTickRate(30);
    }

    @Override
    public void lazyTick() {
        this.findInventories();
    }

    public void findInventories() {
        this.hasCreativeCrate = false;
        this.attached.clear();
        for (EnumFacing facing : EnumFacing.VALUES) {
            BlockPos side = this.pos.offset(facing);
            if (!this.world.isBlockLoaded(side)) {
                continue;
            }
            if (this.world.getBlockState(side).getBlock() == AllBlocks.CREATIVE_CRATE.get()) {
                this.hasCreativeCrate = true;
            }
            TileEntity neighbour = this.world.getTileEntity(side);
            IItemHandler handler = neighbour == null ? null
                : neighbour.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, facing.getOpposite());
            if (handler != null) {
                this.attached.add(handler);
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.state != State.STOPPED && this.neighbourCheckCooldown-- <= 0) {
            this.neighbourCheckCooldown = NEIGHBOUR_CHECKING;
            this.findInventories();
        }
        this.previousTarget = this.target;
        if (this.world.isRemote) {
            this.smoke();
        }
        this.flyingBlocks.removeIf(item -> item.update(this.world));
        if (this.world.isRemote) {
            return;
        }
        this.tickChecklistPrinter();
        this.refillFuelIfPossible();
        int skipsLeft = 1000;
        this.blockSkipped = true;
        while (this.blockSkipped && skipsLeft-- > 0) {
            this.tickPrinter();
        }
        this.schematicProgress = this.blocksToPlace > 0 ? (float) this.blocksPlaced / this.blocksToPlace : 0;
        if (this.sendUpdate) {
            this.sendUpdate = false;
            this.notifyUpdate();
        }
    }

    /** A puff at the muzzle as a shot leaves. */
    private void smoke() {
        for (LaunchedItem item : this.flyingBlocks) {
            if (item.ticksRemaining != item.totalTicks) {
                continue;
            }
            for (int i = 0; i < 10; i++) {
                this.world.spawnParticle(EnumParticleTypes.CLOUD, this.pos.getX() + this.world.rand.nextDouble(),
                    this.pos.getY() + 1 + this.world.rand.nextDouble(), this.pos.getZ() + this.world.rand.nextDouble(),
                    0, 0.01D, 0);
            }
        }
    }

    private void tickPrinter() {
        ItemStack blueprint = this.inventory.getStackInSlot(BLUEPRINT);
        this.blockSkipped = false;
        if (blueprint.isEmpty() && !this.statusMsg.equals("idle")
            && this.inventory.getStackInSlot(BLUEPRINT_OUT).isEmpty()) {
            this.state = State.STOPPED;
            this.statusMsg = "idle";
            this.sendUpdate = true;
            return;
        }
        if (this.state == State.STOPPED) {
            if (this.printer != null) {
                this.resetPrinter();
            }
            return;
        }
        if (this.state == State.PAUSED && !this.positionNotLoaded && this.missingItem == null && this.remainingFuel > 0) {
            return;
        }
        if (this.printer == null) {
            this.initializePrinter(blueprint);
            return;
        }
        if (this.printerCooldown > 0) {
            this.printerCooldown--;
            return;
        }
        if (this.remainingFuel <= 0 && !this.hasCreativeCrate) {
            this.refillFuelIfPossible();
            if (this.remainingFuel <= 0) {
                this.state = State.PAUSED;
                this.statusMsg = "noGunpowder";
                this.sendUpdate = true;
                return;
            }
        }
        if (this.hasCreativeCrate) {
            this.remainingFuel = 0;
            if (this.missingItem != null) {
                this.missingItem = null;
                this.state = State.RUNNING;
            }
        }
        List<PrintedEntity> entities = this.printer.entities();
        if (this.missingItem == null && !this.positionNotLoaded) {
            // An entity may hang on a block that is still in the air.
            if (this.index + 1 == this.printer.size() && !entities.isEmpty() && !this.flyingBlocks.isEmpty()) {
                return;
            }
            if (++this.index >= this.printer.size() + entities.size()) {
                this.finishPrinting();
                return;
            }
            this.sendUpdate = true;
        }
        PrintedEntity entity = this.index < this.printer.size() ? null : entities.get(this.index - this.printer.size());
        this.target = entity == null ? this.printer.target(this.index) : entity.pos();
        if (!this.world.isBlockLoaded(this.target)) {
            this.positionNotLoaded = true;
            this.statusMsg = "targetNotLoaded";
            this.state = State.PAUSED;
            return;
        }
        if (this.positionNotLoaded) {
            this.positionNotLoaded = false;
            this.state = State.RUNNING;
        }

        List<ItemStack> cost = entity == null ? this.printer.requirements(this.target) : entity.cost();
        if (cost == null || !(entity == null ? this.shouldPlace(this.target) : entity.canSpawn(this.world))) {
            this.sendUpdate = !this.statusMsg.equals("searching");
            this.statusMsg = "searching";
            this.blockSkipped = true;
            return;
        }
        for (ItemStack wanted : cost) {
            if (!this.take(entity, wanted, true)) {
                if (this.skipMissing) {
                    this.statusMsg = "skipping";
                    this.blockSkipped = true;
                    if (this.missingItem != null) {
                        this.missingItem = null;
                        this.state = State.RUNNING;
                    }
                    return;
                }
                this.missingItem = wanted;
                this.state = State.PAUSED;
                this.statusMsg = "missingBlock";
                this.sendUpdate = true;
                return;
            }
        }
        cost.forEach(wanted -> this.take(entity, wanted, false));

        this.state = State.RUNNING;
        ItemStack icon = cost.isEmpty() ? ItemStack.EMPTY : cost.get(0).copy();
        List<StructureBlockInfo> blocks = entity == null ? this.printer.shot(this.target) : List.of();
        boolean air = entity == null && blocks.get(0).state().getBlock() == Blocks.AIR;
        this.statusMsg = air ? "clearing" : "placing";
        if (!air) {
            this.blocksPlaced++;
        }
        this.flyingBlocks.add(entity == null ? new LaunchedItem(this.pos, this.target, icon, blocks)
            : new LaunchedItem(this.pos, icon, entity));
        AllSoundEvents.SCHEMATICANNON_LAUNCH_BLOCK.playOnServer(this.world, this.pos);
        this.printerCooldown = SchematicsConfig.SCHEMATICANNON_DELAY;
        this.remainingFuel -= 1;
        this.sendUpdate = true;
        this.missingItem = null;
    }

    /** Whether the replace settings allow the world to change here. */
    private boolean shouldPlace(BlockPos at) {
        if (this.pos.distanceSq(at) < 4 || !this.printer.canPlace(at)) {
            return false;
        }
        IBlockState wanted = this.printer.state(at);
        List<StructureBlockInfo> blocks = this.printer.shot(at);
        boolean solidThere = false;
        for (StructureBlockInfo info : blocks) {
            IBlockState present = this.world.getBlockState(info.pos());
            // A belt takes the place of its own shafts.
            boolean ownShaft = wanted.getBlock() instanceof BeltBlock && BeltBlock.isShaft(present);
            if (!this.replaceBlockEntities && !ownShaft && present.getBlock().hasTileEntity(present)) {
                return false;
            }
            solidThere |= present.isNormalCube();
        }
        if (this.replaceMode == REPLACE_EMPTY) {
            return true;
        }
        if (wanted.getBlock() == Blocks.AIR) {
            return false;
        }
        return switch (this.replaceMode) {
            case REPLACE_ANY -> true;
            case REPLACE_SOLID -> wanted.isNormalCube() || !solidThere;
            default -> !solidThere;
        };
    }

    /** Pays one line of a shot's cost, or only says whether it can be paid. */
    private boolean take(@Nullable PrintedEntity entity, ItemStack wanted, boolean simulate) {
        if (entity == null) {
            return this.grab(wanted, false, simulate);
        }
        return entity.isGlue() ? this.useGlue(simulate) : this.grab(wanted, true, simulate);
    }

    /** Wears one use off a bottle of glue in the attached inventories. */
    private boolean useGlue(boolean simulate) {
        if (this.hasCreativeCrate) {
            return true;
        }
        for (IItemHandler handler : this.attached) {
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                if (handler.extractItem(slot, 1, true).getItem() != AllItems.SUPER_GLUE.get()) {
                    continue;
                }
                if (!simulate) {
                    ItemStack glue = handler.extractItem(slot, 1, false);
                    if (glue.getItemDamage() < glue.getMaxDamage()) {
                        glue.setItemDamage(glue.getItemDamage() + 1);
                        // Back where it was, so that it is used up before the next one.
                        ItemStack left = ItemHandlerHelper.insertItem(handler,
                            handler.insertItem(slot, glue, false), false);
                        if (!left.isEmpty()) {
                            Block.spawnAsEntity(this.world, this.pos.up(), left);
                        }
                    }
                }
                return true;
            }
        }
        return false;
    }

    /**
     * Takes a stack from across the attached inventories, or only says whether it is there.
     *
     * @param exact whether the item's data has to match too
     */
    private boolean grab(ItemStack wanted, boolean exact, boolean simulate) {
        if (this.hasCreativeCrate) {
            return true;
        }
        int left = wanted.getCount();
        for (IItemHandler handler : this.attached) {
            left -= ItemHelper.extract(handler, stack -> ItemStack.areItemsEqual(stack, wanted)
                    && (!exact || ItemStack.areItemStackTagsEqual(stack, wanted)),
                ExtractionCountMode.UPTO, left, simulate).getCount();
            if (left <= 0) {
                return true;
            }
        }
        return false;
    }

    private void initializePrinter(ItemStack blueprint) {
        this.sendUpdate = true;
        if (!SchematicItem.isDeployed(blueprint)) {
            this.state = State.STOPPED;
            this.statusMsg = SchematicItem.isWritten(blueprint) ? "schematicNotPlaced" : "schematicInvalid";
            return;
        }
        SchematicPrinter loaded = SchematicPrinter.load(this.world, blueprint);
        if (loaded == null || loaded.size() == 0 && loaded.entities().isEmpty()) {
            this.state = State.STOPPED;
            this.statusMsg = loaded == null ? "schematicErrored" : "schematicExpired";
            this.inventory.setStackInSlot(BLUEPRINT, ItemStack.EMPTY);
            this.inventory.setStackInSlot(BLUEPRINT_OUT, new ItemStack(AllItems.EMPTY_SCHEMATIC.get()));
            return;
        }
        if (this.pos.distanceSq(SchematicItem.placement(blueprint).anchor())
            > (double) MAX_ANCHOR_DISTANCE * MAX_ANCHOR_DISTANCE) {
            this.state = State.STOPPED;
            this.statusMsg = "targetOutsideRange";
            return;
        }
        this.printer = loaded;
        this.index = -1;
        this.state = State.PAUSED;
        this.statusMsg = "ready";
        this.updateChecklist();
    }

    private void finishPrinting() {
        ItemStack out = this.inventory.getStackInSlot(BLUEPRINT_OUT);
        this.inventory.setStackInSlot(BLUEPRINT, ItemStack.EMPTY);
        this.inventory.setStackInSlot(BLUEPRINT_OUT,
            new ItemStack(AllItems.EMPTY_SCHEMATIC.get(), out.getCount() + 1));
        this.state = State.STOPPED;
        this.statusMsg = "finished";
        this.resetPrinter();
        AllSoundEvents.SCHEMATICANNON_FINISH.playOnServer(this.world, this.pos);
    }

    private void resetPrinter() {
        this.printer = null;
        this.target = null;
        this.missingItem = null;
        this.positionNotLoaded = false;
        this.sendUpdate = true;
        this.schematicProgress = 0;
        this.blocksPlaced = 0;
        this.blocksToPlace = 0;
    }

    private void refillFuelIfPossible() {
        if (this.hasCreativeCrate) {
            return;
        }
        if (this.remainingFuel > this.shotsPerGunpowder()) {
            this.remainingFuel = this.shotsPerGunpowder();
            this.sendUpdate = true;
            return;
        }
        if (this.remainingFuel > 0) {
            return;
        }
        if (!this.inventory.getStackInSlot(GUNPOWDER).isEmpty()) {
            this.inventory.extractItem(GUNPOWDER, 1, false);
        } else if (this.attached.stream().allMatch(handler -> ItemHelper.extract(handler,
            stack -> stack.getItem() == Items.GUNPOWDER, ExtractionCountMode.UPTO, 1, false).isEmpty())) {
            return;
        }
        this.remainingFuel += this.shotsPerGunpowder();
        if (this.statusMsg.equals("noGunpowder")) {
            if (this.blocksPlaced > 0) {
                this.state = State.RUNNING;
            }
            this.statusMsg = "ready";
        }
        this.sendUpdate = true;
    }

    public int shotsPerGunpowder() {
        return this.hasCreativeCrate ? 0 : SchematicsConfig.SHOTS_PER_GUNPOWDER;
    }

    private void tickChecklistPrinter() {
        ItemStack blueprint = this.inventory.getStackInSlot(BLUEPRINT);
        ItemStack paper = this.inventory.getStackInSlot(BOOK);
        ItemStack printed = this.inventory.getStackInSlot(BOOK_OUT);
        if (this.printer == null) {
            if (!blueprint.isEmpty()) {
                this.initializePrinter(blueprint);
            }
            return;
        }
        if (paper.isEmpty() || !printed.isEmpty() && printed.getCount() >= printed.getMaxStackSize()) {
            if (this.bookPrintingProgress != 0) {
                this.sendUpdate = true;
            }
            this.bookPrintingProgress = 0;
            this.dontUpdateChecklist = false;
            return;
        }
        if (this.bookPrintingProgress >= 1) {
            this.bookPrintingProgress = 0;
            if (!this.dontUpdateChecklist) {
                this.updateChecklist();
            }
            this.dontUpdateChecklist = true;
            ItemStack used = this.inventory.extractItem(BOOK, 1, false);
            ItemStack list = used.getItem() == Item.getItemFromBlock(AllBlocks.CLIPBOARD.get())
                ? this.checklist.createWrittenClipboard() : this.checklist.createWrittenBook();
            list.setCount(printed.getCount() + 1);
            this.inventory.setStackInSlot(BOOK_OUT, list);
            this.sendUpdate = true;
            return;
        }
        this.bookPrintingProgress += 0.05F;
        this.sendUpdate = true;
    }

    /** Counts what is left to place and what of it is at hand. */
    public void updateChecklist() {
        this.checklist.clear();
        this.findInventories();
        if (this.printer != null) {
            this.blocksToPlace = this.blocksPlaced;
            for (int i = 0; i < this.printer.size(); i++) {
                BlockPos at = this.printer.target(i);
                if (!this.world.isBlockLoaded(at)) {
                    this.checklist.blocksNotLoaded = true;
                    continue;
                }
                if (!this.shouldPlace(at)) {
                    continue;
                }
                List<ItemStack> cost = this.printer.requirements(at);
                if (cost == null || cost.isEmpty()) {
                    continue;
                }
                cost.forEach(this.checklist::require);
                this.blocksToPlace++;
            }
            int glued = 0;
            for (PrintedEntity entity : this.printer.entities()) {
                if (!this.world.isBlockLoaded(entity.pos()) || !entity.canSpawn(this.world)) {
                    continue;
                }
                if (entity.isGlue()) {
                    glued++;
                } else {
                    entity.cost().forEach(this.checklist::require);
                }
                this.blocksToPlace++;
            }
            if (glued > 0) {
                ItemStack glue = AllItems.SUPER_GLUE.asStack();
                glue.setCount((glued + glue.getMaxDamage()) / (glue.getMaxDamage() + 1));
                this.checklist.require(glue);
            }
        }
        for (IItemHandler handler : this.attached) {
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                if (!handler.extractItem(slot, 1, true).isEmpty()) {
                    this.checklist.collect(handler.getStackInSlot(slot));
                }
            }
        }
        this.sendUpdate = true;
    }

    /** Carries out a button press from the screen. */
    public void start() {
        this.state = State.RUNNING;
        this.statusMsg = "running";
        this.sendUpdate = true;
    }

    public void pause() {
        this.state = State.PAUSED;
        this.statusMsg = "paused";
        this.sendUpdate = true;
    }

    public void stop() {
        this.state = State.STOPPED;
        this.statusMsg = "stopped";
        this.sendUpdate = true;
    }

    public void settingsChanged() {
        this.sendUpdate = true;
    }

    void placedBy(EntityLivingBase placer, ItemStack stack) {
        float turn = placer.rotationYaw + (placer.isSneaking() ? 180 : 0);
        this.defaultYaw = (-MathHelper.floor(turn * 16 / 360 + 0.5F) & 15) * 360 / 16.0F;
        NBTTagCompound options = stack.getSubCompound("Options");
        // Create's default for a cannon set down without options skips what is missing.
        this.replaceMode = options == null ? REPLACE_ANY : options.getInteger("ReplaceMode");
        this.skipMissing = options == null || options.getBoolean("SkipMissing");
        this.replaceBlockEntities = options != null && options.getBoolean("ReplaceBlockEntities");
    }

    void writeOptions(ItemStack stack) {
        if (this.replaceMode == REPLACE_ANY && this.skipMissing && !this.replaceBlockEntities) {
            return;
        }
        this.writeOptions(stack.getOrCreateSubCompound("Options"));
    }

    private void writeOptions(NBTTagCompound options) {
        options.setInteger("ReplaceMode", this.replaceMode);
        options.setBoolean("SkipMissing", this.skipMissing);
        options.setBoolean("ReplaceBlockEntities", this.replaceBlockEntities);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        if (!clientPacket) {
            tag.setTag("Inventory", this.inventory.serializeNBT());
        }
        tag.setFloat("Progress", this.schematicProgress);
        tag.setFloat("PaperProgress", this.bookPrintingProgress);
        tag.setInteger("RemainingFuel", this.remainingFuel);
        tag.setString("Status", this.statusMsg);
        tag.setString("State", this.state.name());
        tag.setInteger("AmountPlaced", this.blocksPlaced);
        tag.setInteger("AmountToPlace", this.blocksToPlace);
        if (this.missingItem != null) {
            tag.setTag("MissingItem", this.missingItem.writeToNBT(new NBTTagCompound()));
        }
        if (this.target != null) {
            tag.setLong("Target", this.target.toLong());
        }
        NBTTagCompound options = new NBTTagCompound();
        this.writeOptions(options);
        tag.setTag("Options", options);
        NBTTagList flying = new NBTTagList();
        this.flyingBlocks.forEach(item -> flying.appendTag(item.write()));
        tag.setTag("FlyingBlocks", flying);
        tag.setFloat("DefaultYaw", this.defaultYaw);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        if (!clientPacket) {
            this.inventory.deserializeNBT(tag.getCompoundTag("Inventory"));
        }
        this.schematicProgress = tag.getFloat("Progress");
        this.bookPrintingProgress = tag.getFloat("PaperProgress");
        this.remainingFuel = tag.getInteger("RemainingFuel");
        this.statusMsg = tag.getString("Status");
        this.state = tag.hasKey("State") ? State.valueOf(tag.getString("State")) : State.STOPPED;
        this.blocksPlaced = tag.getInteger("AmountPlaced");
        this.blocksToPlace = tag.getInteger("AmountToPlace");
        this.missingItem = tag.hasKey("MissingItem") ? new ItemStack(tag.getCompoundTag("MissingItem")) : null;
        this.target = tag.hasKey("Target") ? BlockPos.fromLong(tag.getLong("Target")) : null;
        NBTTagCompound options = tag.getCompoundTag("Options");
        this.replaceMode = options.hasKey("ReplaceMode") ? options.getInteger("ReplaceMode") : REPLACE_ANY;
        this.skipMissing = options.getBoolean("SkipMissing");
        this.replaceBlockEntities = options.getBoolean("ReplaceBlockEntities");
        this.readFlyingBlocks(tag.getTagList("FlyingBlocks", Constants.NBT.TAG_COMPOUND), clientPacket);
        this.defaultYaw = tag.getFloat("DefaultYaw");
        super.read(tag, clientPacket);
    }

    /** A client keeps the flights it is already showing, so they do not jump back on every update. */
    private void readFlyingBlocks(NBTTagList list, boolean clientPacket) {
        List<LaunchedItem> read = new ArrayList<>(list.tagCount());
        for (int i = 0; i < list.tagCount(); i++) {
            read.add(LaunchedItem.read(list.getCompoundTagAt(i)));
        }
        if (clientPacket && !read.isEmpty()) {
            while (!this.flyingBlocks.isEmpty() && !this.flyingBlocks.get(0).target.equals(read.get(0).target)) {
                this.flyingBlocks.remove(0);
            }
            if (this.flyingBlocks.size() < read.size()) {
                this.flyingBlocks.addAll(read.subList(this.flyingBlocks.size(), read.size()));
            }
            return;
        }
        this.flyingBlocks.clear();
        this.flyingBlocks.addAll(read);
    }

    @Override
    public void destroy() {
        super.destroy();
        ItemHelper.dropContents(this.world, this.pos, this.inventory);
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    @Override
    public double getMaxRenderDistanceSquared() {
        return 128 * 128;
    }
}
