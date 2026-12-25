/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions;

import net.minecraft.world.World;
import zone.rong.level.LightSource;
import zone.rong.level.ReadThrough;
import zone.rong.level.VirtualWorld;

/**
 * The contraption's blocks as a world, so anything that wants to ask a block a question can ask it
 * at the position it has inside the structure.
 *
 * <p>Nothing outside the structure exists, which is the point: a collision query against a
 * contraption must not find the world the contraption is flying through.
 */
public class ContraptionWorld extends VirtualWorld {

    private final Contraption contraption;

    public ContraptionWorld(World world, Contraption contraption) {
        super(world, new ContraptionBlockStore(contraption), ReadThrough.AIR,
            LightSource.delegate(world));
        this.contraption = contraption;
    }

    public Contraption getContraption() {
        return this.contraption;
    }
}
