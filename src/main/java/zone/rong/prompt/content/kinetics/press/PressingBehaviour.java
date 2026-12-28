/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.press;

import net.minecraft.block.SoundType;
import zone.rong.prompt.AllSoundEvents;
import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.content.kinetics.belt.behaviour.BeltProcessingBehaviour;
import zone.rong.prompt.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import zone.rong.prompt.content.kinetics.belt.transport.TransportedItemStack;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * The pressing cycle: the head drops, something below is processed halfway through, the head
 * returns.
 *
 * <p>The work comes from three sources, a belt or depot, a basin, and loose items on the ground.
 */
public class PressingBehaviour extends BeltProcessingBehaviour {

    /** Ticks a full cycle takes at speed 1. Faster rotation advances more than one per tick. */
    public static final int CYCLE = 240;

    private static final int ENTITY_SCAN = 10;

    public final List<ItemStack> particleItems = new ArrayList<>();

    public final PressingBehaviourSpecifics specifics;

    public int prevRunningTicks;
    public int runningTicks;
    public boolean running;
    public boolean finished;
    public Mode mode;

    private int entityScanCooldown;

    public <T extends SmartBlockEntity & PressingBehaviourSpecifics> PressingBehaviour(T blockEntity) {
        super(blockEntity);
        this.specifics = blockEntity;
        this.mode = Mode.WORLD;
        this.entityScanCooldown = ENTITY_SCAN;
        this.whenItemEnters(this::onItemReceived);
        this.whileItemHeld(this::whenItemHeld);
    }

    private ProcessingResult onItemReceived(TransportedItemStack transported,
                                            TransportedItemStackHandlerBehaviour handler) {
        if (this.specifics.getKineticSpeed() == 0) {
            return ProcessingResult.PASS;
        }
        if (this.running) {
            return ProcessingResult.HOLD;
        }
        if (this.specifics.tryProcessOnBelt(transported.stack, true) == null) {
            return ProcessingResult.PASS;
        }
        this.start(Mode.BELT);
        return ProcessingResult.HOLD;
    }

    private ProcessingResult whenItemHeld(TransportedItemStack transported,
                                          TransportedItemStackHandlerBehaviour handler) {
        if (this.specifics.getKineticSpeed() == 0 || !this.running) {
            return ProcessingResult.PASS;
        }
        if (this.runningTicks != CYCLE / 2) {
            return ProcessingResult.HOLD;
        }

        this.particleItems.clear();
        List<ItemStack> results = this.specifics.tryProcessOnBelt(transported.stack, false);
        if (results == null) {
            return ProcessingResult.PASS;
        }
        handler.processOne(transported, results, true);
        this.blockEntity.sendData();
        return ProcessingResult.HOLD;
    }

    public interface PressingBehaviourSpecifics {

        /** What one of the items turns into, or null when there is no recipe for it. */
        @Nullable List<ItemStack> tryProcessOnBelt(ItemStack input, boolean simulate);

        boolean tryProcessInWorld(EntityItem itemEntity, boolean simulate);

        boolean tryProcessInBasin(boolean simulate);

        boolean canProcessInBulk();

        void onPressingCompleted();

        int getParticleAmount();

        float getKineticSpeed();
    }

    @Override
    public void read(NBTTagCompound tag, boolean clientPacket) {
        this.running = tag.getBoolean("Running");
        this.mode = Mode.values()[tag.getInteger("Mode")];
        this.finished = tag.getBoolean("Finished");
        this.prevRunningTicks = this.runningTicks = tag.getInteger("Ticks");

        if (clientPacket) {
            NBTTagList items = tag.getTagList("ParticleItems", 10);
            for (int index = 0; index < items.tagCount(); index++) {
                this.particleItems.add(new ItemStack(items.getCompoundTagAt(index)));
            }
            this.spawnParticles();
        }
    }

    @Override
    public void write(NBTTagCompound tag, boolean clientPacket) {
        tag.setBoolean("Running", this.running);
        tag.setInteger("Mode", this.mode.ordinal());
        tag.setBoolean("Finished", this.finished);
        tag.setInteger("Ticks", this.runningTicks);

        if (clientPacket) {
            NBTTagList items = new NBTTagList();
            for (ItemStack stack : this.particleItems) {
                items.appendTag(stack.writeToNBT(new NBTTagCompound()));
            }
            tag.setTag("ParticleItems", items);
            this.particleItems.clear();
        }
    }

    /**
     * How far the head has travelled, 0 to 1. Cubed on the way down so the drop accelerates, then
     * linear on the way back up.
     */
    public float getRenderedHeadOffset(float partialTicks) {
        if (!this.running) {
            return 0;
        }
        int ticks = Math.abs(this.runningTicks);
        float interpolated = this.prevRunningTicks + (ticks - this.prevRunningTicks) * partialTicks;
        if (ticks < (CYCLE * 2) / 3) {
            return clamp((float) Math.pow(interpolated / CYCLE * 2, 3));
        }
        return clamp((CYCLE - interpolated) / CYCLE * 3);
    }

    public void start(Mode mode) {
        this.mode = mode;
        this.running = true;
        this.prevRunningTicks = 0;
        this.runningTicks = 0;
        this.particleItems.clear();
        this.blockEntity.sendData();
    }

    public boolean inWorld() {
        return this.mode == Mode.WORLD;
    }

    public boolean onBasin() {
        return this.mode == Mode.BASIN;
    }

