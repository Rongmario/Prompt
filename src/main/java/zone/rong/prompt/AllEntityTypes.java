/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt;

import zone.rong.prompt.backport.registrate.EntityEntry;
import zone.rong.prompt.content.equipment.blueprint.BlueprintEntity;
import zone.rong.prompt.content.contraptions.actors.seat.SeatEntity;
import zone.rong.prompt.content.logistics.box.PackageEntity;
import zone.rong.prompt.content.equipment.potatoCannon.PotatoProjectileEntity;
import zone.rong.prompt.content.contraptions.ControlledContraptionEntity;
import zone.rong.prompt.content.contraptions.OrientedContraptionEntity;
import zone.rong.prompt.content.contraptions.gantry.GantryContraptionEntity;
import zone.rong.prompt.content.contraptions.glue.SuperGlueEntity;
import zone.rong.prompt.content.trains.entity.CarriageContraptionEntity;

/**
 * Every entity Prompt registers. Mirrors Create's {@code AllEntityTypes}.
 */
public final class AllEntityTypes {

    /** The seat a rider actually sits on. It never moves, so it is tracked rarely. */
    public static final EntityEntry<SeatEntity> SEAT = Prompt.REGISTRATE
        .entity("seat", SeatEntity.class, SeatEntity::new)
        .tracker(64, 20, false)
        .register();

    /** Falls and is shoved about by its neighbours, so it is tracked like any loose entity. */
    public static final EntityEntry<PackageEntity> PACKAGE = Prompt.REGISTRATE
        .entity("package", PackageEntity.class, PackageEntity::new)
        .tracker(64, 3, true)
        .register();

    /**
     * Tracked far and updated rarely, because a glue box never moves. It only has to exist on the
     * client so the selection outline can be drawn.
     */
    public static final EntityEntry<SuperGlueEntity> SUPER_GLUE = Prompt.REGISTRATE
        .entity("super_glue", SuperGlueEntity.class, SuperGlueEntity::new)
        .tracker(256, 20, false)
        .register();

    /**
     * Its position and angle come from the controller block, so motion is never synced. Tracked
     * every tick, because the structure is what the player is standing on.
     */
    public static final EntityEntry<ControlledContraptionEntity> CONTROLLED_CONTRAPTION =
        Prompt.REGISTRATE
            .entity("contraption", ControlledContraptionEntity.class,
                ControlledContraptionEntity::new)
            .tracker(128, 1, false)
            .register();

    /**
     * Carried by something else and told nothing but its own yaw, so it is tracked like the
     * controlled one. Its position comes from whatever it is riding.
     */
    public static final EntityEntry<OrientedContraptionEntity> ORIENTED_CONTRAPTION =
        Prompt.REGISTRATE
            .entity("oriented_contraption", OrientedContraptionEntity.class,
                OrientedContraptionEntity::new)
            .tracker(128, 1, false)
            .register();

    /** Translates along one axis and nothing more, so its position is all the client is told. */
    public static final EntityEntry<GantryContraptionEntity> GANTRY_CONTRAPTION = Prompt.REGISTRATE
        .entity("gantry_contraption", GantryContraptionEntity.class, GantryContraptionEntity::new)
        .tracker(128, 1, false)
        .register();

    /**
     * Positioned by its train rather than by anything it rides, so the client is told its place
     * every tick like the other structures.
     */
    public static final EntityEntry<CarriageContraptionEntity> CARRIAGE_CONTRAPTION =
        Prompt.REGISTRATE
            .entity("carriage_contraption", CarriageContraptionEntity.class,
                CarriageContraptionEntity::new)
            .tracker(256, 1, false)
            .register();

    /** A thrown item, tracked the way vanilla tracks its own projectiles. */
    public static final EntityEntry<PotatoProjectileEntity> POTATO_PROJECTILE = Prompt.REGISTRATE
        .entity("potato_projectile", PotatoProjectileEntity.class, PotatoProjectileEntity::new)
        .tracker(64, 10, true)
        .register();

    /** Hangs still on a wall, so it is told its place once and nothing after that. */
    public static final EntityEntry<BlueprintEntity> CRAFTING_BLUEPRINT = Prompt.REGISTRATE
        .entity("crafting_blueprint", BlueprintEntity.class, BlueprintEntity::new)
        .tracker(256, Integer.MAX_VALUE, false)
        .register();

    private AllEntityTypes() {}
}
