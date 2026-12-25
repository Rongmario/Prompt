/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity.behaviour;

/** A choice on a scroll option, drawn with a cell of the icon sheet. */
public interface INamedIconOptions {

    int iconColumn();

    int iconRow();

    String getTranslationKey();
}
