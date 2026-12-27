/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.schematics;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import zone.rong.prompt.AllItems;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.item.ItemHelper;
import zone.rong.prompt.infrastructure.config.SchematicsConfig;

/** Holds the paper going in and the schematic coming out, and takes a file from whoever writes it. */
public class SchematicTableBlockEntity extends SmartBlockEntity {

    public final ItemStackHandler inventory = new ItemStackHandler(2) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && isPaper(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            SchematicTableBlockEntity.this.markDirty();
        }
    };

    private @Nullable ByteArrayOutputStream upload;
    private String uploadName = "";
    private String uploader = "";
    private int uploadSize;

    public static boolean isPaper(ItemStack stack) {
        Item item = stack.getItem();
        return item == AllItems.EMPTY_SCHEMATIC.get() || item == AllItems.SCHEMATIC_AND_QUILL.get()
            || item == AllItems.SCHEMATIC.get();
    }

    public boolean canWrite() {
        return !this.inventory.getStackInSlot(0).isEmpty() && this.inventory.getStackInSlot(1).isEmpty();
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    /** Takes the next piece of a file a player is uploading. Anything out of place drops the upload. */
    public void receive(EntityPlayer player, String name, int size, int offset, byte[] data) {
        if (offset == 0) {
            this.upload = !SchematicFiles.isFileName(name) || size <= 0
                || size > SchematicsConfig.MAX_TOTAL_SCHEMATIC_SIZE * 1024L || !this.canWrite()
                ? null : new ByteArrayOutputStream();
            this.uploadName = name;
            this.uploader = player.getName();
            this.uploadSize = size;
        }
        if (this.upload == null || !name.equals(this.uploadName) || !player.getName().equals(this.uploader)
            || offset != this.upload.size() || data.length > this.uploadSize - offset) {
            this.upload = null;
            return;
        }
        this.upload.writeBytes(data);
        if (this.upload.size() == this.uploadSize) {
            byte[] file = this.upload.toByteArray();
            this.upload = null;
            this.write(file);
        }
    }

    private void write(byte[] data) {
        File folder = SchematicFiles.uploads(this.world.getMinecraftServer(), this.uploader);
        if (folder == null || !this.canWrite()) {
            return;
        }
        File file = new File(folder, this.uploadName);
        try {
            Files.createDirectories(folder.toPath());
            File[] stored = folder.listFiles(File::isFile);
            if (!file.exists() && stored != null && stored.length >= SchematicsConfig.MAX_SCHEMATICS) {
                Files.delete(Arrays.stream(stored).min(Comparator.comparingLong(File::lastModified))
                    .orElseThrow().toPath());
            }
            Files.write(file.toPath(), data);
            Schematic schematic = SchematicFiles.load(file);
            if (schematic == null) {
                Files.delete(file.toPath());
                return;
            }
            this.inventory.extractItem(0, 1, false);
            this.inventory.setStackInSlot(1, SchematicItem.create(AllItems.SCHEMATIC.get(), this.uploadName,
                this.uploader, schematic.size()));
        } catch (IOException e) {
            Prompt.LOGGER.warn("Could not store the schematic {}", file, e);
        }
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        this.inventory.deserializeNBT(tag.getCompoundTag("Inventory"));
        super.read(tag, clientPacket);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setTag("Inventory", this.inventory.serializeNBT());
        return super.write(tag, clientPacket);
    }

    @Override
    public void destroy() {
        super.destroy();
        ItemHelper.dropContents(this.world, this.pos, this.inventory);
    }
}
