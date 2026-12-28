/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.crafter;

import net.minecraft.item.Item;
import net.minecraft.util.EnumParticleTypes;
import zone.rong.prompt.AllSoundEvents;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import net.minecraft.tileentity.TileEntity;
import zone.rong.prompt.content.contraptions.StructureTransform;
import zone.rong.prompt.content.contraptions.TransformableBlockEntity;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.inventory.InvManipulationBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.inventory.CapManipulationBehaviourBase.InterfaceProvider;
import zone.rong.prompt.foundation.item.SmartInventory;
import zone.rong.prompt.foundation.utility.BlockFace;
import zone.rong.prompt.foundation.utility.Pointing;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * A mechanical crafter. It holds one ingredient, and a chain of them passes the grid along until
 * the last one crafts it and inserts the result.
 *
 * <p>A wrench joins neighbouring crafters into one wider input, and a slot cover leaves a gap in
 * the grid.
 */
public class MechanicalCrafterBlockEntity extends KineticBlockEntity
    implements TransformableBlockEntity {

    public enum Phase {
        IDLE, ACCEPTING, ASSEMBLING, EXPORTING, WAITING, CRAFTING, INSERTING
    }

    public Phase phase = Phase.IDLE;

    public int countDown;

    public GroupedItems groupedItems = new GroupedItems();

    /** On clients, the grid that went into the craft now shrinking away. */
    public GroupedItems groupedItemsBeforeCraft = new GroupedItems();

    private final SmartInventory inventory = new SmartInventory(1, this, 1) {

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return MechanicalCrafterBlockEntity.this.isIdle()
                && !MechanicalCrafterBlockEntity.this.covered
                ? super.insertItem(slot, stack, simulate) : stack;
        }
    }
        .forbidExtraction()
        .whenContentsChanged(slot -> {
            if (!this.inventory.getStackInSlot(slot).isEmpty() && this.phase == Phase.IDLE) {
                this.checkCompletedRecipe(false);
            }
        });

    private InvManipulationBehaviour inserting;

    private final ConnectedInput input = new ConnectedInput();

    public boolean covered;

    private boolean wasPoweredBefore = true;

    public MechanicalCrafterBlockEntity() {
        this.setLazyTickRate(20);
    }

    @Override
    public void onSpeedChanged(float previousSpeed) {
        super.onSpeedChanged(previousSpeed);
        if (this.getSpeed() != 0) {
            this.award(AllAdvancements.CRAFTER);
            if (Math.abs(this.getSpeed()) < 5) {
                this.award(AllAdvancements.CRAFTER_LAZY);
            }
        }
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        this.registerAwardables(behaviours, AllAdvancements.CRAFTER, AllAdvancements.CRAFTER_LAZY);
        InterfaceProvider target = (world, pos, state) ->
            new BlockFace(pos, MechanicalCrafterBlock.getTargetDirection(state));
        behaviours.add(this.inserting = new InvManipulationBehaviour(this, target));
    }

    public SmartInventory getInventory() {
        return this.inventory;
    }

    public ConnectedInput getConnectedInput() {
        return this.input;
    }

    void connectivityChanged() {
        this.markDirty();
        this.sendData();
    }

    private boolean craftingItemOrCoverPresent() {
        return this.covered || this.craftingItemPresent();
    }

    @Override
    public void transform(TileEntity blockEntity, StructureTransform transform) {
        this.input.transform(transform::applyWithoutOffset);
        this.connectivityChanged();
    }

    public boolean isIdle() {
        return this.phase == Phase.IDLE;
    }

    public boolean craftingItemPresent() {
        return !this.inventory.getStackInSlot(0).isEmpty();
    }

    public int getCountDownSpeed() {
        float speed = this.getSpeed();
        return speed == 0 ? 0 : MathHelper.clamp((int) Math.abs(speed), 4, 250);
    }

    @Override
    public void tick() {
        super.tick();

        if (this.phase == Phase.ACCEPTING) {
            return;
        }
        // Clients count down alongside the server, to animate, and leave the moving on to it.
        boolean onClient = this.world.isRemote;
        boolean powered = this.world.isBlockPowered(this.pos);
        if (!onClient && this.wasPoweredBefore != powered) {
            this.wasPoweredBefore = powered;
            if (powered) {
                this.checkCompletedRecipe(true);
            }
        }

        if (this.phase == Phase.ASSEMBLING) {
            this.countDown -= this.getCountDownSpeed();
            if (this.countDown < 0) {
                this.countDown = 0;
                if (onClient) {
                    return;
                }
                if (RecipeGridHandler.getTargetingCrafter(this) != null) {
                    this.phase = Phase.EXPORTING;
                    this.countDown = this.groupedItems.onlyEmptyItems() ? 0 : 1000;
                    this.sendData();
                    return;
                }
                ItemStack result = RecipeGridHandler.tryToApplyRecipe(this.world,
                    this.groupedItems);
                if (result != null) {
                    List<ItemStack> containers = new ArrayList<>();
                    for (ItemStack ingredient : this.groupedItems.grid.values()) {
                        ItemStack container = ForgeHooks.getContainerItem(ingredient);
                        if (!container.isEmpty()) {
                            containers.add(container);
                        }
                    }
                    this.groupedItems = new GroupedItems(result);
                    for (ItemStack container : containers) {
                        this.groupedItems.grid.put(
                            GroupedItems.key(this.groupedItems.grid.size(), 0), container);
                    }
                    this.phase = Phase.CRAFTING;
                    this.countDown = 2000;
                    this.sendData();
                    return;
                }
                this.ejectWholeGrid();
                return;
            }
        }

        if (this.phase == Phase.EXPORTING) {
            this.countDown -= this.getCountDownSpeed();
            if (this.countDown < 0) {
                this.countDown = 0;
                if (onClient) {
                    return;
                }
                MechanicalCrafterBlockEntity target = RecipeGridHandler.getTargetingCrafter(this);
                if (target == null) {
                    this.ejectWholeGrid();
                    return;
                }
                Pointing pointing = this.getBlockState()
                    .getValue(MechanicalCrafterBlock.POINTING);
                boolean empty = this.groupedItems.onlyEmptyItems();
                this.groupedItems.mergeOnto(target.groupedItems, pointing);
                this.groupedItems = new GroupedItems();
                if (!empty) {
                    AllSoundEvents.CRAFTER_CLICK.playOnServer(this.world, this.pos, 1,
                        target.groupedItems.grid.size() / 16.0F + 0.5F);
                }
                this.phase = Phase.WAITING;
                this.sendData();
                target.continueIfAllPrecedingFinished();
                target.sendData();
                return;
            }
        }

        if (this.phase == Phase.CRAFTING) {
            if (onClient) {
                this.spawnCraftingParticles();
            }
            int previous = this.countDown;
            this.countDown -= this.getCountDownSpeed();
            if (this.countDown < 1000 && previous >= 1000) {
                AllSoundEvents.CRAFTER_CLICK.playOnServer(this.world, this.pos, 1, 2);
                AllSoundEvents.CRAFTER_CRAFT.playOnServer(this.world, this.pos);
            }
            if (this.countDown < 0) {
                this.countDown = 0;
                if (!onClient) {
                    this.tryInsert();
                }
            }
            return;
        }

        if (this.phase == Phase.INSERTING && !onClient) {
            this.tryInsert();
        }
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (this.world.isRemote) {
            return;
        }
        if (this.phase == Phase.IDLE && this.craftingItemPresent()) {
            this.checkCompletedRecipe(false);
        }
        if (this.phase == Phase.INSERTING) {
            this.tryInsert();
        }
    }

    /** Pushes the finished result into whatever the crafter points at. */
    public void tryInsert() {
        IItemHandler target = this.inserting.getInventory();
        if (target == null) {
            this.ejectWholeGrid();
            return;
        }
        boolean changedPhase = this.phase != Phase.INSERTING;
        List<Long> inserted = new ArrayList<>();

        this.groupedItems.grid.forEach((key, stack) -> {
            ItemStack remainder = this.inserting.insert(stack.copy());
            if (remainder.isEmpty()) {
                inserted.add(key);
            } else {
                stack.setCount(remainder.getCount());
            }
        });

        inserted.forEach(this.groupedItems.grid::remove);
        if (this.groupedItems.grid.isEmpty()) {
            this.ejectWholeGrid();
        } else {
            this.phase = Phase.INSERTING;
        }
        if (!inserted.isEmpty() || changedPhase) {
            this.sendData();
        }
    }

    public void ejectWholeGrid() {
        List<MechanicalCrafterBlockEntity> chain = RecipeGridHandler.getAllCraftersOfChain(this);
        if (chain == null) {
            this.eject();
            return;
        }
        chain.forEach(MechanicalCrafterBlockEntity::eject);
    }

    public void eject() {
        IBlockState state = this.getBlockState();
        Vec3d offset = state.getBlock() instanceof MechanicalCrafterBlock
            ? new Vec3d(state.getValue(MechanicalCrafterBlock.HORIZONTAL_FACING)
            .getDirectionVec()).scale(0.75D) : Vec3d.ZERO;
        Vec3d ejectPos = VecHelper.getCenterOf(this.pos).add(offset);

        this.groupedItems.grid.forEach((key, stack) -> this.dropItem(ejectPos, stack));
        ItemStack held = this.inventory.getStackInSlot(0);
        if (!held.isEmpty()) {
            this.dropItem(ejectPos, held);
        }
        this.phase = Phase.IDLE;
        this.countDown = 0;
        this.groupedItems = new GroupedItems();
        this.inventory.setStackInSlot(0, ItemStack.EMPTY);
        this.sendData();
    }

    private void dropItem(Vec3d pos, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        EntityItem entity = new EntityItem(this.world, pos.x, pos.y, pos.z, stack.copy());
        entity.setDefaultPickupDelay();
        this.world.spawnEntity(entity);
    }

    /** Sparks off the face as the grid pulls together, then a burst of the result. */
    private void spawnCraftingParticles() {
        EnumFacing facing = this.getBlockState().getValue(MechanicalCrafterBlock.HORIZONTAL_FACING);
        float progress = this.countDown / 2000.0F;
        Vec3d front = new Vec3d(facing.getDirectionVec()).scale(0.65D)
            .add(this.pos.getX() + 0.5D, this.pos.getY() + 0.5D, this.pos.getZ() + 0.5D);

        if (progress > 0.5F) {
            Vec3d at = front.add(this.randomAcross(facing).scale(progress * 0.5F));
            this.world.spawnParticle(EnumParticleTypes.CRIT, at.x, at.y, at.z, 0, 0, 0);
        }
        ItemStack result = this.groupedItems.grid.get(GroupedItems.key(0, 0));
        if (progress < 0.5F && result != null && !this.groupedItemsBeforeCraft.grid.isEmpty()) {
            this.groupedItemsBeforeCraft = new GroupedItems();
            for (int i = 0; i < 10; i++) {
                Vec3d spread = this.randomAcross(facing).scale(0.25D);
                Vec3d at = front.add(spread);
                this.world.spawnParticle(EnumParticleTypes.ITEM_CRACK, at.x, at.y, at.z,
                    spread.x * 0.35D, spread.y * 0.35D, spread.z * 0.35D,
                    Item.getIdFromItem(result.getItem()), result.getMetadata());
            }
        }
    }

    /** A random unit direction in the plane of the crafter's face. */
    private Vec3d randomAcross(EnumFacing facing) {
        Vec3d random = VecHelper.offsetRandomly(Vec3d.ZERO, this.world.rand, 0.125F);
        return new Vec3d(facing.getAxis() == EnumFacing.Axis.X ? 0 : random.x, random.y,
            facing.getAxis() == EnumFacing.Axis.Z ? 0 : random.z).normalize();
    }

    /** Starts the whole chain once every crafter in it holds an ingredient. */
    public void checkCompletedRecipe(boolean poweredStart) {
        if (this.getSpeed() == 0 || this.world.isRemote) {
            return;
        }
        List<MechanicalCrafterBlockEntity> chain = RecipeGridHandler.getAllCraftersOfChainIf(this,
            poweredStart ? MechanicalCrafterBlockEntity::craftingItemPresent
                : MechanicalCrafterBlockEntity::craftingItemOrCoverPresent,
            poweredStart);
        if (chain == null) {
            return;
        }
        chain.forEach(MechanicalCrafterBlockEntity::begin);
    }

    private void begin() {
        this.phase = Phase.ACCEPTING;
        this.groupedItems = new GroupedItems(this.inventory.getStackInSlot(0).copy());
        this.inventory.setStackInSlot(0, ItemStack.EMPTY);
        if (RecipeGridHandler.getPrecedingCrafters(this).isEmpty()) {
            this.phase = Phase.ASSEMBLING;
            this.countDown = 1;
        }
        this.sendData();
    }

    private void continueIfAllPrecedingFinished() {
        List<MechanicalCrafterBlockEntity> preceding = RecipeGridHandler.getPrecedingCrafters(this);
        for (MechanicalCrafterBlockEntity crafter : preceding) {
            if (crafter.phase != Phase.WAITING) {
                return;
            }
        }
        this.phase = Phase.ASSEMBLING;
        this.countDown = 1;
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing side) {
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY
            || super.hasCapability(capability, side);
    }

    @Override
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing side) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(this.world == null
                ? this.inventory : this.input.getItemHandler(this));
        }
        return super.getCapability(capability, side);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setTag("Inventory", this.inventory.serializeNBT());
        NBTTagCompound joined = new NBTTagCompound();
        this.input.write(joined);
        tag.setTag("ConnectedInput", joined);
        tag.setBoolean("Cover", this.covered);
        NBTTagCompound items = new NBTTagCompound();
        this.groupedItems.write(items);
        tag.setTag("GroupedItems", items);
        tag.setString("Phase", this.phase.name());
        tag.setInteger("CountDown", this.countDown);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.inventory.deserializeNBT(tag.getCompoundTag("Inventory"));
        BlockPos controllerBefore = this.input.controllerOf(this.pos);
        this.input.read(tag.getCompoundTag("ConnectedInput"));
        if (clientPacket && this.world != null
            && !controllerBefore.equals(this.input.controllerOf(this.pos))) {
            // The textures of joined crafters run on into each other.
            this.world.markBlockRangeForRenderUpdate(this.pos, this.pos);
        }
        this.covered = tag.getBoolean("Cover");
        Phase phaseBefore = this.phase;
        GroupedItems before = this.groupedItems;
        this.groupedItems = GroupedItems.read(tag.getCompoundTag("GroupedItems"));
        this.phase = Phase.IDLE;
        String name = tag.getString("Phase");
        for (Phase phase : Phase.values()) {
            if (phase.name().equals(name)) {
                this.phase = phase;
            }
        }
        this.countDown = tag.getInteger("CountDown");

        if (!clientPacket || this.world == null) {
            return;
        }
        if (phaseBefore != Phase.CRAFTING && this.phase == Phase.CRAFTING) {
            this.groupedItemsBeforeCraft = before;
        }
        // A spark where the grid lands in the next crafter.
        if (phaseBefore == Phase.EXPORTING && this.phase == Phase.WAITING && !before.onlyEmptyItems()) {
            IBlockState state = this.getBlockState();
            Vec3d at = new Vec3d(state.getValue(MechanicalCrafterBlock.HORIZONTAL_FACING).getDirectionVec())
                .scale(0.75D)
                .add(new Vec3d(MechanicalCrafterBlock.getTargetDirection(state).getDirectionVec()))
                .add(this.pos.getX() + 0.5D, this.pos.getY() + 0.5D, this.pos.getZ() + 0.5D);
            this.world.spawnParticle(EnumParticleTypes.CRIT, at.x, at.y, at.z, 0, 0, 0);
        }
    }
}
