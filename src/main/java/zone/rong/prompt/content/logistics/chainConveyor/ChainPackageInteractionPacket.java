/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.chainConveyor;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.content.logistics.box.PackageItem;
import zone.rong.prompt.infrastructure.config.KineticsConfig;
import zone.rong.prompt.infrastructure.network.BlockEntityConfigurationPacket;

/** Hangs the held package on a wheel or chain, or takes one off it. */
public class ChainPackageInteractionPacket
    extends BlockEntityConfigurationPacket<ChainConveyorBlockEntity> {

    /** The chain towards a neighbour, or the origin for the wheel itself. */
    private BlockPos connection;

    private float chainPosition;

    private boolean take;

    public ChainPackageInteractionPacket() {
        super(ChainConveyorBlockEntity.class);
    }

    public ChainPackageInteractionPacket(BlockPos pos, BlockPos connection, float chainPosition,
                                         boolean take) {
        super(ChainConveyorBlockEntity.class, pos);
        this.connection = connection;
        this.chainPosition = chainPosition;
        this.take = take;
    }

    @Override
    protected void writeSettings(PacketBuffer buffer) {
        buffer.writeBlockPos(this.connection);
        buffer.writeFloat(this.chainPosition);
        buffer.writeBoolean(this.take);
    }

    @Override
    protected void readSettings(PacketBuffer buffer) {
        this.connection = buffer.readBlockPos();
        this.chainPosition = buffer.readFloat();
        this.take = buffer.readBoolean();
    }

    @Override
    protected double maxRange() {
        return KineticsConfig.MAX_CHAIN_CONVEYOR_LENGTH + 16;
    }

    @Override
    protected void applySettings(EntityPlayer player, ChainConveyorBlockEntity wheel) {
        ItemStack held = player.getHeldItemMainhand();
        if (this.take) {
            ItemStack box = wheel.takePackage(this.connection, this.chainPosition);
            if (box.isEmpty()) {
                return;
            }
            if (held.isEmpty()) {
                player.setHeldItem(EnumHand.MAIN_HAND, box);
            } else {
                ItemHandlerHelper.giveItemToPlayer(player, box);
            }
            return;
        }

        if (!PackageItem.isPackage(held) || !wheel.canAcceptPackagesFor(this.connection)) {
            return;
        }
        ItemStack box = held.copy();
        box.setCount(1);
        wheel.addPackage(new ChainConveyorPackage(this.chainPosition, box), this.connection);
        if (!player.capabilities.isCreativeMode) {
            held.shrink(1);
        }
    }
}
