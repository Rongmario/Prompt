/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.belt.transport;

import zone.rong.prompt.content.logistics.box.PackageItem;
import zone.rong.prompt.AllItems;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraft.item.Item;
import net.minecraft.init.Items;
import java.util.Random;

import javax.annotation.Nullable;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import zone.rong.prompt.content.kinetics.fan.FanProcessingType;

/**
 * One item riding a belt.
 *
 * <p>Its position is an offset in blocks from the start of the run, not a block position, so the
 * renderer can read a smooth position between ticks from {@code prevBeltPosition}. The side offset
 * and the angle are cosmetic, and drift back to centre as the item travels.
 */
public class TransportedItemStack implements Comparable<TransportedItemStack> {

    private static final Random RANDOM = new Random();

    public ItemStack stack;
    public float beltPosition;
    public float sideOffset;
    public int angle;
    public int insertedAt;
    public EnumFacing insertedFrom;
    public boolean locked;
    public boolean lockedExternally;

    /** The fan type working on the item, or null, and how long it has left. Negative means it never will. */
    public @Nullable FanProcessingType processedBy;
    public int processingTime;

    public float prevBeltPosition;
    public float prevSideOffset;

    public TransportedItemStack(ItemStack stack) {
        this.stack = stack;
        this.angle = randomAngle(stack);
        this.sideOffset = this.prevSideOffset = this.getTargetSideOffset();
        this.insertedFrom = EnumFacing.UP;
    }

    /** Standing items face the viewer, boxes sit roughly square and the rest lie any way round. */
    public static int randomAngle(ItemStack stack) {
        if (isUpright(stack)) {
            return 180;
        }
        return PackageItem.isPackage(stack)
            ? RANDOM.nextInt(4) * 90 + RANDOM.nextInt(20) - 10
            : RANDOM.nextInt(360);
    }

    /** Vessels and cakes stand on a belt or depot, since they would spill lying down. */
    public static boolean isUpright(ItemStack stack) {
        Item item = stack.getItem();
        return stack.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_ITEM_CAPABILITY, null)
            || item == Items.GLASS_BOTTLE || item == Items.POTIONITEM || item == Items.SPLASH_POTION
            || item == Items.LINGERING_POTION || item == Items.CAKE || item == Items.BOWL
            || item == Items.MUSHROOM_STEW || item == Items.RABBIT_STEW || item == Items.BEETROOT_SOUP
            || item == AllItems.BLAZE_CAKE_BASE.get() || item == AllItems.BLAZE_CAKE.get()
            || item == AllItems.CREATIVE_BLAZE_CAKE.get() || item == AllItems.BUILDERS_TEA.get();
    }

    public static TransportedItemStack read(NBTTagCompound tag) {
        TransportedItemStack transported = new TransportedItemStack(new ItemStack(tag.getCompoundTag("Item")));
        transported.beltPosition = tag.getFloat("Pos");
        transported.prevBeltPosition = tag.getFloat("PrevPos");
        transported.sideOffset = tag.getFloat("Offset");
        transported.prevSideOffset = tag.getFloat("PrevOffset");
        transported.insertedAt = tag.getInteger("InSegment");
        transported.angle = tag.getInteger("Angle");
        transported.insertedFrom = EnumFacing.byIndex(tag.getInteger("InDirection"));
        transported.locked = tag.getBoolean("Locked");
        transported.lockedExternally = tag.getBoolean("LockedExternally");
        if (tag.hasKey("ProcessedBy")) {
            transported.processedBy = FanProcessingType.values()[tag.getInteger("ProcessedBy")];
            transported.processingTime = tag.getInteger("ProcessingTime");
        }
        return transported;
    }

    public float getTargetSideOffset() {
        return (this.angle - 180) / (360 * 3.0F);
    }

    public TransportedItemStack getSimilar() {
        TransportedItemStack copy = new TransportedItemStack(this.stack.copy());
        copy.beltPosition = this.beltPosition;
        copy.insertedAt = this.insertedAt;
        copy.insertedFrom = this.insertedFrom;
        copy.prevBeltPosition = this.prevBeltPosition;
        copy.prevSideOffset = this.prevSideOffset;
        return copy;
    }

    public TransportedItemStack copy() {
        TransportedItemStack copy = this.getSimilar();
        copy.angle = this.angle;
        copy.sideOffset = this.sideOffset;
        copy.processedBy = this.processedBy;
        copy.processingTime = this.processingTime;
        return copy;
    }

    public NBTTagCompound serializeNBT() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("Item", this.stack.writeToNBT(new NBTTagCompound()));
        tag.setFloat("Pos", this.beltPosition);
        tag.setFloat("PrevPos", this.prevBeltPosition);
        tag.setFloat("Offset", this.sideOffset);
        tag.setFloat("PrevOffset", this.prevSideOffset);
        tag.setInteger("InSegment", this.insertedAt);
        tag.setInteger("Angle", this.angle);
        tag.setInteger("InDirection", this.insertedFrom.getIndex());
        if (this.locked) {
            tag.setBoolean("Locked", true);
        }
        if (this.lockedExternally) {
            tag.setBoolean("LockedExternally", true);
        }
        if (this.processedBy != null) {
            tag.setInteger("ProcessedBy", this.processedBy.ordinal());
            tag.setInteger("ProcessingTime", this.processingTime);
        }
        return tag;
    }

    /**
     * Sorted furthest along the belt first, which is the order the inventory walks in.
     */
    @Override
    public int compareTo(TransportedItemStack other) {
        return Float.compare(other.beltPosition, this.beltPosition);
    }
}
