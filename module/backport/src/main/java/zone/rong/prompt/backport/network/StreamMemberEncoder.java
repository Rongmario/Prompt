/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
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
