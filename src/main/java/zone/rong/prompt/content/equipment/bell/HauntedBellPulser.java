/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.bell;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/** Short pulses around whoever holds a haunted bell. */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public final class HauntedBellPulser {

    public static final int DISTANCE = 3;

    private static final int RECHARGE_TICKS = 8;

    private static final int WARMUP_TICKS = 10;

    /** How long each holder has had the bell out. */
    private static final Map<EntityPlayer, Integer> HELD = new WeakHashMap<>();

    private HauntedBellPulser() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        EntityPlayer player = event.player;
        if (event.phase != TickEvent.Phase.END || player.world.isRemote) {
            return;
        }
        Item bell = Item.getItemFromBlock(AllBlocks.HAUNTED_BELL.get());
        if (player.isSpectator() || player.getHeldItemMainhand().getItem() != bell
            && player.getHeldItemOffhand().getItem() != bell) {
            HELD.remove(player);
            return;
        }
        int held = HELD.merge(player, 1, Integer::sum);
        if (held == WARMUP_TICKS || held > WARMUP_TICKS
            && player.world.getTotalWorldTime() % RECHARGE_TICKS == 0) {
            pulse(player.world, player.getPosition(), DISTANCE);
        }
    }

    public static void pulse(World world, BlockPos pos, int distance) {
        PromptNetwork.sendToClientsTracking(world, pos, new SoulPulseEffectPacket(pos, distance));
    }
}
