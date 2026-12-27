/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.schematics.cannon;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import org.jetbrains.annotations.Nullable;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** A button press on the schematicannon's screen. */
public class ConfigureSchematicannonPacket extends PromptPacket {

    /** The first four are the replace modes, in the block entity's order. */
    public enum Option {
        DONT_REPLACE, REPLACE_SOLID, REPLACE_ANY, REPLACE_EMPTY, SKIP_MISSING, SKIP_BLOCK_ENTITIES, PLAY, PAUSE, STOP
    }

    private Option option = Option.PLAY;
    private boolean set;

    public ConfigureSchematicannonPacket() {}

    public ConfigureSchematicannonPacket(Option option, boolean set) {
        this.option = option;
        this.set = set;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeEnumValue(this.option);
        buffer.writeBoolean(this.set);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.option = buffer.readEnumValue(Option.class);
        this.set = buffer.readBoolean();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender == null || !(sender.openContainer instanceof SchematicannonContainer container)
            || !container.canInteractWith(sender)) {
            return;
        }
        SchematicannonBlockEntity cannon = container.cannon;
        switch (this.option) {
            case DONT_REPLACE, REPLACE_SOLID, REPLACE_ANY, REPLACE_EMPTY -> cannon.replaceMode = this.option.ordinal();
            case SKIP_MISSING -> cannon.skipMissing = this.set;
            case SKIP_BLOCK_ENTITIES -> cannon.replaceBlockEntities = this.set;
            case PLAY -> cannon.start();
            case PAUSE -> cannon.pause();
            case STOP -> cannon.stop();
        }
        cannon.settingsChanged();
    }
}
