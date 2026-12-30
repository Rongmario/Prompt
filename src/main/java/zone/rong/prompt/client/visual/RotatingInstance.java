/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client.visual;

import dev.engine_room.flywheel.api.instance.InstanceHandle;
import dev.engine_room.flywheel.api.instance.InstanceType;
import dev.engine_room.flywheel.api.layout.FloatRepr;
import dev.engine_room.flywheel.api.layout.IntegerRepr;
import dev.engine_room.flywheel.api.layout.LayoutBuilder;
import dev.engine_room.flywheel.lib.instance.ColoredLitOverlayInstance;
import dev.engine_room.flywheel.lib.instance.SimpleInstanceType;
import dev.engine_room.flywheel.lib.util.ExtraMemoryOps;
import dev.engine_room.flywheel.lib.util.OverlayTexture;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.Vec3i;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.system.MemoryUtil;
import zone.rong.prompt.Prompt;

/** A block model the vertex shader turns about the middle of its block. */
@SideOnly(Side.CLIENT)
final class RotatingInstance extends ColoredLitOverlayInstance {

    private static final int OFF_POSITION = 12;
    private static final int OFF_AXIS = 24;
    private static final int OFF_SPEED = 36;
    private static final int OFF_OFFSET = 40;

    static final InstanceType<RotatingInstance> TYPE = SimpleInstanceType.builder(RotatingInstance::new)
        .layout(LayoutBuilder.create()
            .vector("color", FloatRepr.NORMALIZED_UNSIGNED_BYTE, 4)
            .vector("overlay", IntegerRepr.SHORT, 2)
            .vector("light", FloatRepr.UNSIGNED_SHORT, 2)
            .vector("position", FloatRepr.FLOAT, 3)
            .vector("axis", FloatRepr.FLOAT, 3)
            .scalar("speed", FloatRepr.FLOAT)
            .scalar("offset", FloatRepr.FLOAT)
            .build())
        .seed(ptr -> {
            MemoryUtil.memPutInt(ptr, 0xFFFFFFFF);
            ExtraMemoryOps.put2x16(ptr + 4, OverlayTexture.NO_OVERLAY);
        })
        .vertexShader(new ResourceLocation(Prompt.ID, "instance/rotating.vert"))
        .cullShader(new ResourceLocation(Prompt.ID, "instance/cull/rotating.glsl"))
        .build();

    private RotatingInstance(InstanceType<RotatingInstance> type, InstanceHandle handle) {
        super(type, handle);
    }

    RotatingInstance position(Vec3i position) {
        long p = this.slabPtr() + OFF_POSITION;
        MemoryUtil.memPutFloat(p, position.getX());
        MemoryUtil.memPutFloat(p + 4, position.getY());
        MemoryUtil.memPutFloat(p + 8, position.getZ());
        return this;
    }

    /**
     * @param speed  degrees a second
     * @param offset degrees turned at time zero
     */
    RotatingInstance rotation(EnumFacing.Axis axis, float speed, float offset) {
        long p = this.slabPtr();
        MemoryUtil.memPutFloat(p + OFF_AXIS, axis == EnumFacing.Axis.X ? 1 : 0);
        MemoryUtil.memPutFloat(p + OFF_AXIS + 4, axis == EnumFacing.Axis.Y ? 1 : 0);
        MemoryUtil.memPutFloat(p + OFF_AXIS + 8, axis == EnumFacing.Axis.Z ? 1 : 0);
        MemoryUtil.memPutFloat(p + OFF_SPEED, speed);
        MemoryUtil.memPutFloat(p + OFF_OFFSET, offset);
        return this;
    }
}
