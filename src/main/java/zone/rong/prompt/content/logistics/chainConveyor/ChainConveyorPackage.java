/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.chainConveyor;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.Vec3d;

/** One package on a wheel or on a chain. */
public final class ChainConveyorPackage {

    private static final AtomicInteger NET_IDS = new AtomicInteger();

    /** How long a swing is remembered after the last wheel to hold the box lets go. */
    private static final int SWING_TIMEOUT = 30;

    /** Client only. Every sync makes new package objects, so the swing is kept by id. */
    private static final Map<Integer, Swing> SWINGS = new HashMap<>();

    private static long sweptAt;

    public final ItemStack item;

    public final int netId;

    /** Degrees round a wheel, or blocks along a chain. */
    public float chainPosition;

    public Vec3d worldPosition;

    public float yaw;

    boolean justFlipped;

    public ChainConveyorPackage(float chainPosition, ItemStack item) {
        this(chainPosition, item, NET_IDS.incrementAndGet());
    }

    private ChainConveyorPackage(float chainPosition, ItemStack item, int netId) {
        this.chainPosition = chainPosition;
        this.item = item;
        this.netId = netId;
    }

    NBTTagCompound write(boolean clientPacket) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setFloat("Position", this.chainPosition);
        tag.setTag("Item", this.item.writeToNBT(new NBTTagCompound()));
        if (clientPacket) {
            tag.setInteger("NetID", this.netId);
        }
        return tag;
    }

    static ChainConveyorPackage read(NBTTagCompound tag) {
        float position = tag.getFloat("Position");
        ItemStack item = new ItemStack(tag.getCompoundTag("Item"));
        return tag.hasKey("NetID")
            ? new ChainConveyorPackage(position, item, tag.getInteger("NetID"))
            : new ChainConveyorPackage(position, item);
    }

    /** Where the box hangs on the client, or null before its first tick there. */
    public Swing swing() {
        return SWINGS.get(this.netId);
    }

    /** Lets the box trail after the point of the chain it hangs from. */
    void tickSwing(long time, boolean reversed) {
        if (time != sweptAt) {
            sweptAt = time;
            SWINGS.values().removeIf(swing -> Math.abs(time - swing.lastTick) > SWING_TIMEOUT);
        }

        Vec3d target = this.worldPosition.subtract(0, 9 / 16.0D, 0);
        Swing swing = SWINGS.computeIfAbsent(this.netId, id -> new Swing(target, this.yaw));
        if (swing.lastTick == time) {
            return;
        }
        swing.lastTick = time;
        swing.prevTarget = swing.target;
        swing.prevPos = swing.pos;
        swing.prevYaw = swing.yaw;
        swing.flipped = reversed;

        if (swing.pos.squareDistanceTo(this.worldPosition) > 1.5D * 1.5D) {
            swing.pos = this.worldPosition
                .add(swing.pos.subtract(this.worldPosition).normalize().scale(1.5D));
        }
        swing.motion = swing.motion.add(0, -0.25D, 0).scale(0.75D)
            .add(this.worldPosition.subtract(swing.pos).scale(0.25D));
        swing.pos = swing.pos.add(swing.motion);
        swing.target = target;
        swing.yaw = swing.yaw + shortestTurn(swing.yaw, this.yaw) * 0.25F;
    }

    private static float shortestTurn(float from, float to) {
        return ((to - from) % 360 + 540) % 360 - 180;
    }

    public static final class Swing {

        public Vec3d pos;

        public Vec3d prevPos;

        public Vec3d target;

        public Vec3d prevTarget;

        public float yaw;

        public float prevYaw;

        public boolean flipped;

        private Vec3d motion = Vec3d.ZERO;

        private long lastTick = Long.MIN_VALUE;

        private Swing(Vec3d target, float yaw) {
            this.pos = this.prevPos = this.target = this.prevTarget = target;
            this.yaw = this.prevYaw = yaw;
        }
    }
}
