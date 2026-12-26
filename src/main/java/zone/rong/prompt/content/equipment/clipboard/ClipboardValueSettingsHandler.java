/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.clipboard;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.utility.PromptLang;

/**
 * Using a clipboard on a block copies its settings, and punching another with it puts them there.
 * On a clipboard already placed, either click takes over the lines the held one is missing.
 */
public final class ClipboardValueSettingsHandler {

    /** The item tag holding what was copied. */
    public static final String COPIED = "CopiedValues";

    /** How many lines a page takes when lines are merged in. */
    private static final int PAGE_LINES = 12;

    private ClipboardValueSettingsHandler() {}

    // Ahead of the value boxes, which would otherwise take the clipboard as a filter.
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void rightClickToCopy(PlayerInteractEvent.RightClickBlock event) {
        if (interact(event, false)) {
            event.setCanceled(true);
            event.setCancellationResult(EnumActionResult.SUCCESS);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void leftClickToPaste(PlayerInteractEvent.LeftClickBlock event) {
        if (interact(event, true)) {
            event.setCanceled(true);
        }
    }

    public static boolean isClipboard(ItemStack stack) {
        return stack.getItem() == Item.getItemFromBlock(AllBlocks.CLIPBOARD.get());
    }

    /** The settings a block offers, from its behaviours and itself. */
    public static List<ClipboardCloneable> cloneables(TileEntity blockEntity) {
        List<ClipboardCloneable> found = new ArrayList<>();
        if (blockEntity instanceof SmartBlockEntity smart) {
            smart.forEachBehaviour(behaviour -> {
                if (behaviour instanceof ClipboardCloneable cloneable) {
                    found.add(cloneable);
                }
            });
            if (smart instanceof ClipboardCloneable cloneable) {
                found.add(cloneable);
            }
        }
        return found;
    }

    /** @return whether the click was the clipboard's */
    private static boolean interact(PlayerInteractEvent event, boolean paste) {
        ItemStack held = event.getItemStack();
        EntityPlayer player = event.getEntityPlayer();
        if (!isClipboard(held) || player.isSneaking() || player.isSpectator()) {
            return false;
        }
        World world = event.getWorld();
        BlockPos pos = event.getPos();
        TileEntity blockEntity = world.getTileEntity(pos);
        if (blockEntity instanceof ClipboardBlockEntity board) {
            if (!world.isRemote) {
                merge(held, board.getData());
                status(player, world, pos, "clipboard.copied_from_clipboard");
            }
            return true;
        }

        NBTTagCompound tag = held.hasTagCompound() ? held.getTagCompound() : new NBTTagCompound();
        if (paste && !tag.hasKey(COPIED)) {
            return false;
        }
        List<ClipboardCloneable> cloneables = cloneables(blockEntity);
        if (cloneables.isEmpty()) {
            return false;
        }
        if (world.isRemote) {
            return true;
        }

        EnumFacing side = event.getFace();
        NBTTagCompound values = paste ? tag.getCompoundTag(COPIED) : new NBTTagCompound();
        boolean any = false;
        for (ClipboardCloneable cloneable : cloneables) {
            String key = cloneable.getClipboardKey();
            if (paste) {
                any |= values.hasKey(key)
                    && cloneable.readFromClipboard(values.getCompoundTag(key), player, side, false);
            } else {
                NBTTagCompound written = new NBTTagCompound();
                if (cloneable.writeToClipboard(written, side)) {
                    values.setTag(key, written);
                    any = true;
                }
            }
        }
        if (any) {
            status(player, world, pos, paste ? "clipboard.pasted_to" : "clipboard.copied_from");
            if (!paste) {
                tag.setTag(COPIED, values);
                held.setTagCompound(tag);
            }
        }
        return true;
    }

    private static void status(EntityPlayer player, World world, BlockPos pos, String key) {
        Block block = world.getBlockState(pos).getBlock();
        PromptLang.translate(key, new TextComponentTranslation(block.getTranslationKey() + ".name"))
            .sendStatus(player);
    }

    /** Adds the lines of a placed clipboard that the held one has nowhere. */
    private static void merge(ItemStack held, NBTTagCompound source) {
        List<List<ClipboardEntry>> pages = ClipboardEntry.readPages(held);
        List<ClipboardEntry> missing = new ArrayList<>();
        for (List<ClipboardEntry> page : ClipboardEntry.readPages(source)) {
            for (ClipboardEntry entry : page) {
                if (pages.stream().flatMap(List::stream)
                    .noneMatch(existing -> existing.text.equals(entry.text))) {
                    missing.add(entry);
                }
            }
        }
        for (ClipboardEntry entry : missing) {
            List<ClipboardEntry> page = pages.stream()
                .filter(open -> open.size() < PAGE_LINES)
                .findFirst()
                .orElse(null);
            if (page == null) {
                pages.add(page = new ArrayList<>());
            }
            page.add(entry);
        }
        if (!missing.isEmpty()) {
            NBTTagCompound tag =
                held.hasTagCompound() ? held.getTagCompound() : new NBTTagCompound();
            ClipboardEntry.writePages(tag, pages);
            held.setTagCompound(tag);
        }
    }
}
