/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.box;

import javax.annotation.Nullable;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemMonsterPlacer;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.content.logistics.stockTicker.PackageOrderWithCrafts;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.logistics.box.PackageStyles.PackageStyle;
import zone.rong.prompt.foundation.utility.Glob;

/**
 * A sealed box of up to nine stacks, with an address it is routed by.
 *
 * <p>Create keeps the contents and the address in data components. 1.12.2 has none, so they go in
 * the stack's NBT under {@code Package}.
 */
public class PackageItem extends Item {

    public static final int SLOTS = 9;

    private static final String CONTENTS = "PackageContents";

    private static final String ADDRESS = "PackageAddress";

    private static final String ORDER = "PackageOrder";

    /** Ticks of holding use that throw at full strength. */
    private static final int FULL_DRAW = 20;

    private final PackageStyle style;

    private final boolean rare;

    public PackageItem(PackageStyle style) {
        this(style, false);
    }

    /** A rare box stays out of the pool a random package is drawn from. */
    public PackageItem(PackageStyle style, boolean rare) {
        this.style = style;
        this.rare = rare;
        this.setMaxStackSize(1);
        (rare ? PackageStyles.RARE_BOXES : PackageStyles.ALL_BOXES).add(this);
    }

    public PackageStyle getStyle() {
        return this.style;
    }

    /** Every size shares one name, as in Create. */
    @Override
    public String getTranslationKey(ItemStack stack) {
        return "item." + Prompt.ID + (this.rare ? ".rare_package" : ".package");
    }

    public static boolean isPackage(ItemStack stack) {
        return stack.getItem() instanceof PackageItem;
    }

    @Override
    public boolean hasCustomEntity(ItemStack stack) {
        return true;
    }

    @Override
    public Entity createEntity(World world, Entity location, ItemStack itemstack) {
        return PackageEntity.fromDroppedItem(world, location, itemstack);
    }

    public static ItemStack containing(List<ItemStack> stacks) {
        ItemStackHandler inventory = new ItemStackHandler(SLOTS);
        for (ItemStack stack : stacks) {
            ItemHandlerHelper.insertItemStacked(inventory, stack, false);
        }
        return containing(inventory);
    }

    public static ItemStack containing(ItemStackHandler stacks) {
        ItemStack box = PackageStyles.getRandomBox();
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag(CONTENTS, stacks.serializeNBT());
        box.setTagCompound(tag);
        return box;
    }

    public static ItemStackHandler getContents(ItemStack box) {
        ItemStackHandler inventory = new ItemStackHandler(SLOTS);
        NBTTagCompound tag = box.getTagCompound();
        if (tag != null && tag.hasKey(CONTENTS)) {
            inventory.deserializeNBT(tag.getCompoundTag(CONTENTS));
        }
        return inventory;
    }

