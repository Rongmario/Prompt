/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */


package zone.rong.prompt.content.logistics.packager;

import javax.annotation.Nullable;
import net.minecraft.item.ItemStack;
import org.apache.commons.lang3.mutable.MutableBoolean;
import org.apache.commons.lang3.mutable.MutableInt;
import zone.rong.prompt.content.logistics.stockTicker.PackageOrderWithCrafts;

/**
 * One item and amount a packager has been asked to pack. The rest places the box within its order,
 * so a repackager can tell when the whole order has arrived.
 *
 * @param finalLink shared with the other requests of the link, and set once the order knows no
 *                  later link follows
 * @param packageCounter how many boxes this link has made for the order so far
 */
public record PackagingRequest(ItemStack item, MutableInt count, String address, int linkIndex,
                               MutableBoolean finalLink, MutableInt packageCounter, int orderId,
                               @Nullable PackageOrderWithCrafts context) {

    public int getCount() {
        return this.count.intValue();
    }

    public void subtract(int amount) {
        this.count.subtract(amount);
    }

    public boolean isEmpty() {
        return this.getCount() <= 0;
    }
}
