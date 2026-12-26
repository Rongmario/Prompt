/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.stockTicker;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.logistics.packagerLink.GlobalLogisticsManager;
import zone.rong.prompt.content.logistics.packagerLink.LogisticsNetwork;

/** The open stock keeper. It holds no slots, and closes when the keeper or the ticker goes. */
public class StockKeeperContainer extends Container {

    private static final int LOCKABLE = 1;

    private static final int LOCKED = 2;

    public final StockTickerBlockEntity ticker;

    /** Client side: whether this player owns the network, and whether it is closed. */
    public boolean lockable;

    public boolean locked;

    /** Client side, the screen showing this, for the recipe viewer to hand recipes to. */
    public Object screen;

    private final EntityPlayer player;

    private int sent;

    public StockKeeperContainer(EntityPlayer player, StockTickerBlockEntity ticker) {
        this.player = player;
        this.ticker = ticker;
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        LogisticsNetwork network = GlobalLogisticsManager.get(this.ticker.behaviour.freqId);
        int flags = 0;
        if (network != null && network.owner != null
            && network.owner.equals(this.player.getUniqueID())) {
            flags = network.locked ? LOCKABLE | LOCKED : LOCKABLE;
        }
        if (flags != this.sent) {
            this.sent = flags;
            for (IContainerListener listener : this.listeners) {
                listener.sendWindowProperty(this, 0, flags);
            }
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void updateProgressBar(int id, int flags) {
        this.lockable = (flags & LOCKABLE) != 0;
        this.locked = (flags & LOCKED) != 0;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return !this.ticker.isInvalid() && player.getDistanceSqToCenter(this.ticker.getPos()) <= 144
            && this.ticker.isKeeperPresent();
    }
}
