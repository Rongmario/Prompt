/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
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
