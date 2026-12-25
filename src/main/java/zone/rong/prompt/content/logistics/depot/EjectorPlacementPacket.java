/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.depot;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;

import zone.rong.prompt.infrastructure.network.BlockEntityConfigurationPacket;

/** The landing spot the player picked, as the ejector's facing and throw distances. */
public class EjectorPlacementPacket extends BlockEntityConfigurationPacket<EjectorBlockEntity> {

    private int horizontal;
    private int vertical;
    private EnumFacing facing = EnumFacing.NORTH;

    public EjectorPlacementPacket() {
        super(EjectorBlockEntity.class);
    }

    public EjectorPlacementPacket(BlockPos pos, int horizontal, int vertical, EnumFacing facing) {
        super(EjectorBlockEntity.class, pos);
        this.horizontal = horizontal;
        this.vertical = vertical;
        this.facing = facing;
    }

    @Override
    protected void writeSettings(PacketBuffer buffer) {
        buffer.writeVarInt(this.horizontal);
        buffer.writeVarInt(this.vertical);
        buffer.writeByte(this.facing.getIndex());
    }

    @Override
    protected void readSettings(PacketBuffer buffer) {
        this.horizontal = buffer.readVarInt();
        this.vertical = buffer.readVarInt();
        this.facing = EnumFacing.byIndex(buffer.readByte());
    }

    @Override
    protected void applySettings(EntityPlayer player, EjectorBlockEntity ejector) {
        if (!this.facing.getAxis().isHorizontal()) {
            return;
        }
        ejector.setTarget(this.horizontal, this.vertical);
        IBlockState state = ejector.getBlockState();
        if (state.getBlock() instanceof EjectorBlock) {
            EjectorBlockEntity.switchToBlockState(player.world, ejector.getPos(),
                state.withProperty(EjectorBlock.HORIZONTAL_FACING, this.facing));
        }
    }
}
