/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.bell;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.WorldEntitySpawner;

/**
 * A haunted bell's pulse. It spreads out a layer at a time and marks each spot in the layer where
 * a monster could stand.
 */
public class SoulPulseEffect {

    public static final int MAX_DISTANCE = 11;

    public static final int TICKS_PER_LAYER = 6;

    private static final int WAITING_TICKS = 100;

    private static final List<List<BlockPos>> LAYERS = layers();

    public final BlockPos pos;

    public final int distance;

    /** The spots this pulse has marked. */
    public final List<BlockPos> added = new ArrayList<>();

    private int ticks;

    public SoulPulseEffect(BlockPos pos, int distance) {
        this.pos = pos;
        this.distance = distance;
        this.ticks = TICKS_PER_LAYER * distance;
    }

    public boolean finished() {
        return this.ticks <= -WAITING_TICKS;
    }

    /** The spots of the layer the pulse has just reached, or null between layers. */
    public List<BlockPos> tick(World world) {
        if (this.finished()) {
            return null;
        }
        this.ticks--;
        if (this.ticks < 0 || this.ticks % TICKS_PER_LAYER != 0) {
            return null;
        }
        List<BlockPos> spawns = this.spawnsIn(world, this.layer());
        // A layer with nowhere to stand takes no time.
        while (spawns.isEmpty() && this.ticks > 0) {
            this.ticks -= TICKS_PER_LAYER;
            spawns = this.spawnsIn(world, this.layer());
        }
        return spawns;
    }

    private int layer() {
        return this.distance - this.ticks / TICKS_PER_LAYER - 1;
    }

    public List<BlockPos> spawnsIn(World world, int layer) {
        List<BlockPos> spawns = new ArrayList<>();
        if (layer < 0 || layer >= MAX_DISTANCE) {
            return spawns;
        }
        for (BlockPos offset : LAYERS.get(layer)) {
            BlockPos at = this.pos.add(offset);
            if (canSpawnAt(world, at)) {
                spawns.add(at);
            }
        }
        return spawns;
    }

    public static boolean isDark(World world, BlockPos at) {
        return world.getLightFor(EnumSkyBlock.BLOCK, at) < 1;
    }

    private static boolean canSpawnAt(World world, BlockPos at) {
        return WorldEntitySpawner.canCreatureTypeSpawnAtLocation(
            EntityLiving.SpawnPlacementType.ON_GROUND, world, at)
            && world.getCollisionBoxes(null, new AxisAlignedBB(at.getX() + 0.4, at.getY(),
                at.getZ() + 0.4, at.getX() + 0.6, at.getY() + 0.75, at.getZ() + 0.6)).isEmpty();
    }

    /** The blocks at each rounded distance from the middle. */
    private static List<List<BlockPos>> layers() {
        List<List<BlockPos>> layers = new ArrayList<>();
        for (int i = 0; i < MAX_DISTANCE; i++) {
            layers.add(new ArrayList<>());
        }
        for (BlockPos at : BlockPos.getAllInBox(-MAX_DISTANCE, -MAX_DISTANCE, -MAX_DISTANCE,
            MAX_DISTANCE, MAX_DISTANCE, MAX_DISTANCE)) {
            int distance = (int) Math.round(Math.sqrt(at.distanceSq(0, 0, 0)));
            if (distance <= MAX_DISTANCE) {
                layers.get(Math.max(1, distance) - 1).add(at);
            }
        }
        return layers;
    }
}
