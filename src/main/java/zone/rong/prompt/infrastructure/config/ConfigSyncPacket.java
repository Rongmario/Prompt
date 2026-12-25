/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.infrastructure.config;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** The server's settings, as a joining client has to play by them. */
public class ConfigSyncPacket extends PromptPacket {

    private final Configuration values;

    public ConfigSyncPacket() {
        this(new Configuration());
    }

    public ConfigSyncPacket(Configuration values) {
        this.values = values;
    }

    @Override
    public void write(PacketBuffer buffer) {
        for (String category : this.values.getCategoryNames()) {
            for (Property property : this.values.getCategory(category).values()) {
                buffer.writeString(category).writeString(property.getName())
                    .writeString(property.getString());
            }
        }
    }

    @Override
    public void read(PacketBuffer buffer) {
        while (buffer.isReadable()) {
            String category = buffer.readString(Short.MAX_VALUE);
            String name = buffer.readString(Short.MAX_VALUE);
            this.values.getCategory(category).put(name,
                new Property(name, buffer.readString(Short.MAX_VALUE), Property.Type.STRING));
        }
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        AllConfigs.applyServer(this.values);
    }
}
