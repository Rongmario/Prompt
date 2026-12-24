/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.fan;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.content.processing.burner.BlazeBurnerBlock;
import zone.rong.prompt.content.processing.burner.LitBlazeBurnerBlock;

/**
 * The column of moving air in front of a fan.
 *
 * <p>The column is cut into segments, each knowing which processing type applies over it, so an
 * item blown over water and then over lava is washed before it is smelted. Segments are rebuilt
 * when the fan's speed changes or a block in the column does.
 *
 * <p>Create pushes items on belts through the current as well, through its transported item
 * handler behaviour. That is not ported, so only loose entities are affected. Create also draws
 * the current with a particle of its own; this uses vanilla particles chosen by segment. See
 * {@code docs/divergences.md}.
 */
public class AirCurrent {

    /** Create's config defaults: three blocks at a standstill, out to these at full tilt. */
    private static final float ROTATION_ARGMAX = 256.0F;
    private static final float PUSH_DISTANCE = 20.0F;
    private static final float PULL_DISTANCE = 20.0F;

    private static final float MAX_ACCELERATION = 5.0F;

    private final EncasedFanBlockEntity source;
    private final List<Segment> segments = new ArrayList<>();
    private final List<Entity> caught = new ArrayList<>();

    private AxisAlignedBB bounds = new AxisAlignedBB(0, 0, 0, 0, 0, 0);
    private @Nullable EnumFacing direction;
    private boolean pushing;
    private float maxDistance;

    public AirCurrent(EncasedFanBlockEntity source) {
        this.source = source;
    }

    /** A stretch of the column with one processing type, in blocks from the fan's face. */
    private static final class Segment {

        private float start;
        private float end;
        private @Nullable FanProcessingType type;
    }

    public float getMaxDistance() {
        return this.maxDistance;
    }

    public boolean isPushing() {
        return this.pushing;
    }

    public @Nullable EnumFacing getDirection() {
        return this.direction;
    }

    public AxisAlignedBB getBounds() {
        return this.bounds;
    }

    /**
     * Create's curve: the reach grows from three blocks towards the configured maximum as the
     * speed approaches 256.
     */
    private float reach() {
        float speed = Math.abs(this.source.getSpeed());
        float factor = Math.min(speed / ROTATION_ARGMAX, 1.0F);
        float target = this.source.getSpeed() > 0 ? PUSH_DISTANCE : PULL_DISTANCE;
        return 3.0F + (target - 3.0F) * factor;
    }

    public void rebuild() {
        this.segments.clear();

        if (this.source.getSpeed() == 0) {
            this.maxDistance = 0;
            this.bounds = new AxisAlignedBB(0, 0, 0, 0, 0, 0);
            return;
        }

        World world = this.source.getWorld();
        BlockPos start = this.source.getPos();
        this.direction = this.source.getAirflowOriginSide();
        this.pushing = this.source.getAirFlowDirection() == this.direction;
        this.maxDistance = flowLimit(world, start, this.reach(), this.direction);

        this.buildSegments(world, start);
        this.buildBounds(start);
    }

    /**
     * Walked from the fan outwards whichever way the air moves, so a type picked up early carries
     * over the blocks after it.
     */
    private void buildSegments(World world, BlockPos start) {
        int limit = Math.max(1, MathHelper.ceil(this.maxDistance));
        int from = this.pushing ? 1 : limit;
        int to = this.pushing ? limit : 1;
        int step = this.pushing ? 1 : -1;
        int edge = this.pushing ? -1 : 0;

        Segment current = null;
        FanProcessingType type = null;

        for (int offset = from; offset * step <= to * step; offset += step) {
            FanProcessingType found = FanProcessingType.getAt(world, start.offset(this.direction, offset));
            if (found != null) {
                type = found;
            }

            if (current == null) {
                current = new Segment();
                current.start = offset + edge;
                current.type = type;
            } else if (current.type != type) {
                current.end = offset + edge;
                this.segments.add(current);
                current = new Segment();
                current.start = offset + edge;
                current.type = type;
            }
        }

        if (current != null) {
            current.end = to + step + edge;
            this.segments.add(current);
        }
    }

