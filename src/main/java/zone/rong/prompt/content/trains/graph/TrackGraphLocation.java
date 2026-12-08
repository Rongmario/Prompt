/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.trains.graph;

/**
 * A place on the network: which edge, and how far along it. Create keeps the edge's two ends in a
 * {@code Couple}; Prompt has no such type, so they are two fields.
 */
public class TrackGraphLocation {

    public TrackGraph graph;
    public TrackNodeLocation node1;
    public TrackNodeLocation node2;
    public double position;
}
