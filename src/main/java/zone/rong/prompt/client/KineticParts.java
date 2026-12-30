/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.render.SuperByteBuffer;

/**
 * What a kinetic component is made of, taken by the renderer and by the instancing backend alike.
 */
@SideOnly(Side.CLIENT)
public interface KineticParts {

    /**
     * @param speed  in RPM
     * @param offset degrees turned at time zero
     */
    void turning(SuperByteBuffer model, EnumFacing.Axis axis, float speed, float offset);

    void still(SuperByteBuffer model);

    /** A turning model lit by the block on that side of this one, in place of this one's own light. */
    default void turning(SuperByteBuffer model, EnumFacing.Axis axis, float speed, float offset,
                         EnumFacing litFrom) {
        this.turning(model, axis, speed, offset);
    }

    /** What a component is drawn from. */
    @FunctionalInterface
    interface Source<T> {

        void parts(T blockEntity, IBlockState state, KineticParts parts);
    }
}
