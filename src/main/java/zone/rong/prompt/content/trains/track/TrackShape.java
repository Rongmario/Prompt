/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.track;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.util.IStringSerializable;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.Vec3d;

/**
 * Which way the track on a block runs. One axis for a plain piece, two for a crossing.
 *
 * <p>Create's four teleport shapes, which carry track through a nether portal, are not ported.
 * Dropping them leaves fifteen values, which is what 1.12.2's four metadata bits hold. See
 * {@code docs/divergences.md}.
 */
public enum TrackShape implements IStringSerializable {

    NONE("", Vec3d.ZERO),
    ZO("z_ortho", new Vec3d(0, 0, 1)),
    XO("x_ortho", new Vec3d(1, 0, 0)),
    PD("diag", new Vec3d(1, 0, 1)),
    ND("diag_2", new Vec3d(-1, 0, 1)),
    AN("ascending", 180, new Vec3d(0, 1, -1), new Vec3d(0, 1, 1)),
    AS("ascending", 0, new Vec3d(0, 1, 1), new Vec3d(0, 1, -1)),
    AE("ascending", 270, new Vec3d(1, 1, 0), new Vec3d(-1, 1, 0)),
    AW("ascending", 90, new Vec3d(-1, 1, 0), new Vec3d(1, 1, 0)),

    CR_O("cross_ortho", new Vec3d(0, 0, 1), new Vec3d(1, 0, 0)),
    CR_D("cross_diag", new Vec3d(1, 0, 1), new Vec3d(-1, 0, 1)),
    CR_PDX("cross_d1_xo", new Vec3d(1, 0, 0), new Vec3d(1, 0, 1)),
    CR_PDZ("cross_d1_zo", new Vec3d(0, 0, 1), new Vec3d(1, 0, 1)),
    CR_NDX("cross_d2_xo", new Vec3d(1, 0, 0), new Vec3d(-1, 0, 1)),
    CR_NDZ("cross_d2_zo", new Vec3d(0, 0, 1), new Vec3d(-1, 0, 1));

    private static final Map<TrackShape, TrackShape> Z_MIRROR = new EnumMap<>(TrackShape.class);
    private static final Map<TrackShape, TrackShape> X_MIRROR = new EnumMap<>(TrackShape.class);
    private static final Map<TrackShape, TrackShape> CLOCKWISE = new EnumMap<>(TrackShape.class);

    private static final Map<Integer, TrackShape> CROSSINGS = new HashMap<>();

    static {
        crossing(ZO, XO, CR_O);
        crossing(PD, ND, CR_D);
        crossing(XO, PD, CR_PDX);
        crossing(ZO, PD, CR_PDZ);
        crossing(XO, ND, CR_NDX);
        crossing(ZO, ND, CR_NDZ);

        Z_MIRROR.put(PD, ND);
        Z_MIRROR.put(ND, PD);
        Z_MIRROR.put(AN, AS);
        Z_MIRROR.put(AS, AN);
        Z_MIRROR.put(CR_PDX, CR_NDX);
        Z_MIRROR.put(CR_NDX, CR_PDX);
        Z_MIRROR.put(CR_PDZ, CR_NDZ);
        Z_MIRROR.put(CR_NDZ, CR_PDZ);

        X_MIRROR.put(PD, ND);
        X_MIRROR.put(ND, PD);
        X_MIRROR.put(AE, AW);
        X_MIRROR.put(AW, AE);
        X_MIRROR.put(CR_PDX, CR_NDX);
        X_MIRROR.put(CR_NDX, CR_PDX);
        X_MIRROR.put(CR_PDZ, CR_NDZ);
        X_MIRROR.put(CR_NDZ, CR_PDZ);

        CLOCKWISE.put(PD, ND);
        CLOCKWISE.put(ND, PD);
        CLOCKWISE.put(XO, ZO);
        CLOCKWISE.put(ZO, XO);
        CLOCKWISE.put(AE, AS);
        CLOCKWISE.put(AS, AW);
        CLOCKWISE.put(AW, AN);
        CLOCKWISE.put(AN, AE);
        CLOCKWISE.put(CR_PDX, CR_NDZ);
        CLOCKWISE.put(CR_NDX, CR_PDZ);
        CLOCKWISE.put(CR_PDZ, CR_NDX);
        CLOCKWISE.put(CR_NDZ, CR_PDX);
    }

    private static void crossing(TrackShape first, TrackShape second, TrackShape result) {
        CROSSINGS.put(first.ordinal() * 16 + second.ordinal(), result);
        CROSSINGS.put(second.ordinal() * 16 + first.ordinal(), result);
    }

    private final String name;
    private final String model;
    private final int modelRotation;
    private final List<Vec3d> axes;
    private final Vec3d normal;

    TrackShape(String model, Vec3d axis) {
        this(model, 0, axis, new Vec3d(0, 1, 0));
    }

    TrackShape(String model, Vec3d axis, Vec3d secondAxis) {
        this.name = this.name().toLowerCase(Locale.ROOT);
        this.model = model;
        this.modelRotation = 0;
        this.normal = new Vec3d(0, 1, 0);
        this.axes = Collections.unmodifiableList(Arrays.asList(axis, secondAxis));
    }

    TrackShape(String model, int modelRotation, Vec3d axis, Vec3d normal) {
        this.name = this.name().toLowerCase(Locale.ROOT);
        this.model = model;
        this.modelRotation = modelRotation;
        this.normal = normal.normalize();
        this.axes = Collections.singletonList(axis);
    }

    @Override
    public String getName() {
        return this.name;
    }

    public String getModel() {
        return this.model;
    }

    public int getModelRotation() {
        return this.modelRotation;
    }

    public List<Vec3d> getAxes() {
        return this.axes;
    }

    public Vec3d getNormal() {
        return this.normal;
    }

    public boolean isJunction() {
        return this.axes.size() > 1;
    }

    public boolean isAscending() {
        return this == AN || this == AS || this == AE || this == AW;
    }

    /**
     * The crossing two plain shapes make when one is laid over the other, or null when they do not
     * cross: the same shape twice, or anything with a slope in it.
     */
    public static @Nullable TrackShape combine(TrackShape first, TrackShape second) {
        return CROSSINGS.get(first.ordinal() * 16 + second.ordinal());
    }

    public TrackShape mirror(Mirror mirror) {
        if (mirror == Mirror.NONE) {
            return this;
        }
        Map<TrackShape, TrackShape> table = mirror == Mirror.FRONT_BACK ? X_MIRROR : Z_MIRROR;
        return table.getOrDefault(this, this);
    }

    public TrackShape rotate(Rotation rotation) {
        TrackShape shape = this;
        for (int i = 0; i < rotation.ordinal(); i++) {
            shape = CLOCKWISE.getOrDefault(shape, shape);
        }
        return shape;
    }
}
