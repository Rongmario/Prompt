/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.minecart.capability;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityMinecartEmpty;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.content.contraptions.OrientedContraptionEntity;
import zone.rong.prompt.content.contraptions.minecart.CouplingHandler;

/**
 * The extra state Create gives a minecart: whether it is being held still, and what it is coupled
 * to at either end.
 *
 * <p>A coupling is recorded twice, once on each cart, so either end can be reached from the other
 * without a global index. The cart that holds the {@code main} half is the one that leads, which is
 * what makes a chain of carts directional.
 *
 * <p>Stalling is two separate flags. A coupling waiting on an unloaded neighbour sets the internal
 * one, a contraption that cannot move sets the external one, and the cart is held while either is
 * set, so neither can release the other's hold.
 */
public class MinecartController {

    private static final int CHAIN_SAFETY_LIMIT = 1000;

    private WeakReference<EntityMinecart> weakRef;
    private boolean needsEntryRefresh = true;

    private @Nullable StallData internalStall;
    private @Nullable StallData externalStall;

    private @Nullable CouplingData mainCoupling;
    private @Nullable CouplingData connectedCoupling;

    public MinecartController(@Nullable EntityMinecart minecart) {
        this.weakRef = new WeakReference<>(minecart);
    }

    public @Nullable EntityMinecart cart() {
        return this.weakRef.get();
    }

    public boolean isPresent() {
        EntityMinecart cart = this.cart();
        return cart != null && !cart.isDead;
    }

    private @Nullable World getWorld() {
        EntityMinecart cart = this.cart();
        return cart == null ? null : cart.world;
    }

    public void tick() {
        EntityMinecart cart = this.cart();
        World world = this.getWorld();
        if (cart == null || world == null) {
            return;
        }

        if (this.needsEntryRefresh) {
            CapabilityMinecartController.queueAddition(world, cart);
            this.needsEntryRefresh = false;
        }

        if (this.internalStall != null) {
            this.internalStall.hold(cart);
        }
        if (this.externalStall != null) {
            this.externalStall.hold(cart);
        }

        if (world.isRemote) {
            return;
        }

        // A coupling whose other end is gone or stalled holds this cart too, or the pair would
        // stretch apart. Only the partner's external stall counts, because two carts waiting on
        // each other would never set off again.
        boolean waiting = false;
        for (boolean main : new boolean[] { true, false }) {
            CouplingData coupling = this.coupling(main);
            if (coupling == null) {
                continue;
            }
            MinecartController other =
                CapabilityMinecartController.getIfPresent(world, coupling.idOfCart(!main));
            waiting |= other == null || !other.isPresent() || other.externalStall != null;
        }
        this.setStalled(waiting, true);
        this.ejectOnActivatorRail(cart);
    }

    /**
     * An activator rail throws a cart contraption off, which is how vanilla unloads a cart. Vanilla
     * already does that for the rideable cart, once the rail is powered.
     */
    private void ejectOnActivatorRail(EntityMinecart cart) {
        if (cart instanceof EntityMinecartEmpty) {
            return;
        }
        List<Entity> passengers = cart.getPassengers();
        if (passengers.isEmpty() || !(passengers.get(0) instanceof AbstractContraptionEntity)) {
            return;
        }

        int x = MathHelper.floor(cart.posX);
        int y = MathHelper.floor(cart.posY);
        int z = MathHelper.floor(cart.posZ);
        if (cart.world.getBlockState(new BlockPos(x, y - 1, z)).getBlock()
            == Blocks.ACTIVATOR_RAIL) {
            y--;
        }
        if (!cart.canUseRail()
            || cart.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.ACTIVATOR_RAIL) {
            return;
        }

        cart.removePassengers();
        if (cart.getRollingAmplitude() == 0) {
            cart.setRollingDirection(-cart.getRollingDirection());
            cart.setRollingAmplitude(10);
            cart.setDamage(50.0F);
            cart.velocityChanged = true;
        }
    }

    public boolean isFullyCoupled() {
        return this.isLeadingCoupling() && this.isConnectedToCoupling();
    }

    public boolean isLeadingCoupling() {
        return this.mainCoupling != null;
    }

    public boolean isConnectedToCoupling() {
        return this.connectedCoupling != null;
    }

    public boolean isCoupledThroughContraption() {
        return this.hasContraptionCoupling(true) || this.hasContraptionCoupling(false);
    }

    public boolean hasContraptionCoupling(boolean main) {
        CouplingData coupling = this.coupling(main);
        return coupling != null && coupling.contraption;
    }

    public float getCouplingLength(boolean leading) {
        CouplingData coupling = this.coupling(leading);
        return coupling == null ? 0 : coupling.length;
    }

    public @Nullable UUID getCoupledCart(boolean asMain) {
        CouplingData coupling = this.coupling(asMain);
        return coupling == null ? null : coupling.idOfCart(!asMain);
    }

