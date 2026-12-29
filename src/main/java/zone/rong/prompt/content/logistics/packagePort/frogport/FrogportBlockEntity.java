/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.packagePort.frogport;

import java.util.List;
import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.ITextComponent;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.content.equipment.goggles.IHaveHoveringInformation;
import zone.rong.prompt.content.logistics.box.PackageItem;
import zone.rong.prompt.content.logistics.box.PackageStyles;
import zone.rong.prompt.content.logistics.packagePort.PackagePortBlockEntity;
import zone.rong.prompt.content.logistics.packager.PackagerItemHandler;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.item.ExtractionCountMode;
import zone.rong.prompt.foundation.item.ItemHelper;
import zone.rong.prompt.foundation.item.TooltipHelper;

/**
 * Catches boxes off a chain for the inventory below, and puts boxes from there onto the chain.
 */
public class FrogportBlockEntity extends PackagePortBlockEntity implements IHaveHoveringInformation {

    /** Which way the frog looks without a target, set from where the player stood. */
    public float passiveYaw;

    public ItemStack animatedPackage = ItemStack.EMPTY;

    public final LerpedFloat animationProgress = LerpedFloat.linear();

    public final LerpedFloat anticipationProgress = LerpedFloat.linear();

    public boolean currentlyDepositing;

    /** Client only. The mouth opens while a player looks inside. */
    public final LerpedFloat openProgress = LerpedFloat.linear().chase(0, 0.35, LerpedFloat.Chaser.LINEAR);

    public boolean goggles;

    private boolean sendAnticipate;

    private boolean failedLastExport;

    private ItemStack deferredAnimation = ItemStack.EMPTY;

    private boolean deferredDeposit;

    public boolean isAnimationInProgress() {
        return this.animationProgress.getChaseTarget() == 1;
    }

    public boolean isBlocked() {
        return this.failedLastExport;
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        this.registerAwardables(behaviours, AllAdvancements.FROGPORT);
    }

    @Override
    public boolean addToTooltip(List<ITextComponent> tooltip, boolean sneaking) {
        if (!this.failedLastExport) {
            return false;
        }
        TooltipHelper.addHint(tooltip, "hint.blocked_frogport");
        return true;
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (this.world.isRemote || this.isAnimationInProgress()) {
            return;
        }
        boolean failedBefore = this.failedLastExport;
        this.pushBelow();
        this.pull();
        if (this.failedLastExport != failedBefore) {
            this.sendData();
        }
    }

    public void sendAnticipate() {
        if (this.isAnimationInProgress() || this.isBackedUp()) {
            return;
        }
        this.sendAnticipate = true;
        this.sendData();
    }

    @Override
    public void tick() {
        super.tick();

        if (!this.deferredAnimation.isEmpty()) {
            this.startAnimation(this.deferredAnimation, this.deferredDeposit);
            this.deferredAnimation = ItemStack.EMPTY;
        }
        if (this.anticipationProgress.getValue() == 1) {
            this.anticipationProgress.startWithValue(0);
        }
        this.anticipationProgress.tickChaser();
        if (this.world.isRemote) {
            boolean wasOpen = this.openProgress.getValue() > 0;
            this.openProgress.updateChaseTarget(this.isOpen() ? 1 : 0);
            this.openProgress.tickChaser();
            if (wasOpen && this.openProgress.getValue() == 0) {
                AllSoundEvents.FROGPORT_CLOSE.playAt(this.world, this.pos, 1.0F,
                    1.25F + this.world.rand.nextFloat() * 0.25F, true);
            } else if (!wasOpen && this.openProgress.getValue() > 0) {
                AllSoundEvents.FROGPORT_OPEN.playAt(this.world, this.pos, 0.5F, 1.0F, false);
            }
        }

        if (!this.isAnimationInProgress()) {
            return;
        }
        this.animationProgress.tickChaser();
        float value = this.animationProgress.getValue();

        if (this.currentlyDepositing) {
            if (!this.world.isRemote) {
                if (value > 0.5F && !this.animatedPackage.isEmpty()) {
                    if (this.target == null || !this.target.export(this.world, this.pos,
                        this.animatedPackage, false)) {
                        this.drop(this.animatedPackage);
                    } else {
                        this.computer.queue("package_sent", this.animatedPackage);
                    }
                    this.animatedPackage = ItemStack.EMPTY;
                }
            } else {
                if (value > 0.7F) {
                    this.animatedPackage = ItemStack.EMPTY;
                }
                if (this.animationProgress.getValue(0) < 0.2F && value > 0.2F) {
                    this.playAtTarget();
                }
            }
        }

        if (value < 1) {
            return;
        }
        this.anticipationProgress.startWithValue(0);
        this.animationProgress.startWithValue(0);
        if (!this.world.isRemote && !this.currentlyDepositing) {
            if (ItemHandlerHelper.insertItem(this.inventory, this.animatedPackage.copy(), false)
                .isEmpty()) {
                this.computer.queue("package_received", this.animatedPackage);
            } else {
                this.drop(this.animatedPackage);
            }
        }
        this.animatedPackage = ItemStack.EMPTY;
    }

