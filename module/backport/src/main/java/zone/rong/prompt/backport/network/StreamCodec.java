/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.network;

import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/**
 * Minecraft's own codec for network buffers, which is separate from Mojang's {@code Codec} and does
 * not exist on 1.12.2. {@code B} is the buffer type, normally {@code io.netty.buffer.ByteBuf} or
 * {@code net.minecraft.network.PacketBuffer}, which extends it.
 *
 * @see ByteBufCodecs for the primitive and collection codecs
 */
public interface StreamCodec<B, V> extends StreamDecoder<B, V>, StreamEncoder<B, V> {

    static <B, V> StreamCodec<B, V> of(StreamEncoder<B, V> encoder, StreamDecoder<B, V> decoder) {
        return new StreamCodec<>() {

            @Override
            public V decode(B buffer) {
                return decoder.decode(buffer);
            }

            @Override
            public void encode(B buffer, V value) {
                encoder.encode(buffer, value);
            }
        };
    }

    static <B, V> StreamCodec<B, V> ofMember(StreamMemberEncoder<B, V> encoder, StreamDecoder<B, V> decoder) {
        return new StreamCodec<>() {

            @Override
            public V decode(B buffer) {
                return decoder.decode(buffer);
            }

            @Override
            public void encode(B buffer, V value) {
                encoder.encode(value, buffer);
            }
        };
    }

    /**
     * A codec that writes nothing and always decodes the same value. The value is checked on encode,
     * so a mismatch surfaces as a programming error rather than as a silent no-op.
     */
    static <B, V> StreamCodec<B, V> unit(V expected) {
        return new StreamCodec<>() {

            @Override
            public V decode(B buffer) {
                return expected;
            }

            @Override
            public void encode(B buffer, V value) {
                if (!value.equals(expected)) {
                    throw new IllegalStateException("Expected " + expected + " but got " + value);
                }
            }
        };
    }

    /**
     * Breaks a recursive structure's self-reference, so a codec can name itself while being built.
     */
    static <B, V> StreamCodec<B, V> recursive(UnaryOperator<StreamCodec<B, V>> self) {
        return new StreamCodec<>() {

            private final Supplier<StreamCodec<B, V>> inner = memoize(() -> self.apply(this));

            @Override
            public V decode(B buffer) {
                return this.inner.get().decode(buffer);
            }

            @Override
            public void encode(B buffer, V value) {
                this.inner.get().encode(buffer, value);
            }
        };
    }

    private static <T> Supplier<T> memoize(Supplier<T> delegate) {
        return new Supplier<>() {

            private T value;

            @Override
            public T get() {
                if (this.value == null) {
                    this.value = delegate.get();
                }
                return this.value;
            }
        };
    }

    @Override
    V decode(B buffer);

    @Override
    void encode(B buffer, V value);

    default <O> StreamCodec<B, O> apply(CodecOperation<B, V, O> operation) {
        return operation.apply(this);
    }

    default <O> StreamCodec<B, O> map(Function<? super V, ? extends O> to, Function<? super O, ? extends V> from) {
        StreamCodec<B, V> self = this;
        return new StreamCodec<>() {

            @Override
            public O decode(B buffer) {
                return to.apply(self.decode(buffer));
            }

            @Override
            public void encode(B buffer, O value) {
                self.encode(buffer, from.apply(value));
            }
        };
    }

    /**
     * Narrows the buffer type, for a codec that needs more than the base buffer offers.
     */
    default <O extends B> StreamCodec<O, V> mapStream(Function<O, ? extends B> mapper) {
        StreamCodec<B, V> self = this;
        return new StreamCodec<>() {

            @Override
            public V decode(O buffer) {
                return self.decode(mapper.apply(buffer));
            }

            @Override
            public void encode(O buffer, V value) {
                self.encode(mapper.apply(buffer), value);
            }
        };
    }

