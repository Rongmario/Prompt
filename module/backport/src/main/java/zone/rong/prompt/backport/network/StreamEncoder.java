/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.network;

@FunctionalInterface
public interface StreamEncoder<B, V> {

    void encode(B buffer, V value);

}
