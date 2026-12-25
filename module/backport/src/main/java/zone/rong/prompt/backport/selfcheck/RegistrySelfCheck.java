/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.selfcheck;

import net.minecraft.util.ResourceLocation;
import zone.rong.prompt.backport.registry.Holder;
import zone.rong.prompt.backport.registry.Registries;
import zone.rong.prompt.backport.registry.ResourceKey;

public final class RegistrySelfCheck {

    private RegistrySelfCheck() {}

    static void run() {
        keysAreInterned();
        directHolders();
        registryNames();
    }

    /** Modern code compares keys with ==, so interning is part of the contract. */
    private static void keysAreInterned() {
        ResourceKey<Object> first = ResourceKey.create(Registries.BLOCK, new ResourceLocation("prompt:cogwheel"));
        ResourceKey<Object> second = ResourceKey.create(Registries.BLOCK, new ResourceLocation("prompt:cogwheel"));
        assert first == second : "keys are not interned";

        ResourceKey<Object> otherRegistry = ResourceKey.create(Registries.ITEM, new ResourceLocation("prompt:cogwheel"));
        assert first != otherRegistry : "the registry is part of the key";
        assert first.isFor(Registries.BLOCK);
        assert !first.isFor(Registries.ITEM);
        assert "prompt:cogwheel".equals(first.location().toString());
    }

    private static void directHolders() {
        Holder<String> holder = Holder.direct("value");
        assert holder.isBound();
        assert "value".equals(holder.value());
        assert "value".equals(holder.get()) : "a holder is a Supplier";
        assert holder.unwrapKey().isEmpty() : "a direct holder has no key";
        assert "[unregistered]".equals(holder.getRegisteredName());

        boolean threw = false;
        try {
            Holder.direct(null);
        } catch (IllegalArgumentException expected) {
            threw = true;
        }
        assert threw : "a direct holder needs a value";
    }

    /**
     * Forge's own constants, so a typo here would be a silent mismatch against the real registry.
     */
    private static void registryNames() {
        assert "minecraft:blocks".equals(Registries.BLOCK.toString()) : Registries.BLOCK.toString();
        assert "minecraft:soundevents".equals(Registries.SOUND_EVENT.toString());
        assert "minecraft:villagerprofessions".equals(Registries.VILLAGER_PROFESSION.toString());
    }
}
