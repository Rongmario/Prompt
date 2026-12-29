/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.entity;

import zone.rong.prompt.client.CarriageParticles;
import zone.rong.prompt.infrastructure.network.PromptNetwork;
import net.minecraft.entity.player.EntityPlayerMP;
import zone.rong.prompt.client.CarriageSounds;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraft.nbt.NBTUtil;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.foundation.utility.AngleHelper;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import java.util.List;
import zone.rong.prompt.backport.util.Fields;
import zone.rong.prompt.infrastructure.config.TrainsConfig;
import zone.rong.prompt.content.trains.station.GlobalStation;
import zone.rong.prompt.content.contraptions.actors.controls.ControlsBlock;
import zone.rong.prompt.content.contraptions.StructureBlockInfo;
import zone.rong.prompt.content.contraptions.Contraption;
import net.minecraft.util.text.TextComponentKeybind;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.entity.EntityLivingBase;
import java.lang.reflect.Field;
import net.minecraft.entity.Entity;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.content.contraptions.OrientedContraptionEntity;
import zone.rong.prompt.content.trains.GlobalRailwayManager;
import zone.rong.prompt.content.trains.schedule.ScheduleHandler;

/**
 * One carriage, as it exists in the world. It is drawn and collided with like any other
 * structure, but nothing it does comes from the block it was built on: a train walks the track
 * graph and tells its carriages where to be.
 *
 * <p>The train also decides whether the entity exists. One that no train on the railway owns takes
 * itself out of the world. The position never comes from {@link #tickContraption}, because the
 * oriented entity would try to follow a vehicle the carriage does not have.
 */
public class CarriageContraptionEntity extends OrientedContraptionEntity {

    private static final String MOUNTED_AT = "PromptMountedAt";

    /**
     * Create sends the carriage's wheel points and lets the client walk them itself. Prompt sends
     * the angles that get drawn, because the position already arrives with the entity every tick.
     */
    private static final DataParameter<Float> CARRIAGE_YAW = EntityDataManager
        .createKey(CarriageContraptionEntity.class, DataSerializers.FLOAT);
    private static final DataParameter<Float> CARRIAGE_PITCH = EntityDataManager
        .createKey(CarriageContraptionEntity.class, DataSerializers.FLOAT);

    /** How far each bogey's wheels have rolled, and how far it is turned under the carriage. */
    private static final DataParameter<Boolean> SCHEDULED = EntityDataManager
        .createKey(CarriageContraptionEntity.class, DataSerializers.BOOLEAN);

    private static final List<DataParameter<Float>> BOGEY_WHEELS = bogeyKeys();
    private static final List<DataParameter<Float>> BOGEY_TURNS = bogeyKeys();

    private static List<DataParameter<Float>> bogeyKeys() {
        return List.of(
            EntityDataManager.createKey(CarriageContraptionEntity.class, DataSerializers.FLOAT),
            EntityDataManager.createKey(CarriageContraptionEntity.class, DataSerializers.FLOAT));
    }

    private final float[] wheels = new float[2];
    private final float[] prevWheels = new float[2];

    public @Nullable UUID trainId;
    public int carriageIndex;

    /** Set once the carriage has been placed by its train, so a half-built one is not drawn. */
    public boolean validForRender;

    /** True until the train has told the carriage where it is, so no angle is interpolated from. */
    public boolean firstPositionUpdate = true;

    private @Nullable Carriage carriage;

    private static final Field JUMPING =
        Fields.find(EntityLivingBase.class, "isJumping", "field_70703_bu");

    private boolean driven;

    private boolean playingTune;
    private boolean tuneBackwards;
    private int tuneTick;

    @SideOnly(Side.CLIENT)
    private CarriageSounds sounds;

    @SideOnly(Side.CLIENT)
    private CarriageParticles particles;
    private int hudCooldown;

    /** How far off the station was when the driver began to be brought into it. */
    private double approachDistance;

    private @Nullable Vec3d stoodAt;
    private @Nullable Vec3d movedFrom;

