/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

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

    private final List<BigItemStack> displayed = new ArrayList<>();

    private final List<BigItemStack> order = new ArrayList<>();

    /** What the last order leaves behind, shown until the server's list catches up. */
    private InventorySummary expected = new InventorySummary();

    private @Nullable List<BigItemStack> source;

    private GuiTextField search;

    private AddressEditBox address;

    private @Nullable EntityLivingBase keeper;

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
        this.ticker.forgetClientStock();
        this.ticker.setTicksSinceLastUpdate(15);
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

        this.emptyTicks = this.displayed.isEmpty() ? this.emptyTicks + 1 : 0;
        this.sentTicks = this.sentTicks > 0 && this.order.isEmpty() ? this.sentTicks + 1 : 0;

        List<BigItemStack> latest = this.ticker.getClientStock();
        if (latest != this.source) {
            this.source = latest;
            this.settleExpected();
            this.refresh(false);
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
        this.displayed.clear();
        if (toTop) {
            this.scrollTarget = 0;
            this.scroll = 0;
            this.lastScroll = 0;
        }
        if (this.source != null) {
            String typed = this.search.getText().toLowerCase(Locale.ROOT).trim();
            for (BigItemStack entry : this.source) {
                if (matches(entry.stack, typed)) {
                    this.displayed.add(entry);
                }
            }
        }
        this.scrollTarget = Math.min(this.scrollTarget, this.maxScroll());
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
        PromptNetwork.sendToServer(new PackageOrderRequestPacket(this.ticker.getPos(),
            PackageOrderWithCrafts.simple(new ArrayList<>(this.order)), this.address.getText(),
            this.isEncoding()));
        this.order.clear();
        this.ticker.setTicksSinceLastUpdate(10);
        this.sentTicks = 1;
    }

    /** With a requester in hand the order is written onto it instead of being sent. */
    private boolean isEncoding() {
        return this.mc.player.getHeldItemMainhand().getItem()
            instanceof RedstoneRequesterBlockItem;
    }

    private int visibleRows() {
        return (this.ySize - 84 - CELL / 2) / CELL;
    }

    private int maxScroll() {
        int rows = (this.displayed.size() + COLUMNS - 1) / COLUMNS;
        return Math.max(0, rows - this.visibleRows() + 1);
    }

    /** The list the pointer is over, with the index in it. */
    private record Hovered(List<BigItemStack> list, int index) {

        BigItemStack entry() {
            return this.list.get(this.index);
        }
    }

    private @Nullable Hovered hovered(int mouseX, int mouseY) {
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
        int index = row * COLUMNS + column;
        return row >= 0 && index < this.displayed.size() ? new Hovered(this.displayed, index) : null;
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

        for (int index = 0; index < this.order.size(); index++) {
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

        if (this.displayed.isEmpty() && this.emptyTicks > 10) {
            List<String> lines = this.fontRenderer.listFormattedStringToWidth(this.trouble(), 160);
            for (int line = 0; line < lines.size(); line++) {
                int lineY = this.itemsY + 20 + line * (this.fontRenderer.FONT_HEIGHT + 1);
                this.drawCentered(lines.get(line), x + WINDOW_WIDTH / 2 + 1, lineY + 1, 0x4A2D31);
                this.drawCentered(lines.get(line), x + WINDOW_WIDTH / 2, lineY, 0xF8F8EC);
            }
        }

        for (int index = 0; index < this.displayed.size(); index++) {
            int entryY = this.itemsY + 4 + index / COLUMNS * CELL;
            float onScreen = entryY - currentScroll * CELL;
            if (onScreen < y || onScreen > y + this.ySize - 72) {
                continue;
            }
            BigItemStack entry = this.displayed.get(index);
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
            int entryX = this.itemsX + index % COLUMNS * CELL;
            AllGuiTextures.STOCK_KEEPER_REQUEST_SLOT.render(entryX, entryY);
            this.drawEntry(entry, entryX, entryY, Math.max(0, count),
                hovered != null && hovered.list == this.displayed && hovered.index == index);
        }

        GlStateManager.popMatrix();
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }

    private String trouble() {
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
        GlStateManager.pushMatrix();
        GlStateManager.translate(x - 24, y - 40, 0);
        GlStateManager.scale(3, 3, 3);
        RenderHelper.enableGUIStandardItemLighting();
        this.itemRender.renderItemAndEffectIntoGUI(
            new ItemStack(AllBlocks.BLAZE_BURNER.asItem()), 0, 0);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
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
                this.refresh(true);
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
                this.refresh(true);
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
        Hovered hovered = this.hovered(mouseX, mouseY);
        if (hovered == null) {
            return;
        }
        int amount = isShiftKeyDown() ? hovered.entry().stack.getMaxStackSize()
            : isCtrlKeyDown() ? 10 : 1;
        this.adjust(hovered, button == 1 || hovered.list == this.order ? -amount : amount);
    }

    private void adjust(Hovered hovered, int change) {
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
            || hovered.list == this.displayed && !isShiftKeyDown() && this.maxScroll() > 0) {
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
