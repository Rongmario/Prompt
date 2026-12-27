/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.infrastructure.command;

import java.util.List;
import javax.annotation.Nullable;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;

/** A subcommand made of what it does and who may run it. */
final class Leaf extends CommandBase {

    @FunctionalInterface
    interface Body {
        void run(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException;
    }

    @FunctionalInterface
    interface Completions {
        List<String> complete(MinecraftServer server, String[] args, @Nullable BlockPos target);
    }

    private final String name;
    private final int level;
    private final String usage;
    private final int minimum;
    private final Body body;
    private Completions completions = (server, args, target) -> List.of();

    Leaf(String name, int level, String usage, int minimum, Body body) {
        this.name = name;
        this.level = level;
        this.usage = usage;
        this.minimum = minimum;
        this.body = body;
    }

    Leaf completing(Completions completions) {
        this.completions = completions;
        return this;
    }

    /** Completes the first {@code count} positions of the arguments with what the sender looks at. */
    Leaf completingPositions(int count) {
        return this.completing((server, args, target) -> args.length <= count * 3
            ? getTabCompletionCoordinate(args, (args.length - 1) / 3 * 3, target)
            : List.of());
    }

    Leaf completingPlayers() {
        return this.completing(
            (server, args, target) -> getListOfStringsMatchingLastWord(args, server.getOnlinePlayerNames()));
    }

    @Override
    public String getName() {
        return this.name;
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return this.usage;
    }

    @Override
    public int getRequiredPermissionLevel() {
        return this.level;
    }

    @Override
    public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
        // Vanilla refuses even level 0 to a player who is not an operator.
        return this.level == 0 || super.checkPermission(server, sender);
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length < this.minimum) {
            throw new WrongUsageException(this.usage);
        }
        this.body.run(server, sender, args);
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args,
                                          @Nullable BlockPos target) {
        return this.completions.complete(server, args, target);
    }
}
