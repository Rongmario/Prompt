/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.stockTicker;

import zone.rong.prompt.foundation.advancement.AllAdvancements;
import zone.rong.prompt.content.logistics.tableCloth.TableClothBlockItem;
import zone.rong.prompt.content.logistics.packagerLink.WiFiEffectPacket;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import zone.rong.prompt.content.logistics.redstoneRequester.RedstoneRequesterBlockItem;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import io.netty.handler.codec.DecoderException;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.packagerLink.GlobalLogisticsManager;
import zone.rong.prompt.content.logistics.packagerLink.LogisticsManager.RequestType;
import zone.rong.prompt.infrastructure.network.BlockEntityConfigurationPacket;

/** The order placed in the stock keeper screen. An empty one only remembers the address. */
public class PackageOrderRequestPacket
    extends BlockEntityConfigurationPacket<StockTickerBlockEntity> {

    /** The screen's order bar holds one row. */
    public static final int ORDER_SIZE = 9;

    private static final int ADDRESS_LENGTH = 64;

    private PackageOrderWithCrafts order;

    private String address;

    private boolean encodeRequester;

    public PackageOrderRequestPacket() {
        super(StockTickerBlockEntity.class);
    }

    public PackageOrderRequestPacket(BlockPos pos, PackageOrderWithCrafts order, String address,
                                     boolean encodeRequester) {
        super(StockTickerBlockEntity.class, pos);
        this.order = order;
        this.address = address;
        this.encodeRequester = encodeRequester;
    }

    @Override
    protected void writeSettings(PacketBuffer buffer) {
        buffer.writeCompoundTag(this.order.write());
        buffer.writeString(this.address);
        buffer.writeBoolean(this.encodeRequester);
    }

    @Override
    protected void readSettings(PacketBuffer buffer) {
        try {
            this.order = PackageOrderWithCrafts.read(buffer.readCompoundTag());
        } catch (IOException exception) {
            throw new DecoderException(exception);
        }
        this.address = buffer.readString(ADDRESS_LENGTH);
        this.encodeRequester = buffer.readBoolean();
    }

    @Override
    protected void applySettings(EntityPlayer player, StockTickerBlockEntity ticker) {
        if (!GlobalLogisticsManager.mayInteract(ticker.behaviour.freqId, player)
            || !ticker.isKeeperPresent()) {
            return;
        }
        ticker.setPreviouslyUsedAddress(this.address);
        List<BigItemStack> stacks = new ArrayList<>();
        for (BigItemStack entry : this.order.stacks()) {
            if (stacks.size() < ORDER_SIZE && !entry.stack.isEmpty() && entry.count > 0) {
                stacks.add(new BigItemStack(entry.stack,
                    Math.min(entry.count, BigItemStack.INF - 1)));
            }
        }
        if (stacks.isEmpty()) {
            return;
        }
        PackageOrderWithCrafts accepted = new PackageOrderWithCrafts(stacks, this.order.crafts());
        if (this.encodeRequester) {
            ItemStack held = player.getHeldItemMainhand();
            if (held.getItem() instanceof RedstoneRequesterBlockItem) {
                RedstoneRequesterBlockItem.program(held, ticker.behaviour.freqId, accepted,
                    this.address);
            } else if (held.getItem() instanceof TableClothBlockItem) {
                TableClothBlockItem.program(held, ticker.getPos(),
                    ticker.getWorld().provider.getDimension(), accepted, this.address);
            } else {
                return;
            }
            AllSoundEvents.CONFIRM.playOnServer(ticker.getWorld(), ticker.getPos());
            if (player instanceof EntityPlayerMP sender) {
                sender.closeScreen();
            }
            return;
        }
        AllSoundEvents.STOCK_TICKER_REQUEST.playOnServer(ticker.getWorld(), ticker.getPos());
        AllAdvancements.STOCK_TICKER.awardTo(player);
        ticker.broadcastPackageRequest(RequestType.PLAYER, accepted, this.address);
        WiFiEffectPacket.send(ticker.getWorld(), ticker.getPos());
    }
}
