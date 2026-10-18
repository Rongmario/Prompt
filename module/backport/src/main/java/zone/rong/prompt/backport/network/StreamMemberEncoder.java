/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.backport.network;

/**
 * An encoder written as a method on the value itself, so {@code StreamCodec.of(Value::write, Value::new)}
 * reads in the order the data is laid out.
 */
@FunctionalInterface
public interface StreamMemberEncoder<B, V> {

    void encode(V value, B buffer);

}
