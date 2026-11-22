/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.foundation.blockEntity.behaviour;

/**
 * The key a {@link BlockEntityBehaviour} is looked up by. Identity is the object, not the name, so
 * a type is declared once as a constant and shared.
 */
public class BehaviourType<T extends BlockEntityBehaviour> {

    private final String name;

    public BehaviourType(String name) {
        this.name = name;
    }

    public BehaviourType() {
        this("");
    }

    public String getName() {
        return this.name;
    }

    @Override
    public String toString() {
        return "BehaviourType[" + this.name + "]";
    }
}