    /**
     * Writes a key, then the codec that key selects. The usual way to send a sealed hierarchy.
     */
    default <U> StreamCodec<B, U> dispatch(Function<? super U, ? extends V> keyGetter,
                                           Function<? super V, ? extends StreamCodec<? super B, ? extends U>> codecGetter) {
        StreamCodec<B, V> self = this;
        return new StreamCodec<>() {

            @Override
            public U decode(B buffer) {
                return codecGetter.apply(self.decode(buffer)).decode(buffer);
            }

            @Override
            @SuppressWarnings("unchecked")
            public void encode(B buffer, U value) {
                V key = keyGetter.apply(value);
                StreamCodec<B, U> codec = (StreamCodec<B, U>) codecGetter.apply(key);
                self.encode(buffer, key);
                codec.encode(buffer, value);
            }
        };
    }

    @FunctionalInterface
    interface CodecOperation<B, S, T> {

        StreamCodec<B, T> apply(StreamCodec<B, S> codec);

    }

    static <B, C, T1> StreamCodec<B, C> composite(
        StreamCodec<? super B, T1> codec1,
        Function<C, T1> getter1,
        Function1<T1, C> factory) {
        return new StreamCodec<>() {

            @Override
            public C decode(B buffer) {
                T1 value1 = codec1.decode(buffer);
                return factory.apply(value1);
            }

            @Override
            public void encode(B buffer, C value) {
                codec1.encode(buffer, getter1.apply(value));
            }
        };
    }

    static <B, C, T1, T2> StreamCodec<B, C> composite(
        StreamCodec<? super B, T1> codec1,
        Function<C, T1> getter1,
        StreamCodec<? super B, T2> codec2,
        Function<C, T2> getter2,
        Function2<T1, T2, C> factory) {
        return new StreamCodec<>() {

            @Override
            public C decode(B buffer) {
                T1 value1 = codec1.decode(buffer);
                T2 value2 = codec2.decode(buffer);
                return factory.apply(value1, value2);
            }

            @Override
            public void encode(B buffer, C value) {
                codec1.encode(buffer, getter1.apply(value));
                codec2.encode(buffer, getter2.apply(value));
            }
        };
    }

    static <B, C, T1, T2, T3> StreamCodec<B, C> composite(
        StreamCodec<? super B, T1> codec1,
        Function<C, T1> getter1,
        StreamCodec<? super B, T2> codec2,
        Function<C, T2> getter2,
        StreamCodec<? super B, T3> codec3,
        Function<C, T3> getter3,
        Function3<T1, T2, T3, C> factory) {
        return new StreamCodec<>() {

            @Override
            public C decode(B buffer) {
                T1 value1 = codec1.decode(buffer);
                T2 value2 = codec2.decode(buffer);
                T3 value3 = codec3.decode(buffer);
                return factory.apply(value1, value2, value3);
            }

            @Override
            public void encode(B buffer, C value) {
                codec1.encode(buffer, getter1.apply(value));
                codec2.encode(buffer, getter2.apply(value));
                codec3.encode(buffer, getter3.apply(value));
            }
        };
    }

    static <B, C, T1, T2, T3, T4> StreamCodec<B, C> composite(
        StreamCodec<? super B, T1> codec1,
        Function<C, T1> getter1,
        StreamCodec<? super B, T2> codec2,
        Function<C, T2> getter2,
        StreamCodec<? super B, T3> codec3,
        Function<C, T3> getter3,
        StreamCodec<? super B, T4> codec4,
        Function<C, T4> getter4,
        Function4<T1, T2, T3, T4, C> factory) {
        return new StreamCodec<>() {

            @Override
            public C decode(B buffer) {
                T1 value1 = codec1.decode(buffer);
                T2 value2 = codec2.decode(buffer);
                T3 value3 = codec3.decode(buffer);
                T4 value4 = codec4.decode(buffer);
                return factory.apply(value1, value2, value3, value4);
            }

            @Override
            public void encode(B buffer, C value) {
                codec1.encode(buffer, getter1.apply(value));
                codec2.encode(buffer, getter2.apply(value));
                codec3.encode(buffer, getter3.apply(value));
                codec4.encode(buffer, getter4.apply(value));
            }
        };
    }

