/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */


package zone.rong.prompt.content.logistics.packagerLink;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.items.ItemHandlerHelper;

/** The promises one network or one gauge is still waiting on, oldest first. */
public class RequestPromiseQueue {

    private final List<RequestPromise> promises = new ArrayList<>();

    private final Runnable onChanged;

    public RequestPromiseQueue(Runnable onChanged) {
        this.onChanged = onChanged;
    }

    public void add(RequestPromise promise) {
        this.promises.add(promise);
        this.onChanged.run();
    }

    /** An expiry of -1 keeps promises until they are met. */
    public int getTotalPromisedAndRemoveExpired(ItemStack stack, int expiryTime) {
        int promised = 0;
        for (Iterator<RequestPromise> iterator = this.promises.iterator(); iterator.hasNext();) {
            RequestPromise promise = iterator.next();
            if (!matches(promise, stack)) {
                continue;
            }
            if (expiryTime != -1 && promise.ticksExisted >= expiryTime) {
                iterator.remove();
                this.onChanged.run();
                continue;
            }
            promised += promise.promisedStack.count;
        }
        return promised;
    }

    public void forceClear(ItemStack stack) {
        if (this.promises.removeIf(promise -> matches(promise, stack))) {
            this.onChanged.run();
        }
    }

    public void itemEnteredSystem(ItemStack stack, int amount) {
        for (Iterator<RequestPromise> iterator = this.promises.iterator();
             iterator.hasNext() && amount > 0;) {
            RequestPromise promise = iterator.next();
            if (!matches(promise, stack)) {
                continue;
            }
            int met = Math.min(amount, promise.promisedStack.count);
            amount -= met;
            promise.promisedStack.count -= met;
            if (promise.promisedStack.count <= 0) {
                iterator.remove();
            }
            this.onChanged.run();
        }
    }

    public void tick() {
        this.promises.forEach(promise -> promise.ticksExisted++);
    }

    public boolean isEmpty() {
        return this.promises.isEmpty();
    }

    public NBTTagList write() {
        NBTTagList list = new NBTTagList();
        this.promises.forEach(promise -> list.appendTag(promise.write()));
        return list;
    }

    public void read(NBTTagList list) {
        this.promises.clear();
        for (int index = 0; index < list.tagCount(); index++) {
            this.promises.add(RequestPromise.read(list.getCompoundTagAt(index)));
        }
    }

    private static boolean matches(RequestPromise promise, ItemStack stack) {
        return ItemHandlerHelper.canItemStacksStack(promise.promisedStack.stack, stack);
    }
}
