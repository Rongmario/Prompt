/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.minecart.capability;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

import javax.annotation.Nullable;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityInject;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.contraptions.minecart.CouplingHandler;
import zone.rong.prompt.content.contraptions.minecart.CouplingPhysics;
import zone.rong.prompt.content.contraptions.sync.MinecartControllerUpdatePacket;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * The index of every loaded cart that has a controller, which is how one end of a coupling finds
 * the other from nothing but a UUID.
 *
 * <p>Additions and removals are queued rather than applied where they happen, because both arrive
 * from events that fire while the world is iterating its entities.
 *
 * <p>Create holds this per world through its own helper; here a weak map keyed on the world does
 * the same job, and the maps go when the world does.
 */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public final class CapabilityMinecartController {

    @CapabilityInject(MinecartController.class)
    public static @Nullable Capability<MinecartController> CAPABILITY;

    private static final ResourceLocation KEY =
        new ResourceLocation(Prompt.ID, "minecart_controller");

    private static final Map<World, Map<UUID, MinecartController>> LOADED =
        Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<World, Set<UUID>> WITH_COUPLING =
        Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<World, Queue<EntityMinecart>> QUEUED_ADDITIONS =
        Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<World, Queue<UUID>> QUEUED_UNLOADS =
        Collections.synchronizedMap(new WeakHashMap<>());

    private CapabilityMinecartController() {}

    public static void register() {
        CapabilityManager.INSTANCE.register(MinecartController.class, new Storage(),
            () -> new MinecartController(null));
    }

    public static @Nullable MinecartController getIfPresent(World world, @Nullable UUID cartId) {
        return cartId == null ? null : loaded(world).get(cartId);
    }

    public static Set<UUID> cartsWithCoupling(World world) {
        return WITH_COUPLING.computeIfAbsent(world, w -> new HashSet<>());
    }

    static void queueAddition(World world, EntityMinecart cart) {
        QUEUED_ADDITIONS.computeIfAbsent(world, w -> new ConcurrentLinkedQueue<>()).add(cart);
    }

    static void broadcast(MinecartController controller) {
        EntityMinecart cart = controller.cart();
        if (cart != null) {
            PromptNetwork.sendToClientsTracking(cart,
                new MinecartControllerUpdatePacket(cart.getEntityId(), controller.serializeNBT()));
        }
    }

    public static @Nullable MinecartController controllerOf(Entity entity) {
        if (CAPABILITY == null || !entity.hasCapability(CAPABILITY, null)) {
            return null;
        }
        return entity.getCapability(CAPABILITY, null);
    }

    @SubscribeEvent
    public static void attach(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof EntityMinecart cart) {
            event.addCapability(KEY, new Provider(cart));
        }
    }

    @SubscribeEvent
    public static void onEntityJoinWorld(EntityJoinWorldEvent event) {
        if (!(event.getEntity() instanceof EntityMinecart cart)) {
            return;
        }
        MinecartController controller = controllerOf(cart);
        if (controller != null) {
            // The capability was built before the cart had a world, so it learns its cart here.
            controller.sendData(cart);
            queueAddition(event.getWorld(), cart);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof EntityMinecart cart
            && event.getEntityPlayer() instanceof EntityPlayerMP player) {
            MinecartController controller = controllerOf(cart);
            if (controller != null) {
                PromptNetwork.sendToClient(player, new MinecartControllerUpdatePacket(
                    cart.getEntityId(), controller.serializeNBT()));
            }
        }
    }

    @SubscribeEvent
    public static void onChunkUnload(ChunkEvent.Unload event) {
        World world = event.getWorld();
        ChunkPos chunkPos = event.getChunk().getPos();
        for (MinecartController controller : loaded(world).values()) {
            EntityMinecart cart = controller.cart();
            if (cart != null && cart.chunkCoordX == chunkPos.x && cart.chunkCoordZ == chunkPos.z) {
                QUEUED_UNLOADS.computeIfAbsent(world, w -> new ConcurrentLinkedQueue<>())
                    .add(cart.getUniqueID());
            }
        }
    }

    /**
     * Create ticks each controller from an entity tick event, which 1.12.2 has no equivalent of,
     * so the world tick walks the index instead. Only the server's worlds send that event, and
     * {@code PromptClient} ticks the client's.
     */
    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            tickCarts(event.world);
        }
    }

    /** The coupling physics comes last, once the index is current. */
    public static void tickCarts(World world) {
        tick(world);
        for (MinecartController controller : new ArrayList<>(loaded(world).values())) {
            if (controller.isPresent()) {
                controller.tick();
            }
        }
        CouplingPhysics.tick(world);
    }

    public static void tick(World world) {
        Map<UUID, MinecartController> carts = loaded(world);
        Set<UUID> withCoupling = cartsWithCoupling(world);
        Queue<UUID> unloads = QUEUED_UNLOADS.computeIfAbsent(world,
            w -> new ConcurrentLinkedQueue<>());
        Queue<EntityMinecart> additions = QUEUED_ADDITIONS.computeIfAbsent(world,
            w -> new ConcurrentLinkedQueue<>());

        for (UUID unloaded = unloads.poll(); unloaded != null; unloaded = unloads.poll()) {
            carts.remove(unloaded);
            withCoupling.remove(unloaded);
        }

        for (EntityMinecart cart = additions.poll(); cart != null; cart = additions.poll()) {
            UUID id = cart.getUniqueID();

            // A client can be told about a cart twice while an old copy is still in the index.
            MinecartController existing = carts.get(id);
            if (world.isRemote && existing != null) {
                EntityMinecart existingCart = existing.cart();
                if (existingCart != null && existingCart.getEntityId() != cart.getEntityId()) {
                    continue;
                }
            }

            withCoupling.remove(id);
            MinecartController controller = controllerOf(cart);
            if (controller == null) {
                continue;
            }
            carts.put(id, controller);
            if (controller.isLeadingCoupling()) {
                withCoupling.add(id);
            }
            if (!world.isRemote) {
                controller.sendData();
            }
        }

        for (Iterator<Map.Entry<UUID, MinecartController>> iterator = carts.entrySet().iterator();
                iterator.hasNext();) {
            Map.Entry<UUID, MinecartController> entry = iterator.next();
            MinecartController controller = entry.getValue();
            if (controller.isPresent()) {
                continue;
            }
            iterator.remove();
            withCoupling.remove(entry.getKey());
            if (!world.isRemote) {
                handleKilledMinecart(world, controller);
            }
        }
    }

    /**
     * A cart that went away takes its couplings with it, and gives the coupling items back so they
     * are not lost with it.
     */
    private static void handleKilledMinecart(World world, MinecartController controller) {
        EntityMinecart removed = controller.cart();
        Vec3d removedPos = removed == null ? null
            : new Vec3d(removed.posX, removed.posY, removed.posZ);

        for (boolean forward : new boolean[] { true, false }) {
            MinecartController next =
                CouplingHandler.getNextInCouplingChain(world, controller, forward);
            if (next == null) {
                continue;
            }
            next.removeConnection(!forward);

            // A contraption's own coupling was never an item, so nothing is owed for it.
            if (controller.hasContraptionCoupling(forward)) {
                continue;
            }
            EntityMinecart cart = next.cart();
            if (cart == null || removedPos == null) {
                continue;
            }
            Vec3d itemPos =
                new Vec3d(cart.posX, cart.posY, cart.posZ).add(removedPos).scale(0.5D);
            EntityItem item = new EntityItem(world, itemPos.x, itemPos.y, itemPos.z,
                new ItemStack(AllItems.MINECART_COUPLING.get()));
            item.setDefaultPickupDelay();
            world.spawnEntity(item);
        }
    }

    private static Map<UUID, MinecartController> loaded(World world) {
        return LOADED.computeIfAbsent(world, w -> new HashMap<>());
    }

    /** One controller per cart, serialized with the cart's own data. */
    private static final class Provider implements ICapabilitySerializable<NBTTagCompound> {

        private final MinecartController controller;

        private Provider(EntityMinecart cart) {
            this.controller = new MinecartController(cart);
        }

        @Override
        public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing) {
            return capability == CAPABILITY;
        }

        @Override
        public <T> @Nullable T getCapability(Capability<T> capability, @Nullable EnumFacing facing) {
            return capability == CAPABILITY ? CAPABILITY.cast(this.controller) : null;
        }

        @Override
        public NBTTagCompound serializeNBT() {
            return this.controller.serializeNBT();
        }

        @Override
        public void deserializeNBT(NBTTagCompound tag) {
            this.controller.deserializeNBT(tag);
        }
    }

    private static final class Storage implements Capability.IStorage<MinecartController> {

        @Override
        public @Nullable NBTBase writeNBT(Capability<MinecartController> capability,
                                          MinecartController instance,
                                          @Nullable EnumFacing facing) {
            return instance.serializeNBT();
        }

        @Override
        public void readNBT(Capability<MinecartController> capability, MinecartController instance,
                            @Nullable EnumFacing facing, NBTBase tag) {
            if (tag instanceof NBTTagCompound compound) {
                instance.deserializeNBT(compound);
            }
        }
    }
}
