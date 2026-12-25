/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

import zone.rong.prompt.AllItems;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.kinetics.mechanicalArm.ArmBlockEntity;
import zone.rong.prompt.content.kinetics.mechanicalArm.ArmInteractionPoint;
import zone.rong.prompt.content.kinetics.mechanicalArm.ArmItem;
import zone.rong.prompt.content.kinetics.mechanicalArm.ArmPlacementPacket;
import zone.rong.prompt.foundation.outliner.Outliner;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/** Marks an arm's inputs and outputs while its item is in hand. */
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = Prompt.ID)
public final class ArmPointHandler {

    private static final int DEPOSIT = 0xDDC166;
    private static final int TAKE = 0x7FCDE0;

    /** Whether each picked block is an output, in the order picked. */
    private static final Map<BlockPos, Boolean> SELECTION = new LinkedHashMap<>();
    private static ItemStack item;

    private ArmPointHandler() {}

    @SubscribeEvent
    public static void onSelect(PlayerInteractEvent.RightClickBlock event) {
        EntityPlayer player = event.getEntityPlayer();
        World world = event.getWorld();
        BlockPos pos = event.getPos();
        if (!world.isRemote || player.isSpectator()
            || !(player.getHeldItemMainhand().getItem() instanceof ArmItem)
            || !ArmItem.isTarget(world, pos)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(EnumActionResult.SUCCESS);
        if (event.getHand() != EnumHand.MAIN_HAND) {
            return;
        }
        item = player.getHeldItemMainhand();
        boolean deposit = new ArmInteractionPoint(pos).isDepositOnly(world)
            || Boolean.FALSE.equals(SELECTION.get(pos));
        SELECTION.put(pos, deposit);
        IBlockState state = world.getBlockState(pos);
        PromptLang.builder()
            .translate("mechanical_arm." + (deposit ? "deposit_to" : "extract_from"),
                state.getBlock().getLocalizedName())
            .style(deposit ? TextFormatting.GOLD : TextFormatting.AQUA)
            .sendStatus(player);
    }

    @SubscribeEvent
    public static void onDeselect(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getWorld().isRemote
            && event.getEntityPlayer().getHeldItemMainhand().getItem() instanceof ArmItem
            && SELECTION.remove(event.getPos()) != null) {
            event.setCanceled(true);
        }
    }

    /** The server placed an arm for this player. */
    public static void flushSettings(BlockPos arm) {
        EntityPlayer player = Minecraft.getMinecraft().player;
        int picked = SELECTION.size();
        SELECTION.keySet().removeIf(pos -> !ArmBlockEntity.inRange(arm, pos));
        List<BlockPos> targets = new ArrayList<>(SELECTION.keySet());
        List<Boolean> deposits = new ArrayList<>(SELECTION.values());
        if (picked > targets.size()) {
            PromptLang.translate("mechanical_arm.points_outside_range", picked - targets.size())
                .style(TextFormatting.RED)
                .sendStatus(player);
        } else if (!targets.isEmpty()) {
            long outputs = deposits.stream().filter(Boolean::booleanValue).count();
            PromptLang.translate("mechanical_arm.summary", targets.size() - outputs, outputs)
                .sendStatus(player);
        }
        PromptNetwork.sendToServer(new ArmPlacementPacket(arm, targets, deposits));
        SELECTION.clear();
        item = null;
    }

    public static void tick() {
        Minecraft client = Minecraft.getMinecraft();
        if (client.player == null || client.isGamePaused()) {
            return;
        }
        ItemStack held = client.player.getHeldItemMainhand();
        if (held.getItem() instanceof ArmItem) {
            // Another stack starts over. The selection outlives the last arm being placed.
            if (item != null && held != item) {
                SELECTION.clear();
            }
            item = held;
            SELECTION.keySet().removeIf(pos -> !ArmItem.isTarget(client.world, pos));
            SELECTION.forEach((pos, deposit) -> outline(client.world, pos, deposit));
            return;
        }
        item = null;
        // A wrench shows the targets of the arm under it.
        RayTraceResult hit = client.objectMouseOver;
        if (held.getItem() == AllItems.WRENCH.get() && hit != null
            && hit.typeOfHit == RayTraceResult.Type.BLOCK
            && client.world.getTileEntity(hit.getBlockPos()) instanceof ArmBlockEntity arm) {
            arm.inputs.forEach(point -> outline(client.world, point.pos, false));
            arm.outputs.forEach(point -> outline(client.world, point.pos, true));
        }
    }

    private static void outline(World world, BlockPos pos, boolean deposit) {
        Outliner.getInstance()
            .showAABB(List.of("arm", pos),
                world.getBlockState(pos).getBoundingBox(world, pos).offset(pos))
            .colored(deposit ? DEPOSIT : TAKE)
            .lineWidth(1 / 16.0F);
    }
}
