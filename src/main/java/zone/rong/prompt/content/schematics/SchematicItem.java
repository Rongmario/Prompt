/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.schematics;

import java.io.File;
import java.util.List;

import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.template.PlacementSettings;
import net.minecraft.world.gen.structure.template.Template;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jetbrains.annotations.Nullable;
import zone.rong.prompt.content.contraptions.StructureTransform;

/** A written schematic. It names a file and says where and which way round to build it. */
public class SchematicItem extends Item {

    public SchematicItem() {
        this.setMaxStackSize(1);
    }

    public static ItemStack create(Item item, String file, String owner, BlockPos size) {
        ItemStack stack = new ItemStack(item);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("File", file);
        tag.setString("Owner", owner);
        tag.setLong("Bounds", size.toLong());
        stack.setTagCompound(tag);
        return stack;
    }

    public static boolean isWritten(ItemStack stack) {
        return stack.getItem() instanceof SchematicItem && stack.hasTagCompound()
            && stack.getTagCompound().hasKey("File");
    }

    public static String fileName(ItemStack stack) {
        return isWritten(stack) ? stack.getTagCompound().getString("File") : "";
    }

    public static BlockPos bounds(ItemStack stack) {
        return isWritten(stack) ? BlockPos.fromLong(stack.getTagCompound().getLong("Bounds")) : BlockPos.ORIGIN;
    }

    public static boolean isDeployed(ItemStack stack) {
        return isWritten(stack) && stack.getTagCompound().getBoolean("Deployed");
    }

    public static Placement placement(ItemStack stack) {
        if (!isWritten(stack)) {
            return new Placement(BlockPos.ORIGIN, Rotation.NONE, Mirror.NONE);
        }
        NBTTagCompound tag = stack.getTagCompound();
        return new Placement(BlockPos.fromLong(tag.getLong("Anchor")),
            Rotation.values()[tag.getByte("Rotation") & 3],
            Mirror.values()[Math.floorMod(tag.getByte("Mirror"), 3)]);
    }

    public static void deploy(ItemStack stack, Placement placement) {
        if (!isWritten(stack)) {
            return;
        }
        NBTTagCompound tag = stack.getTagCompound();
        tag.setBoolean("Deployed", true);
        tag.setLong("Anchor", placement.anchor().toLong());
        tag.setByte("Rotation", (byte) placement.rotation().ordinal());
        tag.setByte("Mirror", (byte) placement.mirror().ordinal());
    }

    /** The structure a player uploaded, read on the server. */
    public static @Nullable Schematic load(MinecraftServer server, ItemStack stack) {
        String name = fileName(stack);
        if (!SchematicFiles.isFileName(name)) {
            return null;
        }
        File folder = SchematicFiles.uploads(server, stack.getTagCompound().getString("Owner"));
        return folder == null ? null : SchematicFiles.load(new File(folder, name));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(isWritten(stack) ? TextFormatting.GOLD + fileName(stack)
            : TextFormatting.RED + I18n.format("prompt.schematic.invalid"));
    }

    /** Where a structure's first corner goes, and which way round it is built. */
    public record Placement(BlockPos anchor, Rotation rotation, Mirror mirror) {

        /** Where one of the structure's blocks lands. */
        public BlockPos toWorld(BlockPos local) {
            return this.anchor.add(Template.transformedBlockPos(
                new PlacementSettings().setMirror(this.mirror).setRotation(this.rotation), local));
        }

        /** Where a point of the structure lands. */
        public Vec3d toWorld(Vec3d local) {
            return this.transform().applyWithoutOffset(local)
                .add(this.anchor.getX(), this.anchor.getY(), this.anchor.getZ());
        }

        /** Which way something of the structure's faces once placed. */
        public EnumFacing turn(EnumFacing facing) {
            return this.rotation.rotate(this.mirror.toRotation(facing).rotate(facing));
        }

        /** How the structure's block states and block entities are turned. */
        public StructureTransform transform() {
            return new StructureTransform(BlockPos.ORIGIN, EnumFacing.Axis.Y, this.rotation, this.mirror);
        }

        /** The space a structure of this size takes up. */
        public AxisAlignedBB box(BlockPos size) {
            return new AxisAlignedBB(this.anchor).union(new AxisAlignedBB(this.toWorld(size.add(-1, -1, -1))));
        }

        /** The same placement with the middle of its footprint where {@code target} is. */
        public Placement centredOn(BlockPos target, BlockPos size) {
            AxisAlignedBB box = this.box(size);
            return new Placement(this.anchor.add(target.getX() - (int) box.minX - (int) (box.maxX - box.minX) / 2,
                target.getY() - (int) box.minY,
                target.getZ() - (int) box.minZ - (int) (box.maxZ - box.minZ) / 2), this.rotation, this.mirror);
        }

        /** Turned or mirrored in place, keeping the footprint's middle where it was. */
        public Placement reshaped(Rotation rotation, Mirror mirror, BlockPos size) {
            AxisAlignedBB box = this.box(size);
            BlockPos middle = new BlockPos((int) box.minX + (int) (box.maxX - box.minX) / 2, (int) box.minY,
                (int) box.minZ + (int) (box.maxZ - box.minZ) / 2);
            return new Placement(this.anchor, rotation, mirror).centredOn(middle, size);
        }

        /** Mirrored across the world's X or Z axis. */
        public Placement flipped(EnumFacing.Axis across, BlockPos size) {
            boolean turned = this.rotation == Rotation.CLOCKWISE_90 || this.rotation == Rotation.COUNTERCLOCKWISE_90;
            Mirror wanted = (across == EnumFacing.Axis.X) != turned ? Mirror.FRONT_BACK : Mirror.LEFT_RIGHT;
            if (this.mirror == Mirror.NONE) {
                return this.reshaped(this.rotation, wanted, size);
            }
            // Mirroring both ways is half a turn.
            return this.reshaped(this.mirror == wanted ? this.rotation : this.rotation.add(Rotation.CLOCKWISE_180),
                Mirror.NONE, size);
        }
    }
}
