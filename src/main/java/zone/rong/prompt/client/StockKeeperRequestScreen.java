/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import org.joml.Quaternionf;
import zone.rong.prompt.backport.render.BufferSource;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.processing.burner.BlazeBurnerBlock;
import zone.rong.prompt.content.processing.burner.BlazeBurnerBlockEntity;
import net.minecraftforge.fml.common.Loader;
import zone.rong.prompt.compat.jei.PromptJei;
import zone.rong.prompt.content.equipment.clipboard.ClipboardBlockItem;
import zone.rong.prompt.content.equipment.clipboard.ClipboardEntry;
import zone.rong.prompt.infrastructure.config.ClientConfig;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import zone.rong.prompt.content.logistics.stockTicker.CraftableBigItemStack;
import net.minecraft.item.Item;
import zone.rong.prompt.content.logistics.tableCloth.TableClothBlockItem;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import zone.rong.prompt.content.logistics.filter.FilterItemStack;
import zone.rong.prompt.content.logistics.stockTicker.StockKeeperHidingPacket;
import zone.rong.prompt.content.logistics.stockTicker.StockKeeperLockPacket;
import zone.rong.prompt.content.logistics.redstoneRequester.RedstoneRequesterBlockItem;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;

import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.oredict.OreDictionary;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.contraptions.actors.seat.SeatEntity;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.packager.InventorySummary;
import zone.rong.prompt.content.logistics.stockTicker.LogisticalStockRequestPacket;
import zone.rong.prompt.content.logistics.stockTicker.PackageOrderRequestPacket;
import zone.rong.prompt.content.logistics.stockTicker.PackageOrderWithCrafts;
import zone.rong.prompt.content.logistics.stockTicker.StockKeeperContainer;
import zone.rong.prompt.content.logistics.stockTicker.StockTickerBlockEntity;
import zone.rong.prompt.foundation.gui.AllGuiTextures;
import zone.rong.prompt.foundation.gui.menu.AbstractSimiContainerScreen;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/** Everything the network holds, to scroll, search and order from. */
@SideOnly(Side.CLIENT)
public class StockKeeperRequestScreen extends AbstractSimiContainerScreen<StockKeeperContainer> {

    private static final int COLUMNS = PackageOrderRequestPacket.ORDER_SIZE;

    private static final int CELL = 20;

    private static final int WINDOW_WIDTH = 226;

    private final StockTickerBlockEntity ticker;

    /** The stock shown, one list per grid row. A heading row is a list of nothing. */
    private final List<List<BigItemStack>> rows = new ArrayList<>();

    /** Which rows head a category, by row. */
    private final Map<Integer, Heading> headings = new HashMap<>();

    private final Set<Integer> hidden;

    private List<ItemStack> shownCategories = new ArrayList<>();

    private final List<BigItemStack> order = new ArrayList<>();

    /** The recipes the order was made of, each a {@link CraftableBigItemStack}. */
    private final List<BigItemStack> recipes = new ArrayList<>();

    /** What the last order leaves behind, shown until the server's list catches up. */
    private InventorySummary expected = new InventorySummary();

    private @Nullable List<BigItemStack> source;

    /** What a held clipboard's list asks for. Holding one orders that list and nothing else. */
    private final InventorySummary listed = new InventorySummary();

    private String viewerText = "";

    private GuiTextField search;

    private AddressEditBox address;

    private @Nullable EntityLivingBase keeper;

    private @Nullable BlazeBurnerBlockEntity burner;

    private static final BufferSource BUFFERS = new BufferSource();

    private int itemsX;

    private int itemsY;

    private int orderY;

    private float scroll;

    private float lastScroll;

    private int scrollTarget;

    private boolean draggingScrollBar;

    private int emptyTicks;

    private int sentTicks;

    public StockKeeperRequestScreen(StockKeeperContainer menu) {
        super(menu);
        this.ticker = menu.ticker;
        menu.screen = this;
        this.hidden = new HashSet<>(
            this.ticker.getHiddenCategories(Minecraft.getMinecraft().player.getUniqueID()));
        this.ticker.forgetClientStock();
        this.ticker.setTicksSinceLastUpdate(15);
        ItemStack held = Minecraft.getMinecraft().player.getHeldItemMainhand();
        if (held.getItem() instanceof ClipboardBlockItem) {
            for (List<ClipboardEntry> page : ClipboardEntry.readPages(held)) {
                for (ClipboardEntry entry : page) {
                    if (!entry.icon.isEmpty()) {
                        this.listed.add(entry.icon, entry.itemAmount);
                    }
                }
            }
        }
    }

    @Override
    public void initGui() {
        int body = AllGuiTextures.STOCK_KEEPER_REQUEST_BODY.getHeight();
        int ends = AllGuiTextures.STOCK_KEEPER_REQUEST_HEADER.getHeight()
            + AllGuiTextures.STOCK_KEEPER_REQUEST_FOOTER.getHeight();
        int height = this.height - 10;
        height -= Math.floorMod(height - ends, body);
        this.setWindowSize(WINDOW_WIDTH, Math.min(height, ends + body * 17));
        super.initGui();
        Keyboard.enableRepeatEvents(true);

        this.itemsX = this.guiLeft + (WINDOW_WIDTH - COLUMNS * CELL) / 2 + 1;
        this.itemsY = this.guiTop + 33;
        this.orderY = this.guiTop + this.ySize - 72;

        String typed = this.search == null ? "" : this.search.getText();
        this.search =
            new GuiTextField(0, this.fontRenderer, this.guiLeft + 71, this.guiTop + 22, 100, 9);
        this.search.setMaxStringLength(50);
        this.search.setText(typed);

        String sendTo = this.address == null ? this.ticker.getPreviouslyUsedAddress()
            : this.address.getText();
        this.address = new AddressEditBox(this.guiLeft + 27, this.guiTop + this.ySize - 36, 92, 10,
            null).openUpward();
        this.address.setTextColor(0x714A40);
        this.address.setText(sendTo);

        this.findKeeper();
        this.syncFromViewer();
        this.refresh(true);
    }

