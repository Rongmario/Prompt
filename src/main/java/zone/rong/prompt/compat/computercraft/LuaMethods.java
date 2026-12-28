/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.computercraft;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import javax.annotation.Nullable;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.ILuaObject;
import dan200.computercraft.api.lua.LuaException;

/**
 * A table of functions for Lua. ComputerCraft calls them on the computer's own thread, so
 * anything that changes the world or walks a changing list goes through {@link #act}.
 */
class LuaMethods implements ILuaObject {

    private final List<String> names = new ArrayList<>();
    private final List<Call> calls = new ArrayList<>();
    private final BitSet onServer = new BitSet();

    /** A function that only reads a value, and answers at once. */
    final void read(String name, Call call) {
        this.names.add(name);
        this.calls.add(call);
    }

    /** A function run on the server thread. */
    final void act(String name, Call call) {
        this.onServer.set(this.names.size());
        this.read(name, call);
    }

    @Override
    public final String[] getMethodNames() {
        return this.names.toArray(String[]::new);
    }

    @Override
    public final Object[] callMethod(ILuaContext context, int method, Object[] arguments)
        throws LuaException, InterruptedException {
        Call call = this.calls.get(method);
        return this.onServer.get(method)
            ? context.executeMainThreadTask(() -> call.call(arguments)) : call.call(arguments);
    }

    /** One return value, as Lua takes them. */
    static Object[] of(Object... values) {
        return values;
    }

    @FunctionalInterface
    interface Call {
        @Nullable Object[] call(Object[] arguments) throws LuaException;
    }
}
