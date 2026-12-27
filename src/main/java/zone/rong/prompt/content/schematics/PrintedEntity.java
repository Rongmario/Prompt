/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.schematics;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityHanging;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagDouble;
import net.minecraft.nbt.NBTTagFloat;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Mirror;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants;
import org.jetbrains.annotations.Nullable;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.contraptions.glue.SuperGlueEntity;
import zone.rong.prompt.content.equipment.blueprint.BlueprintEntity;
import zone.rong.prompt.content.schematics.Schematic.SavedEntity;
import zone.rong.prompt.content.schematics.SchematicItem.Placement;

/**
 * An entity a print puts down, made again from only what is safe to take from a file. Super glue,
 * item frames, armour stands and crafting blueprints are printed, and nothing else.
 *
 * @param data the entity as it will be spawned
 * @param pos  the block it is aimed at
 * @param cost what it is made of, which has to be paid with exactly these items. Glue instead
 *             costs a use of a glue bottle.
 */
public record PrintedEntity(NBTTagCompound data, BlockPos pos, List<ItemStack> cost, boolean isGlue) {

    private static final String[] STAND_KEYS = {
        "Pose", "ShowArms", "Small", "NoBasePlate", "Invisible", "Marker", "NoGravity"
    };

    /** Null for an entity that is not printed. */
    public static @Nullable PrintedEntity of(SavedEntity saved, Placement placement) {
        ResourceLocation id = new ResourceLocation(saved.data().getString("id"));
        NBTTagCompound data = new NBTTagCompound();
        data.setString("id", id.toString());
        if (id.equals(EntityList.getKey(SuperGlueEntity.class))) {
            return glue(saved, placement, data);
        }
        if (id.equals(EntityList.getKey(EntityArmorStand.class))) {
            return armourStand(saved, placement, data);
        }
        if (id.equals(EntityList.getKey(EntityItemFrame.class))) {
            return itemFrame(saved, placement, data);
        }
        if (id.equals(EntityList.getKey(BlueprintEntity.class))) {
            return blueprint(saved, placement, data);
        }
        return null;
    }

    private static @Nullable PrintedEntity glue(SavedEntity saved, Placement placement, NBTTagCompound data) {
        AxisAlignedBB box = SuperGlueEntity.readBox(saved.data()).offset(saved.pos());
        Vec3d first = placement.toWorld(new Vec3d(box.minX, box.minY, box.minZ));
        Vec3d second = placement.toWorld(new Vec3d(box.maxX, box.maxY, box.maxZ));
        AxisAlignedBB turned = new AxisAlignedBB(snap(first.x), snap(first.y), snap(first.z), snap(second.x),
            snap(second.y), snap(second.z));
        if (turned.maxX == turned.minX || turned.maxY == turned.minY || turned.maxZ == turned.minZ) {
            return null;
        }
        Vec3d pos = new Vec3d((turned.minX + turned.maxX) / 2, turned.minY, (turned.minZ + turned.maxZ) / 2);
        setPosition(data, pos);
        SuperGlueEntity.writeBox(data, turned.offset(-pos.x, -pos.y, -pos.z));
        return new PrintedEntity(data, new BlockPos(pos), List.of(AllItems.SUPER_GLUE.asStack()), true);
    }

    /** Takes off what turning a point leaves behind the decimal point. */
    private static double snap(double value) {
        return Math.round(value * 256) / 256.0;
    }

    private static PrintedEntity armourStand(SavedEntity saved, Placement placement, NBTTagCompound data) {
        Vec3d pos = placement.toWorld(saved.pos());
        setPosition(data, pos);

        float yaw = saved.data().getTagList("Rotation", Constants.NBT.TAG_FLOAT).getFloatAt(0);
        yaw = switch (placement.mirror()) {
            case LEFT_RIGHT -> 180 - yaw;
            case FRONT_BACK -> -yaw;
            case NONE -> yaw;
        };
        NBTTagList rotation = new NBTTagList();
        rotation.appendTag(new NBTTagFloat(yaw + 90 * placement.rotation().ordinal()));
        rotation.appendTag(new NBTTagFloat(0));
        data.setTag("Rotation", rotation);

        for (String key : STAND_KEYS) {
            if (saved.data().hasKey(key)) {
                data.setTag(key, saved.data().getTag(key).copy());
            }
        }
        List<ItemStack> cost = new ArrayList<>();
        add(cost, new ItemStack(Items.ARMOR_STAND));
        for (String key : new String[] {"ArmorItems", "HandItems"}) {
            NBTTagList worn = saved.data().getTagList(key, Constants.NBT.TAG_COMPOUND);
            NBTTagList kept = new NBTTagList();
            for (int i = 0; i < worn.tagCount(); i++) {
                ItemStack stack = item(worn.getCompoundTagAt(i));
                kept.appendTag(stack.isEmpty() ? new NBTTagCompound() : stack.writeToNBT(new NBTTagCompound()));
                add(cost, stack);
            }
            data.setTag(key, kept);
        }
        return new PrintedEntity(data, new BlockPos(pos), cost, false);
    }

