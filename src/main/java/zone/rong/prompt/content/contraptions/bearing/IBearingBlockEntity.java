/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.bearing;

import zone.rong.prompt.content.contraptions.IControlContraption;

/**
 * What a bearing's renderer needs on top of being a controller: where it has turned to, and whether
 * its own top plate is the wooden windmill one.
 */
public interface IBearingBlockEntity extends IControlContraption {

    float getInterpolatedAngle(float partialTicks);

    boolean isWoodenTop();

    void setAngle(float forcedAngle);
}
