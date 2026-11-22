/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt;

import zone.rong.prompt.backport.registrate.BlockEntityEntry;
import zone.rong.prompt.content.kinetics.base.SimpleKineticBlockEntity;
import zone.rong.prompt.content.kinetics.motor.CreativeMotorBlockEntity;

public final class AllBlockEntityTypes {

    /**
     * Shared by every component that only passes rotation along, which is why its name is not a
     * block's.
     */
    public static final BlockEntityEntry<SimpleKineticBlockEntity> SIMPLE_KINETIC = Prompt.REGISTRATE
        .blockEntity("simple_kinetic", SimpleKineticBlockEntity.class, SimpleKineticBlockEntity::new)
        .validBlocks(AllBlocks.SHAFT, AllBlocks.COGWHEEL, AllBlocks.LARGE_COGWHEEL)
        .register();

    public static final BlockEntityEntry<CreativeMotorBlockEntity> CREATIVE_MOTOR = Prompt.REGISTRATE
        .blockEntity("creative_motor", CreativeMotorBlockEntity.class, CreativeMotorBlockEntity::new)
        .validBlocks(AllBlocks.CREATIVE_MOTOR)
        .register();

    private AllBlockEntityTypes() {}
}
