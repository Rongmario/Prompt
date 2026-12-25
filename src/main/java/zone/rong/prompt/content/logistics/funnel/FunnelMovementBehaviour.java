/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.funnel;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.items.ItemHandlerHelper;

import zone.rong.prompt.api.behaviour.MovementBehaviour;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.content.logistics.box.PackageEntity;
import zone.rong.prompt.foundation.item.ItemHelper;
import zone.rong.prompt.foundation.item.ExtractionCountMode;

/** A riding funnel picks up what it passes, or drops out of the structure's storage as it goes. */
public class FunnelMovementBehaviour implements MovementBehaviour {

    private final boolean filtersAmount;

    public FunnelMovementBehaviour(boolean filtersAmount) {
        this.filtersAmount = filtersAmount;
    }

    @Override
    public Vec3d getActiveAreaOffset(MovementContext context) {
        EnumFacing facing = AbstractFunnelBlock.getFunnelFacing(context.state);
        double reach = facing != EnumFacing.UP && context.state.getValue(FunnelBlock.EXTRACTING) ? 0.15 : 0.65;
        return new Vec3d(facing.getDirectionVec()).scale(reach);
    }

    @Override
    public void visitNewPosition(MovementContext context, BlockPos pos) {
        if (context.world.isRemote || context.blockEntityData == null) {
            return;
        }
        if (context.state.getValue(FunnelBlock.EXTRACTING)) {
            this.drop(context, pos);
        } else {
            collect(context, pos);
        }
    }

    private void drop(MovementContext context, BlockPos pos) {
        Vec3d at = context.state.getValue(FunnelBlock.FACING) == EnumFacing.DOWN
            ? context.position : context.position.add(0, -0.5, 0);
        if (context.world.getBlockState(pos).getCollisionBoundingBox(context.world, pos) != null
            || !context.world.getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(new BlockPos(at)))
                .isEmpty()) {
            return;
        }

        boolean upTo = context.blockEntityData.getBoolean("UpTo");
        int amount = this.filtersAmount ? Math.max(1, context.blockEntityData.getInteger("FilterAmount")) : 1;
        ItemStack stack = ItemHelper.extract(context.contraption.getStorage().getItems(),
            context.getFilterFromBE()::test,
            upTo ? ExtractionCountMode.UPTO : ExtractionCountMode.EXACTLY, amount, false);
        if (stack.isEmpty()) {
            return;
        }

        EntityItem item = new EntityItem(context.world, at.x, at.y, at.z, stack);
        item.motionX = 0;
        item.motionY = 0;
        item.motionZ = 0;
        item.setPickupDelay(5);
        context.world.playSound(null, pos, SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.BLOCKS,
            1 / 16.0F, 0.1F);
        context.world.spawnEntity(item);
    }

    private static void collect(MovementContext context, BlockPos pos) {
        for (Entity entity : context.world.getEntitiesWithinAABB(Entity.class, new AxisAlignedBB(pos))) {
            if (entity.isDead) {
                continue;
            }
            ItemStack offered;
            if (entity instanceof EntityItem item) {
                offered = item.getItem();
            } else if (entity instanceof PackageEntity box) {
                offered = box.getBox();
            } else {
                continue;
            }
            if (!context.getFilterFromBE().test(offered)) {
                continue;
            }
            ItemStack left = ItemHandlerHelper.insertItemStacked(
                context.contraption.getStorage().getItems(), offered.copy(), false);
            if (left.isEmpty()) {
                entity.setDead();
            } else if (left.getCount() != offered.getCount() && entity instanceof EntityItem item) {
                item.setItem(left);
            }
        }
    }
}
