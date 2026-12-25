/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.belt.behaviour;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.content.kinetics.belt.transport.TransportedItemStack;
import zone.rong.prompt.content.logistics.funnel.AbstractFunnelBlock;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BehaviourType;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * A machine that works on the items of the belt or depot two blocks below it.
 */
public class BeltProcessingBehaviour extends BlockEntityBehaviour {

    public static final BehaviourType<BeltProcessingBehaviour> TYPE = new BehaviourType<>();

    public enum ProcessingResult {
        PASS, HOLD, REMOVE
    }

    private ProcessingCallback onItemEnter = (stack, inventory) -> ProcessingResult.PASS;
    private ProcessingCallback continueProcessing = (stack, inventory) -> ProcessingResult.PASS;

    public BeltProcessingBehaviour(SmartBlockEntity blockEntity) {
        super(blockEntity);
    }

    public BeltProcessingBehaviour whenItemEnters(ProcessingCallback callback) {
        this.onItemEnter = callback;
        return this;
    }

    public BeltProcessingBehaviour whileItemHeld(ProcessingCallback callback) {
        this.continueProcessing = callback;
        return this;
    }

    /** Whether something solid stands between the belt and the machine. A funnel does not count. */
    public static boolean isBlocked(World world, BlockPos processingSpace) {
        BlockPos above = processingSpace.up();
        IBlockState state = world.getBlockState(above);
        return !AbstractFunnelBlock.isFunnel(state)
            && state.getCollisionBoundingBox(world, above) != Block.NULL_AABB;
    }

    public ProcessingResult handleReceivedItem(TransportedItemStack stack,
                                               TransportedItemStackHandlerBehaviour inventory) {
        return this.onItemEnter.apply(stack, inventory);
    }

    public ProcessingResult handleHeldItem(TransportedItemStack stack,
                                           TransportedItemStackHandlerBehaviour inventory) {
        return this.continueProcessing.apply(stack, inventory);
    }

    @Override
    public BehaviourType<?> getType() {
        return TYPE;
    }

    @FunctionalInterface
    public interface ProcessingCallback {

        ProcessingResult apply(TransportedItemStack stack, TransportedItemStackHandlerBehaviour inventory);
    }
}
