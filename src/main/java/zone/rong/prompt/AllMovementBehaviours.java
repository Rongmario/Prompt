/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt;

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
        MovementBehaviour.register(AllBlocks.MECHANICAL_PLOUGH.get(),
            new PloughMovementBehaviour());
        MovementBehaviour.register(AllBlocks.REDSTONE_CONTACT.get(),
            new ContactMovementBehaviour());
    }
}
