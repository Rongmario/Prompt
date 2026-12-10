/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions.actors.plough;

import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.contraptions.actors.AttachedActorBlock;

/**
 * A mechanical plough. It does its work only while a contraption carries it.
 */
public class PloughBlock extends AttachedActorBlock {

    public PloughBlock(BlockProperties properties) {
        super(properties);
    }
}
