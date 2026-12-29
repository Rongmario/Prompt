/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.deployer;

import zone.rong.prompt.foundation.item.TooltipHelper;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import net.minecraft.util.text.ITextComponent;
import zone.rong.prompt.backport.text.Component;
import zone.rong.prompt.content.kinetics.base.IRotate.StressImpact;
import zone.rong.prompt.content.logistics.filter.FilterSlots;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.equipment.sandPaper.SandPaperItem;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.content.kinetics.belt.behaviour.BeltProcessingBehaviour;
import zone.rong.prompt.content.kinetics.belt.behaviour.BeltProcessingBehaviour.ProcessingResult;
import zone.rong.prompt.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import zone.rong.prompt.content.kinetics.belt.transport.TransportedItemStack;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipe;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipes;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import zone.rong.prompt.foundation.utility.PromptLang;

/**
 * Reaches out two blocks and either punches or right clicks, through a fake player of its own.
 *
 * <p>A wrench on the pole toggles the mode. A filter keeps only matching items in the hand.
 */
public class DeployerBlockEntity extends KineticBlockEntity {

    /** A full extension or retraction is a thousand of these, counted down by the timer speed. */
    private static final int STROKE = 1000;

    public State state = State.WAITING;
    public Mode mode = Mode.USE;

    /** Mirrored to the client for the renderer, which has no fake player to ask. */
    public ItemStack heldItem = ItemStack.EMPTY;
    public float reach;
    public boolean fistBump;

    protected @Nullable DeployerFakePlayer player;
    protected int timer;
    protected boolean redstoneLocked;

    private final List<ItemStack> overflowItems = new ArrayList<>();
    private final DeployerItemHandler itemHandler = new DeployerItemHandler(this);
    private FilteringBehaviour filtering;

    /** Held until the world is available, because the fake player needs a server world to exist. */
    private @Nullable NBTTagList deferredInventory;

    public enum State {
        WAITING, EXPANDING, RETRACTING
    }

    public enum Mode {
        PUNCH, USE
    }

    @Override
    public void initialize() {
        super.initialize();
        this.createPlayer();
    }

    private void createPlayer() {
        if (this.player != null || !(this.world instanceof WorldServer server)) {
            return;
        }

        this.player = new DeployerFakePlayer(server);
        if (this.deferredInventory != null) {
            this.player.inventory.readFromNBT(this.deferredInventory);
            this.deferredInventory = null;
            this.heldItem = this.player.getHeldItemMainhand();
            this.sendData();
        }

        BlockPos front = this.pos.offset(this.getFacing());
        this.player.setPosition(front.getX() + 0.5D, front.getY() + 0.5D, front.getZ() + 0.5D);
    }

    public @Nullable DeployerFakePlayer getPlayer() {
        return this.player;
    }

    public List<ItemStack> getOverflowItems() {
        return this.overflowItems;
    }

    public EnumFacing getFacing() {
        return this.getBlockState().getValue(DirectionalKineticBlock.FACING);
    }

    /**
     * Eight ticks of the stroke at a standstill, up to five hundred and twelve flat out.
     */
    public int getTimerSpeed() {
        return this.getSpeed() == 0 ? 0
            : (int) MathHelper.clamp(Math.abs(this.getSpeed() * 2.0F), 8.0F, 512.0F);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        this.registerAwardables(behaviours,
            AllAdvancements.TRAIN_CASING, AllAdvancements.ANDESITE_CASING, AllAdvancements.BRASS_CASING, AllAdvancements.COPPER_CASING, AllAdvancements.FIST_BUMP, AllAdvancements.DEPLOYER, AllAdvancements.SELF_DEPLOYING);
        behaviours.add(new BeltProcessingBehaviour(this)
            .whenItemEnters(this::onItemReceived)
            .whileItemHeld(this::whenItemHeld));
        behaviours.add(this.filtering = new FilteringBehaviour(this, FilterSlots.deployer()));
    }

    public FilteringBehaviour getFiltering() {
        return this.filtering;
    }

