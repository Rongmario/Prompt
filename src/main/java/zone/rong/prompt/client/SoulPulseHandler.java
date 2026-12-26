/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.equipment.bell.SoulPulseEffect;

/** Traces the pulses of haunted bells and marks what they find. */
@Mod.EventBusSubscriber(modid = Prompt.ID, value = Side.CLIENT)
@SideOnly(Side.CLIENT)
public final class SoulPulseHandler {

    private static final List<SoulPulseEffect> PULSES = new ArrayList<>();

    /** Spots already marked by a live pulse, so pulses do not pile up on one. */
    private static final Set<BlockPos> OCCUPIED = new HashSet<>();

    private static World lastWorld;

    private SoulPulseHandler() {}

    public static void add(SoulPulseEffect pulse) {
        PULSES.add(pulse);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft client = Minecraft.getMinecraft();
        if (event.phase != TickEvent.Phase.END || client.isGamePaused()) {
            return;
        }
        if (client.world != lastWorld) {
            lastWorld = client.world;
            PULSES.clear();
            OCCUPIED.clear();
        }
        if (client.world == null) {
            return;
        }
        for (SoulPulseEffect pulse : PULSES) {
            List<BlockPos> spawns = pulse.tick(client.world);
            if (spawns == null) {
                continue;
            }
            for (BlockPos at : spawns) {
                if (OCCUPIED.add(at)) {
                    mark(client.effectRenderer, client.world, at);
                    pulse.added.add(at);
                }
            }
        }
        PULSES.removeIf(pulse -> {
            if (pulse.finished()) {
                pulse.added.forEach(OCCUPIED::remove);
            }
            return pulse.finished();
        });
    }

    private static void mark(ParticleManager particles, World world, BlockPos at) {
        if (!SoulPulseEffect.isDark(world, at)) {
            return;
        }
        double x = at.getX() + 0.5;
        double z = at.getZ() + 0.5;
        particles.addEffect(new SoulParticle(world, x, at.getY(), z, SoulParticle.Kind.SOUL));
        particles.addEffect(new SoulParticle(world, x, at.getY() + 0.01, z, SoulParticle.Kind.BASE));
    }
}
