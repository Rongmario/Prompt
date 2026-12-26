/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.stockTicker;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.content.logistics.packagerLink.LogisticsManager.RequestType;
import zone.rong.prompt.content.logistics.stockTicker.PackageOrderWithCrafts;
import java.util.List;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.text.ITextComponent;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.packager.InventorySummary;
import zone.rong.prompt.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import zone.rong.prompt.content.logistics.packagerLink.LogisticsManager;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * A block that reads a logistics network's stock and can order from it.
 */
public abstract class StockCheckingBlockEntity extends SmartBlockEntity {

    public LogisticallyLinkedBehaviour behaviour;

    protected StockCheckingBlockEntity() {
        this.setLazyTickRate(10);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(this.behaviour = new LogisticallyLinkedBehaviour(this, false));
    }

    public InventorySummary getSummary() {
        return LogisticsManager.getSummaryOfNetwork(this.behaviour.freqId);
    }

    public boolean broadcastPackageRequest(RequestType type, PackageOrderWithCrafts order,
                                           String address) {
        return LogisticsManager.broadcastPackageRequest(this.behaviour.freqId, type, order, address);
    }

    /** The address written on any sign touching this block, which is where packages are sent. */
    protected String readSignAddress() {
        return readSignAddress(this.world, this.pos);
    }

    public static String readSignAddress(World world, BlockPos pos) {
        for (EnumFacing side : EnumFacing.VALUES) {
            TileEntity blockEntity = world.getTileEntity(pos.offset(side));
            if (!(blockEntity instanceof TileEntitySign sign)) {
                continue;
            }
            StringBuilder text = new StringBuilder();
            for (ITextComponent line : sign.signText) {
                String content = line.getUnformattedText().trim();
                if (!content.isEmpty()) {
                    text.append(text.length() == 0 ? "" : " ").append(content);
                }
            }
            if (text.length() > 0) {
                return text.toString();
            }
        }
        return "";
    }
}
