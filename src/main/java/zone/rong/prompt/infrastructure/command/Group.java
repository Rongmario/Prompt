/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.infrastructure.command;

import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.server.command.CommandTreeBase;

/** A subcommand with subcommands of its own. */
final class Group extends CommandTreeBase {

    private final String name;
    private final int level;

    Group(String name, int level, ICommand... commands) {
        this.name = name;
        this.level = level;
        for (ICommand command : commands) {
            this.addSubcommand(command);
        }
    }

    @Override
    public String getName() {
        return this.name;
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/create " + this.name + " <subcommand>";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return this.level;
    }

    @Override
    public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
        return this.level == 0 || super.checkPermission(server, sender);
    }
}
