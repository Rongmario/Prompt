/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.tunnel;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagIntArray;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.content.kinetics.belt.BeltBlock;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * Which sides of a tunnel are open, and the flap on each. Items are carried by the belt below, so
 * the tunnel itself only forwards that belt's inventory and animates.
 */
public class BeltTunnelBlockEntity extends SmartBlockEntity {

    public final Map<EnumFacing, LerpedFloat> flaps = new EnumMap<>(EnumFacing.class);

    public final Set<EnumFacing> sides = EnumSet.noneOf(EnumFacing.class);

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    @Override
    public void initialize() {
        super.initialize();
        if (!this.world.isRemote) {
            this.updateTunnelConnections();
        }
    }

    public void updateTunnelConnections() {
        this.flaps.clear();
        this.sides.clear();
        IBlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof BeltTunnelBlock)) {
            return;
        }

        for (EnumFacing direction : EnumFacing.Plane.HORIZONTAL) {
            if (direction.getAxis() != state.getValue(BeltTunnelBlock.HORIZONTAL_AXIS)) {
                boolean positive =
                    direction.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE
                        ^ direction.getAxis() == EnumFacing.Axis.Z;
                BeltTunnelBlock.Shape shape = state.getValue(BeltTunnelBlock.SHAPE);
                if (BeltTunnelBlock.isStraight(state)
                    || positive && shape == BeltTunnelBlock.Shape.T_LEFT
                    || !positive && shape == BeltTunnelBlock.Shape.T_RIGHT) {
                    continue;
                }
            }
            this.sides.add(direction);

            // A tunnel or an extended funnel next door covers the flap, so none is drawn.
            IBlockState next = this.world.getBlockState(this.pos.offset(direction));
            if (next.getBlock() instanceof BeltTunnelBlock
                || BeltTunnelBlock.isExtendedFunnel(next, direction.getOpposite())) {
                continue;
            }
            this.flaps.put(direction, createChasingFlap());
        }
        this.sendData();
    }

    public void flap(EnumFacing side, boolean inward) {
        LerpedFloat flap = this.flaps.get(side);
        if (flap == null) {
            return;
        }
        if (this.world.isRemote) {
            flap.setValue(inward ? -1 : 1);
        } else {
            PromptNetwork.sendToClientsTracking(this.world, this.pos,
                new TunnelFlapPacket(this.pos, side, inward));
        }
    }

    @Override
    public void tick() {
        super.tick();
        this.flaps.values().forEach(LerpedFloat::tickChaser);
    }

    private static LerpedFloat createChasingFlap() {
        return LerpedFloat.linear().startWithValue(0.25F)
            .chase(0, 0.05F, LerpedFloat.Chaser.EXP);
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing side) {
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY
            && this.beltBelow() != null || super.hasCapability(capability, side);
    }

    @Override
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing side) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            TileEntity belt = this.beltBelow();
            return belt == null ? null : belt.getCapability(capability, EnumFacing.UP);
        }
        return super.getCapability(capability, side);
    }

    @Nullable
    private TileEntity beltBelow() {
        return this.world.getBlockState(this.pos.down()).getBlock() instanceof BeltBlock
            ? this.world.getTileEntity(this.pos.down()) : null;
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setTag("Flaps", writeFacings(this.flaps.keySet()));
        tag.setTag("Sides", writeFacings(this.sides));
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        Set<EnumFacing> newFlaps = readFacings(tag, "Flaps");
        this.sides.clear();
        this.sides.addAll(readFacings(tag, "Sides"));
        for (EnumFacing direction : EnumFacing.values()) {
            if (!newFlaps.contains(direction)) {
                this.flaps.remove(direction);
            } else if (!this.flaps.containsKey(direction)) {
                this.flaps.put(direction, createChasingFlap());
            }
        }
    }

    private static NBTTagIntArray writeFacings(Set<EnumFacing> facings) {
        int[] indices = new int[facings.size()];
        int index = 0;
        for (EnumFacing facing : facings) {
            indices[index++] = facing.getIndex();
        }
        return new NBTTagIntArray(indices);
    }

    private static Set<EnumFacing> readFacings(NBTTagCompound tag, String key) {
        Set<EnumFacing> facings = EnumSet.noneOf(EnumFacing.class);
        for (int index : tag.getIntArray(key)) {
            facings.add(EnumFacing.byIndex(index));
        }
        return facings;
    }
}