    public void decouple() {
        World world = this.getWorld();
        if (world == null) {
            return;
        }
        for (boolean main : new boolean[] { true, false }) {
            CouplingData coupling = this.coupling(main);
            if (coupling == null) {
                continue;
            }
            MinecartController other =
                CapabilityMinecartController.getIfPresent(world, coupling.idOfCart(!main));
            if (other == null) {
                continue;
            }
            this.removeConnection(main);
            other.removeConnection(!main);
        }
    }

    public void removeConnection(boolean main) {
        World world = this.getWorld();
        EntityMinecart cart = this.cart();

        // A coupling that was a contraption's own takes the contraption apart with it, because the
        // structure spanned both carts.
        if (this.hasContraptionCoupling(main) && world != null && !world.isRemote && cart != null) {
            List<Entity> passengers = cart.getPassengers();
            if (!passengers.isEmpty()
                && passengers.get(0) instanceof AbstractContraptionEntity contraption) {
                contraption.disassemble();
            }
        }

        this.setCoupling(main, null);
        this.needsEntryRefresh |= main;
        this.sendData();
    }

    /**
     * Turns the chain this cart is in around, so that this cart can take the end the new coupling
     * needs. Every cart along it swaps which of its two couplings leads.
     */
    public void prepareForCoupling(boolean isLeading) {
        // Nothing to turn around unless the end the new coupling wants is already taken.
        if (isLeading ? !this.isLeadingCoupling() : !this.isConnectedToCoupling()) {
            return;
        }

        World world = this.getWorld();
        if (world == null) {
            return;
        }

        List<MinecartController> toFlip = new ArrayList<>();
        MinecartController current = this;
        boolean forward = current.isLeadingCoupling();

        for (int safety = CHAIN_SAFETY_LIMIT; current != null; safety--) {
            if (safety <= 0) {
                Prompt.LOGGER.warn("Infinite loop while turning a coupling chain around");
                return;
            }
            toFlip.add(current);
            current = CouplingHandler.getNextInCouplingChain(world, current, forward);
        }

        for (MinecartController controller : toFlip) {
            controller.flip();
            if (controller != this) {
                controller.sendData();
            }
        }
    }

    private void flip() {
        for (boolean main : new boolean[] { true, false }) {
            CouplingData coupling = this.coupling(main);
            if (coupling != null) {
                coupling.flip();
                this.flipContraptionCoupling(coupling);
            }
        }
        CouplingData swap = this.mainCoupling;
        this.mainCoupling = this.connectedCoupling;
        this.connectedCoupling = swap;
        this.needsEntryRefresh = true;
    }

    /** A structure spanning the coupling reads which cart leads, so it has to turn around too. */
    private void flipContraptionCoupling(CouplingData coupling) {
        EntityMinecart cart = this.cart();
        if (!coupling.contraption || cart == null || cart.getPassengers().isEmpty()) {
            return;
        }
        if (!(cart.getPassengers().get(0) instanceof OrientedContraptionEntity contraption)) {
            return;
        }
        UUID couplingId = contraption.getCouplingId();
        if (coupling.mainCartId.equals(couplingId)) {
            contraption.setCouplingId(coupling.connectedCartId);
        } else if (coupling.connectedCartId.equals(couplingId)) {
            contraption.setCouplingId(coupling.mainCartId);
        }
    }

    public void coupleWith(boolean isLeading, UUID coupled, float length, boolean contraption) {
        EntityMinecart cart = this.cart();
        if (cart == null) {
            return;
        }
        UUID own = cart.getUniqueID();
        UUID mainId = isLeading ? own : coupled;
        UUID connectedId = isLeading ? coupled : own;
        this.setCoupling(isLeading,
            new CouplingData(mainId, connectedId, length, contraption));
        this.needsEntryRefresh |= isLeading;
        this.sendData();
    }

    public boolean isStalled() {
        return this.internalStall != null || this.externalStall != null;
    }

    public void setStalledExternally(boolean stall) {
        this.setStalled(stall, false);
    }

    private void setStalled(boolean stall, boolean internal) {
        StallData current = internal ? this.internalStall : this.externalStall;
        if ((current != null) == stall) {
            return;
        }
        EntityMinecart cart = this.cart();
        if (cart == null) {
            return;
        }

        if (stall) {
            this.set(internal, new StallData(cart));
            this.sendData();
            return;
        }

        // The motion the cart had when it stopped is only given back once nothing else holds it.
        StallData other = internal ? this.externalStall : this.internalStall;
        if (other == null && current != null) {
            current.release(cart);
        }
        this.set(internal, null);
        this.sendData();
    }

    public void sendData() {
        this.sendData(null);
    }