    public static List<ItemStack> getContentsAsList(ItemStack box) {
        ItemStackHandler contents = getContents(box);
        List<ItemStack> stacks = new ArrayList<>();
        for (int slot = 0; slot < contents.getSlots(); slot++) {
            ItemStack stack = contents.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                stacks.add(stack);
            }
        }
        return stacks;
    }

    public static boolean isEmpty(ItemStack box) {
        return getContentsAsList(box).isEmpty();
    }

    public static void addAddress(ItemStack box, String address) {
        NBTTagCompound tag = box.getTagCompound();
        if (tag == null) {
            box.setTagCompound(tag = new NBTTagCompound());
        }
        tag.setString(ADDRESS, address);
    }

    public static void clearAddress(ItemStack box) {
        NBTTagCompound tag = box.getTagCompound();
        if (tag != null) {
            tag.removeTag(ADDRESS);
        }
    }

    public static String getAddress(ItemStack box) {
        NBTTagCompound tag = box.getTagCompound();
        return tag == null ? "" : tag.getString(ADDRESS);
    }

    /**
     * Whether a box addressed one way should be taken by a port filtering on the other. Either
     * side may be a {@link Glob}.
     */
    public static boolean matchAddress(ItemStack box, String address) {
        return matchAddress(getAddress(box), address);
    }

    public static boolean matchAddress(String boxAddress, String address) {
        if (address.isBlank()) {
            return boxAddress.isBlank();
        }
        if (address.equals("*") || boxAddress.equals("*") || address.equals(boxAddress)) {
            return true;
        }
        return address.matches(Glob.toRegexPattern(boxAddress, ""))
            || boxAddress.matches(Glob.toRegexPattern(address, ""));
    }

    /**
     * Places a box within its order.
     *
     * @param linkIndex     which of the links that filled the order made the box
     * @param fragmentIndex which of that link's boxes it is
     * @param isFinal       whether that link made no box after it
     */
    public static void setOrder(ItemStack box, int orderId, int linkIndex, boolean isFinalLink,
                                int fragmentIndex, boolean isFinal,
                                @Nullable PackageOrderWithCrafts context) {
        NBTTagCompound order = new NBTTagCompound();
        order.setInteger("Id", orderId);
        order.setInteger("Link", linkIndex);
        order.setBoolean("FinalLink", isFinalLink);
        order.setInteger("Fragment", fragmentIndex);
        order.setBoolean("Final", isFinal);
        if (context != null) {
            order.setTag("Context", context.write());
        }
        box.setTagInfo(ORDER, order);
    }

    private static @Nullable NBTTagCompound getOrder(ItemStack box) {
        NBTTagCompound tag = box.getTagCompound();
        return tag != null && tag.hasKey(ORDER) ? tag.getCompoundTag(ORDER) : null;
    }

    /** @return -1 for a box that belongs to no order */
    public static int getOrderId(ItemStack box) {
        NBTTagCompound order = getOrder(box);
        return order == null ? -1 : order.getInteger("Id");
    }

    public static int getLinkIndex(ItemStack box) {
        NBTTagCompound order = getOrder(box);
        return order == null ? -1 : order.getInteger("Link");
    }

    public static int getFragmentIndex(ItemStack box) {
        NBTTagCompound order = getOrder(box);
        return order == null ? -1 : order.getInteger("Fragment");
    }

    public static boolean isFinalLink(ItemStack box) {
        NBTTagCompound order = getOrder(box);
        return order != null && order.getBoolean("FinalLink");
    }

    public static boolean isFinal(ItemStack box) {
        NBTTagCompound order = getOrder(box);
        return order != null && order.getBoolean("Final");
    }

    public static @Nullable PackageOrderWithCrafts getOrderContext(ItemStack box) {
        NBTTagCompound order = getOrder(box);
        return order != null && order.hasKey("Context")
            ? PackageOrderWithCrafts.read(order.getCompoundTag("Context")) : null;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack box, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        String address = getAddress(box);
        if (!address.isEmpty()) {
            tooltip.add(TextFormatting.GOLD + "\u2192 " + address);
        }
        List<ItemStack> contents = getContentsAsList(box);
        for (ItemStack stack : contents.subList(0, Math.min(3, contents.size()))) {
            tooltip.add(TextFormatting.GRAY + stack.getDisplayName() + " x" + stack.getCount());
        }
        if (contents.size() > 3) {
            tooltip.add(TextFormatting.ITALIC
                + I18n.format("container.shulkerBox.more", contents.size() - 3));
        }
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.BOW;
    }

    /** Sneaking opens the box, anything else sets it down where the click landed. */
    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing side, float hitX, float hitY, float hitZ) {
        if (player.isSneaking()) {
            this.open(world, player, hand);
            return EnumActionResult.SUCCESS;
        }
        float height = this.style.height() / 16.0F;
        float radius = this.style.width() / 32.0F;
        Vec3d point = new Vec3d(pos).add(hitX, hitY, hitZ);
        if (side == EnumFacing.DOWN) {
            point = point.subtract(0, height + 0.25F, 0);
        } else if (side.getAxis().isHorizontal()) {
            point = point.add(new Vec3d(side.getDirectionVec()).scale(radius));
        }
        AxisAlignedBB space = new AxisAlignedBB(point.x - radius, point.y, point.z - radius,
            point.x + radius, point.y + height, point.z + radius);
        if (!world.getEntitiesWithinAABB(PackageEntity.class, space).isEmpty()) {
            return EnumActionResult.PASS;
        }
        if (!world.isRemote) {
            ItemStack held = player.getHeldItem(hand);
            world.spawnEntity(PackageEntity.fromItemStack(world, point, held.copy()));
            held.shrink(1);
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player,
                                                    EnumHand hand) {
        if (player.isSneaking()) {
            this.open(world, player, hand);
        } else {
            player.setActiveHand(hand);
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, player.getHeldItem(hand));
    }

    private void open(World world, EntityPlayer player, EnumHand hand) {
        ItemStack held = player.getHeldItem(hand);
        List<ItemStack> contents = getContentsAsList(held);
        ItemStack box = held.copy();
        held.shrink(1);
        if (world.isRemote) {
            Vec3d origin = player.getPositionVector().add(0, 0.5, 0)
                .add(player.getLookVec().scale(0.5));
            for (int particle = 0; particle < 10; particle++) {
                Vec3d motion = new Vec3d(world.rand.nextFloat() - 0.5F, world.rand.nextFloat() - 0.5F,
                    world.rand.nextFloat() - 0.5F).scale(0.25);
                Vec3d at = origin.add(motion.scale(4));
                world.spawnParticle(EnumParticleTypes.ITEM_CRACK, at.x, at.y, at.z, motion.x,
                    motion.y, motion.z, Item.getIdFromItem(box.getItem()));
            }
            return;
        }
        for (ItemStack stack : contents) {
            if (stack.getItem() instanceof ItemMonsterPlacer) {
                Vec3d look = player.getLookVec();
                Vec3d spot = player.getPositionVector()
                    .add(new Vec3d(look.x, 0, look.z).normalize());
                if (ItemMonsterPlacer.spawnCreature(world, ItemMonsterPlacer.getNamedIdFrom(stack),
                    spot.x, spot.y, spot.z) != null) {
                    stack.shrink(1);
                }
            }
            ItemHandlerHelper.giveItemToPlayer(player, stack);
        }
        AllSoundEvents.PACKAGE_POP.playOnServer(world, player.getPosition());
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World world, EntityLivingBase entity,
                                     int ticksLeft) {
        if (!(entity instanceof EntityPlayer player)) {
            return;
        }
        float draw = (this.getMaxItemUseDuration(stack) - ticksLeft) / (float) FULL_DRAW;
        float strength = Math.min((draw * draw + draw * 2) / 3, 1);
        if (strength < 0.1F || world.isRemote) {
            return;
        }
        world.playSound(null, player.posX, player.posY, player.posZ,
            SoundEvents.ENTITY_SNOWBALL_THROW, SoundCategory.NEUTRAL, 0.5F, 0.5F);
        ItemStack thrown = stack.copy();
        if (!player.capabilities.isCreativeMode) {
            stack.shrink(1);
        }
        Vec3d motion = player.getLookVec().scale(strength * 2);
        Vec3d from = player.getPositionVector().add(0, player.height / 2, 0).add(motion);
        PackageEntity box = PackageEntity.fromItemStack(world, from, thrown);
        box.motionX = motion.x;
        box.motionY = motion.y;
        box.motionZ = motion.z;
        box.tossedBy = player;
        world.spawnEntity(box);
    }

    public static float getWidth(ItemStack box) {
        return box.getItem() instanceof PackageItem item
            ? item.style.width() / 16.0F : 1.0F;
    }

    public static float getHeight(ItemStack box) {
        return box.getItem() instanceof PackageItem item
            ? item.style.height() / 16.0F : 1.0F;
    }

    public static float getRiggingOffset(ItemStack box) {
        return box.getItem() instanceof PackageItem item ? item.style.riggingOffset() : 16.0F;
    }
}
