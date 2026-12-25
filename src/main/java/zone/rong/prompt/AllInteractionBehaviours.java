/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import zone.rong.prompt.content.kinetics.deployer.DeployerMovingInteraction;
import zone.rong.prompt.api.behaviour.MovingInteractionBehaviour;
import zone.rong.prompt.content.contraptions.actors.controls.ControlsMovingInteraction;
import zone.rong.prompt.content.contraptions.behaviour.DoorMovingInteraction;
import zone.rong.prompt.content.contraptions.behaviour.LeverMovingInteraction;
import zone.rong.prompt.content.contraptions.behaviour.TrapdoorMovingInteraction;

/**
 * Which blocks a player can still operate once they are in the air. Mirrors Create's
 * {@code AllInteractionBehaviours}.
 *
 * <p>Upstream matches the wooden door and trapdoor tags. There are no tags here, so each vanilla
 * block is named. The iron ones are left out, same as upstream, because a hand does not open them.
 */
public final class AllInteractionBehaviours {

    private static final Block[] WOODEN_DOORS = {
        Blocks.OAK_DOOR, Blocks.SPRUCE_DOOR, Blocks.BIRCH_DOOR, Blocks.JUNGLE_DOOR,
        Blocks.ACACIA_DOOR, Blocks.DARK_OAK_DOOR,
    };

    private static final Block[] OPENABLE = {
        Blocks.TRAPDOOR, Blocks.OAK_FENCE_GATE, Blocks.SPRUCE_FENCE_GATE, Blocks.BIRCH_FENCE_GATE,
        Blocks.JUNGLE_FENCE_GATE, Blocks.ACACIA_FENCE_GATE, Blocks.DARK_OAK_FENCE_GATE,
    };

    private AllInteractionBehaviours() {}

    public static void register() {
        MovingInteractionBehaviour.register(Blocks.LEVER, new LeverMovingInteraction());

        ControlsMovingInteraction controls = new ControlsMovingInteraction();
        MovingInteractionBehaviour.register(AllBlocks.CONTROLS.get(), controls);
        MovingInteractionBehaviour.register(AllBlocks.CONTRAPTION_CONTROLS.get(), controls);

        MovingInteractionBehaviour.register(AllBlocks.DEPLOYER.get(), new DeployerMovingInteraction());

        DoorMovingInteraction doors = new DoorMovingInteraction();
        for (Block door : WOODEN_DOORS) {
            MovingInteractionBehaviour.register(door, doors);
        }

        TrapdoorMovingInteraction openable = new TrapdoorMovingInteraction();
        for (Block block : OPENABLE) {
            MovingInteractionBehaviour.register(block, openable);
        }
    }
}
