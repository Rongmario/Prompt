/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.processing.burner;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.backport.animation.LerpedFloat.Chaser;
import zone.rong.prompt.content.fluids.tank.FluidTankBlock;
import zone.rong.prompt.content.processing.basin.BasinBlock;
import zone.rong.prompt.foundation.utility.AngleHelper;
import java.util.List;
import java.util.Random;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.client.SoulFlameParticle;
import zone.rong.prompt.content.processing.basin.BasinBlockEntity;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * A blaze burner. It eats fuel, heats the basin above it and cools down when it runs out.
 *
 * <p>Create's burner has a blaze inside that looks around, wears goggles and eats from a data map of
 * fuels. Prompt keeps the heat and the fuel, with vanilla furnace fuel for a kindled burn and a
 * blaze cake for a seething one.
 */
public class BlazeBurnerBlockEntity extends SmartBlockEntity {

    /** The most burn time that piled up normal fuel can reach. */
    public static final int MAX_HEAT_CAPACITY = 10000;

    /** More of the same fuel goes in by itself only once the burner is down to this. */
    public static final int INSERTION_THRESHOLD = 500;

    private static final int BLAZE_CAKE_BURN_TIME = 3200;

    public enum FuelType {
        NONE, NORMAL, SPECIAL
    }

    private FuelType activeFuel = FuelType.NONE;

    private int remainingBurnTime;

    /** A burner fed a creative cake holds its heat for good. */
    private boolean creative;

    private boolean goggles;

    /** How far the head has ducked under what sits on the burner, and where it looks. */
    private final LerpedFloat headAnimation = LerpedFloat.linear();
    private final LerpedFloat headAngle = LerpedFloat.angular();

    public BlazeBurnerBlockEntity() {
        this.setLazyTickRate(20);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    public FuelType getActiveFuel() {
        return this.activeFuel;
    }

    public int getRemainingBurnTime() {
        return this.remainingBurnTime;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.world.isRemote) {
            this.animate();
            this.spawnParticles();
            return;
        }
        if (this.creative || this.activeFuel == FuelType.NONE) {
            return;
        }
        this.remainingBurnTime--;
        if (this.remainingBurnTime <= 0) {
            boolean special = this.activeFuel == FuelType.SPECIAL;
            this.activeFuel = special ? FuelType.NORMAL : FuelType.NONE;
            this.remainingBurnTime = special ? MAX_HEAT_CAPACITY / 2 : 0;
        }
        this.setBlockHeat(this.getHeatLevel());
    }

    /**
     * Feeds the burner, on both sides, without taking anything off the stack.
     *
     * @param overflow lets normal fuel pile up past the threshold, which a player may do by hand
     * @return false when the item is not fuel the burner takes now
     */
    public boolean tryFeed(ItemStack stack, boolean overflow) {
        if (stack.getItem() == AllItems.CREATIVE_BLAZE_CAKE.get()) {
            this.feedCreativeCake();
            return true;
        }
        int burnTime = this.burnTimeAfter(stack, overflow);
        if (burnTime < 0) {
            return false;
        }

        boolean cake = stack.getItem() == AllItems.BLAZE_CAKE.get();
        this.activeFuel = cake ? FuelType.SPECIAL : FuelType.NORMAL;
        this.remainingBurnTime = burnTime;
        if (this.world.isRemote) {
            this.spawnParticleBurst(cake);
            return true;
        }

        this.playSound(SoundEvents.ENTITY_BLAZE_SHOOT, 0.75F);
        if (this.setBlockHeat(this.getHeatLevel())) {
            this.playSound(SoundEvents.ENTITY_BLAZE_AMBIENT, 1.15F);
        }
        this.notifyUpdate();
        return true;
    }

    /** Whether {@link #tryFeed} would take this without overfilling. */
    public boolean canFeed(ItemStack stack) {
        return stack.getItem() == AllItems.CREATIVE_BLAZE_CAKE.get()
            || this.burnTimeAfter(stack, false) >= 0;
    }