    private void findKeeper() {
        for (int below = 0; below <= 1; below++) {
            for (EnumFacing side : EnumFacing.HORIZONTALS) {
                BlockPos seat = this.ticker.getPos().down(below).offset(side);
                for (SeatEntity entity : this.mc.world.getEntitiesWithinAABB(SeatEntity.class,
                    new AxisAlignedBB(seat))) {
                    if (!entity.getPassengers().isEmpty()
                        && entity.getPassengers().get(0) instanceof EntityLivingBase rider) {
                        this.keeper = rider;
                        return;
                    }
                }
                if (below == 0
                    && this.mc.world.getTileEntity(seat) instanceof BlazeBurnerBlockEntity found) {
                    this.burner = found;
                }
            }
        }
    }

    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
        Keyboard.enableRepeatEvents(false);
        PromptNetwork.sendToServer(new PackageOrderRequestPacket(this.ticker.getPos(),
            PackageOrderWithCrafts.empty(), this.address.getText(), false));
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        this.search.updateCursorCounter();
        this.address.updateCursorCounter();

        this.emptyTicks = this.rows.isEmpty() ? this.emptyTicks + 1 : 0;
        this.sentTicks = this.sentTicks > 0 && this.order.isEmpty() ? this.sentTicks + 1 : 0;

        List<BigItemStack> latest = this.ticker.getClientStock();
        // Categories can change under an open screen, and arrive with the ticker's data.
        List<ItemStack> categories = this.ticker.getCategories();
        boolean regrouped = !this.shownCategories.equals(categories);
        if (this.syncFromViewer()) {
            this.refresh(true);
        }
        if (regrouped) {
            this.shownCategories = new ArrayList<>(categories);
            this.refresh(false);
        }
        if (latest != this.source) {
            this.source = latest;
            this.settleExpected();
            this.refresh(false);
            this.fillFromList();
            this.revalidateOrder();
        }

        this.lastScroll = this.scroll;
        this.scroll += (this.scrollTarget - this.scroll) * 0.5F;
        if (Math.abs(this.scrollTarget - this.scroll) < 1 / 16F) {
            this.scroll = this.scrollTarget;
        }

