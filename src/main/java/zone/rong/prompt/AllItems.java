/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt;

import zone.rong.prompt.backport.registrate.ItemEntry;
import zone.rong.prompt.content.contraptions.glue.SuperGlueItem;
import zone.rong.prompt.content.kinetics.belt.item.BeltConnectorItem;

/**
 * Every item Prompt registers that is not a block's own. Mirrors Create's {@code AllItems}.
 */
public final class AllItems {

    public static final ItemEntry<BeltConnectorItem> BELT_CONNECTOR = Prompt.REGISTRATE
        .item("belt_connector", BeltConnectorItem::new)
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    public static final ItemEntry<SuperGlueItem> SUPER_GLUE = Prompt.REGISTRATE
        .item("super_glue", SuperGlueItem::new)
        .onRegister(item -> item.setCreativeTab(Prompt.TAB))
        .register();

    private AllItems() {}
}
