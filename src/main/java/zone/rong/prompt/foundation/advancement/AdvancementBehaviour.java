/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.advancement;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BehaviourType;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * Remembers who placed a block, so that what it goes on to do counts for them. It forgets them once
 * they have everything it can give.
 */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public class AdvancementBehaviour extends BlockEntityBehaviour {

    public static final BehaviourType<AdvancementBehaviour> TYPE = new BehaviourType<>();

    private final Set<AllAdvancements> advancements = EnumSet.noneOf(AllAdvancements.class);

    private @Nullable UUID playerId;

    public AdvancementBehaviour(SmartBlockEntity blockEntity, AllAdvancements... advancements) {
        super(blockEntity);
        this.add(advancements);
    }

    public void add(AllAdvancements... advancements) {
        Collections.addAll(this.advancements, advancements);
    }

    public boolean isOwnerPresent() {
        return this.playerId != null;
    }

    public @Nullable UUID getOwner() {
        return this.playerId;
    }

    public void setPlayer(EntityPlayer player) {
        this.playerId = player.getUniqueID();
        this.removeAwarded();
        this.blockEntity.markDirty();
    }

    @Override
    public void initialize() {
        this.removeAwarded();
    }

    private void removeAwarded() {
        EntityPlayer player = this.getPlayer();
        if (player == null) {
            return;
        }
        this.advancements.removeIf(advancement -> advancement.isAlreadyAwardedTo(player));
        if (this.advancements.isEmpty()) {
            this.playerId = null;
            this.blockEntity.markDirty();
        }
    }

    public void awardPlayerIfNear(AllAdvancements advancement, int maxDistance) {
        EntityPlayer player = this.getPlayer();
        if (player != null && player.getDistanceSqToCenter(this.getPos()) <= maxDistance * maxDistance) {
            this.award(advancement, player);
        }
    }

    public void awardPlayer(AllAdvancements advancement) {
        EntityPlayer player = this.getPlayer();
        if (player != null) {
            this.award(advancement, player);
        }
    }

    private void award(AllAdvancements advancement, EntityPlayer player) {
        if (this.advancements.contains(advancement)) {
            advancement.awardTo(player);
            this.removeAwarded();
        }
    }

    private @Nullable EntityPlayer getPlayer() {
        return this.playerId == null || this.getWorld() == null ? null
            : this.getWorld().getPlayerEntityByUUID(this.playerId);
    }

    @Override
    public void write(NBTTagCompound tag, boolean clientPacket) {
        if (this.playerId != null) {
            tag.setUniqueId("Owner", this.playerId);
        }
    }

    @Override
    public void read(NBTTagCompound tag, boolean clientPacket) {
        if (tag.hasUniqueId("Owner")) {
            this.playerId = tag.getUniqueId("Owner");
        }
    }

    @Override
    public BehaviourType<?> getType() {
        return TYPE;
    }

    public static void tryAward(IBlockAccess world, BlockPos pos, AllAdvancements advancement) {
        AdvancementBehaviour behaviour = BlockEntityBehaviour.get(world, pos, TYPE);
        if (behaviour != null) {
            behaviour.awardPlayer(advancement);
        }
    }

    /** For blocks that reach the world by another road than being placed as an item. */
    public static void setPlacedBy(World world, BlockPos pos, @Nullable Entity placer) {
        AdvancementBehaviour behaviour = BlockEntityBehaviour.get(world, pos, TYPE);
        if (behaviour != null && placer instanceof EntityPlayerMP player && !(placer instanceof FakePlayer)) {
            behaviour.setPlayer(player);
        }
    }

    @SubscribeEvent
    public static void onBlockPlaced(BlockEvent.EntityPlaceEvent event) {
        setPlacedBy(event.getWorld(), event.getPos(), event.getEntity());
    }
}
