/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.factoryBoard;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.MathHelper;
import zone.rong.prompt.content.logistics.packagerLink.GlobalLogisticsManager;
import zone.rong.prompt.infrastructure.network.BlockEntityConfigurationPacket;

/** What the gauge screen changed, or one of its buttons. */
public class FactoryPanelConfigurationPacket
    extends BlockEntityConfigurationPacket<FactoryPanelBlockEntity> {

    private static final int INPUTS = 9;

    private FactoryPanelPosition panel;

    private String address;

    private Map<FactoryPanelPosition, Integer> amounts;

    private List<ItemStack> arrangement;

    private int output;

    private int expiry;

    private FactoryPanelPosition removed;

    private boolean clearPromises;

    private boolean reset;

    private boolean dropLinks;

    public FactoryPanelConfigurationPacket() {
        super(FactoryPanelBlockEntity.class);
    }

    public FactoryPanelConfigurationPacket(FactoryPanelPosition panel, String address,
                                           Map<FactoryPanelPosition, Integer> amounts,
                                           List<ItemStack> arrangement, int output, int expiry,
                                           @Nullable FactoryPanelPosition removed,
                                           boolean clearPromises, boolean reset,
                                           boolean dropLinks) {
        super(FactoryPanelBlockEntity.class, panel.pos());
        this.panel = panel;
        this.address = address;
        this.amounts = amounts;
        this.arrangement = arrangement;
        this.output = output;
        this.expiry = expiry;
        this.removed = removed;
        this.clearPromises = clearPromises;
        this.reset = reset;
        this.dropLinks = dropLinks;
    }

    @Override
    protected void writeSettings(PacketBuffer buffer) {
        this.panel.write(buffer);
        buffer.writeString(this.address);
        buffer.writeByte(this.amounts.size());
        this.amounts.forEach((from, amount) -> {
            from.write(buffer);
            buffer.writeVarInt(amount);
        });
        buffer.writeByte(this.arrangement.size());
        this.arrangement.forEach(buffer::writeItemStack);
        buffer.writeVarInt(this.output);
        buffer.writeByte(this.expiry);
        buffer.writeBoolean(this.removed != null);
        if (this.removed != null) {
            this.removed.write(buffer);
        }
        buffer.writeBoolean(this.clearPromises);
        buffer.writeBoolean(this.reset);
        buffer.writeBoolean(this.dropLinks);
    }

    @Override
    protected void readSettings(PacketBuffer buffer) {
        this.panel = FactoryPanelPosition.read(buffer);
        this.address = buffer.readString(64);
        this.amounts = new LinkedHashMap<>();
        for (int left = Math.min(INPUTS, buffer.readByte()); left > 0; left--) {
            this.amounts.put(FactoryPanelPosition.read(buffer), buffer.readVarInt());
        }
        this.arrangement = new ArrayList<>();
        for (int left = Math.min(INPUTS, buffer.readByte()); left > 0; left--) {
            try {
                this.arrangement.add(buffer.readItemStack());
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        this.output = buffer.readVarInt();
        this.expiry = buffer.readByte();
        this.removed = buffer.readBoolean() ? FactoryPanelPosition.read(buffer) : null;
        this.clearPromises = buffer.readBoolean();
        this.reset = buffer.readBoolean();
        this.dropLinks = buffer.readBoolean();
    }

    @Override
    protected void applySettings(EntityPlayer player, FactoryPanelBlockEntity gauge) {
        FactoryPanelBehaviour behaviour = gauge.getPanel(this.panel.slot());
        if (!behaviour.active
            || !GlobalLogisticsManager.mayInteract(behaviour.network, player)) {
            return;
        }
        if (this.reset) {
            behaviour.disconnectAll();
            behaviour.clear();
            return;
        }
        behaviour.recipeAddress = this.address;
        behaviour.recipeOutput = MathHelper.clamp(this.output, 1, 64);
        behaviour.promiseClearingInterval = MathHelper.clamp(this.expiry, -1, 30);
        behaviour.craftingArrangement = this.arrangement;
        this.amounts.forEach((from, amount) -> {
            FactoryPanelConnection connection = behaviour.targetedBy.get(from);
            if (connection != null) {
                connection.amount = MathHelper.clamp(amount, 0, 64);
            }
        });
        if (this.removed != null) {
            behaviour.removeConnection(this.removed);
        }
        if (this.dropLinks) {
            behaviour.disconnectLinks();
        }
        behaviour.forceClearPromises |= this.clearPromises;
    }
}