    /** The burn time left once this is eaten, or a negative number when it is refused. */
    private int burnTimeAfter(ItemStack stack, boolean overflow) {
        if (this.creative) {
            return -1;
        }
        boolean cake = stack.getItem() == AllItems.BLAZE_CAKE.get();
        FuelType fuel = cake ? FuelType.SPECIAL : FuelType.NORMAL;
        int burnTime = cake ? BLAZE_CAKE_BURN_TIME : TileEntityFurnace.getItemBurnTime(stack);
        if (burnTime <= 0 || fuel.ordinal() < this.activeFuel.ordinal()) {
            return -1;
        }
        if (fuel != this.activeFuel) {
            return burnTime;
        }
        if (this.remainingBurnTime <= INSERTION_THRESHOLD) {
            return burnTime + this.remainingBurnTime;
        }
        return overflow && fuel == FuelType.NORMAL ? Math.max(this.remainingBurnTime,
            Math.min(this.remainingBurnTime + burnTime, MAX_HEAT_CAPACITY)) : -1;
    }

    /** Every creative cake moves the burner one heat on, from seething back to smouldering. */
    private void feedCreativeCake() {
        this.activeFuel = FuelType.NONE;
        this.remainingBurnTime = 0;
        this.creative = true;

        HeatLevel next = switch (this.getHeatLevelFromBlock()) {
            case SMOULDERING, FADING -> HeatLevel.KINDLED;
            case KINDLED -> HeatLevel.SEETHING;
            case NONE, SEETHING -> HeatLevel.SMOULDERING;
        };
        if (this.world.isRemote) {
            this.spawnParticleBurst(next == HeatLevel.SEETHING);
            return;
        }
        this.playSound(SoundEvents.ENTITY_BLAZE_SHOOT, 0.75F);
        this.setBlockHeat(next);
    }

    /** What a thrown egg is worth. A burner on something stronger eats it for nothing. */
    void eatEgg() {
        if (!this.creative && this.activeFuel != FuelType.SPECIAL) {
            this.activeFuel = FuelType.NORMAL;
            this.remainingBurnTime = Math.min(this.remainingBurnTime + 80, MAX_HEAT_CAPACITY);
            this.setBlockHeat(this.getHeatLevel());
            this.notifyUpdate();
        }
        AllSoundEvents.BLAZE_MUNCH.playOnServer(this.world, this.pos);
    }

    private HeatLevel getHeatLevel() {
        return switch (this.activeFuel) {
            case SPECIAL -> HeatLevel.SEETHING;
            case NORMAL -> this.remainingBurnTime < MAX_HEAT_CAPACITY / 80
                ? HeatLevel.FADING : HeatLevel.KINDLED;
            case NONE -> HeatLevel.SMOULDERING;
        };
    }

    private HeatLevel getHeatLevelFromBlock() {
        IBlockState state = this.getBlockState();
        return state.getBlock() instanceof BlazeBurnerBlock
            ? state.getValue(BlazeBurnerBlock.HEAT_LEVEL) : HeatLevel.NONE;
    }