    static <B, C, T1, T2, T3, T4, T5> StreamCodec<B, C> composite(
        StreamCodec<? super B, T1> codec1,
        Function<C, T1> getter1,
        StreamCodec<? super B, T2> codec2,
        Function<C, T2> getter2,
        StreamCodec<? super B, T3> codec3,
        Function<C, T3> getter3,
        StreamCodec<? super B, T4> codec4,
        Function<C, T4> getter4,
        StreamCodec<? super B, T5> codec5,
        Function<C, T5> getter5,
        Function5<T1, T2, T3, T4, T5, C> factory) {
        return new StreamCodec<>() {

            @Override
            public C decode(B buffer) {
                T1 value1 = codec1.decode(buffer);
                T2 value2 = codec2.decode(buffer);
                T3 value3 = codec3.decode(buffer);
                T4 value4 = codec4.decode(buffer);
                T5 value5 = codec5.decode(buffer);
                return factory.apply(value1, value2, value3, value4, value5);
            }

            @Override
            public void encode(B buffer, C value) {
                codec1.encode(buffer, getter1.apply(value));
                codec2.encode(buffer, getter2.apply(value));
                codec3.encode(buffer, getter3.apply(value));
                codec4.encode(buffer, getter4.apply(value));
                codec5.encode(buffer, getter5.apply(value));
            }
        };
    }

    static <B, C, T1, T2, T3, T4, T5, T6> StreamCodec<B, C> composite(
        StreamCodec<? super B, T1> codec1,
        Function<C, T1> getter1,
        StreamCodec<? super B, T2> codec2,
        Function<C, T2> getter2,
        StreamCodec<? super B, T3> codec3,
        Function<C, T3> getter3,
        StreamCodec<? super B, T4> codec4,
        Function<C, T4> getter4,
        StreamCodec<? super B, T5> codec5,
        Function<C, T5> getter5,
        StreamCodec<? super B, T6> codec6,
        Function<C, T6> getter6,
        Function6<T1, T2, T3, T4, T5, T6, C> factory) {
        return new StreamCodec<>() {

            @Override
            public C decode(B buffer) {
                T1 value1 = codec1.decode(buffer);
                T2 value2 = codec2.decode(buffer);
                T3 value3 = codec3.decode(buffer);
                T4 value4 = codec4.decode(buffer);
                T5 value5 = codec5.decode(buffer);
                T6 value6 = codec6.decode(buffer);
                return factory.apply(value1, value2, value3, value4, value5, value6);
            }

            @Override
            public void encode(B buffer, C value) {
                codec1.encode(buffer, getter1.apply(value));
                codec2.encode(buffer, getter2.apply(value));
                codec3.encode(buffer, getter3.apply(value));
                codec4.encode(buffer, getter4.apply(value));
                codec5.encode(buffer, getter5.apply(value));
                codec6.encode(buffer, getter6.apply(value));
            }
        };
    }

    static <B, C, T1, T2, T3, T4, T5, T6, T7> StreamCodec<B, C> composite(
        StreamCodec<? super B, T1> codec1,
        Function<C, T1> getter1,
        StreamCodec<? super B, T2> codec2,
        Function<C, T2> getter2,
        StreamCodec<? super B, T3> codec3,
        Function<C, T3> getter3,
        StreamCodec<? super B, T4> codec4,
        Function<C, T4> getter4,
        StreamCodec<? super B, T5> codec5,
        Function<C, T5> getter5,
        StreamCodec<? super B, T6> codec6,
        Function<C, T6> getter6,
        StreamCodec<? super B, T7> codec7,
        Function<C, T7> getter7,
        Function7<T1, T2, T3, T4, T5, T6, T7, C> factory) {
        return new StreamCodec<>() {

            @Override
            public C decode(B buffer) {
                T1 value1 = codec1.decode(buffer);
                T2 value2 = codec2.decode(buffer);
                T3 value3 = codec3.decode(buffer);
                T4 value4 = codec4.decode(buffer);
                T5 value5 = codec5.decode(buffer);
                T6 value6 = codec6.decode(buffer);
                T7 value7 = codec7.decode(buffer);
                return factory.apply(value1, value2, value3, value4, value5, value6, value7);
            }

            @Override
            public void encode(B buffer, C value) {
                codec1.encode(buffer, getter1.apply(value));
                codec2.encode(buffer, getter2.apply(value));
                codec3.encode(buffer, getter3.apply(value));
                codec4.encode(buffer, getter4.apply(value));
                codec5.encode(buffer, getter5.apply(value));
                codec6.encode(buffer, getter6.apply(value));
                codec7.encode(buffer, getter7.apply(value));
            }
        };
    }

