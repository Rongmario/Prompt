/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.chute;

import zone.rong.prompt.client.AirParticle;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import zone.rong.prompt.foundation.blockEntity.behaviour.inventory.VersionedInventoryTrackerBehaviour;
import net.minecraft.util.text.ITextComponent;
import zone.rong.prompt.content.equipment.goggles.IHaveGoggleInformation;
import net.minecraft.util.text.TextFormatting;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.config.KineticsConfig;
import zone.rong.prompt.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import zone.rong.prompt.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import zone.rong.prompt.content.kinetics.fan.AirCurrent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import zone.rong.prompt.content.kinetics.fan.EncasedFanBlockEntity;
import zone.rong.prompt.content.logistics.funnel.AbstractFunnelBlock;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.item.ExtractionCountMode;
import zone.rong.prompt.foundation.item.ItemHelper;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * One item moving through a chute. It falls unless a fan above or below lifts it, hands itself to
 * whatever inventory or chute waits ahead, and drops out of the end when nothing does.
 */
public class ChuteBlockEntity extends SmartBlockEntity
    implements IHaveGoggleInformation {

    /** Blocks per tick, matching Create's gravity term at zero fan pressure. */
    private static final float ITEM_SPEED = -4.0F / 20.0F;

    protected VersionedInventoryTrackerBehaviour versions;

    protected ItemStack item = ItemStack.EMPTY;

    public final LerpedFloat itemPosition = LerpedFloat.linear();

    private final ChuteItemHandler itemHandler = new ChuteItemHandler(this);

    private boolean canPickUpItems;

    /** Fan speed reaching this chute from above and from below. */
    private float pull;
    private float push;

    /** How far below this chute the lifting air picks things up. */
    private float bottomPullDistance;
    private TransportedItemStackHandlerBehaviour beltBelow;
    private int beltBelowOffset;
    private int airCooldown;
    private int entitySearchCooldown;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        this.registerAwardables(behaviours, AllAdvancements.CHUTE);
        behaviours.add(this.versions = new VersionedInventoryTrackerBehaviour(this));
        behaviours.add(new DirectBeltInputBehaviour(this)
            .onlyInsertWhen(side -> this.canPickUpItems)
            .setInsertionHandler((stack, side, simulate) ->
                this.itemHandler.insertItem(0, stack.stack, simulate)));
    }

    public ItemStack getItem() {
        return this.item;
    }

    /** Chutes a tick, upwards when positive. Gravity helps a fan pulling down but not one lifting. */
    public float getItemMotion() {
        float motion = MathHelper.clamp((this.push + this.pull) / 64.0F, -20.0F, 20.0F);
        return motion > 0 ? motion / 20.0F : motion / 20.0F + ITEM_SPEED;
    }

    /** The speed of a fan above, or what the chutes above hand down. */
    private float calculatePull() {
        TileEntity above = this.world.getTileEntity(this.pos.up());
        if (above instanceof EncasedFanBlockEntity fan
            && fan.getAirflowOriginSide() == EnumFacing.DOWN) {
            return fan.getSpeed();
        }
        float total = 0;
        for (ChuteBlockEntity input : this.getInputChutes()) {
            total += input.pull;
        }
        return total;
    }

    /** The speed of a fan below, or a share of what the chute below pushes up. */
    private float calculatePush(int branches) {
        TileEntity below = this.world.getTileEntity(this.pos.down());
        if (below instanceof EncasedFanBlockEntity fan && fan.getAirflowOriginSide() == EnumFacing.UP) {
            return fan.getSpeed();
        }
        ChuteBlockEntity target = this.getTargetChute(this.getBlockState());
        return target == null ? 0 : target.push / branches;
    }

    public void updatePull() {
        float total = this.calculatePull();
        if (this.pull == total) {
            return;
        }
        this.pull = total;
        this.markDirty();
        this.sendData();
        ChuteBlockEntity target = this.getTargetChute(this.getBlockState());
        if (target != null) {
            target.updatePull();
        }
    }

    public void updatePush(int branches) {
        float total = this.calculatePush(branches);
        if (this.push == total) {
            return;
        }
        this.push = total;
        this.markDirty();
        this.sendData();
        List<ChuteBlockEntity> inputs = this.getInputChutes();
        inputs.forEach(input -> input.updatePush(inputs.size()));
    }

    /** A chute or fan that came or went is picked up here. */
    @Override
    public void lazyTick() {
        super.lazyTick();
        if (this.world.isRemote) {
            return;
        }
        this.updatePull();
        ChuteBlockEntity target = this.getTargetChute(this.getBlockState());
        this.updatePush(target == null ? 1 : Math.max(1, target.getInputChutes().size()));
    }

    protected boolean canActivate() {
        return true;
    }

    protected int getExtractionAmount() {
        return 16;
    }

    protected ExtractionCountMode getExtractionMode() {
        return ExtractionCountMode.UPTO;
    }

    public boolean canAcceptItem(ItemStack stack) {
        return this.item.isEmpty() && this.canActivate();
    }

    public void setItem(ItemStack stack) {
        this.setItem(stack, this.getItemMotion() > 0 ? 0.0F : 1.0F);
    }

    public void setItem(ItemStack stack, float insertionPos) {
        // Something else may fit where the last thing did not.
        this.versions.reset();
        this.item = stack;
        this.itemPosition.startWithValue(insertionPos);
        if (!this.world.isRemote) {
            this.markDirty();
            this.sendData();
            this.award(AllAdvancements.CHUTE);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.world.isRemote) {
            this.canPickUpItems = this.canDirectlyInsert();
        }
        float motion = this.getItemMotion();
        if (this.world.isRemote) {
            this.spawnAirParticles(motion);
        } else {
            this.intakeFromBelow(motion);
        }
        if (this.item.isEmpty()) {
            if (!this.world.isRemote && motion != 0) {
                EnumFacing source = motion < 0 ? EnumFacing.UP : EnumFacing.DOWN;
                this.handleInput(this.grabCapability(source), motion < 0 ? 1.0F : 0.0F);
            }
            return;
        }

        float nextOffset = this.itemPosition.getValue() + motion;
        if (motion < 0 && nextOffset < 0.5F) {
            if (!this.handleOutput(true)) {
                nextOffset = 0.5F;
            } else if (nextOffset < 0) {
                this.handleOutput(this.world.isRemote);
                nextOffset = this.itemPosition.getValue();
            }
        } else if (motion > 0 && nextOffset > 0.5F) {
            if (!this.handleUpwardOutput(true)) {
                nextOffset = 0.5F;
            } else if (nextOffset > 1) {
                this.handleUpwardOutput(this.world.isRemote);
                nextOffset = this.itemPosition.getValue();
            }
        }
        this.itemPosition.setValue(nextOffset);
    }

    /** Takes loose and belt-borne items that the lifting air can reach. */
    private void intakeFromBelow(float motion) {
        if (this.airCooldown-- <= 0) {
            this.airCooldown = KineticsConfig.FAN_BLOCK_CHECK_RATE;
            this.updateAirFlow(motion);
        }
        if (motion <= 0 || !this.item.isEmpty() || !this.canActivate()) {
            return;
        }
        if (this.entitySearchCooldown-- <= 0) {
            this.entitySearchCooldown = 5;
            this.pickUpEntity();
        }
        if (this.beltBelow != null && this.item.isEmpty()) {
            this.beltBelow.handleProcessingOnAllItems(transported -> {
                if (!this.canAcceptItem(transported.stack)) {
                    return null;
                }
                this.setItem(transported.stack.copy(), -this.beltBelowOffset);
                return new TransportedResult(List.of(), null);
            });
        }
    }

    private void updateAirFlow(float motion) {
        float distance = 0;
        this.beltBelow = null;
        if (motion > 0 && !AbstractChuteBlock.isChute(this.world.getBlockState(this.pos.down()))) {
            float speed = this.pull - this.push;
            float reach = speed >= 128 ? 3 : speed >= 64 ? 2
                : speed >= 32 ? 1 : Math.max(0, speed / 32);
            distance = reach > 0 ? AirCurrent.flowLimit(this.world, this.pos, reach, EnumFacing.DOWN) : 0;
            for (int below = 1; below <= distance + 1 && this.beltBelow == null; below++) {
                this.beltBelow = BlockEntityBehaviour.get(this.world, this.pos.down(below),
                    TransportedItemStackHandlerBehaviour.TYPE);
                this.beltBelowOffset = below - 1;
            }
        }
        if (distance != this.bottomPullDistance) {
            this.bottomPullDistance = distance;
            this.sendData();
        }
    }

    private void pickUpEntity() {
        Vec3d center = VecHelper.getCenterOf(this.pos);
        AxisAlignedBB area = new AxisAlignedBB(center.x, center.y - this.bottomPullDistance - 0.5,
            center.z, center.x, center.y - 0.5, center.z).grow(0.45);
        for (EntityItem entity : this.world.getEntitiesWithinAABB(EntityItem.class, area)) {
            if (entity.isDead || !this.canAcceptItem(entity.getItem())) {
                continue;
            }
            AxisAlignedBB box = entity.getEntityBoundingBox();
            this.setItem(entity.getItem().copy(),
                (float) ((box.minY + box.maxY) / 2 - this.pos.getY()));
            entity.setDead();
            return;
        }
    }

    /** Client only. Air drawn through the chute, in at one end and out of the other. */
    private void spawnAirParticles(float itemMotion) {
        IBlockState state = this.getBlockState();
        if (!AbstractChuteBlock.isChute(state) || this.push == 0 && this.pull == 0) {
            return;
        }
        boolean up = itemMotion > 0;
        float speed = Math.abs(itemMotion);
        if (up && AbstractChuteBlock.isOpenChute(state) && this.isClear(this.pos.up())) {
            this.spawnAirFlow(1, 2, speed, 0.5F);
        }
        if (AbstractChuteBlock.getChuteFacing(state) != EnumFacing.DOWN) {
            return;
        }
        if (AbstractChuteBlock.isTransparentChute(state)) {
            this.spawnAirFlow(up ? 0 : 1, up ? 1 : 0, speed, 1);
        }
        if (!up && this.isClear(this.pos.down())) {
            this.spawnAirFlow(0, -1, speed, 0.5F);
        }
        if (up && this.canActivate() && this.bottomPullDistance > 0) {
            this.spawnAirFlow(-this.bottomPullDistance, 0, speed, 2);
            this.spawnAirFlow(-this.bottomPullDistance, 0, speed, 2);
        }
    }

    private boolean isClear(BlockPos at) {
        return this.world.getCollisionBoxes(null, new AxisAlignedBB(at)).isEmpty();
    }

    private void spawnAirFlow(float from, float to, float speed, float drag) {
        if (this.world.rand.nextFloat() >= 2 * speed) {
            return;
        }
        Vec3d at = new Vec3d(this.pos.getX() + 0.25D + this.world.rand.nextFloat() / 2, this.pos.getY() + from,
            this.pos.getZ() + 0.25D + this.world.rand.nextFloat() / 2);
        AirParticle.spawn(this.world, at, new Vec3d(0, to - from, 0), drag, speed);
    }

    private boolean handleUpwardOutput(boolean simulate) {
        if (!this.canActivate()) {
            return false;
        }
        if (AbstractChuteBlock.isOpenChute(this.getBlockState())) {
            IItemHandler above = this.grabCapability(EnumFacing.UP);
            if (above != null) {
                if (this.world.isRemote) {
                    return false;
                }
                if (this.versions.stillWaiting(above)) {
                    return false;
                }
                ItemStack held = this.item;
                ItemStack remainder = ItemHandlerHelper.insertItemStacked(above, held, simulate);
                if (!simulate) {
                    this.setItem(remainder, this.itemPosition.getValue());
                }
                if (remainder.getCount() != held.getCount()) {
                    return true;
                }
                this.versions.awaitNewVersion(above);
                return false;
            }
        }

        ChuteBlockEntity best = null;
        List<ChuteBlockEntity> inputs = this.getInputChutes();
        for (ChuteBlockEntity input : inputs) {
            if (input.canAcceptItem(this.item) && input.getItemMotion() >= 0
                && (best == null || best.getItemMotion() < input.getItemMotion())) {
                best = input;
            }
        }
        if (best != null) {
            if (!simulate) {
                best.setItem(this.item, 0.0F);
                this.setItem(ItemStack.EMPTY);
            }
            return true;
        }

        BlockPos over = this.pos.up();
        IBlockState above = this.world.getBlockState(over);
        if (AbstractFunnelBlock.getFunnelFacing(above) == EnumFacing.UP
            || above.isSideSolid(this.world, over, EnumFacing.DOWN) || !inputs.isEmpty()) {
            return false;
        }
        if (!simulate) {
            Vec3d at = VecHelper.getCenterOf(this.pos).add(0, 0.5D, 0);
            EntityItem thrown = new EntityItem(this.world, at.x, at.y, at.z, this.item.copy());
            thrown.setDefaultPickupDelay();
            thrown.motionX = 0;
            thrown.motionY = this.getItemMotion() * 2;
            thrown.motionZ = 0;
            this.world.spawnEntity(thrown);
            this.setItem(ItemStack.EMPTY);
        }
        return true;
    }

    private boolean canDirectlyInsert() {
        IBlockState state = this.getBlockState();
        if (!AbstractChuteBlock.isChute(state)) {
            return false;
        }
        if (AbstractChuteBlock.getChuteFacing(this.world.getBlockState(this.pos.up()))
            == EnumFacing.DOWN) {
            return false;
        }
        if (this.getItemMotion() > 0 && this.getInputChutes().isEmpty()) {
            return false;
        }
        return AbstractChuteBlock.isOpenChute(state);
    }

    private void handleInput(@Nullable IItemHandler inventory, float from) {
        if (inventory == null || !this.canActivate() || this.versions.stillWaiting(inventory)) {
            return;
        }
        Predicate<ItemStack> canAccept = this::canAcceptItem;
        ItemStack extracted = ItemHelper.extract(inventory, canAccept, this.getExtractionMode(),
            this.getExtractionAmount(), false);
        if (!extracted.isEmpty()) {
            this.setItem(extracted, from);
        } else {
            this.versions.awaitNewVersion(inventory);
        }
    }

    /**
     * Passes the held item on, and says whether anything took it.
     */
    private boolean handleOutput(boolean simulate) {
        IBlockState state = this.getBlockState();
        EnumFacing direction = AbstractChuteBlock.getChuteFacing(state);
        if (direction == null || !this.canActivate()) {
            return false;
        }

        IItemHandler below = this.grabCapability(EnumFacing.DOWN);
        if (below != null) {
            if (this.world.isRemote) {
                return false;
            }
            if (this.versions.stillWaiting(below)) {
                return false;
            }
            ItemStack held = this.item;
            ItemStack remainder = ItemHandlerHelper.insertItemStacked(below, held, simulate);
            if (!simulate) {
                this.setItem(remainder, this.itemPosition.getValue());
            }
            if (remainder.getCount() != held.getCount()) {
                return true;
            }
            this.versions.awaitNewVersion(below);
            if (direction == EnumFacing.DOWN) {
                return false;
            }
        }

        ChuteBlockEntity target = this.getTargetChute(state);
        if (target != null) {
            boolean canInsert = target.canAcceptItem(this.item);
            if (!simulate && canInsert) {
                target.setItem(this.item, direction == EnumFacing.DOWN ? 1.0F : 0.51F);
                this.setItem(ItemStack.EMPTY);
            }
            return canInsert;
        }

        // A diagonal chute has nowhere of its own to drop into.
        if (direction.getAxis().isHorizontal()) {
            return false;
        }
        if (AbstractFunnelBlock.getFunnelFacing(this.world.getBlockState(this.pos.down()))
            == EnumFacing.DOWN) {
            return false;
        }
        if (this.world.getBlockState(this.pos.down()).isSideSolid(this.world, this.pos.down(),
            EnumFacing.UP)) {
            return false;
        }
        if (!simulate) {
            Vec3d dropVec = VecHelper.getCenterOf(this.pos).add(0, -12 / 16.0, 0);
            EntityItem dropped =
                new EntityItem(this.world, dropVec.x, dropVec.y, dropVec.z, this.item.copy());
            dropped.setDefaultPickupDelay();
            dropped.motionX = 0;
            dropped.motionY = -0.25;
            dropped.motionZ = 0;
            this.world.spawnEntity(dropped);
            this.setItem(ItemStack.EMPTY);
        }
        return true;
    }

    @Nullable
    private ChuteBlockEntity getTargetChute(IBlockState state) {
        EnumFacing facing = AbstractChuteBlock.getChuteFacing(state);
        if (facing == null) {
            return null;
        }
        BlockPos target = facing.getAxis().isHorizontal()
            ? this.pos.down().offset(facing.getOpposite()) : this.pos.down();
        TileEntity blockEntity = this.world.getTileEntity(target);
        return blockEntity instanceof ChuteBlockEntity chute ? chute : null;
    }

    /**
     * The chutes feeding this one from above, straight or diagonally.
     */
    public List<ChuteBlockEntity> getInputChutes() {
        List<ChuteBlockEntity> inputs = new ArrayList<>();
        TileEntity above = this.world.getTileEntity(this.pos.up());
        if (above instanceof ChuteBlockEntity chute
            && AbstractChuteBlock.getChuteFacing(chute.getBlockState()) == EnumFacing.DOWN) {
            inputs.add(chute);
        }
        for (EnumFacing direction : EnumFacing.Plane.HORIZONTAL) {
            TileEntity diagonal = this.world.getTileEntity(this.pos.up().offset(direction));
            if (diagonal instanceof ChuteBlockEntity chute
                && AbstractChuteBlock.getChuteFacing(chute.getBlockState()) == direction) {
                inputs.add(chute);
            }
        }
        return inputs;
    }

    @Nullable
    private IItemHandler grabCapability(EnumFacing side) {
        BlockPos pos = this.pos.offset(side);
        TileEntity blockEntity = this.world.getTileEntity(pos);
        if (blockEntity == null || blockEntity instanceof ChuteBlockEntity) {
            return null;
        }
        EnumFacing from = side.getOpposite();
        return blockEntity.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, from)
            ? blockEntity.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, from) : null;
    }

    public void dropContents() {
        if (!this.item.isEmpty()) {
            Block.spawnAsEntity(this.world, this.pos, this.item);
            this.item = ItemStack.EMPTY;
        }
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
            ? (T) this.itemHandler : super.getCapability(capability, side);
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(this.pos).expand(0, -3, 0);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setTag("Item", this.item.writeToNBT(new NBTTagCompound()));
        tag.setFloat("ItemPosition", this.itemPosition.getValue());
        tag.setFloat("Pull", this.pull);
        tag.setFloat("Push", this.push);
        tag.setFloat("BottomPullDistance", this.bottomPullDistance);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.item = new ItemStack(tag.getCompoundTag("Item"));
        this.itemPosition.startWithValue(tag.getFloat("ItemPosition"));
        this.pull = tag.getFloat("Pull");
        this.push = tag.getFloat("Push");
        this.bottomPullDistance = tag.getFloat("BottomPullDistance");
    }

    @Override
    public boolean addToGoggleTooltip(List<ITextComponent> tooltip, boolean sneaking) {
        boolean downward = this.getItemMotion() < 0;
        PromptLang.translate("tooltip.chute.header").forGoggles(tooltip);
        if (this.pull == 0 && this.push == 0) {
            PromptLang.translate("tooltip.chute.no_fans_attached")
                .style(TextFormatting.GRAY)
                .forGoggles(tooltip);
        }
        if (this.pull != 0) {
            PromptLang.translate("tooltip.chute.fans_" + (this.pull > 0 ? "pull_up" : "push_down"))
                .style(TextFormatting.GRAY)
                .forGoggles(tooltip);
        }
        if (this.push != 0) {
            PromptLang.translate("tooltip.chute.fans_" + (this.push > 0 ? "push_up" : "pull_down"))
                .style(TextFormatting.GRAY)
                .forGoggles(tooltip);
        }
        PromptLang.text("-> ")
            .add(PromptLang.translate("tooltip.chute.items_move_" + (downward ? "down" : "up")))
            .style(TextFormatting.YELLOW)
            .forGoggles(tooltip);
        if (!this.item.isEmpty()) {
            PromptLang.translate("tooltip.chute.contains", this.item.getDisplayName(),
                    this.item.getCount())
                .style(TextFormatting.GREEN)
                .forGoggles(tooltip);
        }
        return true;
    }
}
