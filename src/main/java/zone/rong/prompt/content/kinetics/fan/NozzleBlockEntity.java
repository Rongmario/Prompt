/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.fan;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * A nozzle. It turns the fan behind it into a sphere, so entities are pulled in from or pushed out
 * in every direction.
 *
 * <p>Create's nozzle also throws particles about and blows up when too many entities pile into it.
 * Prompt moves the entities only. See {@code docs/divergences.md}.
 */
public class NozzleBlockEntity extends SmartBlockEntity {

    private final List<Entity> pushingEntities = new ArrayList<>();

    private float range;

    private boolean pushing;

    private BlockPos fanPos;

    public NozzleBlockEntity() {
        this.setLazyTickRate(5);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    @Override
    public void initialize() {
        this.fanPos = this.pos.offset(
            this.getBlockState().getValue(NozzleBlock.FACING).getOpposite());
        super.initialize();
    }

    @Override
    public void tick() {
        super.tick();
        float range = this.calcRange();
        if (this.range != range) {
            this.setRange(range);
        }
        if (range == 0) {
            return;
        }

        Vec3d center = VecHelper.getCenterOf(this.pos);
        for (Iterator<Entity> iterator = this.pushingEntities.iterator(); iterator.hasNext();) {
            Entity entity = iterator.next();
            Vec3d diff = entity.getPositionVector().subtract(center);
            if (!(entity instanceof EntityPlayer) && this.world.isRemote) {
                continue;
            }
            double distance = diff.length();
            if (distance > range || entity.isSneaking()) {
                iterator.remove();
                continue;
            }
            if (!this.pushing && distance < 1.5F) {
                continue;
            }
            float factor = entity instanceof EntityItem ? 1 / 128.0F : 1 / 32.0F;
            Vec3d push = diff.normalize()
                .scale((range - distance) * (this.pushing ? 1 : -1) * factor);
            entity.motionX += push.x;
            entity.motionY += push.y;
            entity.motionZ += push.z;
            entity.fallDistance = 0;
            entity.velocityChanged = true;
        }
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (this.range == 0) {
            return;
        }
        Vec3d center = VecHelper.getCenterOf(this.pos);
        AxisAlignedBB bounds = new AxisAlignedBB(center, center).grow(this.range / 2);
        for (Entity entity : this.world.getEntitiesWithinAABB(Entity.class, bounds)) {
            if (entity.getPositionVector().subtract(center).length() > this.range
                || entity.isSneaking()) {
                continue;
            }
            if (!this.pushingEntities.contains(entity)) {
                this.pushingEntities.add(entity);
            }
        }
        this.pushingEntities.removeIf(entity -> entity.isDead);
    }

    public void setRange(float range) {
        this.range = range;
        if (range == 0) {
            this.pushingEntities.clear();
        }
        this.sendData();
    }

    public float getRange() {
        return this.range;
    }

    public boolean isPushing() {
        return this.pushing;
    }

    private float calcRange() {
        TileEntity blockEntity = this.world.getTileEntity(this.fanPos);
        if (!(blockEntity instanceof EncasedFanBlockEntity fan) || fan.getSpeed() == 0) {
            return 0;
        }
        this.pushing = fan.getAirFlowDirection() == fan.getAirflowOriginSide();
        return fan.airCurrent.getMaxDistance();
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        if (clientPacket) {
            tag.setFloat("Range", this.range);
            tag.setBoolean("Pushing", this.pushing);
        }
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        if (clientPacket) {
            this.range = tag.getFloat("Range");
            this.pushing = tag.getBoolean("Pushing");
        }
    }
}
