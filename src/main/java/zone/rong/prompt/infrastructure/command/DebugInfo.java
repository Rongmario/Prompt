/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.infrastructure.command;

import java.util.stream.Collectors;

import net.minecraftforge.common.ForgeVersion;
import net.minecraftforge.fml.common.Loader;
import zone.rong.prompt.Prompt;

/** What a bug report needs to know about one side of the game. */
public final class DebugInfo {

    private DebugInfo() {}

    public static String collect(String side) {
        Runtime runtime = Runtime.getRuntime();
        return side + "\n"
            + "  Prompt: " + Loader.instance().getIndexedModList().get(Prompt.ID).getVersion() + "\n"
            + "  Minecraft: " + Loader.MC_VERSION + ", Forge " + ForgeVersion.getVersion() + "\n"
            + "  Java: " + System.getProperty("java.version") + "\n"
            + "  System: " + System.getProperty("os.name") + " " + System.getProperty("os.arch") + "\n"
            + "  Memory: " + (runtime.totalMemory() - runtime.freeMemory() >> 20) + " of "
            + (runtime.maxMemory() >> 20) + " MB\n"
            + "  Mods: " + Loader.instance().getActiveModList().stream()
            .map(mod -> mod.getModId() + " " + mod.getVersion())
            .collect(Collectors.joining(", ")) + "\n";
    }
}
