/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.decoration.placard;

import java.util.List;
import java.util.Random;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * A placard. It shows one item in a frame and sends a pulse when it is shown a match for it.
 */
public class PlacardBlockEntity extends SmartBlockEntity {

    public static final int PULSE_TICKS = 19;

    private ItemStack heldItem = ItemStack.EMPTY;

    private int poweredTicks;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    public ItemStack getHeldItem() {
        return this.heldItem;
    }

    public void setHeldItem(ItemStack heldItem) {
        this.heldItem = heldItem;
        this.notifyUpdate();
    }

    public boolean isPowered() {
        return this.poweredTicks > 0;
    }

    public void pulse() {
        this.setPoweredTicks(PULSE_TICKS);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.world.isRemote || this.poweredTicks == 0) {
            return;
        }
        this.poweredTicks--;
        if (this.poweredTicks == 0) {
            this.setPoweredTicks(0);
        }
    }

    private void setPoweredTicks(int ticks) {
        this.poweredTicks = ticks;
        this.notifyUpdate();
        PlacardBlock.updateNeighbours(this.getBlockState(), this.world, this.pos);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setTag("HeldItem", this.heldItem.writeToNBT(new NBTTagCompound()));
        tag.setInteger("PoweredTicks", this.poweredTicks);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        int previousTicks = this.poweredTicks;
        this.heldItem = new ItemStack(tag.getCompoundTag("HeldItem"));
        this.poweredTicks = tag.getInteger("PoweredTicks");
        if (clientPacket && previousTicks < this.poweredTicks) {
            this.spawnParticles();
        }
    }

    /** A ring of dust flat against the block the placard hangs on. */
    private void spawnParticles() {
        IBlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof PlacardBlock)) {
            return;
        }
        Vec3d normal = new Vec3d(PlacardBlock.getConnectedDirection(state).getDirectionVec());
        Vec3d centre = VecHelper.getCenterOf(this.pos).subtract(normal.scale(0.45D));
        Random random = this.world.rand;
        for (int i = 0; i < 10; i++) {
            Vec3d spread = new Vec3d(random.nextDouble() - 0.5D, random.nextDouble() - 0.5D,
                random.nextDouble() - 0.5D);
            Vec3d at = spread.subtract(VecHelper.project(spread, normal)).normalize().scale(0.45D)
                .add(centre);
            this.world.spawnParticle(EnumParticleTypes.REDSTONE, at.x, at.y, at.z, 1.0D, 0.2D, 0.0D);
        }
    }
}
