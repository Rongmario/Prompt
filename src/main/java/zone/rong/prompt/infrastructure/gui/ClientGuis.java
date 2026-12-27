/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.infrastructure.gui;

import zone.rong.prompt.content.schematics.cannon.SchematicannonContainer;
import zone.rong.prompt.content.schematics.cannon.SchematicannonBlockEntity;
import zone.rong.prompt.client.SchematicannonScreen;
import zone.rong.prompt.content.schematics.SchematicTableContainer;
import zone.rong.prompt.content.schematics.SchematicTableBlockEntity;
import zone.rong.prompt.client.SchematicTableScreen;
import zone.rong.prompt.client.BlueprintScreen;
import zone.rong.prompt.content.equipment.blueprint.BlueprintContainer;
import zone.rong.prompt.content.equipment.blueprint.BlueprintEntity;
import zone.rong.prompt.client.LinkedControllerScreen;
import zone.rong.prompt.content.redstone.link.controller.LinkedControllerContainer;
import zone.rong.prompt.client.StockKeeperCategoryScreen;
import zone.rong.prompt.content.logistics.stockTicker.StockKeeperCategoryContainer;
import zone.rong.prompt.client.PackagePortScreen;
import zone.rong.prompt.content.logistics.packagePort.PackagePortBlockEntity;
import zone.rong.prompt.content.logistics.packagePort.PackagePortContainer;
import zone.rong.prompt.client.FactoryPanelSetItemScreen;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelBehaviour;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelSetItemContainer;
import zone.rong.prompt.client.RedstoneRequesterScreen;
import zone.rong.prompt.content.logistics.redstoneRequester.RedstoneRequesterBlockEntity;
import zone.rong.prompt.content.logistics.redstoneRequester.RedstoneRequesterContainer;
import zone.rong.prompt.client.StockKeeperRequestScreen;
import zone.rong.prompt.content.logistics.stockTicker.StockKeeperContainer;
import zone.rong.prompt.content.logistics.stockTicker.StockTickerBlockEntity;
import zone.rong.prompt.client.PackageFilterScreen;
import zone.rong.prompt.content.logistics.filter.PackageFilterContainer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumHand;
import zone.rong.prompt.client.AttributeFilterScreen;
import zone.rong.prompt.client.FilterScreen;
import zone.rong.prompt.content.logistics.filter.AbstractFilterContainer;
import zone.rong.prompt.content.logistics.filter.AttributeFilterContainer;
import zone.rong.prompt.content.logistics.filter.FilterContainer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.client.ToolboxScreen;
import zone.rong.prompt.content.equipment.toolbox.ToolboxBlockEntity;
import zone.rong.prompt.content.equipment.toolbox.ToolboxContainer;

/**
 * Builds the screens. Kept apart from the handler so the server never loads a screen class.
 */
@SideOnly(Side.CLIENT)
final class ClientGuis {

    private ClientGuis() {}

    static Object linkedController(EntityPlayer player) {
        return new LinkedControllerScreen(new LinkedControllerContainer(player));
    }

    static Object filter(EntityPlayer player, EnumHand hand) {
        AbstractFilterContainer menu = AbstractFilterContainer.of(player.inventory, hand);
        if (menu instanceof PackageFilterContainer parcel) {
            return new PackageFilterScreen(parcel);
        }
        return menu instanceof AttributeFilterContainer attribute
            ? new AttributeFilterScreen(attribute) : new FilterScreen((FilterContainer) menu);
    }

    static Object stockKeeper(EntityPlayer player, StockTickerBlockEntity ticker) {
        return new StockKeeperRequestScreen(new StockKeeperContainer(player, ticker));
    }

    static Object stockKeeperCategories(EntityPlayer player, StockTickerBlockEntity ticker) {
        return new StockKeeperCategoryScreen(new StockKeeperCategoryContainer(player, ticker));
    }

    static Object requester(EntityPlayer player, RedstoneRequesterBlockEntity requester) {
        return new RedstoneRequesterScreen(new RedstoneRequesterContainer(player, requester));
    }

    static Object schematicannon(EntityPlayer player, SchematicannonBlockEntity cannon) {
        return new SchematicannonScreen(new SchematicannonContainer(player, cannon));
    }

    static Object schematicTable(EntityPlayer player, SchematicTableBlockEntity table) {
        return new SchematicTableScreen(new SchematicTableContainer(player, table));
    }

    static Object packagePort(EntityPlayer player, PackagePortBlockEntity port) {
        return new PackagePortScreen(new PackagePortContainer(player, port));
    }

    static Object toolbox(EntityPlayer player, ToolboxBlockEntity blockEntity) {
        return new ToolboxScreen(new ToolboxContainer(player.inventory, blockEntity), blockEntity);
    }

    public static Object factoryPanelItem(EntityPlayer player, FactoryPanelBehaviour panel) {
        return new FactoryPanelSetItemScreen(new FactoryPanelSetItemContainer(player, panel));
    }

    static Object blueprint(EntityPlayer player, BlueprintEntity blueprint, int section) {
        return new BlueprintScreen(new BlueprintContainer(player, blueprint, section));
    }
}
