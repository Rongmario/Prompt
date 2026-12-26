/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.factoryBoard;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import zone.rong.prompt.content.logistics.packagerLink.GlobalLogisticsManager;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.network.BlockEntityConfigurationPacket;

/** Wires {@code other} into the panel {@code panel}, or moves that panel to {@code other}. */
public class FactoryPanelConnectionPacket
    extends BlockEntityConfigurationPacket<FactoryPanelBlockEntity> {

    private FactoryPanelPosition panel;

    private FactoryPanelPosition other;

    private boolean relocate;

    public FactoryPanelConnectionPacket() {
        super(FactoryPanelBlockEntity.class);
    }

    public FactoryPanelConnectionPacket(FactoryPanelPosition panel, FactoryPanelPosition other,
                                        boolean relocate) {
        super(FactoryPanelBlockEntity.class, panel.pos());
        this.panel = panel;
        this.other = other;
        this.relocate = relocate;
    }

    @Override
    protected void writeSettings(PacketBuffer buffer) {
        this.panel.write(buffer);
        this.other.write(buffer);
        buffer.writeBoolean(this.relocate);
    }

    @Override
    protected void readSettings(PacketBuffer buffer) {
        this.panel = FactoryPanelPosition.read(buffer);
        this.other = FactoryPanelPosition.read(buffer);
        this.relocate = buffer.readBoolean();
    }

    @Override
    protected void applySettings(EntityPlayer player, FactoryPanelBlockEntity gauge) {
        FactoryPanelBehaviour behaviour = gauge.getPanel(this.panel.slot());
        if (!behaviour.active
            || !GlobalLogisticsManager.mayInteract(behaviour.network, player)) {
            return;
        }
        if (!this.relocate) {
            behaviour.addConnection(this.other);
        } else if (player.getDistanceSqToCenter(this.other.pos()) <= 100
            && player.world.isBlockModifiable(player, this.other.pos())
            && behaviour.moveTo(this.other)) {
            PromptLang.translate("factory_panel.relocated").sendStatus(player);
        }
    }
}
