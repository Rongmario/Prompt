/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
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
