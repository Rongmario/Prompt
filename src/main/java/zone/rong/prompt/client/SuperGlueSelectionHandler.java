/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.List;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.contraptions.chassis.AbstractChassisBlock;
import zone.rong.prompt.content.contraptions.glue.SuperGlueEntity;
import zone.rong.prompt.content.contraptions.glue.SuperGlueItem;
import zone.rong.prompt.content.contraptions.glue.SuperGlueRemovalPacket;
import zone.rong.prompt.content.contraptions.glue.SuperGlueSelectionHelper;
import zone.rong.prompt.content.contraptions.glue.SuperGlueSelectionPacket;
import zone.rong.prompt.foundation.outliner.Outliner;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.foundation.utility.VecHelper;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/** Outlines the glue around the player and drags out new boxes of it. */
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = Prompt.ID)
@SideOnly(Side.CLIENT)
public final class SuperGlueSelectionHandler {

    private static final int PASSIVE = 0x4D9162;
    private static final int HIGHLIGHT = 0x68C586;
    private static final int FAIL = 0xC5B548;
    private static final int APPLIED = 0xB5F2C6;

    private static final Object CLUSTER = new Object();
    private static final Object BOX = new Object();

    private static int cooldown;
    private static BlockPos firstPos;
    private static BlockPos hoveredPos;
    private static Set<BlockPos> cluster;
    private static SuperGlueEntity selected;
    private static BlockPos selectedAt;

    private SuperGlueSelectionHandler() {}

    private static boolean isHolding(EntityPlayer player) {
        return player.getHeldItemMainhand().getItem() instanceof SuperGlueItem;
    }

    public static void tick() {
        Minecraft client = Minecraft.getMinecraft();
        EntityPlayerSP player = client.player;
        if (player == null || client.isGamePaused()) {
            return;
        }
        if (!isHolding(player)) {
            if (firstPos != null) {
                discard();
            }
            return;
        }
        if (cooldown > 0) {
            if (cooldown == 25) {
                player.sendStatusMessage(new TextComponentString(""), true);
            }
            Outliner.getInstance().keep(CLUSTER);
            cooldown--;
        }

        selected = null;
        if (firstPos == null) {
            outlineNearby(client, player);
        }

        RayTraceResult hit = client.objectMouseOver;
        if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) {
            hoveredPos = null;
            return;
        }
        BlockPos hovered = hit.getBlockPos();
        if (firstPos != null && firstPos.distanceSq(hovered) >= 24 * 24) {
            PromptLang.translate("super_glue.too_far").color(FAIL).sendStatus(player);
            return;
        }
        boolean cancel = player.isSneaking();
        if (cancel && firstPos == null) {
            return;
        }

