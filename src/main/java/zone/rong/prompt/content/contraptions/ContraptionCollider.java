/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions;

import zone.rong.prompt.foundation.advancement.AllAdvancements;
import zone.rong.prompt.infrastructure.network.PromptNetwork;
import zone.rong.prompt.infrastructure.config.TrainsConfig;
import zone.rong.prompt.foundation.damageTypes.PromptDamageSources;
import zone.rong.prompt.content.trains.entity.CarriageContraptionEntity;
import zone.rong.prompt.content.contraptions.sync.TrainCollisionPacket;
import net.minecraft.entity.monster.IMob;
import zone.rong.prompt.client.ContraptionRiderSync;
import zone.rong.prompt.content.contraptions.TranslatingContraption;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockBed;
import net.minecraft.block.BlockCocoa;
import net.minecraft.block.BlockSlime;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.collision.BoxList;
import zone.rong.collision.Colliders;
import zone.rong.collision.Matrix3d;
import zone.rong.collision.OrientedBox;
import zone.rong.collision.SweepResult;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.api.behaviour.MovementBehaviour;
import zone.rong.prompt.api.behaviour.MovingInteractionBehaviour;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity.ContraptionRotationState;
import zone.rong.prompt.client.ContraptionClientHooks;
import zone.rong.prompt.content.contraptions.actors.harvester.HarvesterLogic;
import zone.rong.prompt.content.contraptions.actors.harvester.HarvesterMovementBehaviour;
import zone.rong.prompt.content.kinetics.base.BlockBreakingMovementBehaviour;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * What happens where a moving structure meets everything else.
 *
 * <p>Two separate questions. {@link #collideEntities} pushes entities out of the structure and
 * carries whoever is standing on it, by sweeping each entity's box against the structure's blocks
 * in the structure's own frame, which is the only frame in which those blocks are axis-aligned.
 * {@link #collideBlocks} asks whether the structure may take its next step at all.
 *
 * <p>Create also runs this for trains, which brings damage from being run over, and keeps per
 * player locks that stop a client clipping through a fast platform in multiplayer. Neither is here.
 */
public final class ContraptionCollider {

    /** Below this the horizontal response is noise from the box's own epsilon. */
    private static final double HORIZONTAL_EPSILON = 1 / 128.0D;

    private ContraptionCollider() {}

    public static void collideEntities(AbstractContraptionEntity contraptionEntity) {
        Contraption contraption = contraptionEntity.getContraption();
        World world = contraptionEntity.world;
        AxisAlignedBB bounds = contraptionEntity.getEntityBoundingBox();
        if (contraption == null || bounds == null) {
            return;
        }

        Vec3d contraptionMotion =
            contraptionEntity.getAnchorVec().subtract(contraptionEntity.getPrevAnchorVec());
        Vec3d anchor = contraptionEntity.getAnchorVec();
        ContraptionRotationState rotation = contraptionEntity.getRotationState();
        Matrix3d matrix = rotation.asMatrix();
        float yawOffset = rotation.getYawOffset();

        BoxList colliders = contraption.getEntityColliders(world);
        BoxList scratch = new BoxList();

        // Up a long way, because an entity falling onto the structure has to be caught before it
        // is already inside it.
        List<Entity> candidates = world.getEntitiesWithinAABB(Entity.class,
            bounds.grow(2).expand(0, 32, 0), contraptionEntity::canCollideWith);

        boolean onlyTravels = contraption instanceof TranslatingContraption;
        if (world.isRemote) {
            ContraptionRiderSync.holdLocalPlayer(contraptionEntity, contraptionMotion);
        }

        for (Entity entity : candidates) {
            if (entity.isDead) {
                continue;
            }
            if (world.isRemote && ContraptionClientHooks.isOtherPlayer(entity)) {
                if (onlyTravels) {
                    ContraptionRiderSync.holdRemotePlayer(contraptionEntity, entity);
                }
                continue;
            }
            // A player's own client moves them. The server only has to know they are not flying.
            resetFloating(entity);
            entity.getRecursivePassengers().forEach(ContraptionCollider::resetFloating);
            if (entity instanceof EntityPlayerMP) {
                continue;
            }

            Vec3d entityPosition = entity.getPositionVector();
            AxisAlignedBB entityBounds = entity.getEntityBoundingBox();

            // A player is treated as slightly shorter than they are, which makes it far less
            // likely they wedge under a low ceiling on the structure.
            if (entity instanceof EntityPlayer && entityBounds.maxY - entityBounds.minY > 1) {
                entityBounds = entityBounds.contract(0, 2 / 16.0D, 0);
            }

            Vec3d motion = matrix.transform(
                new Vec3d(entity.motionX, entity.motionY, entity.motionZ).subtract(contraptionMotion));
            Vec3d translation = worldToLocalTranslation(entity, anchor, matrix, yawOffset);
            OrientedBox box = new OrientedBox(entityBounds.offset(translation).grow(1.0E-7D));
            box.setRotation(matrix);

            SweepResult sweep = Colliders.sweep(colliders, scratch, box, motion,
                entity.stepHeight, !rotation.hasVerticalRotation());

            Vec3d entityMotion = new Vec3d(entity.motionX, entity.motionY, entity.motionZ);
            Vec3d motionBeforeTemporal = entityMotion;
            boolean temporalCollision = sweep.temporalResponse != 1;
            Vec3d motionResponse = temporalCollision
                ? motion.normalize().scale(motion.length() * sweep.temporalResponse) : motion;

            motionResponse = matrix.transformTransposed(motionResponse).add(contraptionMotion);
            Vec3d response = VecHelper.rotate(matrix.transformTransposed(sweep.response), yawOffset,
                EnumFacing.Axis.Y);
            Vec3d normal = VecHelper.rotate(matrix.transformTransposed(sweep.normal), yawOffset,
                EnumFacing.Axis.Y).normalize();
            Vec3d location = VecHelper.rotate(matrix.transformTransposed(sweep.location), yawOffset,
                EnumFacing.Axis.Y);

            boolean hardCollision = !response.equals(Vec3d.ZERO);
            boolean surfaceCollision = sweep.surfaceCollision;
            double bounce = 0;
            double slide = 0;

            if (!location.equals(Vec3d.ZERO)) {
                BlockPos feet = new BlockPos(contraptionEntity.toLocalVector(entityPosition, 0));
                StructureBlockInfo climbed = contraption.getBlocks().get(feet);
                if (climbed != null && entity instanceof EntityLivingBase living
                    && climbed.state().getBlock().isLadder(climbed.state(),
                        contraption.getContraptionWorld(world), feet, living)) {
                    surfaceCollision = true;
                    response = response.add(0, 0.1D, 0);
                }

                // Halfway between the entity's feet and its centre, which is where a contact on a
                // standing entity actually is.
                Vec3d contact = location.add(entityPosition
                    .add(OrientedBox.centerOf(entity.getEntityBoundingBox())).scale(0.5F));
                if (temporalCollision) {
                    contact = contact.add(0, motionResponse.y, 0);
                }

                BlockPos localPos =
                    new BlockPos(contraptionEntity.toLocalVector(contact, 0));
                StructureBlockInfo info = contraption.getBlocks().get(localPos);
                if (info != null) {
                    MovingInteractionBehaviour interaction =
                        contraption.getInteractors().get(localPos);
                    if (interaction != null) {
                        interaction.handleEntityCollision(entity, localPos, contraptionEntity);
                    }
                    bounce = bounceMultiplier(info.state().getBlock());
                    slide = Math.max(0, info.state().getBlock().slipperiness - 0.6F);
                }
            }

            boolean hasNormal = !normal.equals(Vec3d.ZERO);
            boolean anyCollision = hardCollision || temporalCollision;

            if (bounce > 0 && hasNormal && anyCollision
                && bounceEntity(entity, normal, contraptionEntity, bounce)) {
                world.playSound(entity instanceof EntityPlayer player ? player : null, entity.posX,
                    entity.posY, entity.posZ, SoundEvents.BLOCK_SLIME_FALL, SoundCategory.BLOCKS,
                    0.5F, 1.0F);
                continue;
            }

            if (temporalCollision && motionResponse.y != entityMotion.y) {
                entityMotion = new Vec3d(entityMotion.x, motionResponse.y, entityMotion.z);
            }

            if (hardCollision) {
                // Only the components pointing into the structure are cancelled, so a glancing
                // contact still lets the entity move along the surface.
                if (entityMotion.x != 0 && Math.abs(response.x) > HORIZONTAL_EPSILON
                    && entityMotion.x > 0 == response.x < 0) {
                    entityMotion = new Vec3d(0, entityMotion.y, entityMotion.z);
                }
                if (entityMotion.y != 0 && response.y != 0
                    && entityMotion.y > 0 == response.y < 0) {
                    entityMotion = new Vec3d(entityMotion.x, contraptionMotion.y, entityMotion.z);
                }
                if (entityMotion.z != 0 && Math.abs(response.z) > HORIZONTAL_EPSILON
                    && entityMotion.z > 0 == response.z < 0) {
                    entityMotion = new Vec3d(entityMotion.x, entityMotion.y, 0);
                }
            }

            if (bounce == 0 && slide > 0 && hasNormal && anyCollision
                && rotation.hasVerticalRotation()) {
                entityMotion = slideAlong(entityMotion, motionBeforeTemporal, normal, slide);
            }

            if (!hardCollision && !surfaceCollision) {
                applyMotion(entity, entityMotion);
                continue;
            }

            Vec3d allowed = collide(response, entity);
            entity.setPosition(entityPosition.x + allowed.x, entityPosition.y + allowed.y,
                entityPosition.z + allowed.z);
            entityPosition = entity.getPositionVector();
            entity.velocityChanged = true;
            entityMotion =
                runOver(contraptionEntity, contraptionMotion, entity, entityMotion);

            Vec3d carried = Vec3d.ZERO;
            if (surfaceCollision) {
                contraptionEntity.registerColliding(entity);
                entity.fallDistance = 0;
                for (Entity rider : entity.getRecursivePassengers()) {
                    report(world, rider, new Vec3d(rider.motionX, rider.motionY, rider.motionZ), 0);
                }
                boolean canWalk = bounce != 0 || slide == 0;
                if (canWalk) {
                    entity.onGround = true;
                }
                if (entity instanceof EntityItem && (canWalk || !rotation.hasVerticalRotation())) {
                    entityMotion = new Vec3d(entityMotion.x * 0.5F, entityMotion.y,
                        entityMotion.z * 0.5F);
                }
                // Dragged along by the surface under it, which is what makes a platform carry
                // rather than just block.
                carried = contraptionEntity.getContactPointMotion(entityPosition);
                Vec3d contactMotion = collide(carried, entity);
                entity.setPosition(entityPosition.x + contactMotion.x, entityPosition.y,
                    entityPosition.z + contactMotion.z);
            }

            applyMotion(entity, entityMotion);
            // How far the player walked, leaving out how far the structure took them.
            double walkedX = entity.posX - entity.prevPosX - carried.x;
            double walkedZ = entity.posZ - entity.prevPosZ - carried.z;
            report(world, entity, entityMotion,
                (float) Math.min(1, Math.sqrt(walkedX * walkedX + walkedZ * walkedZ) * 4));
            if (world.isRemote && onlyTravels && entity.onGround && entity instanceof EntityPlayer) {
                ContraptionRiderSync.standingOn(contraptionEntity, entity);
            }
        }
    }

    /** A fast train hurts and throws whatever stands in its way. */
    private static Vec3d runOver(AbstractContraptionEntity contraptionEntity,
                                 Vec3d contraptionMotion, Entity entity, Vec3d entityMotion) {
        if (!(contraptionEntity instanceof CarriageContraptionEntity train) || !entity.onGround
            || train.nonDamageTicks != 0 || !TrainsConfig.TRAINS_CAUSE_DAMAGE
            || entity instanceof EntityItem
            || train.collidingEntities.containsKey(entity)) {
            return entityMotion;
        }
        if (entity instanceof EntityPlayer player
            && (player.isCreative() || player.isSpectator())) {
            return entityMotion;
        }
        Vec3d difference = contraptionMotion.subtract(entityMotion);
        if (difference.length() <= 0.35D || contraptionMotion.length() <= 0.35D) {
            return entityMotion;
        }
        double damage = difference.length();
        if (entity instanceof IMob) {
            damage *= 2;
        }

        World world = entity.world;
        if (!world.isRemote) {
            entity.attackEntityFrom(PromptDamageSources.runOver(train), (int) (damage * 16));
            if (!entity.isEntityAlive()) {
                AllAdvancements.TRAIN_ROADKILL.awardTo(train.getDriver());
            }
            world.playSound(null, entity.posX, entity.posY, entity.posZ,
                SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, SoundCategory.NEUTRAL, 1.0F, 0.75F);
        } else if (entity instanceof EntityPlayer player) {
            PromptNetwork.sendToServer(
                new TrainCollisionPacket((int) (damage * 16), train.getEntityId()));
            world.playSound(player, entity.posX, entity.posY, entity.posZ,
                SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, SoundCategory.NEUTRAL, 1.0F, 0.75F);
        }

        Vec3d thrown = entityMotion.add(new Vec3d(contraptionMotion.x, 0, contraptionMotion.z)
                .normalize().add(0, 0.25D, 0).scale(damage * 4))
            .add(difference);
        return thrown.length() > 3 ? thrown.normalize().scale(3) : thrown;
    }

    private static void resetFloating(Entity entity) {
        if (entity instanceof EntityPlayerMP player && player.connection != null) {
            player.connection.floatingTickCount = 0;
        }
    }

    private static void report(World world, Entity entity, Vec3d motion, float limbSwing) {
        if (world.isRemote && entity instanceof EntityPlayer) {
            ContraptionClientHooks.reportMotion(entity, motion, true, limbSwing);
        }
    }

    /**
     * How much of a move the world leaves room for, so a structure never pushes an entity into a
     * wall. The rules are the ones {@link Entity#move} walks by, step included.
     */
    private static Vec3d collide(Vec3d movement, Entity entity) {
        AxisAlignedBB box = entity.getEntityBoundingBox();
        Vec3d allowed = collide(movement, entity, box);
        boolean landed = movement.y < 0 && movement.y != allowed.y;
        if (entity.stepHeight <= 0 || !landed
            || movement.x == allowed.x && movement.z == allowed.z) {
            return allowed;
        }

        Vec3d stepped = collide(new Vec3d(movement.x, entity.stepHeight, movement.z), entity, box);
        Vec3d up = collide(new Vec3d(0, entity.stepHeight, 0), entity,
            box.expand(movement.x, 0, movement.z));
        if (up.y < entity.stepHeight) {
            Vec3d across =
                collide(new Vec3d(movement.x, 0, movement.z), entity, box.offset(up)).add(up);
            if (horizontalLengthSquared(across) > horizontalLengthSquared(stepped)) {
                stepped = across;
            }
        }
        if (horizontalLengthSquared(stepped) <= horizontalLengthSquared(allowed)) {
            return allowed;
        }
        return stepped.add(
            collide(new Vec3d(0, movement.y - stepped.y, 0), entity, box.offset(stepped)));
    }

    private static Vec3d collide(Vec3d movement, Entity entity, AxisAlignedBB box) {
        if (movement.equals(Vec3d.ZERO)) {
            return movement;
        }
        List<AxisAlignedBB> obstacles = entity.world.getCollisionBoxes(entity,
            box.expand(movement.x, movement.y, movement.z));

        double y = movement.y;
        for (AxisAlignedBB obstacle : obstacles) {
            y = obstacle.calculateYOffset(box, y);
        }
        box = box.offset(0, y, 0);

        double x = movement.x;
        double z = movement.z;
        boolean zFirst = Math.abs(x) < Math.abs(z);
        for (int pass = 0; pass < 2; pass++) {
            if (zFirst == (pass == 0)) {
                for (AxisAlignedBB obstacle : obstacles) {
                    z = obstacle.calculateZOffset(box, z);
                }
                box = box.offset(0, 0, z);
            } else {
                for (AxisAlignedBB obstacle : obstacles) {
                    x = obstacle.calculateXOffset(box, x);
                }
                box = box.offset(x, 0, 0);
            }
        }
        return new Vec3d(x, y, z);
    }

    private static double horizontalLengthSquared(Vec3d vec) {
        return vec.x * vec.x + vec.z * vec.z;
    }

    /**
     * Whether the structure's next step is blocked. Only the leading faces are tested, since a
     * block with another of its own structure in front of it never touches the world.
     */
    public static boolean collideBlocks(AbstractContraptionEntity contraptionEntity) {
        if (!contraptionEntity.supportsTerrainCollision()) {
            return false;
        }

        World world = contraptionEntity.world;
        Vec3d motion = contraptionEntity.getContraptionMotion();
        if (motion.equals(Vec3d.ZERO)) {
            return false;
        }
        if (!(contraptionEntity.getContraption() instanceof TranslatingContraption contraption)) {
            return false;
        }

        EnumFacing direction =
            EnumFacing.getFacingFromVector((float) motion.x, (float) motion.y, (float) motion.z);
        BlockPos gridPos = contraptionEntity.getBlockPosition();

        // Travelling the positive way along an axis crosses into the next block before the
        // entity's own rounded position does.
        if (direction.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE) {
            gridPos = gridPos.offset(direction);
        }

        if (isCollidingWithWorld(world, contraption, gridPos, direction)) {
            return true;
        }

        AxisAlignedBB bounds = contraptionEntity.getEntityBoundingBox();
        for (ControlledContraptionEntity other : world.getEntitiesWithinAABB(
            ControlledContraptionEntity.class, bounds.grow(1),
            other -> other != contraptionEntity && !other.isDead && other.supportsTerrainCollision())) {
            if (!bounds.offset(motion).intersects(
                other.getEntityBoundingBox().offset(other.getContraptionMotion()))) {
                continue;
            }
            BlockPos offset = gridPos.subtract(other.getBlockPosition());
            for (BlockPos pos : contraption.getOrCreateColliders(world, direction)) {
                if (other.getContraption().getBlocks().containsKey(pos.add(offset))) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean isCollidingWithWorld(World world, TranslatingContraption contraption,
                                               BlockPos anchor, EnumFacing movementDirection) {
        for (BlockPos pos : contraption.getOrCreateColliders(world, movementDirection)) {
            BlockPos colliderPos = pos.add(anchor);
            if (!world.isBlockLoaded(colliderPos)) {
                return true;
            }

            IBlockState collided = world.getBlockState(colliderPos);
            if (collided.getBlock() instanceof BlockCocoa) {
                continue;
            }
            boolean passable = collided.getCollisionBoundingBox(world, colliderPos) == null;
            StructureBlockInfo info = contraption.getBlocks().get(pos);
            if (info == null) {
                continue;
            }

            // An actor that would clear the block anyway is not blocked by it.
            MovementBehaviour behaviour = MovementBehaviour.get(info.state());
            if (behaviour instanceof BlockBreakingMovementBehaviour breaker) {
                if (!passable && !breaker.canBreak(world, colliderPos, collided)) {
                    return true;
                }
                continue;
            }
            if (behaviour instanceof HarvesterMovementBehaviour) {
                if (!passable && !HarvesterLogic.isHarvestable(world, colliderPos, collided)) {
                    return true;
                }
                continue;
            }

            // A pulley's own magnet is below the platform and is pulled up into it by design.
            if (collided.getBlock() == AllBlocks.PULLEY_MAGNET.get()
                && pos.equals(BlockPos.ORIGIN) && movementDirection == EnumFacing.UP) {
                continue;
            }

            if (!passable && !collided.getBlock().isReplaceable(world, colliderPos)) {
                return true;
            }
        }
        return false;
    }

    /** Where the entity's box sits inside the structure, as an offset from where it is now. */
    private static Vec3d worldToLocalTranslation(Entity entity, Vec3d anchor, Matrix3d matrix,
                                                 float yawOffset) {
        Vec3d position = entity.getPositionVector();
        AxisAlignedBB box = entity.getEntityBoundingBox();
        Vec3d centerY = new Vec3d(0, (box.maxY - box.minY) / 2, 0);
        return worldToLocalPos(position.add(centerY), anchor, matrix, yawOffset)
            .subtract(centerY)
            .subtract(position);
    }

    public static Vec3d worldToLocalPos(Vec3d worldPos, Vec3d anchor, Matrix3d matrix,
                                        float yawOffset) {
        Vec3d local = worldPos.subtract(anchor).subtract(VecHelper.CENTER_OF_ORIGIN);
        local = VecHelper.rotate(local, -yawOffset, EnumFacing.Axis.Y);
        return matrix.transform(local).add(VecHelper.CENTER_OF_ORIGIN);
    }

    private static boolean bounceEntity(Entity entity, Vec3d normal,
                                        AbstractContraptionEntity contraptionEntity, double factor) {
        Vec3d contactMotion = contraptionEntity.getContactPointMotion(entity.getPositionVector());
        Vec3d motion = new Vec3d(entity.motionX, entity.motionY, entity.motionZ)
            .subtract(contactMotion);
        Vec3d delta = normal.scale(factor * 2 * motion.dotProduct(normal));
        if (delta.dotProduct(delta) < 0.1F) {
            return false;
        }
        entity.motionX -= delta.x;
        entity.motionY -= delta.y;
        entity.motionZ -= delta.z;
        return true;
    }

    /**
     * Slipping down a tilted surface, which only a structure with vertical rotation has. The new
     * motion follows the surface rather than the normal, so the entity slides instead of sticking.
     */
    private static Vec3d slideAlong(Vec3d entityMotion, Vec3d motionBefore, Vec3d normal,
                                    double slide) {
        double factor = new Vec3d(normal.x, 0, normal.z).length() * 1.25F;
        Vec3d incoming = new Vec3d(0, motionBefore.y * 0.9, 0).add(0, -0.01F, 0);
        Vec3d along = normal.crossProduct(incoming.crossProduct(normal)).normalize();
        return new Vec3d(entityMotion.x * 0.85, 0, entityMotion.z * 0.85)
            .add(along.scale((0.2F + slide) * incoming.length() * factor))
            .add(0, -0.1F - normal.y * 0.125F, 0);
    }

    private static void applyMotion(Entity entity, Vec3d motion) {
        entity.motionX = motion.x;
        entity.motionY = motion.y;
        entity.motionZ = motion.z;
    }

    /** Create reads this off a block tag. Slime and a bed are the only vanilla bouncy blocks. */
    private static double bounceMultiplier(Block block) {
        if (block instanceof BlockSlime) {
            return 0.8D;
        }
        return block instanceof BlockBed ? 0.66D : 0;
    }
}
