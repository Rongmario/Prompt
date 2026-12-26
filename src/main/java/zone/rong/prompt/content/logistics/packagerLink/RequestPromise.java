/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */


package zone.rong.prompt.content.logistics.packagerLink;

import net.minecraft.nbt.NBTTagCompound;
import zone.rong.prompt.content.logistics.BigItemStack;

/** Items that were ordered and have not arrived yet. */
public class RequestPromise {

    public final BigItemStack promisedStack;

    public int ticksExisted;

    public RequestPromise(BigItemStack promisedStack) {
        this.promisedStack = promisedStack;
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = this.promisedStack.write();
        tag.setInteger("Age", this.ticksExisted);
        return tag;
    }

    public static RequestPromise read(NBTTagCompound tag) {
        RequestPromise promise = new RequestPromise(BigItemStack.read(tag));
        promise.ticksExisted = tag.getInteger("Age");
        return promise;
    }
}