    @Override
    public boolean addToTooltip(List<ITextComponent> tooltip, boolean sneaking) {
        if (super.addToTooltip(tooltip, sneaking)) {
            return true;
        }
        if (this.getSpeed() == 0 || this.overflowItems.isEmpty()) {
            return false;
        }
        TooltipHelper.addHint(tooltip, "hint.full_deployer");
        return true;
    }

    @Override
    public boolean addToGoggleTooltip(List<ITextComponent> tooltip, boolean sneaking) {
        PromptLang.translate("tooltip.deployer.header").forGoggles(tooltip);
        PromptLang.translate(
                this.mode == Mode.USE ? "tooltip.deployer.using" : "tooltip.deployer.punching")
            .style(TextFormatting.YELLOW)
            .forGoggles(tooltip);
        if (!this.heldItem.isEmpty()) {
            PromptLang.translate("tooltip.deployer.contains", this.heldItem.getDisplayName(),
                    this.heldItem.getCount())
                .style(TextFormatting.GREEN)
                .forGoggles(tooltip);
        }
        float stressAtBase = this.calculateStressApplied();
        if (StressImpact.isEnabled() && stressAtBase != 0) {
            tooltip.add(Component.empty());
            this.addStressImpactStats(tooltip, stressAtBase);
        }
        return true;
    }

    private @Nullable ProcessingRecipe getRecipe(ItemStack input) {
        ItemStack held = this.player.getHeldItemMainhand();
        if (held.getItem() instanceof SandPaperItem) {
            ProcessingRecipe polishing = ProcessingRecipes.POLISHING.find(input);
            if (polishing != null) {
                return polishing;
            }
        }
        ProcessingRecipe recipe = ProcessingRecipes.DEPLOYING.find(input, held);
        return recipe != null ? recipe : ProcessingRecipes.ITEM_APPLICATION.find(input, held);
    }

    private ProcessingResult onItemReceived(TransportedItemStack transported,
                                            TransportedItemStackHandlerBehaviour handler) {
        if (this.getSpeed() == 0 || this.mode == Mode.PUNCH || this.getFacing() != EnumFacing.DOWN) {
            return ProcessingResult.PASS;
        }
        if (this.state != State.WAITING) {
            return ProcessingResult.HOLD;
        }
        if (this.redstoneLocked) {
            return ProcessingResult.PASS;
        }
        if (this.player == null || this.player.getHeldItemMainhand().isEmpty()) {
            return ProcessingResult.HOLD;
        }
        if (this.getRecipe(transported.stack) == null) {
            return ProcessingResult.PASS;
        }
        this.start();
        return ProcessingResult.HOLD;
    }

    private ProcessingResult whenItemHeld(TransportedItemStack transported,
                                          TransportedItemStackHandlerBehaviour handler) {
        if (this.getSpeed() == 0 || this.getFacing() != EnumFacing.DOWN) {
            return ProcessingResult.PASS;
        }
        if (this.player == null || this.player.getHeldItemMainhand().isEmpty()) {
            return ProcessingResult.HOLD;
        }
        ProcessingRecipe recipe = this.getRecipe(transported.stack);
        if (recipe == null) {
            return ProcessingResult.PASS;
        }
        if (this.state == State.RETRACTING && this.timer == STROKE) {
            this.applyRecipe(transported, handler, recipe);
        } else if (this.state == State.WAITING) {
            if (this.redstoneLocked) {
                return ProcessingResult.PASS;
            }
            this.start();
        }
        return ProcessingResult.HOLD;
    }

    private void applyRecipe(TransportedItemStack transported,
                             TransportedItemStackHandlerBehaviour handler, ProcessingRecipe recipe) {
        List<ItemStack> results = recipe.rollResults(this.world.rand);
        for (ItemStack result : results) {
            AllAdvancements casing = ItemApplicationHandler.casingAdvancement(result);
            if (casing != null) {
                this.award(casing);
            }
        }
        this.award(AllAdvancements.DEPLOYER);
        handler.processOne(transported, results, false);
        if (!recipe.shouldKeepHeldItem()) {
            ItemApplicationHandler.useUp(this.player, EnumHand.MAIN_HAND);
        }
        this.heldItem = this.player.getHeldItemMainhand();
        this.world.playSound(null, this.pos, this.heldItem.isEmpty() ? SoundEvents.ENTITY_ITEM_BREAK
            : SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.BLOCKS, 0.25F, 0.75F);
        this.markDirty();
        this.sendData();
    }

