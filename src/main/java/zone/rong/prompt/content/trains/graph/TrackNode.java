/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.trains.graph;

import net.minecraft.util.math.Vec3d;

/** One junction, end or bend in the track network. */
public class TrackNode {

    private final TrackNodeLocation location;
    private final int netId;
    private final Vec3d normal;

    public TrackNode(TrackNodeLocation location, int netId, Vec3d normal) {
        this.location = location;
        this.netId = netId;
        this.normal = normal;
    }

    public TrackNodeLocation getLocation() {
        return this.location;
    }

    public int getNetId() {
        return this.netId;
    }

    public Vec3d getNormal() {
        return this.normal;
    }
}
