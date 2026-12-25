/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.packager;

import net.minecraft.item.ItemStack;

/**
 * One item and amount a packager has been asked to pack, addressed to wherever it is going.
 */
public class PackagingRequest {

    public final ItemStack item;

    public final String address;

    private int count;

    public PackagingRequest(ItemStack item, int count, String address) {
        this.item = item;
        this.count = count;
        this.address = address;
    }

    public int getCount() {
        return this.count;
    }

    public void subtract(int amount) {
        this.count -= amount;
    }

    public boolean isEmpty() {
        return this.count <= 0;
    }
}