    private void buildBounds(BlockPos start) {
        if (this.maxDistance < 0.25F) {
            this.bounds = new AxisAlignedBB(0, 0, 0, 0, 0, 0);
            return;
        }

        float factor = this.maxDistance - 1;
        AxisAlignedBB first = new AxisAlignedBB(start.offset(this.direction));
        double x = this.direction.getXOffset() * factor;
        double y = this.direction.getYOffset() * factor;
        double z = this.direction.getZOffset() * factor;

        this.bounds = factor > 0 ? first.expand(x, y, z) : first.contract(x, y, z).offset(x, y, z);
    }

    /**
     * How far the air reaches before something solid stops it. A block whose collision shape is
     * empty is passed through.
     */
    private static float flowLimit(World world, BlockPos start, float max, EnumFacing facing) {
        for (int offset = 0; offset < max; offset++) {
            BlockPos pos = start.offset(facing, offset + 1);
            if (!world.isBlockLoaded(pos)) {
                return offset;
            }

            net.minecraft.block.state.IBlockState state = world.getBlockState(pos);
            if (state.getCollisionBoundingBox(world, pos) == null
                || state.getBlock() instanceof BlazeBurnerBlock
                || state.getBlock() instanceof LitBlazeBurnerBlock) {
                continue;
            }
            if (state.isFullCube()) {
                return offset;
            }
            // A partial block eats part of the span rather than all of it.
            return Math.min(offset + 1.0F, max);
        }
        return max;
    }

    public void findEntities() {
        this.caught.clear();
        if (this.maxDistance < 0.25F || this.source.getWorld() == null) {
            return;
        }
        this.caught.addAll(this.source.getWorld().getEntitiesWithinAABB(Entity.class, this.bounds));
    }

    public void tick() {
        if (this.direction == null) {
            this.rebuild();
        }
        World world = this.source.getWorld();
        if (world == null || this.maxDistance < 0.25F) {
            return;
        }

        if (world.isRemote) {
            this.spawnParticles(world);
        }
        this.tickEntities(world);
    }

    /**
     * One particle per tick somewhere along the column, coloured by whatever that stretch does.
     */
    private void spawnParticles(World world) {
        if (world.rand.nextFloat() > 0.5F) {
            return;
        }

        float distance = 0.5F + world.rand.nextFloat() * this.maxDistance;
        BlockPos pos = this.source.getPos();
        Vec3d at = new Vec3d(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D)
            .add(this.direction.getXOffset() * distance, this.direction.getYOffset() * distance,
                this.direction.getZOffset() * distance);

        FanProcessingType type = this.typeAt(distance - 0.5F);
        EnumFacing flow = this.pushing ? this.direction : this.direction.getOpposite();
        double speed = 0.25D;

        world.spawnParticle(type == null ? net.minecraft.util.EnumParticleTypes.CLOUD : type.getParticle(),
            at.x, at.y, at.z,
            flow.getXOffset() * speed, flow.getYOffset() * speed, flow.getZOffset() * speed);
    }

    private void tickEntities(World world) {
        float speed = Math.abs(this.source.getSpeed());
        BlockPos pos = this.source.getPos();
        Vec3d center = new Vec3d(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);
        Vec3d face = center.add(new Vec3d(this.direction.getDirectionVec()).scale(0.5D));
        EnumFacing flow = this.pushing ? this.direction : this.direction.getOpposite();

        for (Iterator<Entity> iterator = this.caught.iterator(); iterator.hasNext();) {
            Entity entity = iterator.next();
            if (!entity.isEntityAlive() || !entity.getEntityBoundingBox().intersects(this.bounds)
                || isCreativeFlying(entity)) {
                iterator.remove();
                continue;
            }

            this.accelerate(entity, center, flow, speed);

            float distance = (float) Math.abs(
                alignedDistance(entity.getPositionVector(), face, this.direction));
            FanProcessingType type = this.typeAt(distance);
            if (type == null) {
                continue;
            }

            if (entity instanceof EntityItem itemEntity) {
                if (!world.isRemote) {
                    this.processItem(itemEntity, type, world);
                }
                continue;
            }
            type.affectEntity(entity, world);
        }
    }