    public void onExtract(ItemStack stack) {
        if (this.player != null) {
            this.player.setHeldItem(EnumHand.MAIN_HAND, stack.copy());
        }
        this.heldItem = stack.copy();
        this.sendData();
        this.markDirty();
    }

    public void cycleMode() {
        this.mode = this.mode == Mode.USE ? Mode.PUNCH : Mode.USE;
        this.state = State.WAITING;
        this.timer = 0;
        if (this.player != null) {
            this.player.clearBreakingProgress();
        }
        this.markDirty();
        this.sendData();
    }

    public void redstoneUpdate() {
        if (this.world == null || this.world.isRemote) {
            return;
        }
        boolean powered = this.world.isBlockPowered(this.pos);
        if (powered == this.redstoneLocked) {
            return;
        }
        this.redstoneLocked = powered;
        this.sendData();
    }

    @Override
    public void tick() {
        super.tick();

        if (this.getSpeed() == 0 || this.world == null) {
            return;
        }

        // The highlight outlives the block it was on when something else breaks it first.
        if (!this.world.isRemote && this.player != null && this.player.breakingPos != null
            && this.world.isAirBlock(this.player.breakingPos)) {
            this.player.clearBreakingProgress();
        }

        if (this.timer > 0) {
            this.timer -= this.getTimerSpeed();
            return;
        }
        if (this.world.isRemote) {
            return;
        }
        if (this.player == null) {
            this.createPlayer();
            if (this.player == null) {
                return;
            }
        }

        switch (this.state) {
            case WAITING -> this.tickWaiting();
            case EXPANDING -> {
                if (this.fistBump) {
                    this.triggerFistBump();
                }
                this.activate();
                this.state = State.RETRACTING;
                this.timer = STROKE;
                this.sendData();
            }
            case RETRACTING -> {
                this.state = State.WAITING;
                this.timer = STROKE / 2;
                this.sendData();
            }
        }
    }

    private void tickWaiting() {
        if (!this.overflowItems.isEmpty()) {
            this.timer = this.getTimerSpeed() * 10;
            return;
        }

        // Anything but the main hand's own stack is pushed out, so a hopper cannot clog the arm.
        ItemStack held = this.player.getHeldItemMainhand();
        boolean changed = false;
        for (int slot = 0; slot < this.player.inventory.getSizeInventory(); slot++) {
            if (this.overflowItems.size() > 10) {
                break;
            }
            ItemStack stack = this.player.inventory.getStackInSlot(slot);
            if (stack.isEmpty() || stack == held && this.filtering.test(stack)) {
                continue;
            }
            this.overflowItems.add(stack);
            this.player.inventory.setInventorySlotContents(slot, ItemStack.EMPTY);
            changed = true;
        }
        if (changed) {
            this.heldItem = this.player.getHeldItemMainhand();
            this.sendData();
            this.timer = this.getTimerSpeed() * 10;
            return;
        }

        EnumFacing facing = this.getFacing();
        if (this.mode == Mode.USE
            && !DeployerHandler.shouldActivate(held, this.world, this.pos.offset(facing, 2), facing)) {
            this.timer = this.getTimerSpeed() * 10;
            return;
        }

        if (this.mode == Mode.PUNCH && !this.fistBump && this.startFistBump(facing)) {
            return;
        }
        if (this.redstoneLocked) {
            return;
        }

        this.start();
    }

