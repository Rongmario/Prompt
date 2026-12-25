/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.backport.animation.AnimationTickHolder;
import zone.rong.prompt.infrastructure.config.KineticsConfig;
import zone.rong.prompt.content.logistics.depot.EjectorBlockEntity;
import zone.rong.prompt.content.logistics.depot.EjectorPlacementPacket;
import zone.rong.prompt.content.logistics.depot.EntityLauncher;
import zone.rong.prompt.foundation.outliner.Outliner;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/** Picks an ejector's landing spot and previews the arc to it. */
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = Prompt.ID)
public final class EjectorTargetHandler {

    private static final int VALID = 0x9EDE73;
    private static final int INVALID = 0xFF7171;
    private static final int TARGET = 0xFFCB74;

    private static BlockPos selection;
    private static ItemStack item;

    private EjectorTargetHandler() {}

    private static boolean isEjector(ItemStack stack) {
        return stack.getItem() == Item.getItemFromBlock(AllBlocks.WEIGHTED_EJECTOR.get());
    }

    @SubscribeEvent
    public static void onSelect(PlayerInteractEvent.RightClickBlock event) {
        EntityPlayer player = event.getEntityPlayer();
        if (!event.getWorld().isRemote || player.isSpectator() || !player.isSneaking()
            || !isEjector(event.getItemStack())) {
            return;
        }
        selection = event.getPos();
        item = player.getHeldItemMainhand();
        PromptLang.translate("weighted_ejector.target_set").sendStatus(player);
        event.setCanceled(true);
        event.setCancellationResult(EnumActionResult.SUCCESS);
    }

    @SubscribeEvent
    public static void onDeselect(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getWorld().isRemote && event.getEntityPlayer().isSneaking()
            && isEjector(event.getItemStack()) && event.getPos().equals(selection)) {
            selection = null;
            event.setCanceled(true);
        }
    }

    /** The server placed an ejector for this player. */
    public static void flushSettings(BlockPos pos) {
        EntityPlayer player = Minecraft.getMinecraft().player;
        EnumFacing facing = facingTowardSelection(pos);
        if (facing == null) {
            PromptLang.translate(selection == null ? "weighted_ejector.no_target"
                : "weighted_ejector.target_not_valid").sendStatus(player);
        } else {
            PromptLang.translate("weighted_ejector.targeting", selection.getX(), selection.getY(),
                selection.getZ()).sendStatus(player);
            BlockPos difference = pos.subtract(selection);
            PromptNetwork.sendToServer(new EjectorPlacementPacket(pos,
                Math.abs(difference.getX() + difference.getZ()), -difference.getY(), facing));
        }
        selection = null;
        item = null;
    }

    /** Null when an ejector at this spot could not throw to the selection. */
    private static EnumFacing facingTowardSelection(BlockPos pos) {
        if (selection == null) {
            return null;
        }
        int x = selection.getX() - pos.getX();
        int z = selection.getZ() - pos.getZ();
        int max = KineticsConfig.MAX_EJECTOR_DISTANCE;
        if (x == 0 == (z == 0) || Math.abs(x) > max || Math.abs(z) > max) {
            return null;
        }
        if (x == 0) {
            return z < 0 ? EnumFacing.NORTH : EnumFacing.SOUTH;
        }
        return x < 0 ? EnumFacing.WEST : EnumFacing.EAST;
    }

    public static void tick() {
        Minecraft client = Minecraft.getMinecraft();
        if (client.player == null || client.isGamePaused()) {
            return;
        }
        ItemStack held = client.player.getHeldItemMainhand();
        RayTraceResult hit = client.objectMouseOver;
        boolean onBlock = hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK;

        // A wrench shows where the ejector under it throws to.
        if (held.getItem() == AllItems.WRENCH.get()) {
            item = null;
            if (onBlock && client.world.getTileEntity(hit.getBlockPos()) instanceof EjectorBlockEntity ejector) {
                selection = ejector.getTargetPosition();
                outline(selection);
                preview(client, hit.getBlockPos());
            }
            return;
        }
        if (!isEjector(held)) {
            item = null;
            return;
        }
        if (held != item) {
            selection = null;
            item = held;
        }
        if (selection != null) {
            outline(selection);
            if (onBlock) {
                preview(client, hit.getBlockPos().offset(hit.sideHit));
            }
        }
    }

    /** Draws the arc an ejector at this spot would throw along. */
    private static void preview(Minecraft client, BlockPos pos) {
        int x = selection.getX() - pos.getX();
        int y = selection.getY() - pos.getY();
        int z = selection.getZ() - pos.getZ();
        // The nearest spot in line with the selection stands in while this one is off axis.
        int inLineX = Math.abs(z) > Math.abs(x) ? 0 : x;
        int inLineZ = Math.abs(z) < Math.abs(x) ? 0 : z;
        EnumFacing facing = facingTowardSelection(selection.add(-inLineX, -y, -inLineZ));
        if (facing == null) {
            return;
        }
        boolean valid = x == inLineX && z == inLineZ;
        int color = valid ? VALID : INVALID;
        Outliner.getInstance()
            .chaseAABB("ejectorOrigin", new AxisAlignedBB(0, 0, 0, 1, 0, 1)
                .offset(selection.add(-inLineX, -y, -inLineZ)))
            .colored(color)
            .lineWidth(1 / 16.0F);

        EntityLauncher launcher = new EntityLauncher(Math.abs(inLineX + inLineZ), y);
        double total = launcher.getTotalFlyingTicks() + 3;
        int segments = (int) total / 3 + 1;
        double step = total / segments;
        for (int segment = 0; segment < segments; segment++) {
            double ticks = AnimationTickHolder.getRenderTime(0) / 3 % step + segment * step;
            Vec3d at = launcher.getGlobalPos(ticks, facing.getOpposite(), pos)
                .add(x - inLineX, 0, z - inLineZ);
            // A red of exactly zero is read by the particle as full red.
            client.world.spawnParticle(EnumParticleTypes.REDSTONE, at.x, at.y, at.z,
                (color >> 16 & 0xFF) / 255.0, (color >> 8 & 0xFF) / 255.0, (color & 0xFF) / 255.0);
        }
    }

    private static void outline(BlockPos pos) {
        Minecraft client = Minecraft.getMinecraft();
        AxisAlignedBB box = client.world.getBlockState(pos).getBoundingBox(client.world, pos);
        Outliner.getInstance()
            .showAABB("ejectorTarget", box.offset(pos))
            .colored(TARGET)
            .lineWidth(1 / 16.0F);
    }
}
