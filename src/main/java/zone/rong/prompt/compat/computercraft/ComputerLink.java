/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.computercraft;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

import net.minecraft.nbt.NBTTagCompound;

/** The computers attached to a block, of which there are none without ComputerCraft. */
public final class ComputerLink {

    private final Map<Object, BiConsumer<String, Object[]>> computers = new ConcurrentHashMap<>();

    /** What the server last told a client. */
    private boolean toldAttached;

    public void add(Object computer, BiConsumer<String, Object[]> events) {
        this.computers.put(computer, events);
    }

    public void remove(Object computer) {
        this.computers.remove(computer);
    }

    public boolean isAttached() {
        return this.toldAttached || !this.computers.isEmpty();
    }

    /** Queues an event on every attached computer. */
    public void queue(String event, Object... arguments) {
        this.computers.values().forEach(computer -> computer.accept(event, arguments));
    }

    public void write(NBTTagCompound tag) {
        if (!this.computers.isEmpty()) {
            tag.setBoolean("Computer", true);
        }
    }

    public void read(NBTTagCompound tag) {
        this.toldAttached = tag.getBoolean("Computer");
    }
}
