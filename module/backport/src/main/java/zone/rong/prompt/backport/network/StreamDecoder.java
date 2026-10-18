/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.backport.network;

@FunctionalInterface
public interface StreamDecoder<B, V> {

    V decode(B buffer);

}
