/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity.behaviour.scrollValue;

import java.util.List;

import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.INamedIconOptions;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueBoxTransform;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueSettingsBoard;

/** A scroll value over the constants of an enum. */
public class ScrollOptionBehaviour<E extends Enum<E> & INamedIconOptions>
    extends ScrollValueBehaviour {

    private final E[] options;

    public ScrollOptionBehaviour(Class<E> type, String label, SmartBlockEntity blockEntity,
                                 ValueBoxTransform slot) {
        super(label, blockEntity, slot);
        this.options = type.getEnumConstants();
        this.between(0, this.options.length - 1);
    }

    public E get() {
        return this.options[this.value];
    }

    @Override
    public ValueSettingsBoard createBoard() {
        return new ValueSettingsBoard(this.getLabel(), this.options.length - 1, 1,
            List.of("Select"),
            settings -> this.options[settings.value()].getTranslationKey(), this.options);
    }
}
