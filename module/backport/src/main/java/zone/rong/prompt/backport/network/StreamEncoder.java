/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.backport.network;

@FunctionalInterface
public interface StreamEncoder<B, V> {

    void encode(B buffer, V value);

}
