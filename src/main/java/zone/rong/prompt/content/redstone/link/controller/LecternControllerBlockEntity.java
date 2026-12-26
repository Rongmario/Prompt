/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.link.controller;

import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumHand;
import net.minecraft.world.WorldServer;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

public class LecternControllerBlockEntity extends SmartBlockEntity {

    /** Marks a player's entity data while they hold a lectern's controller. */
    private static final String USING = "PromptLecternController";

    private ItemStack controller = ItemStack.EMPTY;

    private @Nullable UUID user;

    /** The client's last look at the user, to notice it changing. */
    private @Nullable UUID previousUser;

    /** Stops the click that ends a session from starting the next. */
    private boolean stoppedThisTick;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    public ItemStack getController() {
        return this.controller;
    }

    public void setController(ItemStack controller) {
        this.controller = controller;
        AllSoundEvents.CONTROLLER_PUT.playOnServer(this.world, this.pos);
        this.notifyUpdate();
    }

    public boolean hasUser() {
        return this.user != null;
    }

    public boolean isUsedBy(EntityPlayer player) {
        return player.getUniqueID().equals(this.user);
    }

    public boolean inRange(EntityPlayer player) {
        double reach = 0.4D
            * player.getEntityAttribute(EntityPlayer.REACH_DISTANCE).getAttributeValue();
        return player.getDistanceSq(this.pos.getX() + 0.5D,
            this.pos.getY() + 0.5D - player.getEyeHeight(), this.pos.getZ() + 0.5D)
            < reach * reach;
    }

    public void tryStartUsing(EntityPlayer player) {
        if (!this.stoppedThisTick && !this.hasUser() && !player.getEntityData().hasKey(USING)
            && this.inRange(player)) {
            this.user = player.getUniqueID();
            player.getEntityData().setBoolean(USING, true);
            this.notifyUpdate();
        }
    }

    public void tryStopUsing(EntityPlayer player) {
        if (this.isUsedBy(player)) {
            this.stopUsing(player);
        }
    }

    private void stopUsing(@Nullable EntityPlayer player) {
        this.user = null;
        if (player != null) {
            player.getEntityData().removeTag(USING);
        }
        this.stoppedThisTick = true;
        this.notifyUpdate();
    }

    @Override
    public void tick() {
        super.tick();
        if (this.world.isRemote) {
            LinkedControllerClientHandler.followLectern(this.pos, this.previousUser, this.user);
            this.previousUser = this.user;
            return;
        }
        this.stoppedThisTick = false;
        if (this.user == null || !(this.world instanceof WorldServer server)) {
            return;
        }
        if (!(server.getEntityFromUuid(this.user) instanceof EntityPlayerMP player)) {
            this.stopUsing(null);
        } else if (!this.inRange(player) || !player.getEntityData().hasKey(USING)) {
            this.stopUsing(player);
        }
    }

    /** A sneaking player trades the controller in hand for the one on the stand. */
    public void swapControllers(ItemStack held, EntityPlayer player, EnumHand hand) {
        ItemStack previous = this.controller;
        ItemStack incoming = held.copy();
        this.dropUser();
        player.setHeldItem(hand, previous);
        this.setController(incoming);
    }

    public void dropController() {
        this.dropUser();
        if (!this.controller.isEmpty()) {
            Block.spawnAsEntity(this.world, this.pos.up(), this.controller);
            this.controller = ItemStack.EMPTY;
        }
    }

    private void dropUser() {
        if (this.user != null && this.world instanceof WorldServer server) {
            this.stopUsing(server.getEntityFromUuid(this.user) instanceof EntityPlayer player
                ? player : null);
        }
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setTag("Controller", this.controller.serializeNBT());
        if (this.user != null) {
            tag.setUniqueId("User", this.user);
        }
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.controller = new ItemStack(tag.getCompoundTag("Controller"));
        this.user = tag.hasUniqueId("User") ? tag.getUniqueId("User") : null;
    }
}
