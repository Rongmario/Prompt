/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.registrate;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

import net.minecraft.util.ResourceLocation;

/**
 * What every builder shares, as Registrate's own {@code Builder} does.
 *
 * <p>{@link #transform} is the method Create leans on hardest, 357 times in {@code AllBlocks}
 * alone. It is what lets a shared decision, "this is mined with a pickaxe and has this stress
 * impact", be written once and applied by name.
 *
 * @param <T> what gets registered
 * @param <S> the builder's own type, so a transformer can return it
 */
public abstract class Builder<T, S extends Builder<T, S>> {

    protected final Registrate registrate;
    protected final String name;
    protected final List<Consumer<T>> onRegister = new ArrayList<>(0);
    protected final List<ResourceLocation> tags = new ArrayList<>(0);
    protected String englishName;

    protected Builder(Registrate registrate, String name) {
        this.registrate = registrate;
        this.name = name;
    }

    public ResourceLocation id() {
        return this.registrate.id(this.name);
    }

    /**
     * Applies a reusable piece of configuration. The whole point is that the function is a named
     * value, so {@code .transform(pickaxeOnly())} reads as the decision it encodes.
     *
     * <p>It returns whatever the function returns rather than always this builder, because
     * Create's own transformers use that: {@code customItemModel()} takes an item builder and
     * hands back the block builder that declared it, so the chain can carry on.
     */
    public <R> R transform(Function<S, R> transformer) {
        return transformer.apply(this.self());
    }

    /**
     * Runs once the object has been handed to the registry, which is where anything that needs a
     * registry name or another registered object belongs.
     */
    public S onRegister(Consumer<T> callback) {
        this.onRegister.add(callback);
        return this.self();
    }

    /**
     * The English name, which the lang file is built from. 1.12.2 reads a {@code .lang} file rather
     * than generating one, so this is recorded for {@link Registrate#englishNames()} to emit.
     */
    public S lang(String englishName) {
        this.englishName = englishName;
        return this.self();
    }

    /**
     * Tags this entry belongs to. Recorded until the tag system lands, see
     * {@code PLAN.md} stage 1e.
     */
    public S tag(ResourceLocation... tags) {
        for (ResourceLocation tag : tags) {
            this.tags.add(tag);
        }
        return this.self();
    }

    public List<ResourceLocation> tagsSoFar() {
        return this.tags;
    }

    protected abstract S self();

    protected void fireOnRegister(T value) {
        for (Consumer<T> callback : this.onRegister) {
            callback.accept(value);
        }
    }
}
