/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.schematics;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.config.SchematicsConfig;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** Turns the held schematic and quill straight into a schematic of a box of the world. */
public class SchematicInstantPacket extends PromptPacket {

    private String name = "";
    private BlockPos origin = BlockPos.ORIGIN;
    private BlockPos size = BlockPos.ORIGIN;

    public SchematicInstantPacket() {}

    public SchematicInstantPacket(String name, BlockPos origin, BlockPos size) {
        this.name = name;
        this.origin = origin;
        this.size = size;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeString(this.name);
        buffer.writeBlockPos(this.origin);
        buffer.writeBlockPos(this.size);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.name = buffer.readString(SchematicFiles.MAX_NAME);
        this.origin = buffer.readBlockPos();
        this.size = buffer.readBlockPos();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender == null || sender.getHeldItemMainhand().getItem() != AllItems.SCHEMATIC_AND_QUILL.get()
            || !SchematicFiles.isFileName(this.name) || this.size.getX() < 1 || this.size.getY() < 1
            || this.size.getZ() < 1
            || !sender.world.isAreaLoaded(this.origin, this.origin.add(this.size).add(-1, -1, -1))) {
            return;
        }
        File folder = SchematicFiles.uploads(sender.world.getMinecraftServer(), sender.getName());
        if (folder == null) {
            return;
        }
        File file = new File(folder, this.name);
        try {
            Files.createDirectories(folder.toPath());
            SchematicFiles.makeRoom(file);
            if (!SchematicExport.write(file, sender.world, this.origin, this.size)) {
                return;
            }
            if (file.length() > SchematicsConfig.MAX_TOTAL_SCHEMATIC_SIZE * 1024L) {
                Files.delete(file.toPath());
                PromptLang.translate("schematics.uploadTooLarge").sendChat(sender);
                return;
            }
            sender.setHeldItem(EnumHand.MAIN_HAND,
                SchematicItem.create(AllItems.SCHEMATIC.get(), this.name, sender.getName(), this.size));
        } catch (IOException e) {
            Prompt.LOGGER.warn("Could not store the schematic {}", file, e);
        }
    }
}