    public CarriageContraptionEntity(World world) {
        super(world);
    }

    public boolean hasSchedule() {
        return this.dataManager.get(SCHEDULED);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(CARRIAGE_YAW, 0.0F);
        this.dataManager.register(CARRIAGE_PITCH, 0.0F);
        this.dataManager.register(SCHEDULED, false);
        for (int i = 0; i < 2; i++) {
            this.dataManager.register(BOGEY_WHEELS.get(i), 0.0F);
            this.dataManager.register(BOGEY_TURNS.get(i), 0.0F);
        }
    }

    public float getWheelAngle(boolean leading, float partialTick) {
        int i = leading ? 0 : 1;
        return AngleHelper.angleLerp(partialTick, this.prevWheels[i], this.wheels[i]);
    }

    public float getBogeyTurn(boolean leading) {
        return this.dataManager.get(BOGEY_TURNS.get(leading ? 0 : 1));
    }

    public @Nullable Carriage getCarriage() {
        return this.carriage;
    }

    /** Called by the carriage that owns this entity, on both sides. */
    public void setCarriage(Carriage carriage) {
        this.carriage = carriage;
        this.trainId = carriage.train == null ? null : carriage.train.id;
        this.carriageIndex = carriage.train == null
            ? 0 : carriage.train.carriages.indexOf(carriage);
    }

    public static CarriageContraptionEntity create(World world, CarriageContraption contraption) {
        CarriageContraptionEntity entity = new CarriageContraptionEntity(world);
        entity.setContraption(contraption);
        EnumFacing assemblyDirection = contraption.getAssemblyDirection();
        entity.setInitialOrientation(assemblyDirection == null
            ? EnumFacing.SOUTH : assemblyDirection.rotateY());
        entity.startAtInitialYaw();
        return entity;
    }

    /**
     * The train and the position packets move a carriage before its update, so vanilla's previous
     * position is taken too late to show any movement.
     */
    @Override
    public void onUpdate() {
        this.movedFrom = this.stoodAt;
        this.stoodAt = this.getPositionVector();
        super.onUpdate();
    }

    @Override
    public Vec3d getPrevAnchorVec() {
        return this.movedFrom == null ? this.getAnchorVec()
            : this.movedFrom.subtract(0.5D, 0.0D, 0.5D);
    }

    @Override
    protected void tickContraption() {
        if (!this.world.isRemote && (this.carriage == null
            || GlobalRailwayManager.get().getTrain(this.trainId) != this.carriage.train)) {
            this.setDead();
            return;
        }
        if (this.nonDamageTicks > 0) {
            this.nonDamageTicks--;
        }
        this.tickActors();

        if (!this.world.isRemote) {
            this.tickDriving();
            this.carriage.stalled = this.isStalled();
            this.dataManager.set(CARRIAGE_YAW, this.yaw);
            this.dataManager.set(CARRIAGE_PITCH, this.pitch);
            this.dataManager.set(SCHEDULED, this.carriage.train.runtime.getSchedule() != null);
            this.syncBogeys();
            this.tickTune();
            return;
        }

        this.prevYaw = this.yaw;
        this.prevPitch = this.pitch;
        this.yaw = this.dataManager.get(CARRIAGE_YAW);
        this.pitch = this.dataManager.get(CARRIAGE_PITCH);
        for (int i = 0; i < 2; i++) {
            this.prevWheels[i] = this.wheels[i];
            this.wheels[i] = this.dataManager.get(BOGEY_WHEELS.get(i));
        }
        if (this.firstPositionUpdate) {
            this.prevYaw = this.yaw;
            this.prevPitch = this.pitch;
            this.firstPositionUpdate = false;
        }
        this.validForRender = true;
        this.tickEffects();
    }

    @SideOnly(Side.CLIENT)
    private void tickEffects() {
        if (this.sounds == null) {
            this.sounds = new CarriageSounds(this);
        }
        this.sounds.tick();
        if (this.particles == null) {
            this.particles = new CarriageParticles(this);
        }
        this.particles.tick();
    }

