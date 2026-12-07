/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions.glue;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import zone.rong.level.RayTraceWorld;

/**
 * Glue held in the off hand glues each block to whatever it was placed against, so a contraption
 * can be built in one pass rather than face by face afterwards.
 */
public final class SuperGlueHandler {

    private static final double CREATIVE_REACH = 5.0D;
    private static final double SURVIVAL_REACH = 4.5D;

    private SuperGlueHandler() {}

    @SubscribeEvent
    public static void onBlockPlaced(BlockEvent.EntityPlaceEvent event) {
        World world = event.getWorld();
        if (world.isRemote || !(event.getEntity() instanceof EntityPlayer player)) {
            return;
        }

        ItemStack offhand = player.getHeldItemOffhand();
        if (!(offhand.getItem() instanceof SuperGlueItem)) {
            return;
        }

        BlockPos pos = event.getPos();
        EnumFacing face = faceItWasPlacedAgainst(world, player, pos);
        if (face == null) {
            return;
        }

        BlockPos gluePos = pos.offset(face);
        if (SuperGlueEntity.isGlued(world, gluePos, face.getOpposite(), null)) {
            return;
        }
        if (!SuperGlueEntity.isValidFace(world, gluePos, face.getOpposite())) {
            return;
        }

        world.spawnEntity(new SuperGlueEntity(world, SuperGlueEntity.span(gluePos, pos)));
        world.playSound(null, pos, SoundEvents.ENTITY_SLIME_ATTACK, SoundCategory.BLOCKS, 0.5F,
            0.75F);
        offhand.damageItem(1, player);
    }

    /**
     * Which face of which neighbour the new block went onto. The event does not say, so the
     * player's own look is traced again with the new block treated as air, which is how the trace
     * reaches the block behind it.
     *
     * @return the direction from the placed block towards its support, or null if the trace misses
     */
    private static EnumFacing faceItWasPlacedAgainst(World world, EntityPlayer player,
                                                     BlockPos placed) {
        double reach = player.capabilities.isCreativeMode ? CREATIVE_REACH : SURVIVAL_REACH;
        Vec3d start = player.getPositionEyes(1.0F);
        Vec3d end = start.add(player.getLook(1.0F).scale(reach));

        RayTraceWorld traced = new RayTraceWorld(world,
            (pos, state) -> pos.equals(placed) ? Blocks.AIR.getDefaultState() : state);
        RayTraceResult hit = traced.rayTraceBlocks(start, end, false, true, false);

        if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK || hit.sideHit == null) {
            return null;
        }
        // Only a block placed directly onto what the trace hit is glued; anything else means the
        // trace found something other than the support.
        return hit.getBlockPos().offset(hit.sideHit).equals(placed) ? hit.sideHit.getOpposite()
            : null;
    }
}
