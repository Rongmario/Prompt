/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.chainConveyor;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.infrastructure.config.KineticsConfig;
import zone.rong.prompt.infrastructure.network.BlockEntityConfigurationPacket;

/** Strings a chain between two wheels, or cuts one. */
public class ChainConveyorConnectionPacket
    extends BlockEntityConfigurationPacket<ChainConveyorBlockEntity> {

    private BlockPos target;

    private boolean connect;

    public ChainConveyorConnectionPacket() {
        super(ChainConveyorBlockEntity.class);
    }

    public ChainConveyorConnectionPacket(BlockPos pos, BlockPos target, boolean connect) {
        super(ChainConveyorBlockEntity.class, pos);
        this.target = target;
        this.connect = connect;
    }

    @Override
    protected void writeSettings(PacketBuffer buffer) {
        buffer.writeBlockPos(this.target);
        buffer.writeBoolean(this.connect);
    }

    @Override
    protected void readSettings(PacketBuffer buffer) {
        this.target = buffer.readBlockPos();
        this.connect = buffer.readBoolean();
    }

    @Override
    protected double maxRange() {
        return KineticsConfig.MAX_CHAIN_CONVEYOR_LENGTH + 16;
    }

    @Override
    protected void applySettings(EntityPlayer player, ChainConveyorBlockEntity wheel) {
        BlockPos pos = wheel.getPos();
        if (!player.world.isBlockLoaded(this.target)) {
            return;
        }
        TileEntity entity = player.world.getTileEntity(this.target);
        if (!(entity instanceof ChainConveyorBlockEntity other)) {
            return;
        }
        BlockPos offset = this.target.subtract(pos);
        BlockPos back = pos.subtract(this.target);

        if (!this.connect) {
            if (!wheel.getConnections().contains(offset)) {
                return;
            }
            if (!player.capabilities.isCreativeMode) {
                ItemHandlerHelper.giveItemToPlayer(player,
                    AllItems.CHAIN.asStack(ChainConveyorConnections.cost(offset)));
            }
            wheel.chainDestroyed(offset, false, true);
            player.world.playSound(null, player.getPosition(), SoundEvents.BLOCK_METAL_BREAK,
                SoundCategory.BLOCKS, 1.0F, 1.0F);
            other.removeConnection(back);
            wheel.removeConnection(offset);
            return;
        }

        int most = KineticsConfig.MAX_CHAIN_CONVEYOR_CONNECTIONS;
        if (ChainConveyorConnections.validate(pos, this.target) != null
            || wheel.getConnections().contains(offset)
            || wheel.getConnections().size() >= most || other.getConnections().size() >= most) {
            return;
        }
        if (!player.capabilities.isCreativeMode) {
            int cost = ChainConveyorConnections.cost(offset);
            if (!ChainConveyorConnections.hasChains(player, cost)) {
                return;
            }
            ChainConveyorConnections.takeChains(player, cost);
        }
        other.addConnection(back);
        wheel.addConnection(offset);
    }
}