    /** The carriage leading a train into a station plays the train's bells and whistles in turn. */
    private void tickTune() {
        Train train = this.carriage.train;
        Navigation navigation = train.navigation;
        if (navigation.announceArrival && Math.abs(navigation.distanceToDestination) < 60
            && this.carriageIndex == (train.speed < 0 ? train.carriages.size() - 1 : 0)) {
            navigation.announceArrival = false;
            this.playingTune = true;
            this.tuneBackwards = train.speed < 0;
            this.tuneTick = Integer.MIN_VALUE;
        }
        if (!this.playingTune) {
            return;
        }
        if (this.tuneTick == Integer.MIN_VALUE) {
            Integer start = null;
            for (int i = 0; i < train.carriages.size() && start == null; i++) {
                CarriageContraptionEntity entity = train.carriages
                    .get(this.tuneBackwards ? train.carriages.size() - 1 - i : i).getEntity();
                if (entity == null || !(entity.getContraption() instanceof CarriageContraption contraption)) {
                    break;
                }
                start = this.tuneBackwards ? contraption.soundQueue.lastTick() : contraption.soundQueue.firstTick();
            }
            if (start == null) {
                this.playingTune = false;
                return;
            }
            this.tuneTick = start;
        }
        if (this.ticksExisted % 2 == 0) {
            return;
        }
        boolean more = false;
        for (Carriage each : train.carriages) {
            CarriageContraptionEntity entity = each.getEntity();
            if (entity != null && entity.getContraption() instanceof CarriageContraption contraption) {
                more |= contraption.soundQueue.tick(entity, contraption.getBlocks(), this.tuneTick,
                    this.tuneBackwards);
            }
        }
        this.playingTune = more;
        this.tuneTick += this.tuneBackwards ? -1 : 1;
    }

    private void syncBogeys() {
        if (!(this.getContraption() instanceof CarriageContraption contraption)) {
            return;
        }
        // Distance counts up moving against the assembly direction, and a wheel drawn in the
        // structure's own frame turns the other way round when that points down its axis.
        EnumFacing assembled = contraption.getAssemblyDirection();
        float roll = assembled != null
            && assembled.getAxisDirection() == EnumFacing.AxisDirection.NEGATIVE ? -1 : 1;
        for (int i = 0; i < (this.carriage.isOnTwoBogeys() ? 2 : 1); i++) {
            CarriageBogey bogey = i == 0
                ? this.carriage.leadingBogey() : this.carriage.trailingBogey();
            this.dataManager.set(BOGEY_WHEELS.get(i), roll * bogey.wheelAngle.getValue());

            // A bogey looks the same either way round, so only the lean within half a turn counts.
            float turn = MathHelper.wrapDegrees(this.yaw + bogey.yaw.getValue() - 90);
            if (turn > 90) {
                turn -= 180;
            } else if (turn < -90) {
                turn += 180;
            }
            this.dataManager.set(BOGEY_TURNS.get(i), turn);
        }
    }

    /** A blaze burner aboard takes a schedule, if nothing else wants the click. */
    @Override
    public boolean handlePlayerInteraction(EntityPlayer player, EnumHand hand, BlockPos localPos) {
        if (player.getHeldItem(hand).getItem() == AllItems.WRENCH.get() && this.carriage != null) {
            TrainRelocator.start(player, this.carriage.train);
            return true;
        }
        return super.handlePlayerInteraction(player, hand, localPos)
            || ScheduleHandler.interact(player, hand, this, localPos);
    }

    /** The railway data already holds every carriage, so a chunk must not keep a second copy. */
    /** Its train decides when it goes through a portal. */
    @Override
    public void setPortal(BlockPos pos) {}

    @Override
    public boolean writeToNBTOptional(NBTTagCompound tag) {
        return false;
    }

    @Override
    protected void writeAdditional(NBTTagCompound tag, boolean spawnPacket) {
        super.writeAdditional(tag, spawnPacket);
        if (this.trainId != null) {
            tag.setUniqueId("TrainId", this.trainId);
        }
        tag.setInteger("CarriageIndex", this.carriageIndex);
    }