        if (this.ticker.getTicksSinceLastUpdate() > 15) {
            this.ticker.setTicksSinceLastUpdate(0);
            PromptNetwork.sendToServer(new LogisticalStockRequestPacket(this.ticker.getPos()));
        }
    }

    private void refresh(boolean toTop) {
        this.rows.clear();
        this.headings.clear();
        if (toTop) {
            this.scrollTarget = 0;
            this.scroll = 0;
            this.lastScroll = 0;
        }
        if (this.source != null && this.listed.isEmpty()) {
            this.layOut();
        }
        this.scrollTarget = Math.min(this.scrollTarget, this.maxScroll());
    }

    /** As much of the clipboard's list as the network holds. */
    private void fillFromList() {
        if (this.listed.isEmpty()) {
            return;
        }
        this.order.clear();
        for (BigItemStack wanted : this.listed.getStacks()) {
            int count = Math.min(wanted.count, this.countInStock(wanted.stack));
            if (count > 0) {
                this.order.add(new BigItemStack(wanted.stack, count));
            }
        }
    }

    private static boolean hasViewer() {
        return Loader.isModLoaded("jei") && PromptJei.runtime != null;
    }

    private boolean syncFromViewer() {
        ClientConfig.SearchSync mode = ClientConfig.SYNC_RECIPE_VIEWER_SEARCH;
        if (!hasViewer() || mode != ClientConfig.SearchSync.SYNC_BOTH
            && mode != ClientConfig.SearchSync.SYNC_FROM_JEI) {
            return false;
        }
        String typed = PromptJei.runtime.getIngredientFilter().getFilterText();
        if (typed.equals(this.viewerText)) {
            return false;
        }
        this.viewerText = typed;
        this.search.setText(typed);
        return true;
    }

    private void searched() {
        ClientConfig.SearchSync mode = ClientConfig.SYNC_RECIPE_VIEWER_SEARCH;
        if (hasViewer() && (mode == ClientConfig.SearchSync.SYNC_BOTH
            || mode == ClientConfig.SearchSync.SYNC_FROM_STOCK_KEEPER)) {
            this.viewerText = this.search.getText();
            PromptJei.runtime.getIngredientFilter().setFilterText(this.viewerText);
        }
        this.refresh(true);
    }

    /** Sorts what matches the search into rows, under the first category whose filter takes it. */
    private void layOut() {
        List<ItemStack> categories = this.ticker.getCategories();
        List<FilterItemStack> filters = new ArrayList<>();
        List<List<BigItemStack>> sorted = new ArrayList<>();
        for (ItemStack category : categories) {
            filters.add(FilterItemStack.of(category));
        }
        for (int group = 0; group <= categories.size(); group++) {
            sorted.add(new ArrayList<>());
        }
        String typed = this.search.getText().toLowerCase(Locale.ROOT).trim();
        for (BigItemStack entry : this.source) {
            if (!matches(entry.stack, typed)) {
                continue;
            }
            int group = 0;
            while (group < filters.size() && (categories.get(group).isEmpty()
                || !filters.get(group).test(entry.stack))) {
                group++;
            }
            sorted.get(group).add(entry);
        }
        // With nothing in any category there is nothing to head.
        boolean headed = sorted.subList(0, categories.size()).stream()
            .anyMatch(group -> !group.isEmpty());
        for (int group = 0; group < sorted.size(); group++) {
            List<BigItemStack> items = sorted.get(group);
            if (items.isEmpty()) {
                continue;
            }
            int index = group == categories.size() ? -1 : group;
            if (headed) {
                this.headings.put(this.rows.size(), new Heading(index, index < 0
                    ? text("gui.stock_keeper.unsorted_category")
                    : categories.get(group).getDisplayName()));
                this.rows.add(Collections.emptyList());
                if (this.hidden.contains(index)) {
                    continue;
                }
            }
            for (int from = 0; from < items.size(); from += COLUMNS) {
                this.rows.add(items.subList(from, Math.min(items.size(), from + COLUMNS)));
            }
        }
    }

    private record Heading(int category, String name) {}

    private int headingRow(int mouseX, int mouseY) {
        if (mouseX < this.itemsX || mouseX >= this.itemsX + COLUMNS * CELL
            || mouseY < this.guiTop + 16 || mouseY > this.guiTop + this.ySize - 80
            || this.scroll != this.scrollTarget) {
            return -1;
        }
        int row = Math.floorDiv(mouseY - this.itemsY - 4 + (int) (this.scroll * CELL), CELL);
        return this.headings.containsKey(row) ? row : -1;
    }

    /** {@code @} searches by mod and {@code #} by ore dictionary name. */
    private static boolean matches(ItemStack stack, String typed) {
        if (typed.isEmpty()) {
            return true;
        }
        if (typed.startsWith("@")) {
            return stack.getItem().getRegistryName().getNamespace().contains(typed.substring(1));
        }
        if (typed.startsWith("#")) {
            for (int id : OreDictionary.getOreIDs(stack)) {
                if (OreDictionary.getOreName(id).toLowerCase(Locale.ROOT)
                    .contains(typed.substring(1))) {
                    return true;
                }
            }
            return false;
        }
        return stack.getDisplayName().toLowerCase(Locale.ROOT).contains(typed)
            || stack.getItem().getRegistryName().getPath().contains(typed);
    }

    private int countInStock(ItemStack stack) {
        if (this.source != null) {
            for (BigItemStack entry : this.source) {
                if (same(entry.stack, stack)) {
                    return entry.count;
                }
            }
        }
        return 0;
    }

    private static boolean same(ItemStack first, ItemStack second) {
        return ItemHandlerHelper.canItemStacksStack(first, second);
    }

    private @Nullable BigItemStack ordered(ItemStack stack) {
        for (BigItemStack entry : this.order) {
            if (same(entry.stack, stack)) {
                return entry;
            }
        }
        return null;
    }

    /** An expectation is dropped once the server reports that few or fewer. */
    private void settleExpected() {
        for (BigItemStack entry : this.expected.getStacks()) {
            if (this.countInStock(entry.stack) <= entry.count - 1) {
                this.expected.erase(entry.stack);
            }
        }
    }

    private void revalidateOrder() {
        for (BigItemStack entry : this.order) {
            entry.count = Math.min(entry.count, this.countInStock(entry.stack));
        }
        this.order.removeIf(entry -> entry.count <= 0);
        CraftableBigItemStack.settle(this.recipes, this.order);
    }

    private void send() {
        this.revalidateOrder();
        if (this.order.isEmpty()) {
            return;
        }
        this.expected = new InventorySummary();
        for (BigItemStack entry : this.order) {
            int stock = this.countInStock(entry.stack);
            if (stock < BigItemStack.INF) {
                // Held one above the true amount, since a summary cannot hold a count of zero
                this.expected.add(entry.stack, Math.max(0, stock - entry.count) + 1);
            }
        }
        // A clipboard list can run past one order bar, so it goes as several orders.
        int size = PackageOrderRequestPacket.ORDER_SIZE;
        for (int from = 0; from < this.order.size(); from += size) {
            PromptNetwork.sendToServer(new PackageOrderRequestPacket(this.ticker.getPos(),
                CraftableBigItemStack.toOrder(this.recipes,
                    this.order.subList(from, Math.min(from + size, this.order.size()))),
                this.address.getText(), this.isEncoding()));
        }
        this.order.clear();
        this.recipes.clear();
        this.ticker.setTicksSinceLastUpdate(10);
        this.sentTicks = 1;
        if (!this.listed.isEmpty()) {
            this.mc.player.closeScreen();
        }
    }

    /** With a requester or table cloth in hand the order is written onto it instead of sent. */
    private boolean isEncoding() {
        Item held = this.mc.player.getHeldItemMainhand().getItem();
        return held instanceof RedstoneRequesterBlockItem || held instanceof TableClothBlockItem;
    }

    /**
     * The recipe viewer offering a recipe.
     *
     * @return why it cannot be ordered, or null
     */
    public @Nullable IRecipeTransferError takeRecipe(CraftableBigItemStack recipe,
                                                     IRecipeTransferHandlerHelper helper,
                                                     boolean maxTransfer, boolean doTransfer) {
        if (this.source == null || !this.listed.isEmpty()) {
            return helper.createInternalError();
        }
        if (this.recipes.stream()
            .anyMatch(entry -> same(entry.stack, recipe.stack))) {
            return helper.createUserErrorWithTooltip(
                text("gui.stock_keeper.already_ordering_recipe"));
        }
        if (this.order.size() >= COLUMNS || this.recipes.size() >= COLUMNS) {
            return helper.createUserErrorWithTooltip(text("gui.stock_keeper.slots_full"));
        }
        List<Integer> missing =
            recipe.addCraft(new ArrayList<>(this.order), this.source, COLUMNS);
        recipe.count = 0;
        if (!missing.isEmpty()) {
            return helper.createUserErrorForSlots(text("gui.stock_keeper.not_in_stock"),
                missing.stream().map(cell -> cell + 1).toList());
        }
        if (doTransfer) {
            this.recipes.add(recipe);
            this.craft(recipe, maxTransfer ? recipe.stack.getMaxStackSize() : 1);
        }
        return null;
    }

    /** Orders, or with a negative amount takes back, whole crafts making at least that many. */
    private void craft(CraftableBigItemStack recipe, int amount) {
        int crafts = (Math.abs(amount) + recipe.getOutputCount() - 1) / recipe.getOutputCount();
        for (int craft = 0; craft < crafts; craft++) {
            if (amount < 0) {
                recipe.removeCraft(this.order);
            } else if (!recipe.addCraft(this.order, this.source, COLUMNS).isEmpty()) {
                break;
            }
        }
        CraftableBigItemStack.settle(this.recipes, this.order);
    }

    private int recipesX() {
        return this.itemsX + (COLUMNS - this.recipes.size()) * CELL / 2;
    }

    private int visibleRows() {
        return (this.ySize - 84 - CELL / 2) / CELL;
    }

    private int maxScroll() {
        return Math.max(0, this.rows.size() - this.visibleRows() + 1);
    }

    /** The list the pointer is over, with the index in it. */
    private record Hovered(List<BigItemStack> list, int index) {

        BigItemStack entry() {
            return this.list.get(this.index);
        }
    }

    private @Nullable Hovered hovered(int mouseX, int mouseY) {
        if (!this.listed.isEmpty()) {
            return null;
        }
        int recipe = Math.floorDiv(mouseX + 1 - this.recipesX(), CELL);
        if (mouseY >= this.orderY - 31 && mouseY < this.orderY - 31 + CELL
            && recipe >= 0 && recipe < this.recipes.size()) {
            return new Hovered(this.recipes, recipe);
        }
        int column = Math.floorDiv(mouseX + 1 - this.itemsX, CELL);
        if (column < 0 || column >= COLUMNS) {
            return null;
        }
        if (mouseY >= this.orderY && mouseY < this.orderY + CELL) {
            return column < this.order.size() ? new Hovered(this.order, column) : null;
        }
        if (mouseY < this.guiTop + 16 || mouseY > this.guiTop + this.ySize - 80
            || this.scroll != this.scrollTarget) {
            return null;
        }
        int row = Math.floorDiv(mouseY - this.itemsY - 4 + (int) (this.scroll * CELL), CELL);
        return row >= 0 && row < this.rows.size() && column < this.rows.get(row).size()
            ? new Hovered(this.rows.get(row), column) : null;
    }

    private boolean isLockHovered(int mouseX, int mouseY) {
        int x = this.guiLeft + 186;
        int y = this.guiTop + 18;
        return mouseX >= x && mouseX < x + 15 && mouseY >= y && mouseY < y + 16;
    }

    private boolean isSyncHovered(int mouseX, int mouseY) {
        int x = this.guiLeft + 25;
        int y = this.guiTop + 18;
        return mouseX >= x && mouseX < x + 15 && mouseY >= y && mouseY < y + 16;
    }

    private boolean isSendHovered(int mouseX, int mouseY) {
        int x = this.guiLeft + 143;
        int y = this.guiTop + this.ySize - 39;
        return mouseX >= x && mouseX < x + 78 && mouseY >= y && mouseY < y + 18;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        float currentScroll = this.lastScroll + (this.scroll - this.lastScroll) * partialTicks;
        Hovered hovered = this.hovered(mouseX, mouseY);
        int x = this.guiLeft;
        int y = this.guiTop;

        GlStateManager.color(1, 1, 1, 1);
        AllGuiTextures.STOCK_KEEPER_REQUEST_HEADER.render(x - 15, y);
        int sliceY = y + AllGuiTextures.STOCK_KEEPER_REQUEST_HEADER.getHeight();
        int footer = y + this.ySize - AllGuiTextures.STOCK_KEEPER_REQUEST_FOOTER.getHeight();
        for (; sliceY < footer; sliceY += AllGuiTextures.STOCK_KEEPER_REQUEST_BODY.getHeight()) {
            AllGuiTextures.STOCK_KEEPER_REQUEST_BODY.render(x - 15, sliceY);
        }
        AllGuiTextures.STOCK_KEEPER_REQUEST_FOOTER.render(x - 15, footer);

        if (this.address.getText().isEmpty() && !this.address.isFocused()) {
            this.fontRenderer.drawString(italic("gui.stock_keeper.package_address"), this.address.x,
                this.address.y, 0xCDBCA8);
        }

        this.drawKeeper(mouseX, mouseY);

        this.drawCentered(text("gui.stock_keeper.title"), x + WINDOW_WIDTH / 2, y + 4, 0x714A40);
        boolean justSent = this.order.isEmpty() && this.sentTicks > 0;
        if (this.isSendHovered(mouseX, mouseY) && !justSent) {
            GlStateManager.color(1, 1, 1, 1);
            AllGuiTextures.STOCK_KEEPER_REQUEST_SEND_HOVER.render(x + WINDOW_WIDTH - 81,
                y + this.ySize - 41);
        }
        if (!justSent || this.sentTicks < 5) {
            this.drawCentered(text(this.isEncoding() ? "gui.stock_keeper.configure"
                : "gui.stock_keeper.send"), x + WINDOW_WIDTH - 42,
                y + this.ySize - 35, 0x252525);
        }

        for (int index = 0; index < Math.min(COLUMNS, this.order.size()); index++) {
            this.drawEntry(this.order.get(index), this.itemsX + index * CELL, this.orderY,
                this.order.get(index).count,
                hovered != null && hovered.list == this.order && hovered.index == index);
        }

        if (justSent && this.sentTicks > 10) {
            String message = text("gui.stock_keeper.request_sent");
            int width = this.fontRenderer.getStringWidth(message);
            int left = x + WINDOW_WIDTH / 2 - (width + 10) / 2;
            int top = this.orderY + 5;
            GlStateManager.color(1, 1, 1, 1);
            AllGuiTextures.STOCK_KEEPER_REQUEST_BANNER_L.render(left - 8, top - 4);
            stretch(AllGuiTextures.STOCK_KEEPER_REQUEST_BANNER_M, left, top - 4, width + 14, 16);
            AllGuiTextures.STOCK_KEEPER_REQUEST_BANNER_R.render(left + width + 10, top - 4);
            this.fontRenderer.drawString(message, left + 5, top, 0x8C5D4B);
        }

        this.drawStock(currentScroll, mouseX, mouseY, hovered);
        this.drawScrollBar(currentScroll);
        this.drawRecipes(hovered);
        if (hasViewer()) {
            GlStateManager.color(1, 1, 1, 1);
            (switch (ClientConfig.SYNC_RECIPE_VIEWER_SEARCH) {
                case SYNC_BOTH -> AllGuiTextures.STOCK_KEEPER_SEARCH_SYNC_BOTH;
                case SYNC_FROM_JEI -> AllGuiTextures.STOCK_KEEPER_SEARCH_SYNC_FROM_JEI;
                case SYNC_FROM_STOCK_KEEPER ->
                    AllGuiTextures.STOCK_KEEPER_SEARCH_SYNC_FROM_STOCK_KEEPER;
                case NONE -> AllGuiTextures.STOCK_KEEPER_SEARCH_SYNC_DISABLED;
            }).render(x + 25, y + 18);
        }
        if (this.menu.lockable) {
            GlStateManager.color(1, 1, 1, 1);
            (this.menu.locked ? AllGuiTextures.STOCK_KEEPER_REQUEST_LOCKED
                : AllGuiTextures.STOCK_KEEPER_REQUEST_UNLOCKED).render(x + 186, y + 18);
        }
    }

    private void drawStock(float currentScroll, int mouseX, int mouseY, @Nullable Hovered hovered) {
        int x = this.guiLeft;
        int y = this.guiTop;
        int top = y + 17;
        int bottom = y + this.ySize - 80;
        int scale = new ScaledResolution(this.mc).getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor((x + 16) * scale, this.mc.displayHeight - bottom * scale, 199 * scale,
            (bottom - top) * scale);
        GlStateManager.pushMatrix();
        GlStateManager.translate(0, -currentScroll * CELL, 0);

        int height = AllGuiTextures.STOCK_KEEPER_REQUEST_BG.getHeight();
        GlStateManager.color(1, 1, 1, 1);
        for (int slice = -2; slice < this.maxScroll() * CELL + this.ySize - 72; slice += height) {
            float onScreen = slice - currentScroll * CELL;
            if (onScreen >= -CELL && onScreen <= this.ySize - 72) {
                AllGuiTextures.STOCK_KEEPER_REQUEST_BG.render(x + 22, y + slice + 18);
            }
        }

        AllGuiTextures.STOCK_KEEPER_REQUEST_SEARCH.render(x + 42, this.search.y - 5);
        String typed = this.search.getText();
        if (typed.isEmpty() && !this.search.isFocused()) {
            this.drawCentered(text("gui.stock_keeper.search_items"), x + WINDOW_WIDTH / 2,
                this.search.y, 0x4A2D31);
        } else {
            boolean cursor = this.search.isFocused() && System.currentTimeMillis() / 300 % 2 == 0;
            this.fontRenderer.drawString(
                this.fontRenderer.trimStringToWidth(typed, this.search.width - 6, true)
                    + (cursor ? "_" : ""),
                this.search.x, this.search.y, 0x4A2D31);
        }

        if (this.rows.isEmpty() && this.emptyTicks > 10) {
            List<String> lines = this.fontRenderer.listFormattedStringToWidth(this.trouble(), 160);
            for (int line = 0; line < lines.size(); line++) {
                int lineY = this.itemsY + 20 + line * (this.fontRenderer.FONT_HEIGHT + 1);
                this.drawCentered(lines.get(line), x + WINDOW_WIDTH / 2 + 1, lineY + 1, 0x4A2D31);
                this.drawCentered(lines.get(line), x + WINDOW_WIDTH / 2, lineY, 0xF8F8EC);
            }
        }

        for (int row = 0; row < this.rows.size(); row++) {
            int entryY = this.itemsY + 4 + row * CELL;
            float onScreen = entryY - currentScroll * CELL;
            if (onScreen < y || onScreen > y + this.ySize - 72) {
                continue;
            }
            Heading heading = this.headings.get(row);
            if (heading != null) {
                GlStateManager.color(1, 1, 1, 1);
                (this.hidden.contains(heading.category)
                    ? AllGuiTextures.STOCK_KEEPER_CATEGORY_HIDDEN
                    : AllGuiTextures.STOCK_KEEPER_CATEGORY_SHOWN).render(this.itemsX,
                        entryY + 6);
                this.fontRenderer.drawString(heading.name, this.itemsX + 10, entryY + 8, 0x4A2D31);
                this.fontRenderer.drawString(heading.name, this.itemsX + 9, entryY + 7, 0xF8F8EC);
                continue;
            }
            List<BigItemStack> items = this.rows.get(row);
            for (int column = 0; column < items.size(); column++) {
                BigItemStack entry = items.get(column);
                int count = entry.count;
                if (count < BigItemStack.INF) {
                    int held = this.expected.getCountOf(entry.stack);
                    if (held != 0) {
                        count = Math.min(count, held - 1);
                    }
                    BigItemStack taken = this.ordered(entry.stack);
                    if (taken != null) {
                        count -= taken.count;
                    }
                }
                GlStateManager.color(1, 1, 1, 1);
                int entryX = this.itemsX + column * CELL;
                AllGuiTextures.STOCK_KEEPER_REQUEST_SLOT.render(entryX, entryY);
                this.drawEntry(entry, entryX, entryY, Math.max(0, count),
                    hovered != null && hovered.list == items && hovered.index == column);
            }
        }

        GlStateManager.popMatrix();
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }

    private void drawRecipes(@Nullable Hovered hovered) {
        if (this.recipes.isEmpty()) {
            return;
        }
        int x = this.recipesX();
        int y = this.orderY - 31;
        GlStateManager.color(1, 1, 1, 1);
        AllGuiTextures.STOCK_KEEPER_REQUEST_BLUEPRINT_LEFT.render(x - 3, y - 3);
        int slices = (this.recipes.size() - 1) * 5 + 1;
        for (int slice = 0; slice < slices; slice++) {
            AllGuiTextures.STOCK_KEEPER_REQUEST_BLUEPRINT_MIDDLE.render(x + 7 + slice * 4, y - 3);
        }
        AllGuiTextures.STOCK_KEEPER_REQUEST_BLUEPRINT_RIGHT.render(x + 7 + slices * 4, y - 3);
        for (int index = 0; index < this.recipes.size(); index++) {
            BigItemStack entry = this.recipes.get(index);
            this.drawEntry(entry, x + index * CELL, y, entry.count,
                hovered != null && hovered.list == this.recipes && hovered.index == index);
        }
    }

    private String trouble() {
        if (!this.listed.isEmpty() && this.source != null) {
            return text(this.order.isEmpty() ? "gui.stock_keeper.schematic_list.no_results"
                : "gui.stock_keeper.schematic_list.requesting");
        }
        if (this.source == null) {
            return text("gui.stock_keeper.checking_stocks");
        }
        if (this.ticker.getActiveLinks() == 0) {
            return text("gui.stock_keeper.no_packagers_linked");
        }
        return text(this.source.isEmpty() ? "gui.stock_keeper.inventories_empty"
            : "gui.stock_keeper.no_search_results");
    }

    private void drawScrollBar(float currentScroll) {
        int window = this.ySize - 92;
        int total = this.maxScroll() * CELL + window;
        int size = Math.max(5, (int) ((float) window / total * (window - 2)));
        if (size >= window - 2) {
            return;
        }
        int x = this.itemsX + COLUMNS * CELL;
        int y = this.guiTop + 15 + (int) (currentScroll * CELL / total * (window - 2));
        GlStateManager.color(1, 1, 1, 1);
        stretch(AllGuiTextures.STOCK_KEEPER_REQUEST_SCROLL_PAD, x, y, 5, size);
        AllGuiTextures.STOCK_KEEPER_REQUEST_SCROLL_TOP.render(x, y);
        if (size > 16) {
            AllGuiTextures.STOCK_KEEPER_REQUEST_SCROLL_MID.render(x, y + size / 2 - 4);
        }
        AllGuiTextures.STOCK_KEEPER_REQUEST_SCROLL_BOT.render(x, y + size - 5);
    }

    private void stretch(AllGuiTextures texture, int x, int y, int width, int height) {
        this.mc.getTextureManager().bindTexture(texture.location);
        Gui.drawScaledCustomSizeModalRect(x, y, texture.getStartX(), texture.getStartY(),
            texture.getWidth(), texture.getHeight(), width, height, 256, 256);
    }

    private void drawKeeper(int mouseX, int mouseY) {
        int x = this.guiLeft - 35;
        int y = this.guiTop + this.ySize - 43;
        GlStateManager.color(1, 1, 1, 1);
        if (this.keeper != null && this.keeper.isEntityAlive()) {
            GuiInventory.drawEntityOnScreen(x, y, 30, x - mouseX, y - 40 - mouseY, this.keeper);
            return;
        }
        if (this.burner != null && !this.burner.isInvalid()) {
            this.drawBurner(this.burner, x, y);
        }
    }

    private void drawBurner(BlazeBurnerBlockEntity keeping, int x, int y) {
        IBlockState state = keeping.getBlockState();
        float partialTicks = this.mc.getRenderPartialTicks();
        PoseStack pose = new PoseStack();

        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 100);
        GlStateManager.rotate(-22.5F, 1, 0, 0);
        GlStateManager.rotate(-45, 0, 1, 0);
        GlStateManager.scale(48, -48, 48);
        GlStateManager.enableDepth();

        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(new Quaternionf().rotateY((float) Math.toRadians(90)));
        pose.translate(-0.5F, -0.5F, -0.5F);
        ModelBuffer.emit(this.mc.getBlockRendererDispatcher().getModelForState(state), pose,
            BUFFERS.getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT), 0xF000F0, 0);
        pose.popPose();
        BlazeBurnerRenderer.draw(state.getValue(BlazeBurnerBlock.HEAT_LEVEL),
            keeping.getHeadAnimation().getValue(partialTicks) * 0.175F, 270, keeping.hasGoggles(),
            true, true, keeping.getPos().hashCode(), partialTicks, pose, BUFFERS);
        BUFFERS.endBatch();

        GlStateManager.popMatrix();
        GlStateManager.color(1, 1, 1, 1);
    }

    private void drawEntry(BigItemStack entry, int x, int y, int count, boolean hovered) {
        if (count == 0) {
            return;
        }
        GlStateManager.pushMatrix();
        float scale = hovered ? 1.075F : 1;
        GlStateManager.translate(x + CELL / 2F, y + CELL / 2F, 0);
        GlStateManager.scale(scale, scale, 1);
        GlStateManager.translate(-8, -8, 0);
        RenderHelper.enableGUIStandardItemLighting();
        this.itemRender.renderItemAndEffectIntoGUI(entry.stack, 0, 0);
        this.itemRender.renderItemOverlayIntoGUI(this.fontRenderer, entry.stack, 0, 0, "");
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
        if (count > 1) {
            this.drawCount(x, y, count);
        }
    }

    /** Small digits from the keeper's own sheet, ending at the cell's lower right. */
    private void drawCount(int x, int y, int count) {
        String digits = count >= BigItemStack.INF ? "+"
            : count >= 1000000 ? count / 1000000 + "m"
            : count >= 10000 ? count / 1000 + "k"
            : count >= 1000 ? count * 10 / 1000 / 10F + "k"
            : count >= 100 ? Integer.toString(count) : " " + count;
        AllGuiTextures numbers = AllGuiTextures.NUMBERS;
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        GlStateManager.color(1, 1, 1, 1);
        this.mc.getTextureManager().bindTexture(numbers.location);
        int left = x + 14 - (int) Math.ceil(digits.length() * 2.5);
        for (char digit : digits.toCharArray()) {
            if (digit == ' ') {
                left += 4;
                continue;
            }
            int offset = (digit - '0') * 6;
            int width = numbers.getWidth();
            switch (digit) {
                case '.' -> {
                    offset = 60;
                    width = 3;
                }
                case 'k' -> offset = 64;
                case 'm' -> {
                    offset = 70;
                    width = 7;
                }
                case '+' -> {
                    offset = 84;
                    width = 9;
                }
                default -> {}
            }
            Gui.drawModalRectWithCustomSizedTexture(left, y + 11, numbers.getStartX() + offset,
                numbers.getStartY(), width, numbers.getHeight(), 256, 256);
            left += width - 1;
        }
        GlStateManager.enableDepth();
    }

    private static String text(String key) {
        return PromptLang.translateDirect(key).getFormattedText();
    }

    private static String italic(String key) {
        return TextFormatting.ITALIC + text(key);
    }

    private void drawCentered(String line, int x, int y, int color) {
        this.fontRenderer.drawString(line, x - this.fontRenderer.getStringWidth(line) / 2, y, color);
    }

    @Override
    protected void renderForeground(int mouseX, int mouseY, float partialTicks) {
        GlStateManager.disableDepth();
        this.address.draw(mouseX, mouseY, this.width, this.height);
        GlStateManager.enableDepth();
        Hovered hovered = this.hovered(mouseX, mouseY);
        if (hovered != null) {
            this.renderToolTip(hovered.entry().stack, mouseX, mouseY);
        } else if (hasViewer() && this.isSyncHovered(mouseX, mouseY)) {
            String key = "gui.stock_keeper.jei_sync."
                + ClientConfig.SYNC_RECIPE_VIEWER_SEARCH.name().toLowerCase(Locale.ROOT);
            this.drawHoveringText(Arrays.asList(text(key),
                TextFormatting.GRAY + text(key + ".description")), mouseX, mouseY);
        } else if (this.menu.lockable && this.isLockHovered(mouseX, mouseY)) {
            this.drawHoveringText(Arrays.asList(
                text(this.menu.locked ? "gui.stock_keeper.network_locked"
                    : "gui.stock_keeper.network_open"),
                TextFormatting.GRAY + text("gui.stock_keeper.network_lock_tip"),
                TextFormatting.GRAY + text("gui.stock_keeper.network_lock_tip_1"),
                TextFormatting.DARK_GRAY + italic("gui.stock_keeper.network_lock_tip_2")),
                mouseX, mouseY);
        }
    }

    @Override
    protected void keyTyped(char character, int key) throws IOException {
        if (this.address.type(character, key)) {
            return;
        }
        boolean enter = key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER;
        if (enter && isShiftKeyDown()) {
            this.send();
            return;
        }
        if (this.search.isFocused() && key != Keyboard.KEY_ESCAPE) {
            if (enter) {
                this.search.setFocused(false);
            } else if (this.search.textboxKeyTyped(character, key)) {
                this.searched();
            }
            return;
        }
        if (key == this.mc.gameSettings.keyBindChat.getKeyCode()) {
            this.search.setFocused(true);
            return;
        }
        super.keyTyped(character, key);
    }

    // Slots are never clicked, so the container's own handling is left out.
    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (button != 0 && button != 1) {
            return;
        }
        boolean onSearch = mouseX >= this.search.x && mouseX < this.search.x + this.search.width
            && mouseY >= this.search.y - 2 && mouseY < this.search.y + this.search.height;
        this.search.setFocused(onSearch);
        if (this.address.click(mouseX, mouseY, button)) {
            return;
        }
        if (onSearch) {
            if (button == 1) {
                this.search.setText("");
                this.searched();
            }
            return;
        }
        int bar = this.itemsX + COLUMNS * CELL - 1;
        if (button == 0 && this.maxScroll() > 0 && mouseX > bar && mouseX <= bar + 8
            && mouseY > this.guiTop + 15 && mouseY < this.guiTop + this.ySize - 82) {
            this.draggingScrollBar = true;
            return;
        }
        if (button == 0 && this.isSendHovered(mouseX, mouseY)) {
            this.send();
            this.play(SoundEvents.UI_BUTTON_CLICK, 1);
            return;
        }
        if (button == 0 && this.menu.lockable && this.isLockHovered(mouseX, mouseY)) {
            // Shown at once, and confirmed by the server's next word on it.
            this.menu.locked = !this.menu.locked;
            PromptNetwork.sendToServer(
                new StockKeeperLockPacket(this.ticker.getPos(), this.menu.locked));
            this.play(SoundEvents.UI_BUTTON_CLICK, 1);
            return;
        }
        if (button == 0 && hasViewer() && this.isSyncHovered(mouseX, mouseY)) {
            ClientConfig.cycleSearchSync();
            this.viewerText = "";
            this.play(SoundEvents.UI_BUTTON_CLICK, 1);
            return;
        }
        int heading = button == 0 ? this.headingRow(mouseX, mouseY) : -1;
        if (heading >= 0) {
            int category = this.headings.get(heading).category;
            if (!this.hidden.remove(category)) {
                this.hidden.add(category);
            }
            PromptNetwork.sendToServer(new StockKeeperHidingPacket(this.ticker.getPos(),
                new ArrayList<>(this.hidden)));
            this.play(SoundEvents.UI_BUTTON_CLICK, 1.5F);
            this.refresh(false);
            return;
        }
        Hovered hovered = this.hovered(mouseX, mouseY);
        if (hovered == null) {
            return;
        }
        int amount = isShiftKeyDown() ? hovered.entry().stack.getMaxStackSize()
            : isCtrlKeyDown() ? 10 : 1;
        this.adjust(hovered, button == 1 || hovered.list == this.order ? -amount : amount);
    }

    private void adjust(Hovered hovered, int change) {
        if (hovered.list == this.recipes) {
            this.craft((CraftableBigItemStack) hovered.entry(), change);
            return;
        }
        ItemStack stack = hovered.entry().stack;
        BigItemStack entry = this.ordered(stack);
        if (entry == null) {
            if (change < 0 || this.order.size() >= COLUMNS) {
                return;
            }
            ItemStack single = stack.copy();
            single.setCount(1);
            this.order.add(entry = new BigItemStack(single, 0));
            this.play(SoundEvents.BLOCK_CLOTH_STEP, 1.2F);
        }
        entry.count = MathHelper.clamp(entry.count + change, 0, this.countInStock(stack));
        if (entry.count == 0) {
            this.order.remove(entry);
            this.play(SoundEvents.BLOCK_CLOTH_STEP, 1.8F);
        }
        CraftableBigItemStack.settle(this.recipes, this.order);
    }

    private void play(SoundEvent sound, float pitch) {
        this.mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(sound, pitch));
    }

    @Override
    protected boolean mouseScrolled(int mouseX, int mouseY, int wheel) {
        if (this.address.scrollSuggestions(wheel)) {
            return true;
        }
        Hovered hovered = this.hovered(mouseX, mouseY);
        if (hovered == null
            || hovered.list != this.order && hovered.list != this.recipes && !isShiftKeyDown()
                && this.maxScroll() > 0) {
            this.scrollTarget = MathHelper.clamp(this.scrollTarget - wheel, 0, this.maxScroll());
            return true;
        }
        this.adjust(hovered, wheel * (isCtrlKeyDown() ? 10 : 1));
        return true;
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int button, long held) {
        if (!this.draggingScrollBar) {
            return;
        }
        float along = (mouseY - this.guiTop - 15) / (float) (this.ySize - 92);
        this.scrollTarget = MathHelper.clamp(Math.round(along * this.maxScroll()), 0,
            this.maxScroll());
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        this.draggingScrollBar = false;
    }
}
