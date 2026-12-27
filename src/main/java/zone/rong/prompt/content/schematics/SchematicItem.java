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
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jetbrains.annotations.Nullable;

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
    public record Placement(BlockPos anchor, Rotation rotation, Mirror mirror) {}
}