    @Override
    protected void readAdditional(NBTTagCompound tag, boolean spawnPacket) {
        super.readAdditional(tag, spawnPacket);
        this.trainId = tag.hasUniqueId("TrainId") ? tag.getUniqueId("TrainId") : null;
        this.carriageIndex = tag.getInteger("CarriageIndex");
    }

    /** The ways this carriage can be driven right now, by blaze burners and seated mobs. */
    public int checkConductors() {
        if (!(this.getContraption() instanceof CarriageContraption contraption)) {
            return 0;
        }
        int sides = contraption.getBlockConductors();
        for (Entity passenger : this.getPassengers()) {
            BlockPos seat = passenger instanceof EntityPlayer
                ? null : contraption.getSeatOf(passenger.getUniqueID());
            if (seat != null) {
                sides |= contraption.getConductorSides(seat);
            }
        }
        return sides;
    }

    /** Takes the train off its schedule for a player at the controls. */
    public boolean startDriving() {
        if (this.carriage == null || this.carriage.train.derailed) {
            return false;
        }
        Train train = this.carriage.train;
        if (train.runtime.getSchedule() != null && !train.runtime.paused) {
            train.status.manualControls();
        }
        train.navigation.cancelNavigation();
        train.navigation.waitingForSignal = null;
        train.runtime.paused = true;
        return true;
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        if (!this.world.isRemote && passenger instanceof EntityPlayer) {
            passenger.getEntityData().setTag(MOUNTED_AT, NBTUtil.createPosTag(new BlockPos(passenger)));
        }
    }

