/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt;

import zone.rong.prompt.content.contraptions.bearing.StabilizedBearingMovementBehaviour;
import zone.rong.prompt.content.decoration.slidingDoor.SlidingDoorMovementBehaviour;
import zone.rong.prompt.backport.registrate.BlockEntry;
import zone.rong.prompt.content.contraptions.behaviour.BellMovementBehaviour;
import zone.rong.prompt.content.equipment.bell.HauntedBellMovementBehaviour;
import zone.rong.prompt.content.processing.burner.BlazeBurnerMovementBehaviour;
import zone.rong.prompt.content.contraptions.actors.contraptionControls.ContraptionControlsMovement;
import zone.rong.prompt.content.contraptions.actors.controls.ControlsMovementBehaviour;
import net.minecraft.init.Blocks;
import zone.rong.prompt.content.contraptions.behaviour.DispenserMovementBehaviour;
import zone.rong.prompt.content.contraptions.behaviour.DropperMovementBehaviour;
import zone.rong.prompt.content.contraptions.actors.roller.RollerMovementBehaviour;
import net.minecraft.item.EnumDyeColor;
import zone.rong.prompt.content.contraptions.actors.seat.SeatMovementBehaviour;
import zone.rong.prompt.content.logistics.funnel.FunnelMovementBehaviour;
import zone.rong.prompt.content.processing.basin.BasinMovementBehaviour;
import zone.rong.prompt.api.behaviour.MovementBehaviour;
import zone.rong.prompt.content.contraptions.actors.psi.PortableStorageInterfaceMovement;
import zone.rong.prompt.content.contraptions.actors.harvester.HarvesterMovementBehaviour;
import zone.rong.prompt.content.contraptions.actors.plough.PloughMovementBehaviour;
import zone.rong.prompt.content.kinetics.deployer.DeployerMovementBehaviour;
import zone.rong.prompt.content.redstone.contact.ContactMovementBehaviour;
import zone.rong.prompt.content.kinetics.drill.DrillMovementBehaviour;
import zone.rong.prompt.content.kinetics.saw.SawMovementBehaviour;

/**
 * Which blocks do something while they ride a contraption. Mirrors Create's
 * {@code AllMovementBehaviours}.
 *
 * <p>The roller is absent, because its paving is not ported.
 */
public final class AllMovementBehaviours {

    private AllMovementBehaviours() {}

    public static void register() {
        MovementBehaviour.register(AllBlocks.MECHANICAL_DRILL.get(), new DrillMovementBehaviour());
        MovementBehaviour.register(AllBlocks.MECHANICAL_SAW.get(), new SawMovementBehaviour());
        MovementBehaviour.register(AllBlocks.MECHANICAL_HARVESTER.get(),
            new HarvesterMovementBehaviour());
        MovementBehaviour.register(AllBlocks.DEPLOYER.get(), new DeployerMovementBehaviour());
        PortableStorageInterfaceMovement psi = new PortableStorageInterfaceMovement();
        MovementBehaviour.register(AllBlocks.PORTABLE_STORAGE_INTERFACE.get(), psi);
        MovementBehaviour.register(AllBlocks.PORTABLE_FLUID_INTERFACE.get(), psi);
        MovementBehaviour.register(AllBlocks.ANDESITE_FUNNEL.get(), new FunnelMovementBehaviour(false));
        MovementBehaviour.register(AllBlocks.BRASS_FUNNEL.get(), new FunnelMovementBehaviour(true));
        SeatMovementBehaviour seat = new SeatMovementBehaviour();
        for (EnumDyeColor colour : EnumDyeColor.values()) {
            MovementBehaviour.register(AllBlocks.seat(colour).get(), seat);
        }
        MovementBehaviour.register(AllBlocks.BASIN.get(), new BasinMovementBehaviour());
        MovementBehaviour.register(AllBlocks.MECHANICAL_ROLLER.get(), new RollerMovementBehaviour());
        MovementBehaviour.register(AllBlocks.MECHANICAL_BEARING.get(),
            new StabilizedBearingMovementBehaviour());
        MovementBehaviour.register(AllBlocks.MECHANICAL_PLOUGH.get(),
            new PloughMovementBehaviour());
        MovementBehaviour.register(AllBlocks.REDSTONE_CONTACT.get(),
            new ContactMovementBehaviour());
        MovementBehaviour.register(AllBlocks.CONTRAPTION_CONTROLS.get(), new ContraptionControlsMovement());
        MovementBehaviour.register(AllBlocks.BLAZE_BURNER.get(), new BlazeBurnerMovementBehaviour());
        MovementBehaviour.register(AllBlocks.CONTROLS.get(), new ControlsMovementBehaviour());
        BellMovementBehaviour bell = new BellMovementBehaviour();
        MovementBehaviour.register(AllBlocks.DESK_BELL.get(), bell);
        MovementBehaviour.register(AllBlocks.PECULIAR_BELL.get(), bell);
        MovementBehaviour.register(AllBlocks.HAUNTED_BELL.get(), new HauntedBellMovementBehaviour());
        SlidingDoorMovementBehaviour doors = new SlidingDoorMovementBehaviour();
        for (BlockEntry<?> entry : AllBlocks.allMetalworkBlocks()) {
            if (entry.getName().endsWith("_door")) {
                MovementBehaviour.register(entry.get(), doors);
            }
        }
        MovementBehaviour.register(Blocks.DISPENSER, new DispenserMovementBehaviour());
        MovementBehaviour.register(Blocks.DROPPER, new DropperMovementBehaviour());
    }
}
