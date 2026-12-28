/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.station;

import zone.rong.prompt.content.decoration.slidingDoor.DoorControl;
import zone.rong.prompt.content.trains.schedule.ScheduleItem;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraft.item.ItemStack;
import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;

import zone.rong.prompt.content.trains.GlobalRailwayManager;
import zone.rong.prompt.content.trains.entity.Train;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.network.PromptNetwork;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** A button pressed on a station's screen. The station answers with how it now stands. */
public class StationActionPacket extends PromptPacket {

    private static final int REACH = 20;
    private static final int MAX_NAME = 64;

    public enum Action {
        REFRESH, RENAME, START_ASSEMBLY, STOP_ASSEMBLY, ASSEMBLE, DISASSEMBLE, FLIP,
        NAME_TRAIN, TRAIN_ICON, TRAIN_COLOR, LEAVE_SCHEDULE, TAKE_SCHEDULE,
        DOOR_CONTROL
    }

    private BlockPos pos = BlockPos.ORIGIN;
    private Action action = Action.REFRESH;
    private String text = "";

    public StationActionPacket() {}

    public StationActionPacket(BlockPos pos, Action action, String text) {
        this.pos = pos;
        this.action = action;
        this.text = text;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeBlockPos(this.pos);
        buffer.writeEnumValue(this.action);
        buffer.writeString(this.text);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.pos = buffer.readBlockPos();
        this.action = buffer.readEnumValue(Action.class);
        this.text = buffer.readString(MAX_NAME);
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (!(sender instanceof EntityPlayerMP player) || !player.world.isBlockLoaded(this.pos)
            || player.getDistanceSqToCenter(this.pos) > REACH * REACH || !player.isAllowEdit()
            || !(player.world.getTileEntity(this.pos) instanceof StationBlockEntity station)
            || station.computer.isAttached()) {
            return;
        }
        this.apply(player, station);
        PromptNetwork.sendToClient(player, StationScreenPacket.of(station, false));
    }

    /** Does what the button says, for a player already known to be close enough. */
    public void apply(EntityPlayer player, StationBlockEntity station) {
        GlobalStation global = station.getStation();
        Train train = global == null ? null : global.getPresentTrain();
        switch (this.action) {
            case RENAME -> {
                if (!this.text.trim().isEmpty()) {
                    station.updateName(this.text.trim());
                }
            }
            case START_ASSEMBLY -> {
                if (train == null && !station.enterAssemblyMode(player)) {
                    PromptLang.translate("station.needs_straight_track").sendChat(player);
                }
            }
            case STOP_ASSEMBLY -> station.exitAssemblyMode();
            case ASSEMBLE -> {
                if (station.isAssembling()) {
                    station.assemble(player.getUniqueID());
                    if (station.getLastException() == null) {
                        PromptLang.translate("station.assembled").sendChat(player);
                    }
                }
            }
            case DISASSEMBLE -> {
                if (station.tryDisassembleTrain(player)) {
                    PromptLang.translate("station.disassembled").sendChat(player);
                } else if (train != null) {
                    PromptLang.translate(train.canDisassemble() ? "station.train_moving"
                        : "station.train_not_lined_up").sendChat(player);
                }
            }
            case FLIP -> {
                if (!station.flip()) {
                    PromptLang.translate("station.occupied").sendChat(player);
                }
            }
            case NAME_TRAIN -> {
                if (train != null) {
                    train.name = this.text.trim();
                }
            }
            case TRAIN_ICON -> {
                if (train != null) {
                    train.iconType = new ResourceLocation(this.text);
                }
            }
            case TRAIN_COLOR -> {
                if (train != null) {
                    train.mapColorIndex = (train.mapColorIndex + 1) % 16;
                }
            }
            case LEAVE_SCHEDULE -> {
                for (ItemStack stack : player.inventory.mainInventory) {
                    if (stack.getItem() instanceof ScheduleItem
                        && ScheduleItem.getSchedule(stack) != null) {
                        stack.setCount(station.autoSchedule.insertItem(0, stack.copy(), false)
                            .getCount());
                        break;
                    }
                }
            }
            case TAKE_SCHEDULE -> {
                ItemStack taken = station.autoSchedule.extractItem(0, 1, false);
                if (!taken.isEmpty()) {
                    ItemHandlerHelper.giveItemToPlayer(player, taken);
                }
            }
            case DOOR_CONTROL -> {
                DoorControl[] modes = DoorControl.values();
                station.doorControls.set(modes[(station.doorControls.mode.ordinal() + 1) % modes.length]);
            }
            default -> {}
        }
        GlobalRailwayManager.get().markTracksDirty();
    }
}
