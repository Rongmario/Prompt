/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.belt.transport;

import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityHanging;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;
import zone.rong.prompt.content.kinetics.belt.BeltBlock;
import zone.rong.prompt.content.kinetics.belt.BeltBlockEntity;
import zone.rong.prompt.content.kinetics.belt.BeltPart;
import zone.rong.prompt.content.kinetics.belt.BeltSlope;

/** Carries whatever stands on a belt. */
public final class BeltMovementHandler {

    private BeltMovementHandler() {}

    /** The segment an entity last touched, and how long ago. */
    public static final class TransportedEntityInfo {

        private int ticksSinceLastCollision;

        private BlockPos lastCollidedPos;

        private IBlockState lastCollidedState;

        public TransportedEntityInfo(BlockPos pos, IBlockState state) {
            this.refresh(pos, state);
        }

        public void refresh(BlockPos pos, IBlockState state) {
            this.ticksSinceLastCollision = 0;
            this.lastCollidedPos = pos.toImmutable();
            this.lastCollidedState = state;
        }

        public void tick() {
            this.ticksSinceLastCollision++;
        }

        public int getTicksSinceLastCollision() {
            return this.ticksSinceLastCollision;
        }
    }

    public static boolean canBeTransported(Entity entity) {
        if (entity.isDead) {
            return false;
        }
        return !(entity instanceof EntityPlayer player) || !player.isSneaking()
            || player.getItemStackFromSlot(EntityEquipmentSlot.FEET).getItem()
                == AllItems.CARDBOARD_BOOTS.get();
    }

    public static void transportEntity(BeltBlockEntity belt, Entity entity, TransportedEntityInfo info) {
        BlockPos pos = info.lastCollidedPos;
        World world = belt.getWorld();
        TileEntity collided = world.getTileEntity(pos);
        TileEntity below = world.getTileEntity(new BlockPos(entity));
        // Don't fight other belts.
        if (!(collided instanceof BeltBlockEntity)
            || below instanceof BeltBlockEntity && below != collided) {
            return;
        }

        IBlockState state = info.lastCollidedState;
        if (!BeltBlock.isBelt(state) || !BeltBlock.isBelt(belt.getBlockState())) {
            return;
        }
        if (Math.abs(belt.getSpeed()) < 1 || entity.posY - 0.25F < pos.getY()) {
            return;
        }

        boolean isPlayer = entity instanceof EntityPlayer;
        if (entity instanceof EntityLivingBase living && !isPlayer) {
            living.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 10, 1, false, false));
        }

        EnumFacing beltFacing = state.getValue(HorizontalKineticBlock.HORIZONTAL_FACING);
        BeltSlope slope = BeltBlock.getSlope(state);
        BeltPart part = state.getValue(BeltBlock.PART);
        EnumFacing.Axis axis = beltFacing.getAxis();
        float speed = belt.getBeltMovementSpeed();
        boolean alongX = axis == EnumFacing.Axis.X;

        double along = (alongX ? -1 : 1) * speed;
        double diffCenter = alongX ? pos.getZ() + 0.5 - entity.posZ : pos.getX() + 0.5 - entity.posX;
        if (Math.abs(diffCenter) > 48 / 64.0F) {
            return;
        }

        float top = 13 / 16.0F;
        BeltPart upper = slope == BeltSlope.UPWARD ? BeltPart.END : BeltPart.START;
        BeltPart lower = slope == BeltSlope.UPWARD ? BeltPart.START : BeltPart.END;
        boolean onSlope = slope != BeltSlope.HORIZONTAL
            && (part == BeltPart.MIDDLE || part == BeltPart.PULLEY
                || part == upper && entity.posY - pos.getY() < top
                || part == lower && entity.posY - pos.getY() > top);

        boolean withFacing = (belt.getSpeed() < 0)
            == (beltFacing.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE);
        boolean movingDown = onSlope
            && slope == (withFacing ? BeltSlope.DOWNWARD : BeltSlope.UPWARD);
        boolean movingUp = onSlope
            && slope == (withFacing ? BeltSlope.UPWARD : BeltSlope.DOWNWARD);
        if (axis == EnumFacing.Axis.Z) {
            boolean swapped = movingDown;
            movingDown = movingUp;
            movingUp = swapped;
        }

        double rise = movingUp ? Math.abs(along) : movingDown ? -Math.abs(along) : 0;
        Vec3d movement = new Vec3d(alongX ? along : 0, rise, alongX ? 0 : along);

        if (!(entity instanceof EntityLivingBase living)
            || living.moveForward == 0 && living.moveStrafing == 0) {
            double centering = diffCenter * Math.min(Math.abs(speed), 0.1F) * 4;
            movement = movement.add(alongX ? 0 : centering, 0, alongX ? centering : 0);
        }

        // Wait behind whatever is in the way.
        if (Math.abs(speed) < 0.5F) {
            Vec3d ahead = movement.normalize().scale(0.5);
            AxisAlignedBB box = entity.getEntityBoundingBox().offset(ahead.x, ahead.y, ahead.z)
                .grow(-Math.abs(ahead.x), -Math.abs(ahead.y), -Math.abs(ahead.z));
            List<Entity> inTheWay = world.getEntitiesWithinAABBExcludingEntity(entity, box);
            if (inTheWay.stream().anyMatch(other -> !(other instanceof EntityHanging)
                && !entity.isRidingOrBeingRiddenBy(other))) {
                entity.motionX = 0;
                entity.motionY = 0;
                entity.motionZ = 0;
                info.ticksSinceLastCollision--;
                return;
            }
        }

        entity.fallDistance = 0;
        float step = entity.stepHeight;
        if (!isPlayer) {
            entity.stepHeight = 1;
        }

        if (movingUp) {
            entity.move(MoverType.SELF, 0, -Math.max(Math.abs(movement.y), 0.13F), 0);
            entity.move(MoverType.SELF, movement.x, 0, movement.z);
        } else if (movingDown) {
            entity.move(MoverType.SELF, movement.x, 0, movement.z);
            entity.move(MoverType.SELF, 0, movement.y, 0);
        } else {
            entity.move(MoverType.SELF, movement.x, movement.y, movement.z);
        }
        entity.onGround = true;
        entity.stepHeight = step;

        BlockPos now = new BlockPos(entity);
        if (onSlope
            && (BeltBlock.isBelt(world.getBlockState(now)) || BeltBlock.isBelt(world.getBlockState(now.down())))) {
            if (!movingDown && speed != 0) {
                entity.setPosition(entity.posX, entity.posY + movement.y, entity.posZ);
            }
            entity.motionX = movement.x;
            entity.motionY = movement.y;
            entity.motionZ = movement.z;
            entity.velocityChanged = true;
        }
    }
}
