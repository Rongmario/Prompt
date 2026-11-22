/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt;

import zone.rong.prompt.backport.registrate.BlockEntityEntry;
import zone.rong.prompt.content.kinetics.ShaftBlockEntity;

public final class AllBlockEntityTypes {

    public static final BlockEntityEntry<ShaftBlockEntity> SHAFT = Prompt.REGISTRATE
        .blockEntity("shaft", ShaftBlockEntity.class, ShaftBlockEntity::new)
        .validBlocks(AllBlocks.SHAFT)
        .register();

    private AllBlockEntityTypes() {}
}