    @Override
    public void tick() {
        super.tick();

        World world = this.getWorld();
        BlockPos pos = this.getPos();

        if (!this.running || world == null) {
            if (world != null && !world.isRemote) {
                this.lookForItems(world, pos);
            }
            return;
        }

        // Paused on the client at the halfway mark until the server's packet says what happened.
        if (world.isRemote && this.runningTicks == -CYCLE / 2) {
            this.prevRunningTicks = CYCLE / 2;
            return;
        }

        if (this.runningTicks == CYCLE / 2 && this.specifics.getKineticSpeed() != 0) {
            if (this.inWorld()) {
                this.applyInWorld(world, pos);
            } else if (this.onBasin()) {
                this.specifics.tryProcessInBasin(false);
            }
            if (!world.isRemote) {
                if (world.getBlockState(pos.down(2)).getBlock().getSoundType(world.getBlockState(pos.down(2)),
                    world, pos.down(2), null) == SoundType.CLOTH) {
                    AllSoundEvents.MECHANICAL_PRESS_ACTIVATION_ON_BELT.playOnServer(world, pos);
                } else {
                    AllSoundEvents.MECHANICAL_PRESS_ACTIVATION.playOnServer(world, pos, 0.5F,
                        0.75F + Math.abs(this.specifics.getKineticSpeed()) / 1024);
                }
                this.blockEntity.sendData();
            }
        }

        if (!world.isRemote && this.runningTicks > CYCLE) {
            this.finished = true;
            this.running = false;
            this.particleItems.clear();
            this.specifics.onPressingCompleted();
            this.blockEntity.sendData();
            return;
        }

        this.prevRunningTicks = this.runningTicks;
        this.runningTicks += this.getRunningTickSpeed();
        if (this.prevRunningTicks < CYCLE / 2 && this.runningTicks >= CYCLE / 2) {
            this.runningTicks = world.isRemote ? -(CYCLE / 2) : CYCLE / 2;
        }
    }

    private void lookForItems(World world, BlockPos pos) {
        if (this.specifics.getKineticSpeed() == 0) {
            return;
        }
        if (this.entityScanCooldown > 0) {
            this.entityScanCooldown--;
        }
        if (this.entityScanCooldown > 0) {
            return;
        }
        this.entityScanCooldown = ENTITY_SCAN;

        if (BlockEntityBehaviour.get(world, pos.down(2), TransportedItemStackHandlerBehaviour.TYPE) != null) {
            return;
        }
        for (EntityItem itemEntity : world.getEntitiesWithinAABB(EntityItem.class,
            new AxisAlignedBB(pos.down()).shrink(0.125D))) {
            if (!itemEntity.isEntityAlive() || !itemEntity.onGround) {
                continue;
            }
            if (!this.specifics.tryProcessInWorld(itemEntity, true)) {
                continue;
            }
            this.start(Mode.WORLD);
            return;
        }
    }

    private void applyInWorld(World world, BlockPos pos) {
        this.particleItems.clear();
        if (world.isRemote) {
            return;
        }

        boolean bulk = this.specifics.canProcessInBulk();
        for (Entity entity : world.getEntitiesWithinAABB(Entity.class, new AxisAlignedBB(pos.down()))) {
            if (!(entity instanceof EntityItem itemEntity)) {
                continue;
            }
            if (!entity.isEntityAlive() || !entity.onGround) {
                continue;
            }
            this.entityScanCooldown = 0;
            if (this.specifics.tryProcessInWorld(itemEntity, false)) {
                this.blockEntity.sendData();
            }
            if (!bulk) {
                break;
            }
        }
    }

    /**
     * One tick at a standstill, up to sixty at speed 512 and above.
     */
    public int getRunningTickSpeed() {
        float speed = this.specifics.getKineticSpeed();
        if (speed == 0) {
            return 0;
        }
        return (int) (1 + clamp(Math.abs(speed) / 512.0F) * 59.0F);
    }

    private void spawnParticles() {
        if (this.particleItems.isEmpty()) {
            return;
        }
        BlockPos pos = this.getPos();
        double height = this.mode == Mode.WORLD ? -0.75D : -1.0D;
        Vec3d at = new Vec3d(pos.getX() + 0.5D, pos.getY() + height, pos.getZ() + 0.5D);
        this.particleItems.forEach(stack -> this.makePressingParticleEffect(at, stack));
        this.particleItems.clear();
    }

    public void makePressingParticleEffect(Vec3d at, ItemStack stack) {
        World world = this.getWorld();
        if (world == null || !world.isRemote || stack.isEmpty()) {
            return;
        }
        int amount = this.specifics.getParticleAmount();
        for (int index = 0; index < amount; index++) {
            double motionX = (world.rand.nextDouble() - 0.5D) * 0.25D;
            double motionZ = (world.rand.nextDouble() - 0.5D) * 0.25D;
            world.spawnParticle(EnumParticleTypes.ITEM_CRACK, at.x, at.y - 0.25D, at.z,
                motionX, amount != 1 ? 0.125D : 1 / 16.0D, motionZ,
                net.minecraft.item.Item.getIdFromItem(stack.getItem()), stack.getMetadata());
        }
    }

    private static float clamp(float value) {
        return value < 0.0F ? 0.0F : Math.min(value, 1.0F);
    }

    /**
     * How far the head travels, in blocks. A belt or a basin sits lower than bare ground, so the
     * head has further to go.
     */
    public enum Mode {

        WORLD(1.0F), BELT(19.0F / 16.0F), BASIN(22.0F / 16.0F);

        public final float headOffset;

        Mode(float headOffset) {
            this.headOffset = headOffset;
        }
    }
}
