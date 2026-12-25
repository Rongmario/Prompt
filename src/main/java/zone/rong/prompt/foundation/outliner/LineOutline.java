/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.outliner;

import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;

@SideOnly(Side.CLIENT)
class LineOutline extends Outline {

    private Vec3d start = Vec3d.ZERO;
    private Vec3d end = Vec3d.ZERO;
    private float previousProgress;
    private float progress;
    private boolean lockStart = true;

    void set(Vec3d start, Vec3d end) {
        this.start = start;
        this.end = end;
    }

    void chase(float progress, boolean lockStart) {
        this.previousProgress = this.progress;
        this.progress = progress;
        this.lockStart = lockStart;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, Vec3d camera, Vec3d eye,
                       float partialTicks) {
        float width = this.params.width();
        if (width == 0) {
            return;
        }
        double left = 1 - (this.previousProgress
            + (this.progress - this.previousProgress) * partialTicks);
        Vec3d anchor = this.lockStart ? this.start : this.end;
        Vec3d other = this.lockStart ? this.end : this.start;
        Vec3d free = anchor.add(other.subtract(anchor).scale(left));
        this.line(pose, solid(buffers), camera, anchor, free, width);
    }
}
