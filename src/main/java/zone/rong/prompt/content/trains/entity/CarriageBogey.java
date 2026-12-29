/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.entity;

import java.util.Random;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.AllBogeyStyles;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.content.trains.bogey.AbstractBogeyBlock;
import zone.rong.prompt.content.trains.bogey.AbstractBogeyBlockEntity;
import zone.rong.prompt.content.trains.bogey.BogeySizes.BogeySize;
import zone.rong.prompt.content.trains.bogey.BogeyStyle;
import zone.rong.prompt.content.trains.graph.TrackGraph;

/**
 * One bogey of a carriage, as the train sees it: the two points where its wheels touch the track,
 * and the angles the renderer draws it at.
 *
 * <p>The two points are what make a bogey turn. They walk the graph independently, so on a bend
 * the line between them is the direction the bogey faces.
 */
public class CarriageBogey {

    public static final String UPSIDE_DOWN_KEY = "UpsideDown";

    private static final Random RANDOM = new Random();

    public @Nullable Carriage carriage;

    public NBTTagCompound bogeyData;

    public final LerpedFloat wheelAngle = LerpedFloat.angular();
    public final LerpedFloat yaw = LerpedFloat.angular();
    public final LerpedFloat pitch = LerpedFloat.angular();

    final AbstractBogeyBlock type;
    final TravellingPoint[] points;

    /** Which way a derailed bogey ended up pointing, picked once so it does not jitter. */
    private final int derailAngle;

    private boolean leading;

    private final boolean upsideDown;

    public CarriageBogey(AbstractBogeyBlock type, NBTTagCompound bogeyData) {
        this(type, bogeyData, new TravellingPoint(), new TravellingPoint());
    }

    public CarriageBogey(AbstractBogeyBlock type, @Nullable NBTTagCompound bogeyData,
                         TravellingPoint point1, TravellingPoint point2) {
        this.type = type;
        this.points = new TravellingPoint[] { point1, point2 };
        point1.stopsAtPortals = point2.stopsAtPortals = true;
        this.derailAngle = RANDOM.nextInt(60) - 30;
        this.bogeyData = bogeyData == null || bogeyData.isEmpty()
            ? this.createBogeyData() : bogeyData;
        this.upsideDown = type.canBeUpsideDown() && this.bogeyData.getBoolean(UPSIDE_DOWN_KEY);
        point1.upsideDown = point2.upsideDown = this.upsideDown;
    }

    public TravellingPoint leading() {
        return this.points[0];
    }

    public TravellingPoint trailing() {
        return this.points[1];
    }

    public TravellingPoint point(boolean first) {
        return this.points[first ? 0 : 1];
    }

    public boolean isUpsideDown() {
        return this.upsideDown;
    }

    public AbstractBogeyBlock getType() {
        return this.type;
    }

    public BogeySize getSize() {
        return this.type.getSize();
    }

    public boolean isLeading() {
        return this.leading;
    }

    void setLeading() {
        this.leading = true;
    }

    public BogeyStyle getStyle() {
        ResourceLocation id =
            new ResourceLocation(this.bogeyData.getString(AbstractBogeyBlockEntity.STYLE_KEY));
        BogeyStyle style = AllBogeyStyles.get(id);
        return style == null ? AllBogeyStyles.STANDARD : style;
    }

    /**
     * How far the two wheel points have drifted from their proper spacing. A train pulls its
     * points back together with this, and derails when it grows too large.
     */
    public double getStress() {
        if (this.carriage == null || this.carriage.train.derailed || this.leading().edge == null) {
            return 0;
        }
        TrackGraph graph = this.carriage.train.graph;
        if (graph == null) {
            return 0;
        }
        return this.type.getWheelPointSpacing()
            - this.leading().getPosition().distanceTo(this.trailing().getPosition());
    }

    /** The middle of the bogey, which is where the carriage rests on it. */
    public @Nullable Vec3d getAnchorPosition() {
        return this.getAnchorPosition(false);
    }

    /** With {@code flip}, the anchor on the other side of the track. */
    public @Nullable Vec3d getAnchorPosition(boolean flip) {
        if (this.leading().edge == null || this.trailing().edge == null) {
            return null;
        }
        Vec3d anchor = this.leading().getPosition().add(this.trailing().getPosition()).scale(0.5D);
        if (!flip) {
            return anchor;
        }
        Vec3d lift = this.leading().edge.getNormal(0).scale(this.upsideDown ? 2 : -2);
        return anchor.add(lift);
    }

    /** Turns the wheels and points the bogey along the line between its two points. */
    public void updateAngles(CarriageContraptionEntity entity, double distanceMoved) {
        double angleDiff = 360 * distanceMoved / (Math.PI * 2 * this.type.getWheelRadius());

        float xRot = 0;
        float yRot;

        if (this.leading().edge == null || this.carriage == null
            || this.carriage.train.derailed) {
            yRot = -90 + entity.yaw - this.derailAngle;
        } else {
            Vec3d leadingVec = this.leading().getPosition();
            Vec3d trailingVec = this.trailing().getPosition();
            double diffX = leadingVec.x - trailingVec.x;
            double diffY = leadingVec.y - trailingVec.y;
            double diffZ = leadingVec.z - trailingVec.z;
            yRot = (float) (MathHelper.atan2(diffZ, diffX) * 180 / Math.PI) + 90;
            xRot = (float) (Math.atan2(diffY, Math.sqrt(diffX * diffX + diffZ * diffZ))
                * 180 / Math.PI);
        }

        double newWheelAngle = (this.wheelAngle.getValue() - angleDiff) % 360;

        // Twice on the first update, so the previous value is not an angle the bogey never had.
        for (int i = 0; i < (entity.firstPositionUpdate ? 2 : 1); i++) {
            this.wheelAngle.setValue(newWheelAngle);
            this.pitch.setValue(xRot);
            this.yaw.setValue(-yRot);
        }
    }

    private NBTTagCompound createBogeyData() {
        BogeyStyle style = this.type.getDefaultStyle();
        NBTTagCompound data = style.defaultData.copy();
        data.setString(AbstractBogeyBlockEntity.STYLE_KEY, style.id.toString());
        return data;
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("Type", Block.REGISTRY.getNameForObject(this.type).toString());
        NBTTagList pointList = new NBTTagList();
        pointList.appendTag(this.points[0].write());
        pointList.appendTag(this.points[1].write());
        tag.setTag("Points", pointList);
        this.bogeyData.setString(AbstractBogeyBlockEntity.STYLE_KEY, this.getStyle().id.toString());
        tag.setTag("BogeyData", this.bogeyData);
        return tag;
    }

    public static @Nullable CarriageBogey read(NBTTagCompound tag, @Nullable TrackGraph graph) {
        Block block = Block.REGISTRY.getObject(new ResourceLocation(tag.getString("Type")));
        if (!(block instanceof AbstractBogeyBlock type)) {
            return null;
        }
        NBTTagList pointList = tag.getTagList("Points", 10);
        TravellingPoint point1 = TravellingPoint.read(pointList.getCompoundTagAt(0), graph);
        TravellingPoint point2 = TravellingPoint.read(pointList.getCompoundTagAt(1), graph);
        return new CarriageBogey(type, tag.getCompoundTag("BogeyData"), point1, point2);
    }
}
