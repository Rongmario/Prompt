/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink;

import java.io.IOException;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.infrastructure.network.BlockEntityConfigurationPacket;

/** The source, its settings and the line as the link's screen left them. */
public class DisplayLinkConfigurationPacket
    extends BlockEntityConfigurationPacket<DisplayLinkBlockEntity> {

    private String source;

    private NBTTagCompound settings;

    private int line;

    public DisplayLinkConfigurationPacket() {
        super(DisplayLinkBlockEntity.class);
    }

    public DisplayLinkConfigurationPacket(BlockPos pos, String source, NBTTagCompound settings,
                                          int line) {
        super(DisplayLinkBlockEntity.class, pos);
        this.source = source;
        this.settings = settings;
        this.line = line;
    }

    @Override
    protected void writeSettings(PacketBuffer buffer) {
        buffer.writeString(this.source);
        buffer.writeCompoundTag(this.settings);
        buffer.writeInt(this.line);
    }

    @Override
    protected void readSettings(PacketBuffer buffer) {
        this.source = buffer.readString(64);
        try {
            this.settings = buffer.readCompoundTag();
        } catch (IOException e) {
            throw new IllegalArgumentException(e);
        }
        this.line = buffer.readInt();
    }

    @Override
    protected void applySettings(EntityPlayer player, DisplayLinkBlockEntity link) {
        // Only the screen's own settings are taken, never what a source has counted.
        NBTTagCompound accepted = new NBTTagCompound();
        for (String key : new String[] { "Label", "Filter", "Objective" }) {
            if (this.settings.hasKey(key)) {
                String value = this.settings.getString(key);
                accepted.setString(key, value.substring(0, Math.min(value.length(), 64)));
            }
        }
        for (String key : new String[] { "Mode", "Format", "Cycle", "Directional", "Interval" }) {
            if (this.settings.hasKey(key)) {
                accepted.setInteger(key, this.settings.getInteger(key));
            }
        }
        link.configure(this.source, accepted, this.line);
    }
}
