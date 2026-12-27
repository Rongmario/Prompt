/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.infrastructure.gui;

import zone.rong.prompt.content.schematics.cannon.SchematicannonContainer;
import zone.rong.prompt.content.schematics.cannon.SchematicannonBlockEntity;
import zone.rong.prompt.content.schematics.SchematicTableContainer;
import zone.rong.prompt.content.schematics.SchematicTableBlockEntity;
import zone.rong.prompt.content.equipment.blueprint.BlueprintContainer;
import zone.rong.prompt.content.equipment.blueprint.BlueprintEntity;
import zone.rong.prompt.content.redstone.link.controller.LinkedControllerContainer;
import zone.rong.prompt.content.logistics.stockTicker.StockKeeperCategoryContainer;
import zone.rong.prompt.content.logistics.packagePort.PackagePortBlockEntity;
import zone.rong.prompt.content.logistics.packagePort.PackagePortContainer;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelSetItemContainer;
import zone.rong.prompt.content.logistics.factoryBoard.PanelSlot;
import zone.rong.prompt.content.logistics.redstoneRequester.RedstoneRequesterBlockEntity;
import zone.rong.prompt.content.logistics.redstoneRequester.RedstoneRequesterContainer;
import zone.rong.prompt.content.logistics.stockTicker.StockKeeperContainer;
import zone.rong.prompt.content.logistics.stockTicker.StockTickerBlockEntity;
import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;
import net.minecraft.util.EnumHand;
import zone.rong.prompt.content.equipment.toolbox.ToolboxBlockEntity;
import zone.rong.prompt.content.logistics.filter.AbstractFilterContainer;
import zone.rong.prompt.content.equipment.toolbox.ToolboxContainer;

/**
 * Prompt's screens. 1.12.2 opens one by id through the mod, so both sides build it from the
 * position the player clicked.
 */
public class PromptGuiHandler implements IGuiHandler {

    public static final int TOOLBOX = 0;

    public static final int FILTER = 1;

    public static final int STOCK_KEEPER = 2;

    public static final int REQUESTER = 3;

    /** Four ids, one for each panel slot. */
    public static final int FACTORY_PANEL_ITEM = 4;

    public static final int PACKAGE_PORT = 8;

    public static final int STOCK_KEEPER_CATEGORIES = 9;

    public static final int LINKED_CONTROLLER = 10;

    /** Takes the sheet's entity id and the section in place of a position. */
    public static final int BLUEPRINT = 11;

    public static final int SCHEMATIC_TABLE = 12;

    public static final int SCHEMATICANNON = 13;

    @Nullable
    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id == FILTER) {
            return AbstractFilterContainer.of(player.inventory, hand(x));
        }
        if (id == LINKED_CONTROLLER) {
            return new LinkedControllerContainer(player);
        }
        if (id == BLUEPRINT) {
            return world.getEntityByID(x) instanceof BlueprintEntity blueprint
                ? new BlueprintContainer(player, blueprint, y) : null;
        }
        TileEntity blockEntity = world.getTileEntity(new BlockPos(x, y, z));
        if (id == SCHEMATICANNON) {
            return blockEntity instanceof SchematicannonBlockEntity cannon
                ? new SchematicannonContainer(player, cannon) : null;
        }
        if (id == SCHEMATIC_TABLE) {
            return blockEntity instanceof SchematicTableBlockEntity table
                ? new SchematicTableContainer(player, table) : null;
        }
        if (id == PACKAGE_PORT) {
            return blockEntity instanceof PackagePortBlockEntity port
                ? new PackagePortContainer(player, port) : null;
        }
        if (id == STOCK_KEEPER_CATEGORIES) {
            return blockEntity instanceof StockTickerBlockEntity ticker
                ? new StockKeeperCategoryContainer(player, ticker) : null;
        }
        if (id == STOCK_KEEPER) {
            return blockEntity instanceof StockTickerBlockEntity ticker
                ? new StockKeeperContainer(player, ticker) : null;
        }
        if (id == REQUESTER) {
            return blockEntity instanceof RedstoneRequesterBlockEntity requester
                ? new RedstoneRequesterContainer(player, requester) : null;
        }
        if (id >= FACTORY_PANEL_ITEM && id < FACTORY_PANEL_ITEM + 4) {
            return blockEntity instanceof FactoryPanelBlockEntity gauge
                ? new FactoryPanelSetItemContainer(player,
                    gauge.getPanel(PanelSlot.byIndex(id - FACTORY_PANEL_ITEM))) : null;
        }
        return id == TOOLBOX && blockEntity instanceof ToolboxBlockEntity toolbox
            ? new ToolboxContainer(player.inventory, toolbox) : null;
    }

    @Nullable
    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id == FILTER) {
            return ClientGuis.filter(player, hand(x));
        }
        if (id == LINKED_CONTROLLER) {
            return ClientGuis.linkedController(player);
        }
        if (id == BLUEPRINT) {
            return world.getEntityByID(x) instanceof BlueprintEntity blueprint
                ? ClientGuis.blueprint(player, blueprint, y) : null;
        }
        TileEntity blockEntity = world.getTileEntity(new BlockPos(x, y, z));
        if (id == SCHEMATICANNON) {
            return blockEntity instanceof SchematicannonBlockEntity cannon
                ? ClientGuis.schematicannon(player, cannon) : null;
        }
        if (id == SCHEMATIC_TABLE) {
            return blockEntity instanceof SchematicTableBlockEntity table
                ? ClientGuis.schematicTable(player, table) : null;
        }
        if (id == PACKAGE_PORT) {
            return blockEntity instanceof PackagePortBlockEntity port
                ? ClientGuis.packagePort(player, port) : null;
        }
        if (id == STOCK_KEEPER_CATEGORIES) {
            return blockEntity instanceof StockTickerBlockEntity ticker
                ? ClientGuis.stockKeeperCategories(player, ticker) : null;
        }
        if (id == STOCK_KEEPER) {
            return blockEntity instanceof StockTickerBlockEntity ticker
                ? ClientGuis.stockKeeper(player, ticker) : null;
        }
        if (id == REQUESTER) {
            return blockEntity instanceof RedstoneRequesterBlockEntity requester
                ? ClientGuis.requester(player, requester) : null;
        }
        if (id >= FACTORY_PANEL_ITEM && id < FACTORY_PANEL_ITEM + 4) {
            return blockEntity instanceof FactoryPanelBlockEntity gauge
                ? ClientGuis.factoryPanelItem(player,
                    gauge.getPanel(PanelSlot.byIndex(id - FACTORY_PANEL_ITEM))) : null;
        }
        return id == TOOLBOX && blockEntity instanceof ToolboxBlockEntity toolbox
            ? ClientGuis.toolbox(player, toolbox) : null;
    }

    /** The filter travels the hand it was opened from in place of a position. */
    private static EnumHand hand(int x) {
        return x == 0 ? EnumHand.MAIN_HAND : EnumHand.OFF_HAND;
    }
}
