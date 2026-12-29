/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.fan;

import net.minecraft.entity.player.EntityPlayerMP;
import zone.rong.prompt.client.AirFlowParticle;
import zone.rong.prompt.client.AirCurrentSounds;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.init.Blocks;
import net.minecraft.block.state.IBlockState;
import net.minecraft.block.BlockLeaves;
import net.minecraft.block.BlockFence;
import net.minecraft.block.Block;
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
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.content.kinetics.belt.transport.TransportedItemStack;
import zone.rong.prompt.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import zone.rong.prompt.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import zone.rong.prompt.content.decoration.copycat.CopycatBlockEntity;
import zone.rong.prompt.content.decoration.palettes.MetalBarsBlock;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.processing.burner.BlazeBurnerBlock;
import zone.rong.prompt.content.processing.burner.LitBlazeBurnerBlock;
import zone.rong.prompt.infrastructure.config.ClientConfig;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/**
 * The column of moving air in front of a fan.
 *
 * <p>The column is cut into segments, each knowing which processing type applies over it, so an
 * item blown over water and then over lava is washed before it is smelted. Segments are rebuilt
 * when the fan's speed changes or a block in the column does.
 *
 * <p>Create draws the current with a particle of its own; this uses vanilla particles chosen by
 * segment.
 */
public class AirCurrent {

    private static final float MAX_ACCELERATION = 5.0F;

    private final EncasedFanBlockEntity source;
    private final List<Segment> segments = new ArrayList<>();
    private final List<Entity> caught = new ArrayList<>();
    private final List<AffectedHandler> handlers = new ArrayList<>();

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

    private record AffectedHandler(TransportedItemStackHandlerBehaviour handler, FanProcessingType type) {}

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
        float factor = Math.min(speed / KineticsConfig.FAN_ROTATION_ARGMAX, 1.0F);
        float target = this.source.getSpeed() > 0 ? KineticsConfig.FAN_PUSH_DISTANCE
            : KineticsConfig.FAN_PULL_DISTANCE;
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
     * How far the air reaches before something solid stops it. A partial block lets it in as far as
     * its shape starts, and a shape with a hole through it lets it pass.
     */
    public static float flowLimit(World world, BlockPos start, float max, EnumFacing facing) {
        List<AxisAlignedBB> boxes = new ArrayList<>();
        for (int offset = 0; offset < max; offset++) {
            BlockPos pos = start.offset(facing, offset + 1);
            if (!world.isBlockLoaded(pos)) {
                return offset;
            }

            IBlockState state = world.getBlockState(pos);
            // A copycat counts as what it wears, and an empty one as the copycat base.
            IBlockState worn = state;
            if (world.getTileEntity(pos) instanceof CopycatBlockEntity copycat) {
                worn = copycat.hasMaterial() ? copycat.getMaterial()
                    : AllBlocks.COPYCAT_BASE.getDefaultState();
            }
            if (alwaysPasses(worn)) {
                continue;
            }
            boxes.clear();
            state.addCollisionBoxToList(world, pos, new AxisAlignedBB(pos), boxes, null, false);
            if (boxes.isEmpty()) {
                continue;
            }
            if (state.isFullCube()) {
                return offset;
            }
            double depth = depthOf(boxes, pos, facing);
            if (depth != Double.POSITIVE_INFINITY) {
                return (float) Math.min(offset + depth + 1 / 32.0D, max);
            }
        }
        return max;
    }

    private static boolean alwaysPasses(IBlockState state) {
        Block block = state.getBlock();
        return block instanceof BlazeBurnerBlock || block instanceof LitBlazeBurnerBlock
            || block instanceof MetalBarsBlock || block instanceof BlockFence || block instanceof BlockLeaves
            || block == Blocks.IRON_BARS || block == AllBlocks.SAIL_FRAME.get()
            || block == AllBlocks.COPYCAT_BASE.get();
    }

    private static final double[][] DEPTH_TESTS =
        { { 0.25D, 0.25D }, { 0.25D, 0.75D }, { 0.5D, 0.5D }, { 0.75D, 0.25D }, { 0.75D, 0.75D } };

    /** The deepest the air gets at five spots across the face, or infinity when one is open right through. */
    private static double depthOf(List<AxisAlignedBB> boxes, BlockPos pos, EnumFacing facing) {
        EnumFacing.Axis axis = facing.getAxis();
        double deepest = 0;
        for (double[] test : DEPTH_TESTS) {
            double nearest = Double.POSITIVE_INFINITY;
            for (AxisAlignedBB world : boxes) {
                AxisAlignedBB box = world.offset(-pos.getX(), -pos.getY(), -pos.getZ());
                boolean covers = switch (axis) {
                    case X -> covers(box.minY, box.maxY, test[0]) && covers(box.minZ, box.maxZ, test[1]);
                    case Y -> covers(box.minX, box.maxX, test[0]) && covers(box.minZ, box.maxZ, test[1]);
                    case Z -> covers(box.minX, box.maxX, test[0]) && covers(box.minY, box.maxY, test[1]);
                };
                if (!covers) {
                    continue;
                }
                double entry = facing.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE
                    ? switch (axis) {
                        case X -> box.minX;
                        case Y -> box.minY;
                        case Z -> box.minZ;
                    }
                    : 1 - switch (axis) {
                        case X -> box.maxX;
                        case Y -> box.maxY;
                        case Z -> box.maxZ;
                    };
                nearest = Math.min(nearest, entry);
            }
            if (nearest == Double.POSITIVE_INFINITY) {
                return nearest;
            }
            deepest = Math.max(deepest, nearest);
        }
        return deepest;
    }

