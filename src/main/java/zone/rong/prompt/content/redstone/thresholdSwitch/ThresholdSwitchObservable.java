/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.thresholdSwitch;

import zone.rong.prompt.backport.text.MutableComponent;

/** A block entity the threshold switch can read a number from. */
public interface ThresholdSwitchObservable {

    int getMaxValue();

    int getMinValue();

    int getCurrentValue();

    MutableComponent format(int value);
}
