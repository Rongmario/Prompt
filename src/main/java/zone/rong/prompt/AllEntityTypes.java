/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt;

import zone.rong.prompt.backport.registrate.EntityEntry;
import zone.rong.prompt.content.contraptions.glue.SuperGlueEntity;

/**
 * Every entity Prompt registers. Mirrors Create's {@code AllEntityTypes}.
 */
public final class AllEntityTypes {

    /**
     * Tracked far and updated rarely, because a glue box never moves. It only has to exist on the
     * client so the selection outline can be drawn.
     */
    public static final EntityEntry<SuperGlueEntity> SUPER_GLUE = Prompt.REGISTRATE
        .entity("super_glue", SuperGlueEntity.class, SuperGlueEntity::new)
        .tracker(256, 20, false)
        .register();

    private AllEntityTypes() {}
}