    public void sendData(@Nullable EntityMinecart cart) {
        if (cart != null) {
            this.weakRef = new WeakReference<>(cart);
            this.needsEntryRefresh = true;
        }
        World world = this.getWorld();
        if (world == null || world.isRemote) {
            return;
        }
        CapabilityMinecartController.broadcast(this);
    }

    public NBTTagCompound serializeNBT() {
        NBTTagCompound tag = new NBTTagCompound();
        if (this.internalStall != null) {
            tag.setTag("InternalStallData", this.internalStall.serialize());
        }
        if (this.externalStall != null) {
            tag.setTag("StallData", this.externalStall.serialize());
        }
        if (this.mainCoupling != null) {
            tag.setTag("MainCoupling", this.mainCoupling.serialize());
        }
        if (this.connectedCoupling != null) {
            tag.setTag("ConnectedCoupling", this.connectedCoupling.serialize());
        }
        return tag;
    }

    public void deserializeNBT(NBTTagCompound tag) {
        this.internalStall = tag.hasKey("InternalStallData")
            ? StallData.read(tag.getCompoundTag("InternalStallData")) : null;
        this.externalStall = tag.hasKey("StallData")
            ? StallData.read(tag.getCompoundTag("StallData")) : null;
        this.mainCoupling = tag.hasKey("MainCoupling")
            ? CouplingData.read(tag.getCompoundTag("MainCoupling")) : null;
        this.connectedCoupling = tag.hasKey("ConnectedCoupling")
            ? CouplingData.read(tag.getCompoundTag("ConnectedCoupling")) : null;
        this.needsEntryRefresh = true;
    }

    private @Nullable CouplingData coupling(boolean main) {
        return main ? this.mainCoupling : this.connectedCoupling;
    }

    private void setCoupling(boolean main, @Nullable CouplingData coupling) {
        if (main) {
            this.mainCoupling = coupling;
        } else {
            this.connectedCoupling = coupling;
        }
    }

    private void set(boolean internal, @Nullable StallData data) {
        if (internal) {
            this.internalStall = data;
        } else {
            this.externalStall = data;
        }
    }

    private static final class CouplingData {

        private UUID mainCartId;
        private UUID connectedCartId;
        private final float length;
        private final boolean contraption;

        private CouplingData(UUID mainCartId, UUID connectedCartId, float length,
                             boolean contraption) {
            this.mainCartId = mainCartId;
            this.connectedCartId = connectedCartId;
            this.length = length;
            this.contraption = contraption;
        }

        void flip() {
            UUID swap = this.mainCartId;
            this.mainCartId = this.connectedCartId;
            this.connectedCartId = swap;
        }

        UUID idOfCart(boolean main) {
            return main ? this.mainCartId : this.connectedCartId;
        }

        NBTTagCompound serialize() {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setUniqueId("Main", this.mainCartId);
            tag.setUniqueId("Connected", this.connectedCartId);
            tag.setFloat("Length", this.length);
            tag.setBoolean("Contraption", this.contraption);
            return tag;
        }

        static CouplingData read(NBTTagCompound tag) {
            return new CouplingData(tag.getUniqueId("Main"), tag.getUniqueId("Connected"),
                tag.getFloat("Length"), tag.getBoolean("Contraption"));
        }
    }

    /** Where a held cart was, so it can be put back in motion exactly as it was. */
    private static final class StallData {

        private Vec3d motion;
        private float yaw;
        private float pitch;

        private StallData() {
            this.motion = Vec3d.ZERO;
        }

        StallData(EntityMinecart cart) {
            this.motion = new Vec3d(cart.motionX, cart.motionY, cart.motionZ);
            this.yaw = cart.rotationYaw;
            this.pitch = cart.rotationPitch;
            this.hold(cart);
        }

        void hold(EntityMinecart cart) {
            cart.motionX = 0;
            cart.motionY = 0;
            cart.motionZ = 0;
            cart.rotationYaw = this.yaw;
            cart.rotationPitch = this.pitch;
        }

        void release(EntityMinecart cart) {
            cart.motionX = this.motion.x;
            cart.motionY = this.motion.y;
            cart.motionZ = this.motion.z;
        }

        NBTTagCompound serialize() {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setDouble("MotionX", this.motion.x);
            tag.setDouble("MotionY", this.motion.y);
            tag.setDouble("MotionZ", this.motion.z);
            tag.setFloat("Yaw", this.yaw);
            tag.setFloat("Pitch", this.pitch);
            return tag;
        }

        static StallData read(NBTTagCompound tag) {
            StallData data = new StallData();
            data.motion = new Vec3d(tag.getDouble("MotionX"), tag.getDouble("MotionY"),
                tag.getDouble("MotionZ"));
            data.yaw = tag.getFloat("Yaw");
            data.pitch = tag.getFloat("Pitch");
            return data;
        }
    }
}
