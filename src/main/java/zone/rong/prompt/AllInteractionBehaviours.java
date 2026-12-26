/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt;

import zone.rong.prompt.content.contraptions.actors.contraptionControls.ContraptionControlsMovingInteraction;
import net.minecraft.item.EnumDyeColor;
import zone.rong.prompt.content.contraptions.actors.seat.SeatInteractionBehaviour;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.material.Material;
import zone.rong.prompt.content.decoration.palettes.MetalDoorBlock;
import zone.rong.prompt.content.decoration.palettes.MetalTrapDoorBlock;
import zone.rong.prompt.content.logistics.depot.MountedDepotInteractionBehaviour;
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

    private AllInteractionBehaviours() {}

    public static void register() {
        MovingInteractionBehaviour.register(Blocks.LEVER, new LeverMovingInteraction());

        ControlsMovingInteraction controls = new ControlsMovingInteraction();
        MovingInteractionBehaviour.register(AllBlocks.CONTROLS.get(), controls);
        MovingInteractionBehaviour.register(AllBlocks.CONTRAPTION_CONTROLS.get(),
            new ContraptionControlsMovingInteraction());

        MovingInteractionBehaviour.register(AllBlocks.DEPLOYER.get(), new DeployerMovingInteraction());

        SeatInteractionBehaviour seat = new SeatInteractionBehaviour();
        for (EnumDyeColor colour : EnumDyeColor.values()) {
            MovingInteractionBehaviour.register(AllBlocks.seat(colour).get(), seat);
        }
        MovingInteractionBehaviour.register(AllBlocks.DEPOT.get(), new MountedDepotInteractionBehaviour());
    }

    /** Every door, trapdoor and gate a hand can open, once all mods have registered theirs. */
    public static void registerDoors() {
        DoorMovingInteraction doors = new DoorMovingInteraction();
        TrapdoorMovingInteraction openable = new TrapdoorMovingInteraction();
        for (Block block : Block.REGISTRY) {
            boolean wooden = block.getDefaultState().getMaterial() == Material.WOOD;
            if (block instanceof MetalDoorBlock || wooden && block instanceof BlockDoor) {
                MovingInteractionBehaviour.REGISTRY.putIfAbsent(block, doors);
            } else if (block instanceof BlockFenceGate || block instanceof MetalTrapDoorBlock
                || wooden && block instanceof BlockTrapDoor) {
                MovingInteractionBehaviour.REGISTRY.putIfAbsent(block, openable);
            }
        }
    }
}
