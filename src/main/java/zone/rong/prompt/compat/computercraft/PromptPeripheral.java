/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.computercraft;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import zone.rong.prompt.content.logistics.packager.PackagerBlockEntity;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;

/** A block as a computer sees it. */
final class PromptPeripheral extends LuaMethods implements IPeripheral {

    private final String type;
    final SmartBlockEntity blockEntity;

    /** Run on the server when the first computer attaches and when the last one leaves. */
    Runnable firstAttach = () -> {};
    Runnable lastDetach = () -> {};

    PromptPeripheral(String type, SmartBlockEntity blockEntity) {
        this.type = type;
        this.blockEntity = blockEntity;
    }

    @Override
    public String getType() {
        return this.type;
    }

    @Override
    public Object[] callMethod(IComputerAccess computer, ILuaContext context, int method,
                               Object[] arguments) throws LuaException, InterruptedException {
        return this.callMethod(context, method, arguments);
    }

    @Override
    public void attach(IComputerAccess computer) {
        boolean first = !this.blockEntity.computer.isAttached();
        this.blockEntity.computer.add(computer, (event, arguments) -> {
            Object[] sent = new Object[arguments.length + 1];
            sent[0] = computer.getAttachmentName();
            for (int i = 0; i < arguments.length; i++) {
                sent[i + 1] = arguments[i] instanceof ItemStack box
                    ? new PackageLuaObject(
                        this.blockEntity instanceof PackagerBlockEntity packager ? packager : null, box)
                    : arguments[i];
            }
            computer.queueEvent(event, sent);
        });
        this.onServer(first ? this.firstAttach : () -> {});
    }

    @Override
    public void detach(IComputerAccess computer) {
        this.blockEntity.computer.remove(computer);
        this.onServer(this.blockEntity.computer.isAttached() ? () -> {} : this.lastDetach);
    }

    private void onServer(Runnable change) {
        MinecraftServer server = this.blockEntity.getWorld().getMinecraftServer();
        if (server == null) {
            return;
        }
        server.addScheduledTask(() -> {
            if (!this.blockEntity.isInvalid()) {
                change.run();
                this.blockEntity.notifyUpdate();
            }
        });
    }

    @Override
    public boolean equals(IPeripheral other) {
        return other instanceof PromptPeripheral peripheral && peripheral.blockEntity == this.blockEntity;
    }
}
