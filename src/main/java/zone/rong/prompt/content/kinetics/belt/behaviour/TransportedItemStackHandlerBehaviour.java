/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.belt.behaviour;

import java.util.List;
import java.util.function.Function;

import javax.annotation.Nullable;

import net.minecraft.item.ItemStack;
import zone.rong.prompt.content.kinetics.belt.transport.TransportedItemStack;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BehaviourType;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * Lets a machine replace the items a belt or a depot carries.
 */
public class TransportedItemStackHandlerBehaviour extends BlockEntityBehaviour {

    public static final BehaviourType<TransportedItemStackHandlerBehaviour> TYPE = new BehaviourType<>();

    private final ProcessingCallback processingCallback;

    public TransportedItemStackHandlerBehaviour(SmartBlockEntity blockEntity,
                                                ProcessingCallback processingCallback) {
        super(blockEntity);
        this.processingCallback = processingCallback;
    }

    /**
     * What takes an item's place.
     *
     * @param held what is left of the input and waits for another pass
     */
    public record TransportedResult(List<TransportedItemStack> outputs,
                                    @Nullable TransportedItemStack held) {

        public boolean didntChangeFrom(ItemStack before) {
            return this.held == null && this.outputs.size() == 1
                && ItemStack.areItemStacksEqual(this.outputs.get(0).stack, before);
        }
    }

    public void handleProcessingOnItem(TransportedItemStack item, TransportedResult result) {
        this.processingCallback.applyToAllItems(0.51F, other -> other == item ? result : null);
    }

    /** Offers every item at this spot. A function answers null for one it leaves alone. */
    public void handleProcessingOnAllItems(Function<TransportedItemStack, TransportedResult> function) {
        this.processingCallback.applyToAllItems(0.51F, function);
    }

    /**
     * Replaces one of the stack with the results.
     *
     * @param hold whether the results stay under the machine until it lets go
     */
    public void processOne(TransportedItemStack input, List<ItemStack> results, boolean hold) {
        List<TransportedItemStack> outputs = results.stream().map(stack -> {
            TransportedItemStack output = input.copy();
            output.stack = stack;
            output.locked = hold;
            output.angle = TransportedItemStack.randomAngle(stack);
            return output;
        }).toList();

        TransportedItemStack left = input.copy();
        left.stack.shrink(1);
        this.handleProcessingOnItem(input,
            new TransportedResult(outputs, left.stack.isEmpty() ? null : left));
    }

    @Override
    public BehaviourType<?> getType() {
        return TYPE;
    }

    @FunctionalInterface
    public interface ProcessingCallback {

        /** The function answers null for an item it leaves alone. */
        void applyToAllItems(float maxDistanceFromCenter,
                             Function<TransportedItemStack, TransportedResult> processFunction);
    }
}
