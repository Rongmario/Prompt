/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.actors.plough;

import java.util.UUID;

import com.mojang.authlib.GameProfile;
import net.minecraft.block.Block;
import net.minecraft.block.BlockAnvil;
import net.minecraft.block.BlockEndPortal;
import net.minecraft.block.BlockFarmland;
import net.minecraft.block.BlockPortal;
import net.minecraft.block.BlockSnow;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagByte;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import zone.rong.prompt.content.contraptions.actors.AttachedActorBlock;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.content.kinetics.base.BlockBreakingMovementBehaviour;
import zone.rong.prompt.content.trains.track.ITrackBlock;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * A plough riding a contraption. It tills the ground it passes over, clears the plants, snow and
 * tracks in its way and throws whoever stands there aside.
 *
 * <p>Plants on farmland are left standing, so a plough can run ahead of a harvester.
 */
public class PloughMovementBehaviour extends BlockBreakingMovementBehaviour {

    private static final GameProfile PROFILE =
        new GameProfile(UUID.fromString("9e2faded-eeee-4ec2-c314-dad129ae971d"), "Plough");

    @Override
    public boolean isActive(MovementContext context) {
        return super.isActive(context)
            && !VecHelper.isVecPointingTowards(context.relativeMotion,
                context.state.getValue(AttachedActorBlock.FACING).getOpposite());
    }

    @Override
    public Vec3d getActiveAreaOffset(MovementContext context) {
        return new Vec3d(context.state.getValue(AttachedActorBlock.FACING).getDirectionVec())
            .scale(0.45D);
    }

    @Override
    public void visitNewPosition(MovementContext context, BlockPos pos) {
        super.visitNewPosition(context, pos);
        World world = context.world;
        if (world.isRemote || !world.isBlockLoaded(pos.down())) {
            return;
        }

        Vec3d center = VecHelper.getCenterOf(pos);
        RayTraceResult hit = world.rayTraceBlocks(center, center.subtract(0, 1, 0));
        if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) {
            return;
        }
        BlockPos ground = hit.getBlockPos();
        FakePlayer player = getPlayer(context);
        player.getHeldItemMainhand().onItemUse(player, world, ground, EnumHand.MAIN_HAND, hit.sideHit,
            (float) (hit.hitVec.x - ground.getX()), (float) (hit.hitVec.y - ground.getY()),
            (float) (hit.hitVec.z - ground.getZ()));
    }

    @Override
    protected boolean throwsEntities() {
        return true;
    }

    @Override
    protected void throwEntity(MovementContext context, Entity entity) {
        super.throwEntity(context, entity);
        if (!(entity instanceof EntityFallingBlock falling) || falling.getBlock() == null
            || !(falling.getBlock().getBlock() instanceof BlockAnvil)
            || context.motion.length() < 0.25D) {
            return;
        }
        context.world.getEntitiesWithinAABB(EntityPlayer.class, new AxisAlignedBB(falling.getPosition()).grow(32))
            .forEach(AllAdvancements.ANVIL_PLOUGH::awardTo);
    }

    @Override
    public boolean canBreak(World world, BlockPos breakingPos, IBlockState state) {
        Block block = state.getBlock();
        if (world.isAirBlock(breakingPos) || state.getMaterial().isLiquid()
            || block instanceof BlockPortal || block instanceof BlockEndPortal
            || world.getBlockState(breakingPos.down()).getBlock() instanceof BlockFarmland) {
            return false;
        }
        return block instanceof ITrackBlock || block instanceof BlockSnow
            || state.getCollisionBoundingBox(world, breakingPos) == null;
    }

    @Override
    public void stopMoving(MovementContext context) {
        super.stopMoving(context);
        context.temporaryData = null;
    }

    private static FakePlayer getPlayer(MovementContext context) {
        if (context.temporaryData instanceof FakePlayer player) {
            return player;
        }
        FakePlayer player = new FakePlayer((WorldServer) context.world, PROFILE);
        ItemStack hoe = new ItemStack(Items.DIAMOND_HOE);
        hoe.setTagInfo("Unbreakable", new NBTTagByte((byte) 1));
        player.setHeldItem(EnumHand.MAIN_HAND, hoe);
        context.temporaryData = player;
        return player;
    }
}