    private static boolean covers(double min, double max, double at) {
        return min <= at && at <= max;
    }

    /** The belts and depots inside a sideways current, or just under it. */
    private void findHandlers() {
        this.handlers.clear();
        World world = this.source.getWorld();
        int limit = MathHelper.ceil(this.maxDistance);
        for (int offset = 1; offset <= limit; offset++) {
            for (int below = 0; below < (this.direction.getAxis().isVertical() ? 1 : 2); below++) {
                BlockPos pos = this.source.getPos().offset(this.direction, offset).down(below);
                TransportedItemStackHandlerBehaviour handler =
                    BlockEntityBehaviour.get(world, pos, TransportedItemStackHandlerBehaviour.TYPE);
                if (handler == null) {
                    continue;
                }
                FanProcessingType type = FanProcessingType.getAt(world, pos);
                if (type == null) {
                    type = this.typeAt(offset - 0.5F);
                }
                if (type != null) {
                    this.handlers.add(new AffectedHandler(handler, type));
                }
            }
        }
    }

    private void tickHandlers(World world) {
        for (AffectedHandler affected : this.handlers) {
            FanProcessingType type = affected.type();
            BlockPos pos = affected.handler().getPos();
            affected.handler().handleProcessingOnAllItems(transported -> {
                if (world.isRemote) {
                    type.spawnProcessingParticles(world, new Vec3d(pos.getX() + 0.5D, pos.getY() + 0.75D,
                        pos.getZ() + 0.5D));
                    return null;
                }
                return this.processTransported(transported, type, world);
            });
        }
    }

    private @Nullable TransportedResult processTransported(TransportedItemStack transported,
                                                           FanProcessingType type, World world) {
        if (transported.processedBy != type) {
            transported.processedBy = type;
            int stackModifier = (transported.stack.getCount() - 1) / 16 + 1;
            transported.processingTime = type.canProcess(transported.stack, world)
                ? KineticsConfig.FAN_PROCESSING_TIME * stackModifier + 1 : -1;
            return null;
        }
        if (transported.processingTime < 0 || transported.processingTime-- > 0) {
            return null;
        }
        List<ItemStack> results = type.process(transported.stack, world);
        if (results == null) {
            return null;
        }
        this.awardProcessing();
        return new TransportedResult(results.stream().map(stack -> {
            TransportedItemStack output = transported.getSimilar();
            output.stack = stack;
            return output;
        }).toList(), null);
    }

    public void findEntities() {
        this.caught.clear();
        this.handlers.clear();
        if (this.maxDistance < 0.25F || this.source.getWorld() == null) {
            return;
        }
        this.findHandlers();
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
        this.tickHandlers(world);
    }

    /** A wisp at the end the air starts from, which finds its own way along the column. */
    private void spawnParticles(World world) {
        if (world.rand.nextFloat() >= ClientConfig.FAN_PARTICLE_DENSITY) {
            return;
        }
        float offset = this.pushing ? 0.5F : this.maxDistance + 0.5F;
        BlockPos pos = this.source.getPos();
        AirFlowParticle.spawn(world, this.source, new Vec3d(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D)
            .add(this.direction.getXOffset() * offset, this.direction.getYOffset() * offset,
                this.direction.getZOffset() * offset));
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
            if (world.isRemote) {
                AirCurrentSounds.push(entity);
            }

            float distance = (float) Math.abs(
                alignedDistance(entity.getPositionVector(), face, this.direction));
            FanProcessingType type = this.typeAt(distance);
            if (type == null) {
                continue;
            }

            if (entity instanceof EntityItem itemEntity) {
                if (world.isRemote) {
                    if (type.canProcess(itemEntity.getItem(), world)) {
                        type.spawnProcessingParticles(world, itemEntity.getPositionVector());
                    }
                } else {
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
        if (entity instanceof EntityPlayerMP player) {
            // Or the server kicks a player for flying who is only held up by the air.
            player.connection.floatingTickCount = 0;
        }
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
            processing.setInteger("Time", KineticsConfig.FAN_PROCESSING_TIME * stackModifier);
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
        this.awardProcessing();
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

    private void awardProcessing() {
        if (this.source instanceof EncasedFanBlockEntity fan) {
            fan.award(AllAdvancements.FAN_PROCESSING);
        }
    }

    public @Nullable FanProcessingType typeAt(float distance) {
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