    /**
     * How far the arm has to travel, found by looking for what it will hit.
     */
    private void start() {
        this.state = State.EXPANDING;

        Vec3d movement = this.getMovementVector();
        Vec3d center = new Vec3d(this.pos.getX() + 0.5D, this.pos.getY() + 0.5D, this.pos.getZ() + 0.5D);
        Vec3d rayOrigin = center.add(movement.scale(3 / 2.0D));
        Vec3d rayTarget = center.add(movement.scale(5 / 2.0D));

        RayTraceResult result = this.world.rayTraceBlocks(rayOrigin, rayTarget, false, true, false);
        double distance = result == null ? 0.75D
            : Math.min(result.hitVec.subtract(rayOrigin).length(), 0.75D);
        this.reach = (float) (0.5D + distance);

        this.timer = STROKE;
        this.sendData();
    }

    private void activate() {
        EnumFacing facing = this.getFacing();
        Vec3d center = new Vec3d(this.pos.getX() + 0.5D, this.pos.getY() + 0.5D, this.pos.getZ() + 0.5D);

        // An item on a belt or a depot is worked on by whenItemHeld.
        if (facing == EnumFacing.DOWN && BlockEntityBehaviour.get(this.world, this.pos.down(2),
            TransportedItemStackHandlerBehaviour.TYPE) != null) {
            return;
        }

        this.player.rotationPitch = facing == EnumFacing.UP ? -90.0F : facing == EnumFacing.DOWN ? 90.0F : 0.0F;
        this.player.rotationYaw = facing.getAxis().isVertical() ? 0.0F : facing.getHorizontalAngle();

        DeployerHandler.activate(this.player, center, this.pos.offset(facing, 2),
            this.getMovementVector(), this.mode);
        this.award(AllAdvancements.DEPLOYER);

        this.heldItem = this.player.getHeldItemMainhand();
        this.markDirty();
    }

    public Vec3d getMovementVector() {
        EnumFacing facing = this.getFacing();
        return new Vec3d(facing.getXOffset(), facing.getYOffset(), facing.getZOffset());
    }

    /**
     * Two punching deployers facing each other bump fists instead of hitting the air between them.
     */
    private boolean startFistBump(EnumFacing facing) {
        DeployerBlockEntity partner = null;
        int gap = 0;

        for (gap = 2; gap < 5; gap++) {
            BlockPos other = this.pos.offset(facing, gap);
            if (!this.world.isBlockLoaded(other)) {
                return false;
            }
            if (this.world.getTileEntity(other) instanceof DeployerBlockEntity found) {
                partner = found;
                break;
            }
        }

        if (partner == null || partner.mode != Mode.PUNCH || partner.getSpeed() == 0
            || partner.getFacing().getOpposite() != facing) {
            return false;
        }

        for (DeployerBlockEntity deployer : Arrays.asList(this, partner)) {
            deployer.fistBump = true;
            deployer.reach = (gap - 2) * 0.5F;
            deployer.timer = STROKE;
            deployer.state = State.EXPANDING;
            deployer.sendData();
        }
        return true;
    }

    private void triggerFistBump() {
        DeployerBlockEntity partner = null;
        for (int gap = 2; gap < 5; gap++) {
            BlockPos other = this.pos.offset(this.getFacing(), gap);
            if (!this.world.isBlockLoaded(other)) {
                return;
            }
            if (this.world.getTileEntity(other) instanceof DeployerBlockEntity found) {
                partner = found;
                break;
            }
        }

        if (partner == null || !partner.fistBump || partner.state != State.EXPANDING
            || partner.timer > 0) {
            return;
        }

        this.fistBump = false;
        partner.fistBump = false;
        partner.state = State.RETRACTING;
        partner.timer = STROKE;
        partner.sendData();

        this.award(AllAdvancements.FIST_BUMP);
        this.world.playSound(null, this.pos, SoundEvents.ENTITY_PLAYER_ATTACK_NODAMAGE,
            SoundCategory.BLOCKS, 0.75F, 0.75F);
    }

