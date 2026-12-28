/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.depot;

import zone.rong.prompt.content.logistics.box.PackageEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;
import zone.rong.prompt.foundation.utility.VecHelper;
import org.joml.Matrix4f;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemElytra;
import zone.rong.prompt.infrastructure.network.PromptNetwork;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueBoxTransform;
import zone.rong.prompt.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import zone.rong.prompt.content.kinetics.belt.transport.TransportedItemStack;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/**
 * The ejector's wind-up and launch. Items sit on its depot until the lid snaps open, then they fly
 * the arc {@link EntityLauncher} solved and are handed to whatever waits at the far end.
 *
 * <p>Create picks the target in a placement screen and sets the stack size to wait for with a
 * scroll value box. Neither exists here, so the ejector scans in front of itself for a target when
 * it is placed or wrenched, and throws as soon as it holds anything.
 */
public class EjectorBlockEntity extends KineticBlockEntity {

    /** How far down it looks. Create lets the player aim, and a scan that saw further would find cellars. */
    private static final int SCAN_DEPTH = 10;

    private final List<LaunchedItem> launchedItems = new ArrayList<>();

    private DepotBehaviour depotBehaviour;

    /** How many items set it off, or zero for any number. */
    private ScrollValueBehaviour stackSize;

    private final EntityLauncher launcher = new EntityLauncher(1, 0);

    public final LerpedFloat lidProgress = LerpedFloat.linear().startWithValue(1);

    private boolean powered;

    private boolean launch;

    private State state = State.RETRACTING;

    @Nullable
    private Vec3d earlyTarget;

    @Nullable
    private BlockPos earlyTargetPos;

