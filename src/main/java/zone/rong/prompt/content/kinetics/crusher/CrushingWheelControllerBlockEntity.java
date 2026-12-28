/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.crusher;

import net.minecraft.util.math.MathHelper;
import zone.rong.prompt.client.SoundScapes;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.fml.relauncher.Side;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import zone.rong.prompt.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import zone.rong.prompt.content.processing.recipe.ProcessingInventory;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipe;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipes;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.damageTypes.PromptDamageSources;
import zone.rong.prompt.foundation.item.ItemHelper;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

public class CrushingWheelControllerBlockEntity extends SmartBlockEntity {

    /**
     * Written onto an item the crusher has just ejected, so the gap lets it past instead of
     * catching it again.
     */
    private static final String BYPASS = "BypassCrushingWheel";

    public final ProcessingInventory inventory = new ProcessingInventory(this::itemInserted) {

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return super.isItemValid(slot, stack)
                && CrushingWheelControllerBlockEntity.this.processingEntity == null;
        }
    };

    public @Nullable Entity processingEntity;
    public float crushingspeed;

    private @Nullable UUID entityUUID;
    private boolean searchForEntity;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(new DirectBeltInputBehaviour(this).onlyInsertWhen(side -> {
            EnumFacing facing = this.getBlockState().getValue(CrushingWheelControllerBlock.FACING);
            return facing == EnumFacing.DOWN || facing == side;
        }));
    }

    @Override
    public void tick() {
        super.tick();

        if (this.world.isRemote) {
            this.tickAudio();
        }

        if (this.searchForEntity) {
            this.searchForEntity = false;
            this.processingEntity = this.world
                .getEntitiesWithinAABB(Entity.class, new AxisAlignedBB(this.pos),
                    entity -> entity != null && this.entityUUID.equals(entity.getUniqueID()))
                .stream().findFirst().orElse(null);
            if (this.processingEntity == null) {
                this.clear();
            }
        }

        if (!this.isOccupied() || this.crushingspeed == 0) {
            return;
        }

        float speed = this.crushingspeed * 4;
        EnumFacing facing = this.getBlockState().getValue(CrushingWheelControllerBlock.FACING);
        int offset = facing.getAxisDirection().getOffset();
        Vec3d center = new Vec3d(this.pos.getX() + 0.5D, this.pos.getY() + 0.5D, this.pos.getZ() + 0.5D);

        if (!this.hasEntity()) {
            this.grindContents(speed, facing, offset, center);
            return;
        }

        this.dragEntity(speed, facing, offset, center);
    }

    /**
     * Counts the recipe down, applies it twenty ticks before the end, then throws the results out
     * of the face the gap points at.
     */
    private void grindContents(float speed, EnumFacing facing, int offset, Vec3d center) {
        ItemStack input = this.inventory.getStackInSlot(0);
        // A bigger stack grinds no slower than the log of its count, so a full stack is not
        // sixty-four times the wait.
        float progress = this.inventory.appliedRecipe ? speed
            : speed / Math.max(1.0F, (float) (Math.log(input.getCount()) / Math.log(2)));
        this.inventory.remainingTime -= Math.max(0.25F, Math.min(20.0F, progress));
        this.spawnParticles(input);

        if (this.world.isRemote) {
            return;
        }

        if (this.inventory.remainingTime < 20 && !this.inventory.appliedRecipe) {
            this.applyRecipe();
            this.inventory.appliedRecipe = true;
            this.sendData();
            return;
        }
        if (this.inventory.remainingTime > 0) {
            return;
        }
        this.inventory.remainingTime = 0;

        if (facing != EnumFacing.UP) {
            BlockPos below = this.pos.down().offset(facing, facing.getAxis().isVertical() ? 0 : 1);
            DirectBeltInputBehaviour output =
                BlockEntityBehaviour.get(this.world, below, DirectBeltInputBehaviour.TYPE);
            if (output != null) {
                this.handOver(output, facing);
                return;
            }
        }

        Vec3d outPos = center.add(facing.getXOffset() * 0.55D, facing.getYOffset() * 0.55D,
            facing.getZOffset() * 0.55D);
        Vec3d outSpeed = new Vec3d(facing.getXOffset() * 0.25D,
            // Extra lift upwards, or an upwards crusher cannot clear its own gap. Nothing
            // downwards, so a downwards crusher just drops its output.
            offset == 1 && facing.getAxis() == EnumFacing.Axis.Y ? 0.5D : 0.0D,
            facing.getZOffset() * 0.25D);

        for (int slot = 0; slot < this.inventory.getSlots(); slot++) {
            ItemStack stack = this.inventory.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            EntityItem thrown = new EntityItem(this.world, outPos.x, outPos.y, outPos.z, stack);
            thrown.motionX = outSpeed.x;
            thrown.motionY = outSpeed.y;
            thrown.motionZ = outSpeed.z;
            thrown.getEntityData().setTag(BYPASS, NBTUtil.createPosTag(this.pos));
            this.world.spawnEntity(thrown);
        }
        this.inventory.clear();
        this.sendData();
    }

    /** What does not fit stays between the wheels and is tried again next tick. */
    private void handOver(DirectBeltInputBehaviour output, EnumFacing direction) {
        if (!output.canInsertFromSide(direction)) {
            return;
        }
        boolean changed = false;
        for (int slot = 0; slot < this.inventory.getSlots(); slot++) {
            ItemStack stack = this.inventory.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack remainder = output.handleInsertion(stack, direction, false);
            if (remainder.getCount() != stack.getCount()) {
                this.inventory.setStackInSlot(slot, remainder);
                changed = true;
            }
        }
        if (this.inventory.isEmpty()) {
            this.inventory.clear();
        }
        if (changed) {
            this.markDirty();
            this.sendData();
        }
    }

    /**
     * Pulls the entity through the gap, and either takes an item in or damages whatever else it is.
     */
    private void dragEntity(float speed, EnumFacing facing, int offset, Vec3d center) {
        if (!this.processingEntity.isEntityAlive() || !this.processingEntity.getEntityBoundingBox()
            .intersects(new AxisAlignedBB(this.pos).grow(0.5D))) {
            this.clear();
            return;
        }

        double sideways = 0;
        double sidewaysZ = 0;
        if (!this.processingEntity.isSneaking()) {
            sideways = (this.pos.getX() + 0.5D - this.processingEntity.posX) / 2.0D;
            sidewaysZ = (this.pos.getZ() + 0.5D - this.processingEntity.posZ) / 2.0D;
        }
        // A horizontal crusher never lifts or drops what it is dragging, or it would only reach
        // the entity's feet.
        double movement = Math.max(-speed / 4.0F, -0.5D) * -offset;
        this.processingEntity.motionX = facing.getAxis() == EnumFacing.Axis.X ? movement : sideways;
        this.processingEntity.motionY = facing.getAxis() == EnumFacing.Axis.Y ? movement : 0;
        this.processingEntity.motionZ = facing.getAxis() == EnumFacing.Axis.Z ? movement : sidewaysZ;

        if (this.world.isRemote) {
            return;
        }

        if (!(this.processingEntity instanceof EntityItem itemEntity)) {
            this.crush(facing, offset, center);
            return;
        }

        itemEntity.setPickupDelay(20);
        double along = switch (facing.getAxis()) {
            case X -> this.processingEntity.posX - center.x;
            case Y -> this.processingEntity.posY - center.y;
            case Z -> this.processingEntity.posZ - center.z;
        };
        if (along * -offset < -0.25D) {
            this.intakeItem(itemEntity);
        }
    }

    private void crush(EnumFacing facing, int offset, Vec3d center) {
        Vec3d outPos = center.add(facing.getXOffset() * 1.05D, facing.getYOffset() * 1.05D,
            facing.getZOffset() * 1.05D);

        // Moved out first when the blow would kill it, so its drops land where the output goes.
        if (this.processingEntity instanceof EntityLivingBase living
            && living.getHealth() - KineticsConfig.CRUSHING_DAMAGE <= 0 && living.hurtTime <= 0) {
            this.processingEntity.setPosition(outPos.x, outPos.y, outPos.z);
        }
        this.processingEntity.attackEntityFrom(PromptDamageSources.CRUSH, KineticsConfig.CRUSHING_DAMAGE);
        if (!this.processingEntity.isEntityAlive()) {
            this.processingEntity.setPosition(outPos.x, outPos.y, outPos.z);
        }
    }

    private void intakeItem(EntityItem itemEntity) {
        this.inventory.clear();
        this.inventory.setStackInSlot(0, itemEntity.getItem().copy());
        this.itemInserted(this.inventory.getStackInSlot(0));
        itemEntity.setDead();
        this.clear();
        this.sendData();
    }

    private void spawnParticles(ItemStack stack) {
        if (stack.isEmpty() || !this.world.isRemote) {
            return;
        }

        // A block in the gap breaks like a block, everything else like an item.
        boolean isBlock = stack.getItem() instanceof ItemBlock;
        EnumParticleTypes type = isBlock ? EnumParticleTypes.BLOCK_CRACK : EnumParticleTypes.ITEM_CRACK;
        int id = isBlock
            ? net.minecraft.block.Block.getStateId(((ItemBlock) stack.getItem()).getBlock()
                .getStateFromMeta(stack.getMetadata()))
            : Item.getIdFromItem(stack.getItem());
        int[] data = isBlock ? new int[] { id } : new int[] { id, stack.getMetadata() };

        for (int index = 0; index < 4; index++) {
            this.world.spawnParticle(type, this.pos.getX() + this.world.rand.nextFloat(),
                this.pos.getY() + this.world.rand.nextFloat(),
                this.pos.getZ() + this.world.rand.nextFloat(), 0, 0, 0, data);
        }
    }

    private void applyRecipe() {
        ProcessingRecipe recipe = this.findRecipe();
        ItemStack input = this.inventory.getStackInSlot(0);
        if (recipe == null) {
            this.inventory.clear();
            return;
        }

        int rolls = input.getCount();
        this.inventory.clear();
        List<ItemStack> results = new ArrayList<>();
        for (int roll = 0; roll < rolls; roll++) {
            recipe.rollResults(this.world.rand).forEach(stack -> ItemHelper.addToList(stack, results));
        }
        ItemHelper.addToList(ForgeHooks.getContainerItem(input), results);
        for (int slot = 0; slot < results.size() && slot + 1 < this.inventory.getSlots(); slot++) {
            this.inventory.setStackInSlot(slot + 1, results.get(slot));
        }
    }

    /**
     * Crushing first, then milling, as Create does, so a crusher also grinds anything a millstone
     * would.
     */
    private @Nullable ProcessingRecipe findRecipe() {
        ItemStack input = this.inventory.getStackInSlot(0);
        ProcessingRecipe recipe = ProcessingRecipes.CRUSHING.find(input);
        return recipe != null ? recipe : ProcessingRecipes.MILLING.find(input);
    }

    private void itemInserted(ItemStack stack) {
        ProcessingRecipe recipe = this.findRecipe();
        this.inventory.remainingTime = recipe == null ? 100 : recipe.getProcessingDuration();
        this.inventory.recipeDuration = this.inventory.remainingTime;
        this.inventory.appliedRecipe = false;
    }

    public void startCrushing(Entity entity) {
        this.processingEntity = entity;
        this.entityUUID = entity.getUniqueID();
    }

    public void clear() {
        this.processingEntity = null;
        this.entityUUID = null;
    }

    public boolean isOccupied() {
        return this.hasEntity() || !this.inventory.isEmpty();
    }

    public boolean hasEntity() {
        return this.processingEntity != null;
    }

    public boolean isBypassing(Entity entity, BlockPos pos) {
        NBTTagCompound data = entity.getEntityData();
        return data.hasKey(BYPASS) && pos.equals(NBTUtil.getPosFromTag(data.getCompoundTag(BYPASS)));
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        NBTTagCompound result = super.write(tag, clientPacket);
        if (this.entityUUID != null) {
            result.setTag("Entity", NBTUtil.createUUIDTag(this.entityUUID));
        }
        result.setTag("Inventory", this.inventory.serializeNBT());
        result.setFloat("Speed", this.crushingspeed);
        return result;
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        if (tag.hasKey("Entity") && !this.isOccupied()) {
            this.entityUUID = NBTUtil.getUUIDFromTag(tag.getCompoundTag("Entity"));
            this.searchForEntity = true;
        }
        this.crushingspeed = tag.getFloat("Speed");
        this.inventory.deserializeNBT(tag.getCompoundTag("Inventory"));
    }

    @Override
    public boolean hasCapability(@Nonnull Capability<?> capability, @Nullable EnumFacing side) {
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY
            || super.hasCapability(capability, side);
    }

    @Override
    public <T> T getCapability(@Nonnull Capability<T> capability, @Nullable EnumFacing side) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(this.inventory);
        }
        return super.getCapability(capability, side);
    }

    @SideOnly(Side.CLIENT)
    private void tickAudio() {
        if (this.entityUUID != null || !this.inventory.getStackInSlot(0).isEmpty()) {
            SoundScapes.play(SoundScapes.AmbienceGroup.CRUSHING, this.pos,
                MathHelper.clamp(this.crushingspeed / 256 + 0.45F, 0.85F, 1));
        }
    }
}
