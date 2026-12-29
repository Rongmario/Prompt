/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.wrench;

import java.util.List;
import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockHopper;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.base.HorizontalAxisKineticBlock;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.content.kinetics.transmission.sequencer.SequencedGearshiftBlock;
import zone.rong.prompt.content.redstone.DirectedDirectionalBlock;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** The state picked in the wrench's rotation menu. */
public class RadialWrenchPacket extends PromptPacket {

    /** The properties the menu may change. */
    public static final List<IProperty<?>> ROTATIONS = List.of(
        RotatedPillarKineticBlock.AXIS, DirectionalKineticBlock.FACING, HorizontalAxisKineticBlock.HORIZONTAL_AXIS,
        HorizontalKineticBlock.HORIZONTAL_FACING, BlockHopper.FACING, DirectedDirectionalBlock.TARGET,
        SequencedGearshiftBlock.VERTICAL);

    private BlockPos pos;
    private int state;

    public RadialWrenchPacket() {}

    public RadialWrenchPacket(BlockPos pos, IBlockState state) {
        this.pos = pos;
        this.state = Block.getStateId(state);
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeBlockPos(this.pos);
        buffer.writeVarInt(this.state);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.pos = buffer.readBlockPos();
        this.state = buffer.readVarInt();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender == null || sender.getHeldItemMainhand().getItem() != AllItems.WRENCH.get()
            || !sender.isAllowEdit() || !sender.world.isBlockLoaded(this.pos)
            || sender.getDistanceSq(this.pos) > 64) {
            return;
        }
        IBlockState current = sender.world.getBlockState(this.pos);
        IBlockState picked = Block.getStateById(this.state);
        if (picked.getBlock() != current.getBlock()) {
            return;
        }
        // Only the turning properties are taken from the client.
        IBlockState turned = current;
        for (IProperty<?> property : ROTATIONS) {
            if (current.getPropertyKeys().contains(property)) {
                turned = take(turned, picked, property);
            }
        }
        if (turned != current) {
            KineticBlockEntity.switchToBlockState(sender.world, this.pos, turned);
            IWrenchable.playRotateSound(sender.world, this.pos);
        }
    }

    private static <T extends Comparable<T>> IBlockState take(IBlockState into, IBlockState from, IProperty<T> property) {
        return into.withProperty(property, from.getValue(property));
    }
}