    private float earlyTargetTime;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        behaviours.add(this.depotBehaviour = new DepotBehaviour(this)
            .canAcceptWhen(() -> this.state == State.CHARGED)
            .withMaxStackSize(() -> this.stackSize.getValue()));
        this.stackSize = new ScrollValueBehaviour("prompt.weighted_ejector.stack_size", this,
            this.stackSizeSlot())
            .between(0, 64)
            .withFormatter(value -> value == 0 ? "*" : String.valueOf(value));
        behaviours.add(this.stackSize);
        this.depotBehaviour.enableMerging();
        this.depotBehaviour.addSubBehaviours(behaviours);
    }

    @Override
    public void initialize() {
        super.initialize();
        this.updateSignal();
    }

    public EntityLauncher getLauncher() {
        return this.launcher;
    }

    public State getState() {
        return this.state;
    }

    public boolean isPowered() {
        return this.powered;
    }

    public void updateSignal() {
        boolean nowPowered = this.world.isBlockPowered(this.pos);
        if (nowPowered != this.powered) {
            this.powered = nowPowered;
            this.markDirty();
            this.sendData();
        }
    }

    /**
     * Looks for the nearest thing in front that can take items, and failing that throws one block
     * ahead at the same height.
     */
    public void scanForTarget() {
        EnumFacing facing = this.getFacing();
        for (int horizontal = 1; horizontal <= KineticsConfig.MAX_EJECTOR_DISTANCE; horizontal++) {
            for (int vertical = 0; vertical >= -SCAN_DEPTH; vertical--) {
                BlockPos target = this.pos.offset(facing, horizontal).up(vertical);
                if (BlockEntityBehaviour.get(this.world, target, DirectBeltInputBehaviour.TYPE)
                    != null) {
                    this.launcher.set(horizontal, vertical);
                    this.markDirty();
                    this.sendData();
                    return;
                }
            }
        }
        this.launcher.set(1, 0);
        this.markDirty();
        this.sendData();
    }

    /** Aims at a spot the player picked. */
    public void setTarget(int horizontal, int vertical) {
        this.launcher.set(Math.max(1, horizontal), vertical);
        this.launcher.clamp(KineticsConfig.MAX_EJECTOR_DISTANCE);
        this.earlyTarget = null;
        this.earlyTargetPos = null;
        this.earlyTargetTime = 0;
        this.markDirty();
        this.sendData();
    }

    public BlockPos getTargetPosition() {
        return this.pos.up(this.launcher.getVerticalDistance())
            .offset(this.getFacing(), this.launcher.getHorizontalDistance());
    }

    public ScrollValueBehaviour getStackSize() {
        return this.stackSize;
    }

    /** The front and back of the base, and the top of the lid while it is raised. */
    private ValueBoxTransform stackSizeSlot() {
        return new ValueBoxTransform.Sided(8, 6, 15.5) {
            @Override
            public boolean isSideActive(IBlockState state, EnumFacing side) {
                return side.getAxis() == EjectorBlockEntity.this.getFacing().getAxis()
                    || side == EnumFacing.UP && EjectorBlockEntity.this.state != State.CHARGED;
            }

            @Override
            public Vec3d getLocalOffset(IBlockState state, EnumFacing side) {
                if (side != EnumFacing.UP) {
                    return super.getLocalOffset(state, side);
                }
                return new Vec3d(0.5, 10.5 / 16, 0.5).add(VecHelper.rotate(new Vec3d(0, 0, -5 / 16.0),
                    AngleHelper.horizontalAngle(EjectorBlockEntity.this.getFacing()),
                    EnumFacing.Axis.Y));
            }

            @Override
            public void rotate(IBlockState state, EnumFacing side, Matrix4f matrix) {
                if (side != EnumFacing.UP) {
                    super.rotate(state, side, matrix);
                    return;
                }
                rotateY(matrix, AngleHelper.horizontalAngle(EjectorBlockEntity.this.getFacing()));
                rotateX(matrix, 90);
            }
        };
    }

    public void activate() {
        this.launch = true;
        this.nudgeEntities();
    }

    private boolean cannotLaunch() {
        return this.state != State.CHARGED
            && !(this.world.isRemote && this.state == State.LAUNCHING);
    }

    private void activateDeferred() {
        if (this.cannotLaunch()) {
            return;
        }
        EnumFacing facing = this.getFacing();
        if (!this.world.isRemote) {
            this.launchItems();
        }

        for (Entity entity : this.world.getEntitiesWithinAABB(Entity.class,
            new AxisAlignedBB(this.pos).contract(1 / 16.0, 0, 1 / 16.0))) {
            if (!entity.isEntityAlive() || entity instanceof EntityItem || entity instanceof PackageEntity) {
                continue;
            }
            entity.onGround = false;
            boolean isPlayer = entity instanceof EntityPlayer;
            if (isPlayer != this.world.isRemote) {
                continue;
            }
            entity.setPosition(this.pos.getX() + 0.5, this.pos.getY() + 1.0,
                this.pos.getZ() + 0.5);
            this.launcher.applyMotion(entity, facing);
            int across = this.launcher.getHorizontalDistance();
            int up = this.launcher.getVerticalDistance();
            if (isPlayer && across * across + up * up >= 25 * 25) {
                PromptNetwork.sendToServer(new EjectorAwardPacket(this.pos));
            }
            if (entity instanceof EntityPlayer player
                && player.getItemStackFromSlot(EntityEquipmentSlot.CHEST).getItem() instanceof ItemElytra) {
                this.deployElytra(player, facing);
            }
        }

        if (!this.world.isRemote) {
            this.lidProgress.chase(1, 0.8F, LerpedFloat.Chaser.EXP);
            this.state = State.LAUNCHING;
            this.world.playSound(null, this.pos, SoundEvents.BLOCK_WOODEN_TRAPDOOR_CLOSE,
                SoundCategory.BLOCKS, 0.35F, 1.0F);
            this.world.playSound(null, this.pos, SoundEvents.BLOCK_CHEST_OPEN,
                SoundCategory.BLOCKS, 0.1F, 1.4F);
        }
    }

    private void deployElytra(EntityPlayer player, EnumFacing facing) {
        player.rotationPitch = -35;
        player.rotationYaw = facing.getHorizontalAngle();
        player.motionX *= 0.75;
        player.motionY *= 0.75;
        player.motionZ *= 0.75;
        PromptNetwork.sendToServer(new EjectorElytraPacket(this.pos));
    }

    private void launchItems() {
        if (this.depotBehaviour.getHeldItem() != null) {
            this.launchedItems.add(new LaunchedItem(this.depotBehaviour.getHeldItemStack()));
            this.depotBehaviour.removeHeldItem();
        }
        for (TransportedItemStack arriving : this.depotBehaviour.incoming) {
            this.launchedItems.add(new LaunchedItem(arriving.stack));
        }
        this.depotBehaviour.incoming.clear();

        ItemStackHandler outputs = this.depotBehaviour.getOutputBuffer();
        for (int slot = 0; slot < outputs.getSlots(); slot++) {
            ItemStack extracted = outputs.extractItem(slot, 64, false);
            if (!extracted.isEmpty()) {
                this.launchedItems.add(new LaunchedItem(extracted));
            }
        }
    }

    private EnumFacing getFacing() {
        IBlockState state = this.getBlockState();
        return state.getBlock() instanceof EjectorBlock
            ? state.getValue(EjectorBlock.HORIZONTAL_FACING) : EnumFacing.UP;
    }

    @Override
    public void tick() {
        super.tick();
        boolean doLogic = !this.world.isRemote;
        State previousState = this.state;
        float totalTime = Math.max(3, (float) this.launcher.getTotalFlyingTicks());

        if (this.launch) {
            this.launch = false;
            this.activateDeferred();
        }

        for (Iterator<LaunchedItem> iterator = this.launchedItems.iterator();
             iterator.hasNext();) {
            LaunchedItem launched = iterator.next();
            boolean hit = this.scanTrajectoryForObstacles(launched.ticks);
            float maxTime = this.earlyTarget != null
                ? Math.min(this.earlyTargetTime, totalTime) : totalTime;
            if (hit || launched.ticks > maxTime) {
                this.placeItemAtTarget(doLogic, maxTime, launched);
                iterator.remove();
            }
            launched.ticks++;
        }

        if (this.state == State.LAUNCHING) {
            this.lidProgress.chase(1, 0.8F, LerpedFloat.Chaser.EXP);
            this.lidProgress.tickChaser();
            if (this.lidProgress.getValue() > 1 - 1 / 16.0F && doLogic) {
                this.state = State.RETRACTING;
                this.lidProgress.setValue(1);
            }
        }

        if (this.state == State.CHARGED) {
            this.lidProgress.setValue(0);
            if (doLogic) {
                this.ejectIfTriggered();
            }
        }

        if (this.state == State.RETRACTING) {
            if (this.lidProgress.getChaseTarget() == 1 && !this.lidProgress.settled()) {
                this.lidProgress.tickChaser();
            } else {
                this.lidProgress.updateChaseTarget(0);
                if (this.lidProgress.getValue() == 0 && doLogic) {
                    this.state = State.CHARGED;
                    this.sendData();
                }
                this.lidProgress.setValue(
                    MathHelper.clamp(this.lidProgress.getValue() - this.getWindUpSpeed(), 0, 1));

                int soundRate = (int) (1 / (this.getWindUpSpeed() * 5)) + 1;
                if (this.world.getTotalWorldTime() % soundRate == 0 && doLogic) {
                    this.world.playSound(null, this.pos, SoundEvents.BLOCK_WOOD_BUTTON_CLICK_OFF,
                        SoundCategory.BLOCKS, 0.125F, 1.5F - this.lidProgress.getValue());
                }
            }
        }

        if (this.state != previousState) {
            this.markDirty();
            this.sendData();
        }
    }

    /**
     * Returns true when the arc has run into a block, and remembers where so the item lands there.
     */
    private boolean scanTrajectoryForObstacles(int time) {
        if (time <= 2) {
            return false;
        }
        Vec3d source = this.getLaunchedItemLocation(time);
        Vec3d target = this.getLaunchedItemLocation(time + 1);
        RayTraceResult hit = this.world.rayTraceBlocks(source, target, false, true, false);

        if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) {
            if (this.earlyTarget != null && this.earlyTargetTime < time + 1) {
                this.earlyTarget = null;
                this.earlyTargetPos = null;
                this.earlyTargetTime = 0;
            }
            return false;
        }

        this.earlyTarget = hit.hitVec.add(
            new Vec3d(hit.sideHit.getDirectionVec()).scale(0.25));
        this.earlyTargetPos = hit.getBlockPos();
        this.earlyTargetTime =
            (float) (time + source.distanceTo(hit.hitVec) / source.distanceTo(target));
        this.sendData();
        return true;
    }

    private void nudgeEntities() {
        for (Entity entity : this.world.getEntitiesWithinAABB(Entity.class,
            new AxisAlignedBB(this.pos).contract(1 / 16.0, 0, 1 / 16.0))) {
            if (entity.isEntityAlive() && !(entity instanceof EntityPlayer)) {
                entity.setPosition(entity.posX, entity.posY + 0.125, entity.posZ);
            }
        }
    }

    private void ejectIfTriggered() {
        int present = this.depotBehaviour.getPresentStackSize();
        if (this.powered || present == 0 || present < this.stackSize.getValue()) {
            return;
        }
        TransportedItemStack held = this.depotBehaviour.getHeldItem();
        if (held != null && held.beltPosition < 0.49F) {
            return;
        }
        DirectBeltInputBehaviour target = this.getTargetOpenInv();
        ItemStack heldStack = this.depotBehaviour.getHeldItemStack();
        if (target != null && held != null
            && target.handleInsertion(heldStack, EnumFacing.UP, true).getCount()
                == heldStack.getCount()) {
            return;
        }
        this.activate();
        this.markDirty();
        this.sendData();
    }

    private void placeItemAtTarget(boolean doLogic, float maxTime, LaunchedItem launched) {
        if (!doLogic) {
            return;
        }
        DirectBeltInputBehaviour target = this.getTargetOpenInv();
        if (target != null) {
            launched.stack = target.handleInsertion(launched.stack, EnumFacing.UP, false);
        }
        if (launched.stack.isEmpty()) {
            return;
        }
        Vec3d ejectVec = this.earlyTarget != null
            ? this.earlyTarget : this.getLaunchedItemLocation(maxTime);
        Vec3d ejectMotion = this.getLaunchedItemMotion(maxTime);
        EntityItem item = new EntityItem(this.world, ejectVec.x, ejectVec.y, ejectVec.z,
            launched.stack);
        item.motionX = ejectMotion.x;
        item.motionY = ejectMotion.y;
        item.motionZ = ejectMotion.z;
        item.setDefaultPickupDelay();
        this.world.spawnEntity(item);
    }

    @Nullable
    private DirectBeltInputBehaviour getTargetOpenInv() {
        BlockPos targetPos = this.earlyTargetPos != null ? this.earlyTargetPos
            : this.pos.up(this.launcher.getVerticalDistance())
                .offset(this.getFacing(), Math.max(1, this.launcher.getHorizontalDistance()));
        return BlockEntityBehaviour.get(this.world, targetPos, DirectBeltInputBehaviour.TYPE);
    }

    public Vec3d getLaunchedItemLocation(float time) {
        return this.launcher.getGlobalPos(time, this.getFacing().getOpposite(), this.pos);
    }

    public Vec3d getLaunchedItemMotion(float time) {
        return this.launcher.getGlobalVelocity(time, this.getFacing().getOpposite(), this.pos)
            .scale(0.5);
    }

    public List<LaunchedItem> getLaunchedItems() {
        return this.launchedItems;
    }

    public void dropFlyingItems() {
        for (LaunchedItem launched : this.launchedItems) {
            Vec3d ejectVec = this.getLaunchedItemLocation(launched.ticks);
            Vec3d ejectMotion = this.getLaunchedItemMotion(launched.ticks);
            EntityItem item = new EntityItem(this.world, ejectVec.x, ejectVec.y, ejectVec.z,
                launched.stack);
            item.motionX = ejectMotion.x;
            item.motionY = ejectMotion.y;
            item.motionZ = ejectMotion.z;
            item.setDefaultPickupDelay();
            this.world.spawnEntity(item);
        }
        this.launchedItems.clear();
    }

    /** How fast the lid winds back down, from the rotation driving it and how far it throws. */
    public float getWindUpSpeed() {
        int horizontal = this.launcher.getHorizontalDistance();
        int vertical = this.launcher.getVerticalDistance();
        float speedFactor = Math.abs(this.getSpeed()) / 256.0F;
        float distanceFactor = horizontal == 0 && vertical == 0 ? 1
            : MathHelper.sqrt(horizontal * horizontal + vertical * vertical);
        return speedFactor / distanceFactor;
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
            ? (T) this.depotBehaviour.itemHandler : super.getCapability(capability, side);
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(this.pos).grow(KineticsConfig.MAX_EJECTOR_DISTANCE);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setInteger("HorizontalDistance", this.launcher.getHorizontalDistance());
        tag.setInteger("VerticalDistance", this.launcher.getVerticalDistance());
        tag.setBoolean("Powered", this.powered);
        tag.setInteger("State", this.state.ordinal());
        tag.setTag("Lid", this.lidProgress.writeNBT());

        NBTTagList items = new NBTTagList();
        for (LaunchedItem launched : this.launchedItems) {
            NBTTagCompound entry = launched.stack.writeToNBT(new NBTTagCompound());
            entry.setInteger("Ticks", launched.ticks);
            items.appendTag(entry);
        }
        tag.setTag("LaunchedItems", items);

        if (this.earlyTarget != null && this.earlyTargetPos != null) {
            tag.setDouble("EarlyTargetX", this.earlyTarget.x);
            tag.setDouble("EarlyTargetY", this.earlyTarget.y);
            tag.setDouble("EarlyTargetZ", this.earlyTarget.z);
            tag.setLong("EarlyTargetPos", this.earlyTargetPos.toLong());
            tag.setFloat("EarlyTargetTime", this.earlyTargetTime);
        }
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.launcher.set(tag.getInteger("HorizontalDistance"),
            tag.getInteger("VerticalDistance"));
        this.launcher.clamp(KineticsConfig.MAX_EJECTOR_DISTANCE);
        this.powered = tag.getBoolean("Powered");
        this.state = State.values()[tag.getInteger("State")];
        this.lidProgress.readNBT(tag.getCompoundTag("Lid"), clientPacket);

        this.launchedItems.clear();
        NBTTagList items = tag.getTagList("LaunchedItems", 10);
        for (int index = 0; index < items.tagCount(); index++) {
            NBTTagCompound entry = items.getCompoundTagAt(index);
            LaunchedItem launched = new LaunchedItem(new ItemStack(entry));
            launched.ticks = entry.getInteger("Ticks");
            this.launchedItems.add(launched);
        }

        if (tag.hasKey("EarlyTargetPos")) {
            this.earlyTarget = new Vec3d(tag.getDouble("EarlyTargetX"),
                tag.getDouble("EarlyTargetY"), tag.getDouble("EarlyTargetZ"));
            this.earlyTargetPos = BlockPos.fromLong(tag.getLong("EarlyTargetPos"));
            this.earlyTargetTime = tag.getFloat("EarlyTargetTime");
        } else {
            this.earlyTarget = null;
            this.earlyTargetPos = null;
            this.earlyTargetTime = 0;
        }
    }

    /** One stack in flight, with how long it has been flying. */
    public static class LaunchedItem {

        public ItemStack stack;

        public int ticks;

        public LaunchedItem(ItemStack stack) {
            this.stack = stack;
        }
    }

    public enum State {
        CHARGED,
        LAUNCHING,
        RETRACTING
    }
}
