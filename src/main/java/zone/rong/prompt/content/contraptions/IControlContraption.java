/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions;

import net.minecraft.util.math.BlockPos;

/**
 * A block that drives a contraption: a piston, a pulley, a bearing.
 *
 * <p>The entity holds the controller's position rather than the controller itself, because the
 * chunk it is in can unload while the entity is still loaded. Every tick the entity looks the
 * controller back up and reattaches if it has to.
 */
public interface IControlContraption {

    boolean isAttachedTo(AbstractContraptionEntity contraption);

    void attach(ControlledContraptionEntity contraption);

    /** The structure cannot move any further, so the controller should stop driving it. */
    void onStall();

    boolean isValid();

    BlockPos getBlockPosition();
}