    @Override
    public void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        NBTTagCompound data = passenger.getEntityData();
        if (this.world.isRemote || !(passenger instanceof EntityPlayer player) || !data.hasKey(MOUNTED_AT)) {
            return;
        }
        if (NBTUtil.getPosFromTag(data.getCompoundTag(MOUNTED_AT)).distanceSq(new BlockPos(player)) > 5000 * 5000) {
            AllAdvancements.LONG_TRAVEL.awardTo(player);
        }
        data.removeTag(MOUNTED_AT);
    }

    /** The player riding at the controls, who is the only rider without a seat. */
    public @Nullable EntityPlayer getDriver() {
        Contraption contraption = this.getContraption();
        if (contraption == null || this.getControlsSeat() == null) {
            return null;
        }
        for (Entity passenger : this.getPassengers()) {
            if (passenger instanceof EntityPlayer player
                && contraption.getSeatOf(player.getUniqueID()) == null) {
                return player;
            }
        }
        return null;
    }

    private void tickDriving() {
        EntityPlayer driver = this.getDriver();
        Train train = this.carriage.train;
        if (driver == null || train.derailed || driver.isSpectator()) {
            if (this.driven) {
                train.navigation.cancelNavigation();
                train.manualSteer = TravellingPoint.SteerDirection.NONE;
                this.driven = false;
            }
            return;
        }
        this.driven = true;
        // A rider's movement keys reach the server as these, so no packet of our own is needed.
        this.drive(driver, (int) Math.signum(driver.moveForward),
            (int) Math.signum(driver.moveStrafing), Fields.getBoolean(driver, JUMPING));
    }

    /** Whether the controls being driven from face against the way the train was assembled. */
    public boolean controlsReversed(Contraption contraption, @Nullable BlockPos controls) {
        StructureBlockInfo info = controls == null ? null : contraption.getBlocks().get(controls);
        return info != null && info.state().getBlock() instanceof ControlsBlock
            && info.state().getValue(ControlsBlock.FACING)
                != ((CarriageContraption) contraption).getAssemblyDirection();
    }

    /**
     * One tick of manual driving. {@code forward} and {@code left} are relative to the driver, and
     * {@code approach} is held to be brought into the next station.
     */
    public void drive(EntityPlayer driver, int forward, int left, boolean approach) {
        Train train = this.carriage.train;
        BlockPos controls = this.getControlsSeat();
        boolean inverted = this.controlsReversed(this.getContraption(), controls);

        if (this.hudCooldown-- <= 0 && driver instanceof EntityPlayerMP player) {
            double rolling = train.speedBeforeStall != null ? train.speedBeforeStall : train.speed;
            PromptNetwork.sendToClient(player, new TrainHudPacket(
                (float) (Math.abs(rolling) / (train.maxSpeed() * TrainsConfig.MANUAL_SPEED_MODIFIER)),
                train.throttle));
            this.hudCooldown = 5;
        }
        int targetSpeed = inverted ? -forward : forward;
        int targetSteer = inverted ? -left : left;

        if (targetSpeed != 0) {
            train.burnFuel();
        }

        GlobalStation station = train.getCurrentStation();
        if (station != null && approach) {
            prompt(driver, new TrainPromptPacket(
                new TextComponentTranslation("prompt.train.arrived_at", station.name)));
            return;
        }
        if (train.speedBeforeStall != null && targetSpeed != 0
            && Math.signum(train.speedBeforeStall) != targetSpeed) {
            train.speedBeforeStall = null;
        }
        if (station != null && targetSpeed != 0) {
            prompt(driver, new TrainPromptPacket(
                new TextComponentTranslation("prompt.train.departing_from", station.name)));
        }

        if (station == null) {
            Navigation navigation = train.navigation;
            if (navigation.destination != null) {
                if (approach) {
                    double still = navigation.distanceToDestination / this.approachDistance;
                    prompt(driver, new TrainPromptPacket(
                        (int) (MathHelper.clamp(1 - (1 - still) * (1 - still), 0, 1) * TrainPromptPacket.BAR)));
                    train.manualTick = true;
                    return;
                }
                navigation.cancelNavigation();
            }
            double direction = targetSpeed != 0 ? targetSpeed : train.speed;
            GlobalStation ahead = navigation.findNearestApproachable(
                !train.doubleEnded || (direction != 0 ? direction > 0 : !inverted));
            if (ahead != null) {
                if (approach) {
                    train.manualTick = true;
                    navigation.startNavigation(navigation.findPathTo(ahead, -1));
                    train.manualTick = false;
                    this.approachDistance = navigation.distanceToDestination;
                    return;
                }
                prompt(driver, new TrainPromptPacket(new TextComponentTranslation(
                    "prompt.contraption.controls.approach_station",
                    new TextComponentKeybind("key.jump"), ahead.name)));
            }
        }

        train.manualSteer = targetSteer < 0 ? TravellingPoint.SteerDirection.RIGHT
            : targetSteer > 0 ? TravellingPoint.SteerDirection.LEFT
            : TravellingPoint.SteerDirection.NONE;

        double topSpeed = train.maxSpeed() * TrainsConfig.MANUAL_SPEED_MODIFIER;
        double cappedSpeed = topSpeed * train.throttle;
        if (onCurve(this.carriage.getLeadingPoint())
            || onCurve(this.carriage.getTrailingPoint())) {
            topSpeed = train.maxTurnSpeed();
        }
        boolean reversing = inverted ^ targetSpeed < 0;
        if (reversing) {
            topSpeed /= 4;
        }
        boolean braking = Math.abs(Math.signum(targetSpeed) - Math.signum(train.speed)) > 1.5D;
        if (reversing && !braking) {
            train.backwardsDriver = driver;
        }
        train.targetSpeed = Math.min(topSpeed, cappedSpeed) * targetSpeed;
        train.manualTick = true;
        // Braking against the way it rolls is twice as strong.
        train.approachTargetSpeed(braking ? 2 : 1);
    }

    private static boolean onCurve(TravellingPoint point) {
        return point.edge != null && point.edge.getTurn() != null
            && point.edge.getTurn().slowsTrains();
    }

    private static void prompt(EntityPlayer driver, TrainPromptPacket packet) {
        if (driver instanceof EntityPlayerMP player) {
            PromptNetwork.sendToClient(player, packet);
        }
    }
}