        if (!hovered.equals(hoveredPos)) {
            hoveredPos = hovered;
            cluster = SuperGlueSelectionHelper.searchGlueGroup(client.world, firstPos, hovered, true);
            return;
        }
        if (cluster == null) {
            return;
        }
        boolean reaches = cluster.contains(hovered);
        boolean affords = SuperGlueSelectionHelper.collectGlueFromInventory(player, 1, true);
        boolean good = reaches && affords && !cancel;
        String message = !reaches ? "cannot_reach" : !affords ? "not_enough"
            : cancel ? "click_to_discard" : "click_to_confirm";
        PromptLang.translate("super_glue." + message).color(good ? HIGHLIGHT : FAIL).sendStatus(player);
        if (firstPos != null) {
            Outliner.getInstance().showAABB(BOX, SuperGlueEntity.span(firstPos, hovered))
                .colored(good ? HIGHLIGHT : FAIL).lineWidth(1 / 16.0F);
        }
        Outliner.getInstance().showCluster(CLUSTER, cluster).colored(PASSIVE).lineWidth(1 / 64.0F);
    }

    /** Every box of glue nearby, the one under the crosshair heavier. */
    private static void outlineNearby(Minecraft client, EntityPlayerSP player) {
        List<SuperGlueEntity> nearby = client.world.getEntitiesWithinAABB(SuperGlueEntity.class,
            player.getEntityBoundingBox().grow(32, 16, 32));
        Vec3d eyes = player.getPositionEyes(1.0F);
        Vec3d target = eyes.add(player.getLook(1.0F)
            .scale(client.playerController.getBlockReachDistance() + 1));
        double nearest = Double.MAX_VALUE;
        for (SuperGlueEntity glue : nearby) {
            RayTraceResult clip = glue.getEntityBoundingBox().calculateIntercept(eyes, target);
            if (clip != null && clip.hitVec.squareDistanceTo(eyes) <= nearest) {
                nearest = clip.hitVec.squareDistanceTo(eyes);
                selected = glue;
                selectedAt = new BlockPos(clip.hitVec);
            }
        }
        for (SuperGlueEntity glue : nearby) {
            boolean looked = cooldown == 0 && glue == selected;
            Outliner.getInstance().showAABB(glue, glue.getEntityBoundingBox())
                .colored(looked ? HIGHLIGHT : PASSIVE).lineWidth(looked ? 1 / 16.0F : 1 / 64.0F);
        }
    }

    @SubscribeEvent
    public static void onMouse(MouseEvent event) {
        Minecraft client = Minecraft.getMinecraft();
        if (!event.isButtonstate() || client.currentScreen != null || client.player == null) {
            return;
        }
        KeyBinding attack = client.gameSettings.keyBindAttack;
        KeyBinding use = client.gameSettings.keyBindUseItem;
        int key = event.getButton() - 100;
        if (key != attack.getKeyCode() && key != use.getKeyCode()) {
            return;
        }
        if (onClick(client, client.player, key == attack.getKeyCode())) {
            event.setCanceled(true);
        }
    }

    private static boolean onClick(Minecraft client, EntityPlayerSP player, boolean attack) {
        if (!isHolding(player) || !player.capabilities.allowEdit) {
            return false;
        }
        if (attack) {
            if (selected == null) {
                return false;
            }
            PromptNetwork.sendToServer(new SuperGlueRemovalPacket(selected.getEntityId(), selectedAt));
            selected = null;
            cooldown = 0;
            return true;
        }
        if (player.isSneaking()) {
            if (firstPos == null) {
                return false;
            }
            discard();
            return true;
        }
        if (hoveredPos == null) {
            return false;
        }
        RayTraceResult hit = client.objectMouseOver;
        EnumFacing face = hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK ? hit.sideHit : null;
        World world = client.world;
        if (face != null && world.getBlockState(hoveredPos).getBlock() instanceof AbstractChassisBlock chassis
            && chassis.getGlueableSide(world.getBlockState(hoveredPos), face) != null) {
            return false;
        }

        if (firstPos != null && cluster != null) {
            if (cluster.contains(hoveredPos)
                && SuperGlueSelectionHelper.collectGlueFromInventory(player, 1, true)) {
                confirm(player);
            }
            return true;
        }

        firstPos = hoveredPos;
        if (face != null) {
            spawnParticles(firstPos, face);
        }
        PromptLang.translate("super_glue.first_pos").sendStatus(player);
        playSounds(world, firstPos, 0.85F);
        return true;
    }

    private static void playSounds(World world, BlockPos pos, float pitch) {
        AllSoundEvents.SLIME_ADDED.playAt(world, pos, 0.5F, pitch, false);
        world.playSound(Minecraft.getMinecraft().player, pos, SoundEvents.ENTITY_ITEMFRAME_ADD_ITEM,
            SoundCategory.BLOCKS, 0.75F, 1);
    }

    private static void discard() {
        cluster = null;
        firstPos = null;
        cooldown = 0;
        PromptLang.translate("super_glue.abort").sendStatus(Minecraft.getMinecraft().player);
    }

    private static void confirm(EntityPlayerSP player) {
        PromptNetwork.sendToServer(new SuperGlueSelectionPacket(firstPos, hoveredPos));
        playSounds(player.world, hoveredPos, 0.95F);
        Outliner.getInstance().showCluster(CLUSTER, cluster).colored(APPLIED).lineWidth(1 / 24.0F);
        discard();
        PromptLang.translate("super_glue.success").sendStatus(player);
        cooldown = 40;
    }

    /** Slime thrown outwards over one face of a block. */
    public static void spawnParticles(BlockPos pos, EnumFacing side) {
        World world = Minecraft.getMinecraft().world;
        if (world == null) {
            return;
        }
        Vec3d normal = new Vec3d(side.getDirectionVec());
        Vec3d plane = new Vec3d(1 - Math.abs(normal.x), 1 - Math.abs(normal.y), 1 - Math.abs(normal.z));
        Vec3d face = VecHelper.getCenterOf(pos).add(normal.scale(0.5));
        for (int i = 0; i < 40; i++) {
            Vec3d offset = VecHelper.rotate(plane, 360 * world.rand.nextFloat(), side.getAxis());
            Vec3d motion = offset.normalize().scale(1 / 16.0);
            Vec3d at = face.add(MathHelper.clamp(offset.x, -0.5, 0.5),
                MathHelper.clamp(offset.y, -0.5, 0.5), MathHelper.clamp(offset.z, -0.5, 0.5));
            world.spawnParticle(EnumParticleTypes.ITEM_CRACK, at.x, at.y, at.z, motion.x, motion.y,
                motion.z, Item.getIdFromItem(Items.SLIME_BALL), 0);
        }
    }
}
