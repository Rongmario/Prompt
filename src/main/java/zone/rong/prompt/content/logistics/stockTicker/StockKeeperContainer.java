/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.stockTicker;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;

/** The open stock keeper. It holds no slots, and closes when the keeper or the ticker goes. */
public class StockKeeperContainer extends Container {

    public final StockTickerBlockEntity ticker;

    public StockKeeperContainer(StockTickerBlockEntity ticker) {
        this.ticker = ticker;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return !this.ticker.isInvalid() && player.getDistanceSqToCenter(this.ticker.getPos()) <= 144
            && this.ticker.isKeeperPresent();
    }
}