    static <B, C, T1, T2, T3, T4, T5, T6, T7, T8> StreamCodec<B, C> composite(
        StreamCodec<? super B, T1> codec1,
        Function<C, T1> getter1,
        StreamCodec<? super B, T2> codec2,
        Function<C, T2> getter2,
        StreamCodec<? super B, T3> codec3,
        Function<C, T3> getter3,
        StreamCodec<? super B, T4> codec4,
        Function<C, T4> getter4,
        StreamCodec<? super B, T5> codec5,
        Function<C, T5> getter5,
        StreamCodec<? super B, T6> codec6,
        Function<C, T6> getter6,
        StreamCodec<? super B, T7> codec7,
        Function<C, T7> getter7,
        StreamCodec<? super B, T8> codec8,
        Function<C, T8> getter8,
        Function8<T1, T2, T3, T4, T5, T6, T7, T8, C> factory) {
        return new StreamCodec<>() {

            @Override
            public C decode(B buffer) {
                T1 value1 = codec1.decode(buffer);
                T2 value2 = codec2.decode(buffer);
                T3 value3 = codec3.decode(buffer);
                T4 value4 = codec4.decode(buffer);
                T5 value5 = codec5.decode(buffer);
                T6 value6 = codec6.decode(buffer);
                T7 value7 = codec7.decode(buffer);
                T8 value8 = codec8.decode(buffer);
                return factory.apply(value1, value2, value3, value4, value5, value6, value7, value8);
            }

            @Override
            public void encode(B buffer, C value) {
                codec1.encode(buffer, getter1.apply(value));
                codec2.encode(buffer, getter2.apply(value));
                codec3.encode(buffer, getter3.apply(value));
                codec4.encode(buffer, getter4.apply(value));
                codec5.encode(buffer, getter5.apply(value));
                codec6.encode(buffer, getter6.apply(value));
                codec7.encode(buffer, getter7.apply(value));
                codec8.encode(buffer, getter8.apply(value));
            }
        };
    }

    @FunctionalInterface
    interface Function1<T1, R> {

        R apply(T1 value1);

    }

    @FunctionalInterface
    interface Function2<T1, T2, R> {

        R apply(T1 value1, T2 value2);

    }

    @FunctionalInterface
    interface Function3<T1, T2, T3, R> {

        R apply(T1 value1, T2 value2, T3 value3);

    }

    @FunctionalInterface
    interface Function4<T1, T2, T3, T4, R> {

        R apply(T1 value1, T2 value2, T3 value3, T4 value4);

    }

    @FunctionalInterface
    interface Function5<T1, T2, T3, T4, T5, R> {

        R apply(T1 value1, T2 value2, T3 value3, T4 value4, T5 value5);

    }

    @FunctionalInterface
    interface Function6<T1, T2, T3, T4, T5, T6, R> {

        R apply(T1 value1, T2 value2, T3 value3, T4 value4, T5 value5, T6 value6);

    }

    @FunctionalInterface
    interface Function7<T1, T2, T3, T4, T5, T6, T7, R> {

        R apply(T1 value1, T2 value2, T3 value3, T4 value4, T5 value5, T6 value6, T7 value7);

    }

    @FunctionalInterface
    interface Function8<T1, T2, T3, T4, T5, T6, T7, T8, R> {

        R apply(T1 value1, T2 value2, T3 value3, T4 value4, T5 value5, T6 value6, T7 value7, T8 value8);

    }

}