    /**
     * Create's falloff: the push is divided by how far along the column the entity is, so the air
     * is strongest at the fan. Sneaking cuts it to an eighth.
     */
    private void accelerate(Entity entity, Vec3d center, EnumFacing flow, float speed) {
        double distance = entity.getPositionVector().distanceTo(center);
        float sneakModifier = entity.isSneaking() ? 4096.0F : 512.0F;
        float acceleration = (float) (speed / sneakModifier / (distance / this.maxDistance));

        double motionX = MathHelper.clamp(flow.getXOffset() * acceleration - entity.motionX,
            -MAX_ACCELERATION, MAX_ACCELERATION);
        double motionY = MathHelper.clamp(flow.getYOffset() * acceleration - entity.motionY,
            -MAX_ACCELERATION, MAX_ACCELERATION);
        double motionZ = MathHelper.clamp(flow.getZOffset() * acceleration - entity.motionZ,
            -MAX_ACCELERATION, MAX_ACCELERATION);

        entity.motionX += motionX / 8.0D;
        entity.motionY += motionY / 8.0D;
        entity.motionZ += motionZ / 8.0D;
        entity.fallDistance = 0;
    }

    /**
     * An item has to stay in the current for a while before it changes, counted down in its own
     * persistent tag so it survives leaving and re-entering.
     */
    private void processItem(EntityItem itemEntity, FanProcessingType type, World world) {
        NBTTagCompound data = itemEntity.getEntityData();
        NBTTagCompound processing = data.getCompoundTag("PromptFanProcessing");

        if (processing.getInteger("Type") - 1 != type.ordinal()) {
            if (!type.canProcess(itemEntity.getItem(), world)) {
                processing.setInteger("Type", type.ordinal() + 1);
                processing.setInteger("Time", -1);
                data.setTag("PromptFanProcessing", processing);
                return;
            }
            int stackModifier = (itemEntity.getItem().getCount() - 1) / 16 + 1;
            processing.setInteger("Type", type.ordinal() + 1);
            processing.setInteger("Time", FanProcessingType.PROCESSING_TIME * stackModifier);
            data.setTag("PromptFanProcessing", processing);
            return;
        }

        int time = processing.getInteger("Time");
        if (time < 0) {
            return;
        }
        if (time > 0) {
            processing.setInteger("Time", time - 1);
            data.setTag("PromptFanProcessing", processing);
            return;
        }

        List<ItemStack> results = type.process(itemEntity.getItem(), world);
        data.removeTag("PromptFanProcessing");
        if (results == null) {
            return;
        }
        if (results.isEmpty()) {
            itemEntity.setDead();
            return;
        }

        itemEntity.setItem(results.get(0));
        for (int index = 1; index < results.size(); index++) {
            EntityItem extra = new EntityItem(world, itemEntity.posX, itemEntity.posY, itemEntity.posZ,
                results.get(index));
            extra.motionX = itemEntity.motionX;
            extra.motionY = itemEntity.motionY;
            extra.motionZ = itemEntity.motionZ;
            world.spawnEntity(extra);
        }
    }

    private @Nullable FanProcessingType typeAt(float distance) {
        for (Segment segment : this.segments) {
            if (distance >= Math.min(segment.start, segment.end)
                && distance <= Math.max(segment.start, segment.end)) {
                return segment.type;
            }
        }
        return null;
    }

    /** Distance along one axis only, so a wide column measures depth rather than diagonal. */
    private static double alignedDistance(Vec3d position, Vec3d from, EnumFacing facing) {
        return switch (facing.getAxis()) {
            case X -> position.x - from.x;
            case Y -> position.y - from.y;
            case Z -> position.z - from.z;
        };
    }

    private static boolean isCreativeFlying(Entity entity) {
        return entity instanceof EntityPlayer player && player.isCreative()
            && player.capabilities.isFlying;
    }
}