    /** The blockstate carries the heat, so the model and the basin above both follow it. */
    private boolean setBlockHeat(HeatLevel level) {
        IBlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof BlazeBurnerBlock)
            || state.getValue(BlazeBurnerBlock.HEAT_LEVEL) == level) {
            return false;
        }
        this.world.setBlockState(this.pos,
            state.withProperty(BlazeBurnerBlock.HEAT_LEVEL, level), 3);
        TileEntity above = this.world.getTileEntity(this.pos.up());
        if (above instanceof BasinBlockEntity basin) {
            basin.notifyChangeOfContents();
        }
        this.notifyUpdate();
        return true;
    }

    private void playSound(SoundEvent sound, float pitch) {
        Random random = this.world.rand;
        this.world.playSound(null, this.pos, sound, SoundCategory.BLOCKS,
            0.125F + random.nextFloat() * 0.125F, pitch - random.nextFloat() * 0.25F);
    }

    public boolean hasGoggles() {
        return this.goggles;
    }

    public void setGoggles(boolean goggles) {
        this.goggles = goggles;
        this.notifyUpdate();
    }

    public LerpedFloat getHeadAnimation() {
        return this.headAnimation;
    }

    public LerpedFloat getHeadAngle() {
        return this.headAngle;
    }

    /** The blaze watches the player, until a basin or a tank on top has it duck and look ahead. */
    @SideOnly(Side.CLIENT)
    private void animate() {
        boolean working = this.getHeatLevelFromBlock().isAtLeast(HeatLevel.FADING)
            && (BasinBlock.isBasin(this.world, this.pos.up())
                || this.world.getBlockState(this.pos.up()).getBlock() instanceof FluidTankBlock);

        if (working) {
            this.headAngle.chase(0, 0.125D, Chaser.EXP);
        } else {
            EntityPlayer player = Minecraft.getMinecraft().player;
            float target = 0;
            if (player != null && !player.isInvisible()) {
                target = (float) Math.toDegrees(-Math.atan2(player.posZ - (this.pos.getZ() + 0.5D),
                    player.posX - (this.pos.getX() + 0.5D))) - 90;
            }
            float angle = this.headAngle.getValue();
            this.headAngle.chase(angle + AngleHelper.shortestAngleDiff(angle, target), 0.25D, Chaser.exp(5));
        }
        this.headAngle.tickChaser();

        this.headAnimation.chase(working ? 1 : 0, 0.25D, Chaser.exp(0.25D));
        this.headAnimation.tickChaser();
    }

    private void spawnParticles() {
        HeatLevel heat = this.getHeatLevelFromBlock();
        Random random = this.world.rand;
        if (heat == HeatLevel.NONE || random.nextInt(4) != 0) {
            return;
        }

        Vec3d center = VecHelper.getCenterOf(this.pos);
        boolean open = this.world.getBlockState(this.pos.up())
            .getCollisionBoundingBox(this.world, this.pos.up()) == null;
        if (open || random.nextInt(8) == 0) {
            this.world.spawnParticle(EnumParticleTypes.SMOKE_LARGE,
                center.x + (random.nextDouble() - 0.5D) * 0.25D, center.y,
                center.z + (random.nextDouble() - 0.5D) * 0.25D, 0, 0, 0);
        }
        if (!heat.isAtLeast(HeatLevel.FADING)) {
            return;
        }

        Vec3d flame = center.add(ring(random)
            .scale((open ? 0.25D : 0.5D) + random.nextDouble() * 0.125D)).add(0, 0.5D, 0);
        double rise = open ? 0.0625D : random.nextDouble() * 0.0125D;
        spawnFlame(this.world, heat == HeatLevel.SEETHING, flame, new Vec3d(0, rise, 0));
    }

    private void spawnParticleBurst(boolean soul) {
        Random random = this.world.rand;
        Vec3d center = VecHelper.getCenterOf(this.pos).add(0, 0.125D, 0);
        for (int i = 0; i < 20; i++) {
            Vec3d offset = ring(random);
            spawnFlame(this.world, soul,
                center.add(offset.scale(0.5D + random.nextDouble() * 0.125D)),
                offset.scale(1 / 32.0D));
        }
    }

    /** A random direction, mostly sideways. */
    private static Vec3d ring(Random random) {
        return new Vec3d(random.nextDouble() - 0.5D, (random.nextDouble() - 0.5D) * 0.25D,
            random.nextDouble() - 0.5D).normalize();
    }

    @SideOnly(Side.CLIENT)
    private static void spawnFlame(World world, boolean soul, Vec3d at, Vec3d motion) {
        if (soul) {
            SoulFlameParticle.spawn(world, at.x, at.y, at.z, motion.x, motion.y, motion.z);
        } else {
            world.spawnParticle(EnumParticleTypes.FLAME, at.x, at.y, at.z, motion.x, motion.y,
                motion.z);
        }
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setInteger("FuelLevel", this.activeFuel.ordinal());
        tag.setInteger("BurnTimeRemaining", this.remainingBurnTime);
        tag.setBoolean("IsCreative", this.creative);
        tag.setBoolean("Goggles", this.goggles);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.activeFuel = FuelType.values()[
            Math.min(FuelType.values().length - 1, tag.getInteger("FuelLevel"))];
        this.remainingBurnTime = tag.getInteger("BurnTimeRemaining");
        this.creative = tag.getBoolean("IsCreative");
        this.goggles = tag.getBoolean("Goggles");
    }
}
