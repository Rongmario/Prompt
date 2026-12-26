/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.utility;

/** The two ends of something that runs both ways. */
public record Couple<T>(T first, T second) {

    public T get(boolean first) {
        return first ? this.first : this.second;
    }

    public Couple<T> swap() {
        return new Couple<>(this.second, this.first);
    }
}
