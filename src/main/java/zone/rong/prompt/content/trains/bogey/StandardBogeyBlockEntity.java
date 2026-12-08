/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.trains.bogey;

import zone.rong.prompt.AllBogeyStyles;

public class StandardBogeyBlockEntity extends AbstractBogeyBlockEntity {

    @Override
    public BogeyStyle getDefaultStyle() {
        return AllBogeyStyles.STANDARD;
    }
}
