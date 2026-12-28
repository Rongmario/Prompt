/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.tableCloth;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.content.contraptions.StructureTransform;
import zone.rong.prompt.content.contraptions.TransformableBlockEntity;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.packager.InventorySummary;
import zone.rong.prompt.content.logistics.stockTicker.PackageOrderWithCrafts;
import zone.rong.prompt.content.logistics.stockTicker.StockTickerBlockEntity;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.utility.PromptLang;

public class TableClothBlockEntity extends SmartBlockEntity implements TransformableBlockEntity {

    private static final int DISPLAYED = 4;

    /** Goods laid out by hand on a cloth that sells nothing. */
    private final List<ItemStack> items = new ArrayList<>();

    /** What one purchase sends. Empty on a cloth that is no shop. */
    private PackageOrderWithCrafts order = PackageOrderWithCrafts.empty();

    private String address = "";

    private BlockPos tickerOffset = BlockPos.ORIGIN;

    private @Nullable UUID owner;

    private EnumFacing facing = EnumFacing.SOUTH;

    private TableClothPriceBehaviour price;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(this.price = new TableClothPriceBehaviour(this));
    }

    public TableClothPriceBehaviour getPrice() {
        return this.price;
    }

    public boolean isShop() {
        return !this.order.isEmpty();
    }

    boolean hasContent() {
        return this.isShop() || !this.items.isEmpty();
    }

    boolean isOwner(EntityPlayer player) {
        return this.owner == null || this.owner.equals(player.getUniqueID());
    }

    @Nullable UUID getOwner() {
        return this.owner;
    }

    public PackageOrderWithCrafts getOrder() {
        return this.order;
    }

    public String getAddress() {
        return this.address;
    }

    public BlockPos getTickerPos() {
        return this.pos.add(this.tickerOffset);
    }

    public EnumFacing getFacing() {
        return this.facing;
    }

    public List<ItemStack> getDisplayedItems() {
        if (!this.isShop()) {
            return this.items;
        }
        return this.order.stacks().stream().limit(DISPLAYED).map(entry -> entry.stack).toList();
    }

    public void openShop(EntityPlayer owner, BlockPos ticker, PackageOrderWithCrafts order,
                         String address) {
        this.order = order;
        this.address = address;
        this.tickerOffset = ticker.subtract(this.pos);
        this.owner = owner.getUniqueID();
        this.facing = owner.getHorizontalFacing().getOpposite();
        this.notifyUpdate();
    }

    /** A computer restocks or readdresses the shop. */
    public void setShop(PackageOrderWithCrafts order, String address) {
        this.order = order;
        this.address = address;
        this.notifyUpdate();
    }

    public void use(EntityPlayer player, EnumHand hand) {
        if (this.isShop()) {
            this.shop(player, hand);
            return;
        }
        ItemStack held = player.getHeldItem(hand);
        if (held.isEmpty()) {
            if (!this.items.isEmpty()) {
                player.setHeldItem(hand, this.items.remove(this.items.size() - 1));
                this.play(SoundEvents.ENTITY_ITEMFRAME_REMOVE_ITEM, 1);
                this.notifyUpdate();
            }
            return;
        }
        if (this.items.size() < DISPLAYED) {
            this.items.add(ItemHandlerHelper.copyStackWithSize(held, 1));
            this.facing = player.getHorizontalFacing().getOpposite();
            held.shrink(1);
            this.play(SoundEvents.ENTITY_ITEMFRAME_ADD_ITEM, 1);
            this.notifyUpdate();
        }
    }

    /** Puts one purchase from this shop on the player's shopping list. */
    private void shop(EntityPlayer player, EnumHand hand) {
        int slot = -1;
        ItemStack held = player.getHeldItem(hand);
        if (!(held.getItem() instanceof ShoppingListItem)) {
            for (int index = 0; index < 9 && slot < 0; index++) {
                if (player.inventory.getStackInSlot(index).getItem() instanceof ShoppingListItem) {
                    slot = index;
                }
            }
            if (!held.isEmpty()) {
                this.deny(player, "stock_keeper.shopping_list_empty_hand");
                return;
            }
        }
        if (this.price.isEmpty()) {
            this.deny(player, "stock_keeper.no_price_set");
            return;
        }
        TileEntity blockEntity = this.world.isBlockLoaded(this.getTickerPos())
            ? this.world.getTileEntity(this.getTickerPos()) : null;
        if (!(blockEntity instanceof StockTickerBlockEntity ticker) || !ticker.isKeeperPresent()) {
            this.deny(player, "stock_keeper.keeper_missing");
            return;
        }
        ShoppingList list = ShoppingList.read(slot < 0 ? held : player.inventory.getStackInSlot(slot));
        boolean fresh = list == null || !list.isFrom(this.owner, ticker.behaviour.freqId);
        if (fresh) {
            list = new ShoppingList(this.owner, ticker.behaviour.freqId);
        }
        int available = this.getPurchasesInStock(ticker.getSummary(), list);
        if (available <= 0) {
            this.deny(player, "stock_keeper.out_of_stock");
            return;
        }
        if (list.getPurchases(this.pos) >= available) {
            list.setPurchases(this.pos, available);
            PromptLang.translate("stock_keeper.limited_stock").style(TextFormatting.RED)
                .sendStatus(player);
        } else {
            list.setPurchases(this.pos, list.getPurchases(this.pos) + 1);
            AllSoundEvents.CONFIRM_2.playOnServer(this.world, this.pos, 0.5F, 1.0F);
            if (fresh) {
                PromptLang.translate("stock_keeper.use_list_to_add_purchases")
                    .sendStatus(player);
                this.play(SoundEvents.ITEM_ARMOR_EQUIP_LEATHER, 1.5F);
            }
        }
        ItemStack written = ShoppingListItem.of(list, this.address);
        if (slot < 0) {
            player.setHeldItem(hand, written);
        } else {
            player.inventory.setInventorySlotContents(slot, written);
        }
    }

    /** How often the network can fill this order, on top of what the list takes elsewhere. */
    private int getPurchasesInStock(InventorySummary stock, ShoppingList list) {
        InventorySummary spoken = list.bake(this.world, this.pos).goods();
        int purchases = Integer.MAX_VALUE;
        for (BigItemStack entry : this.order.stacks()) {
            if (entry.count > 0) {
                purchases = Math.min(purchases,
                    (stock.getCountOf(entry.stack) - spoken.getCountOf(entry.stack)) / entry.count);
            }
        }
        return purchases;
    }

    private void deny(EntityPlayer player, String key) {
        PromptLang.translate(key).style(TextFormatting.RED).sendStatus(player);
        AllSoundEvents.DENY.playOnServer(this.world, this.pos, 0.5F, 1.0F);
    }

    private void play(SoundEvent sound, float pitch) {
        this.world.playSound(null, this.pos, sound, SoundCategory.BLOCKS, 0.5F, pitch);
    }

    @Override
    public void destroy() {
        super.destroy();
        this.items.forEach(stack -> Block.spawnAsEntity(this.world, this.pos,
            stack));
        this.items.clear();
    }

    @Override
    public void transform(TileEntity blockEntity, StructureTransform transform) {
        Vec3d turned = transform.applyWithoutOffsetUncentered(
            new Vec3d(this.facing.getDirectionVec()));
        this.facing = EnumFacing.getFacingFromVector((float) turned.x, (float) turned.y,
            (float) turned.z);
        this.notifyUpdate();
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        NBTTagList laid = new NBTTagList();
        this.items.forEach(stack -> laid.appendTag(stack.writeToNBT(new NBTTagCompound())));
        tag.setTag("Items", laid);
        tag.setTag("Order", this.order.write());
        tag.setString("Address", this.address);
        tag.setLong("Ticker", this.tickerOffset.toLong());
        tag.setByte("Facing", (byte) this.facing.getHorizontalIndex());
        if (this.owner != null) {
            tag.setUniqueId("Owner", this.owner);
        }
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.items.clear();
        NBTTagList laid = tag.getTagList("Items", 10);
        for (int index = 0; index < laid.tagCount(); index++) {
            this.items.add(new ItemStack(laid.getCompoundTagAt(index)));
        }
        this.order = tag.hasKey("Order")
            ? PackageOrderWithCrafts.read(tag.getCompoundTag("Order"))
            : PackageOrderWithCrafts.empty();
        this.address = tag.getString("Address");
        this.tickerOffset = BlockPos.fromLong(tag.getLong("Ticker"));
        this.facing = EnumFacing.byHorizontalIndex(tag.getByte("Facing"));
        this.owner = tag.hasUniqueId("Owner") ? tag.getUniqueId("Owner") : null;
    }
}