    /**
     * How far out the hand is drawn, 0 at rest. The hand model's own length is added so the pole
     * does not end short of what it is touching.
     */
    public float getHandOffset(float partialTicks) {
        float progress = 0;
        int timerSpeed = this.getTimerSpeed();

        if (this.state == State.EXPANDING) {
            progress = 1 - (this.timer - partialTicks * timerSpeed) / (float) STROKE;
            if (this.fistBump) {
                progress *= progress;
            }
        }
        if (this.state == State.RETRACTING) {
            progress = (this.timer - partialTicks * timerSpeed) / (float) STROKE;
        }

        float handLength = this.mode == Mode.PUNCH ? 3.0F / 16.0F
            : this.heldItem.isEmpty() ? 0.0F : 4.0F / 16.0F;
        return Math.min(MathHelper.clamp(progress, 0.0F, 1.0F) * (this.reach + handLength), 21.0F / 16.0F);
    }

    public void discardPlayer() {
        if (this.player == null) {
            return;
        }
        this.player.clearBreakingProgress();
        for (int slot = 0; slot < this.player.inventory.getSizeInventory(); slot++) {
            ItemStack stack = this.player.inventory.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                InventoryHelper.spawnItemStack(this.world, this.pos.getX() + 0.5D,
                    this.pos.getY() + 0.5D, this.pos.getZ() + 0.5D, stack);
            }
        }
        this.overflowItems.forEach(stack -> InventoryHelper.spawnItemStack(this.world,
            this.pos.getX() + 0.5D, this.pos.getY() + 0.5D, this.pos.getZ() + 0.5D, stack));
        this.overflowItems.clear();
        this.player.setDead();
        this.player = null;
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(this.pos).grow(3.0D);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        NBTTagCompound result = super.write(tag, clientPacket);
        result.setInteger("Mode", this.mode.ordinal());
        result.setInteger("State", this.state.ordinal());
        result.setInteger("Timer", this.timer);
        result.setBoolean("Powered", this.redstoneLocked);

        if (this.player != null) {
            result.setTag("Inventory", this.player.inventory.writeToNBT(new NBTTagList()));
            result.setTag("HeldItem", this.player.getHeldItemMainhand().writeToNBT(new NBTTagCompound()));
            NBTTagList overflow = new NBTTagList();
            this.overflowItems.forEach(stack -> overflow.appendTag(stack.writeToNBT(new NBTTagCompound())));
            result.setTag("Overflow", overflow);
        } else if (this.deferredInventory != null) {
            result.setTag("Inventory", this.deferredInventory);
        }

        if (clientPacket) {
            result.setBoolean("Fistbump", this.fistBump);
            result.setFloat("Reach", this.reach);
        }
        return result;
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.mode = Mode.values()[tag.getInteger("Mode")];
        this.state = State.values()[tag.getInteger("State")];
        this.timer = tag.getInteger("Timer");
        this.redstoneLocked = tag.getBoolean("Powered");

        this.deferredInventory = tag.hasKey("Inventory") ? tag.getTagList("Inventory", 10) : null;
        this.heldItem = tag.hasKey("HeldItem")
            ? new ItemStack(tag.getCompoundTag("HeldItem")) : ItemStack.EMPTY;

        this.overflowItems.clear();
        NBTTagList overflow = tag.getTagList("Overflow", 10);
        for (int index = 0; index < overflow.tagCount(); index++) {
            this.overflowItems.add(new ItemStack(overflow.getCompoundTagAt(index)));
        }

        if (clientPacket) {
            this.fistBump = tag.getBoolean("Fistbump");
            this.reach = tag.getFloat("Reach");
        }
    }

    @Override
    public void remove() {
        super.remove();
        if (this.world != null && !this.world.isRemote) {
            this.discardPlayer();
        }
    }

    /** The saved chunk keeps the hand and the overflow, so only the crack it draws goes. */
    @Override
    public void unload() {
        super.unload();
        if (this.player != null) {
            this.player.clearBreakingProgress();
        }
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing side) {
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY
            || super.hasCapability(capability, side);
    }

    @Override
    public <T> @Nullable T getCapability(Capability<T> capability, @Nullable EnumFacing side) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(this.itemHandler);
        }
        return super.getCapability(capability, side);
    }
}
