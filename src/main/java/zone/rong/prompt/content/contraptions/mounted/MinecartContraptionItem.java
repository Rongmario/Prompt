/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.mounted;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

import javax.annotation.Nullable;

import io.netty.buffer.ByteBufInputStream;
import io.netty.buffer.Unpooled;

import net.minecraft.block.BlockRailBase;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTSizeTracker;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.backport.item.BaseItem;
import zone.rong.prompt.backport.item.ItemProperties;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.contraptions.OrientedContraptionEntity;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/**
 * A cart contraption carried as an item. The whole structure travels in the stack's NBT, so putting
 * the item back on a rail rebuilds it on a fresh cart.
 *
 * <p>Create's wrench is what picks a cart contraption up. Prompt's wrench does not answer
 * carts, so sneaking with an empty hand does it instead. See {@code docs/divergences.md}.
 */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public class MinecartContraptionItem extends BaseItem {

    private static final String CONTRAPTION_KEY = "Contraption";

    /** The most tag data a client reads back off a stack, less some room for the packet's rest. */
    private static final int PICKUP_LIMIT = 2_097_152 - 20_000;

    private final EntityMinecart.Type minecartType;

    public MinecartContraptionItem(EntityMinecart.Type minecartType, ItemProperties properties) {
        super(properties.stacksTo(1));
        this.minecartType = minecartType;
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        IBlockState state = world.getBlockState(pos);
        if (!BlockRailBase.isRailBlock(state)) {
            return EnumActionResult.FAIL;
        }

        ItemStack stack = player.getHeldItem(hand);
        if (!world.isRemote) {
            BlockRailBase.EnumRailDirection shape =
                ((BlockRailBase) state.getBlock()).getRailDirection(world, pos, state, null);
            double rise = shape.isAscending() ? 0.5D : 0.0D;

            EntityMinecart cart = EntityMinecart.create(world, pos.getX() + 0.5D,
                pos.getY() + 0.0625D + rise, pos.getZ() + 0.5D, this.minecartType);
            if (stack.hasDisplayName()) {
                cart.setCustomNameTag(stack.getDisplayName());
            }
            world.spawnEntity(cart);
            addContraptionToMinecart(world, stack, cart, player.getHorizontalFacing());
        }

        stack.shrink(1);
        return EnumActionResult.SUCCESS;
    }

    public static void addContraptionToMinecart(World world, ItemStack stack, EntityMinecart cart,
                                                @Nullable EnumFacing newFacing) {
        NBTTagCompound tag = stack.getSubCompound(CONTRAPTION_KEY);
        if (tag == null) {
            return;
        }

        Contraption contraption = Contraption.fromNBT(world, tag, false);
        if (contraption == null) {
            return;
        }

        EnumFacing orientation = EnumFacing.byIndex(tag.getInteger("InitialOrientation"));
        OrientedContraptionEntity entity = newFacing == null
            ? OrientedContraptionEntity.create(world, contraption, orientation)
            : OrientedContraptionEntity.createAtYaw(world, contraption, orientation,
                newFacing.getHorizontalAngle());

        entity.startRiding(cart);
        entity.setPosition(cart.posX, cart.posY, cart.posZ);
        world.spawnEntity(entity);
    }

    /** Sneaking with an empty hand takes the whole structure back as an item. */
    @SubscribeEvent
    public static void onPickUpCartContraption(PlayerInteractEvent.EntityInteract event) {
        EntityPlayer player = event.getEntityPlayer();
        Entity target = event.getTarget();
        if (player == null || target == null || !player.isSneaking()
            || !player.getHeldItem(event.getHand()).isEmpty()
            || !KineticsConfig.SURVIVAL_CONTRAPTION_PICKUP && !player.capabilities.isCreativeMode) {
            return;
        }

        if (target instanceof AbstractContraptionEntity) {
            target = target.getRidingEntity();
        }
        if (!(target instanceof EntityMinecart cart) || !cart.isEntityAlive()) {
            return;
        }

        List<Entity> passengers = cart.getPassengers();
        if (passengers.isEmpty()
            || !(passengers.get(0) instanceof OrientedContraptionEntity contraptionEntity)) {
            return;
        }
        ItemStack stack = create(cart.getType(), contraptionEntity);
        if (stack.isEmpty()) {
            return;
        }

        event.setCanceled(true);
        if (event.getWorld().isRemote) {
            return;
        }

        if (cart.hasCustomName()) {
            stack.setStackDisplayName(cart.getCustomNameTag());
        }
        if (isTooLargeForPickup(stack)) {
            player.sendStatusMessage(
                new TextComponentTranslation("prompt.contraption.minecart_contraption_too_big")
                    .setStyle(new Style().setColor(TextFormatting.RED)), true);
            return;
        }

        Contraption contraption = contraptionEntity.getContraption();
        if (contraption != null) {
            contraption.stop(event.getWorld());
        }

        if (!player.inventory.addItemStackToInventory(stack)) {
            player.dropItem(stack, false);
        }
        contraptionEntity.setDead();
        cart.setDead();
    }

    /** Counts the stack the way a client does when it reads the tag, which is not its byte size. */
    private static boolean isTooLargeForPickup(ItemStack stack) {
        long[] bits = { 0 };
        PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
        buffer.writeCompoundTag(stack.writeToNBT(new NBTTagCompound()));
        try {
            CompressedStreamTools.read(new ByteBufInputStream(buffer), new NBTSizeTracker(0) {
                @Override
                public void read(long read) {
                    bits[0] += read;
                }
            });
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return bits[0] / 8 > PICKUP_LIMIT;
    }

    /** Empty for a cart type that has no contraption item, which is every type but these three. */
    public static ItemStack create(EntityMinecart.Type type,
                                   OrientedContraptionEntity entity) {
        ItemStack stack = switch (type) {
            case RIDEABLE -> new ItemStack(AllItems.MINECART_CONTRAPTION.get());
            case FURNACE -> new ItemStack(AllItems.FURNACE_MINECART_CONTRAPTION.get());
            case CHEST -> new ItemStack(AllItems.CHEST_MINECART_CONTRAPTION.get());
            default -> ItemStack.EMPTY;
        };
        Contraption contraption = entity.getContraption();
        if (stack.isEmpty() || contraption == null) {
            return ItemStack.EMPTY;
        }

        NBTTagCompound tag = contraption.writeNBT(new NBTTagCompound(), false);
        tag.removeTag("UUID");
        tag.removeTag("Pos");
        tag.removeTag("Motion");
        tag.setInteger("InitialOrientation", entity.getInitialOrientation().getIndex());

        stack.setTagInfo(CONTRAPTION_KEY, tag);
        return stack;
    }
}