    private static PrintedEntity itemFrame(SavedEntity saved, Placement placement, NBTTagCompound data) {
        BlockPos at = placement.toWorld(saved.blockPos());
        hang(data, at, placement.turn(EnumFacing.byHorizontalIndex(saved.data().getByte("Facing"))));
        List<ItemStack> cost = new ArrayList<>();
        add(cost, new ItemStack(Items.ITEM_FRAME));
        ItemStack shown = item(saved.data().getCompoundTag("Item"));
        if (!shown.isEmpty()) {
            shown.setCount(1);
            data.setTag("Item", shown.writeToNBT(new NBTTagCompound()));
            data.setByte("ItemRotation", saved.data().getByte("ItemRotation"));
            add(cost, shown);
        }
        return new PrintedEntity(data, at, cost, false);
    }

    private static PrintedEntity blueprint(SavedEntity saved, Placement placement, NBTTagCompound data) {
        BlockPos at = placement.toWorld(saved.blockPos());
        int size = saved.data().getByte("Size");
        data.setByte("Size", (byte) size);
        data.setTag("Sections", saved.data().getCompoundTag("Sections").copy());
        if (saved.data().hasKey("VerticalFacing")) {
            hang(data, at, EnumFacing.NORTH);
            data.setByte("VerticalFacing", saved.data().getByte("VerticalFacing"));
            data.setByte("Orientation", (byte) placement
                .turn(EnumFacing.byIndex(saved.data().getByte("Orientation"))).getIndex());
        } else {
            EnumFacing facing = placement.turn(EnumFacing.byHorizontalIndex(saved.data().getByte("Facing")));
            // A sheet two wide grows to one side, which mirroring swaps.
            if (size == 2 && placement.mirror() != Mirror.NONE) {
                at = at.offset(facing.rotateY());
            }
            hang(data, at, facing);
        }
        List<ItemStack> cost = new ArrayList<>();
        add(cost, AllItems.CRAFTING_BLUEPRINT.asStack());
        return new PrintedEntity(data, at, cost, false);
    }

    private static void setPosition(NBTTagCompound data, Vec3d pos) {
        NBTTagList list = new NBTTagList();
        list.appendTag(new NBTTagDouble(pos.x));
        list.appendTag(new NBTTagDouble(pos.y));
        list.appendTag(new NBTTagDouble(pos.z));
        data.setTag("Pos", list);
    }

    private static void hang(NBTTagCompound data, BlockPos at, EnumFacing facing) {
        setPosition(data, new Vec3d(at));
        data.setInteger("TileX", at.getX());
        data.setInteger("TileY", at.getY());
        data.setInteger("TileZ", at.getZ());
        data.setByte("Facing", (byte) facing.getHorizontalIndex());
    }

    private static ItemStack item(NBTTagCompound saved) {
        NBTTagCompound tag = saved.copy();
        tag.removeTag("ForgeCaps");
        return new ItemStack(tag);
    }

    /** Keeps each kind of item on one line, so that payment is not counted against one stack twice. */
    private static void add(List<ItemStack> cost, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        for (ItemStack listed : cost) {
            if (ItemStack.areItemsEqual(listed, stack) && ItemStack.areItemStackTagsEqual(listed, stack)) {
                listed.grow(stack.getCount());
                return;
            }
        }
        cost.add(stack.copy());
    }

    /** Whether there is room and support for it, and nothing like it there already. */
    public boolean canSpawn(World world) {
        Entity entity = EntityList.createEntityFromNBT(this.data, world);
        if (entity instanceof EntityHanging hanging) {
            return hanging.onValidSurface();
        }
        if (entity instanceof SuperGlueEntity) {
            AxisAlignedBB box = entity.getEntityBoundingBox();
            return world.getEntitiesWithinAABB(SuperGlueEntity.class, box).stream()
                .noneMatch(other -> other.getEntityBoundingBox().union(box).equals(other.getEntityBoundingBox()));
        }
        return entity != null && world.getEntitiesWithinAABB(EntityArmorStand.class,
            entity.getEntityBoundingBox(), other -> other.getDistanceSq(entity) < 0.01).isEmpty();
    }

    public static void spawn(World world, NBTTagCompound data) {
        Entity entity = EntityList.createEntityFromNBT(data, world);
        if (entity != null) {
            world.spawnEntity(entity);
        }
    }
}