    public void startAnimation(ItemStack box, boolean deposit) {
        if (!PackageItem.isPackage(box) || deposit && this.target == null) {
            return;
        }

        this.animationProgress.startWithValue(0);
        this.animationProgress.chase(1, 0.1, LerpedFloat.Chaser.LINEAR);
        this.animatedPackage = box;
        this.currentlyDepositing = deposit;

        if (!this.world.isRemote) {
            if (!deposit) {
                this.award(AllAdvancements.FROGPORT);
            }
            this.notifyUpdate();
            return;
        }
        AllSoundEvents.FROGPORT_OPEN.playAt(this.world, this.pos, 0.5F, 1.0F, false);
        if (deposit) {
            AllSoundEvents.FROGPORT_DEPOSIT.playAt(this.world, this.pos, 1.0F, 1.0F, false);
            return;
        }
        AllSoundEvents.FROGPORT_CATCH.playAt(this.world, this.pos, 1.0F, 1.0F, false);
        Vec3d at = this.targetLocation();
        if (at != null) {
            int rope = Block.getStateId(AllBlocks.ROPE.getDefaultState());
            for (int i = 0; i < 5; i++) {
                this.world.spawnParticle(EnumParticleTypes.BLOCK_CRACK, at.x,
                    at.y - this.world.rand.nextFloat() * 0.25F, at.z, 0, 0, 0, rope);
            }
        }
    }

    public @Nullable Vec3d targetLocation() {
        return this.target == null ? null
            : this.target.getExactTargetLocation(this.world, this.pos);
    }

    private void playAtTarget() {
        Vec3d at = this.targetLocation();
        if (at != null) {
            this.world.playSound(at.x, at.y, at.z, SoundEvents.BLOCK_METAL_STEP,
                SoundCategory.BLOCKS, 0.25F, 1.2F, false);
        }
    }

    private void drop(ItemStack box) {
        Block.spawnAsEntity(this.world, this.pos, box);
    }

    private @Nullable IItemHandler inventoryBelow() {
        TileEntity below = this.world.getTileEntity(this.pos.down());
        return below == null || below instanceof FrogportBlockEntity ? null
            : below.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, EnumFacing.UP);
    }

    private void pushBelow() {
        this.failedLastExport = false;
        IItemHandler below = this.inventoryBelow();
        if (below == null) {
            return;
        }
        IItemHandler own = this.getItemHandler();
        for (int slot = 0; slot < own.getSlots(); slot++) {
            ItemStack box = own.extractItem(slot, 1, true);
            if (box.isEmpty()) {
                continue;
            }
            if (ItemHandlerHelper.insertItemStacked(below, box, false).isEmpty()) {
                own.extractItem(slot, 1, false);
                this.markDirty();
            } else {
                this.failedLastExport = true;
            }
        }
    }

    private void pull() {
        if (this.isAnimationInProgress() || this.target == null || !this.target.export(this.world,
            this.pos, PackageStyles.getDefaultBox(), true)) {
            return;
        }
        if (this.pullFrom(this.inventory)) {
            return;
        }
        IItemHandler below = this.inventoryBelow();
        if (below != null) {
            this.pullFrom(below);
        }
    }

    /** Takes a box for somewhere else. A packager's box leaves whatever its address says. */
    private boolean pullFrom(IItemHandler handler) {
        String filter = this.getFilterString();
        ItemStack box = ItemHelper.extract(handler, stack -> PackageItem.isPackage(stack)
                && (filter == null || handler instanceof PackagerItemHandler
                || !PackageItem.matchAddress(stack, filter)),
            ExtractionCountMode.UPTO, 1, false);
        if (box.isEmpty()) {
            return false;
        }
        this.startAnimation(box, true);
        return true;
    }

    /** The angle the frog is turned to, in degrees. */
    public float getYaw() {
        Vec3d at = this.targetLocation();
        if (at == null) {
            return this.passiveYaw;
        }
        return (float) Math.toDegrees(MathHelper.atan2(at.x - this.pos.getX() - 0.5D,
            at.z - this.pos.getZ() - 0.5D)) + 180;
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        AxisAlignedBB box = new AxisAlignedBB(this.pos).expand(0, 1, 0);
        Vec3d at = this.targetLocation();
        return at == null ? box : box.union(new AxisAlignedBB(new BlockPos(at))).grow(0.5D);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setFloat("PassiveYaw", this.passiveYaw);
        tag.setBoolean("Goggles", this.goggles);
        tag.setBoolean("FailedLastExport", this.failedLastExport);
        if (!this.animatedPackage.isEmpty() && this.isAnimationInProgress()) {
            tag.setTag("AnimatedPackage", this.animatedPackage.writeToNBT(new NBTTagCompound()));
            tag.setBoolean("Deposit", this.currentlyDepositing);
        }
        if (clientPacket && this.sendAnticipate) {
            this.sendAnticipate = false;
            tag.setBoolean("Anticipate", true);
        }
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.passiveYaw = tag.getFloat("PassiveYaw");
        this.goggles = tag.getBoolean("Goggles");
        this.failedLastExport = tag.getBoolean("FailedLastExport");
        if (tag.hasKey("AnimatedPackage")) {
            this.deferredDeposit = tag.getBoolean("Deposit");
            this.deferredAnimation = new ItemStack(tag.getCompoundTag("AnimatedPackage"));
        }
        if (clientPacket && tag.getBoolean("Anticipate")) {
            this.anticipationProgress.chase(1, 0.1, LerpedFloat.Chaser.LINEAR);
        }
    }

    /** A box in the frog's mouth is not in any slot. */
    @Override
    public void destroy() {
        super.destroy();
        if (!this.animatedPackage.isEmpty() && this.isAnimationInProgress()) {
            this.drop(this.animatedPackage);
        }
    }
}
