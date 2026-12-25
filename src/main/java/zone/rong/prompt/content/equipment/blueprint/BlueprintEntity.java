/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.blueprint;

import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.block.BlockRedstoneDiode;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityHanging;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.registry.IEntityAdditionalSpawnData;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.logistics.filter.FilterItemStack;

/**
 * A recipe pinned to a wall, a floor or a ceiling. It holds nine ghost items, and crafts them from
 * the player's own inventory when clicked.
 */
public class BlueprintEntity extends EntityHanging implements IEntityAdditionalSpawnData {

    public static final int SLOTS = 9;

    private static final List<DataParameter<ItemStack>> GHOSTS = Stream
        .generate(() -> EntityDataManager.createKey(BlueprintEntity.class,
            DataSerializers.ITEM_STACK))
        .limit(SLOTS).toList();

    /** How far the middle of the sheet lies behind the middle of its block. */
    private static final double DEPTH = 0.46875D;

    /** The way the sheet is turned on a floor or a ceiling. */
    private EnumFacing verticalOrientation = EnumFacing.DOWN;

    public BlueprintEntity(World world) {
        super(world);
    }

    public BlueprintEntity(World world, BlockPos pos, EnumFacing facing,
                           EnumFacing verticalOrientation) {
        super(world, pos);
        this.verticalOrientation = verticalOrientation;
        this.updateFacingWithBoundingBox(facing);
    }

    /** {@link EntityHanging} only knows walls, so a floor and a ceiling are worked out here. */
    @Override
    protected void updateFacingWithBoundingBox(EnumFacing facing) {
        if (facing.getAxis().isHorizontal()) {
            super.updateFacingWithBoundingBox(facing);
            return;
        }
        this.facingDirection = facing;
        this.rotationPitch = -90 * facing.getYOffset();
        this.rotationYaw = 180.0F + this.verticalOrientation.getHorizontalAngle();
        this.prevRotationPitch = this.rotationPitch;
        this.prevRotationYaw = this.rotationYaw;
        this.updateBoundingBox();
    }

    @Override
    protected void updateBoundingBox() {
        if (this.facingDirection == null || this.facingDirection.getAxis().isHorizontal()) {
            super.updateBoundingBox();
            return;
        }
        this.posX = this.hangingPosition.getX() + 0.5D;
        this.posY = this.hangingPosition.getY() + 0.5D - this.facingDirection.getYOffset() * DEPTH;
        this.posZ = this.hangingPosition.getZ() + 0.5D;
        this.setEntityBoundingBox(new AxisAlignedBB(this.posX, this.posY, this.posZ,
            this.posX, this.posY, this.posZ).grow(0.5D, 0.5D - DEPTH, 0.5D));
    }

    @Override
    public boolean onValidSurface() {
        if (this.facingDirection.getAxis().isHorizontal()) {
            return super.onValidSurface();
        }
        BlockPos support = this.hangingPosition.offset(this.facingDirection.getOpposite());
        IBlockState state = this.world.getBlockState(support);
        return (state.isSideSolid(this.world, support, this.facingDirection)
            || state.getMaterial().isSolid() || BlockRedstoneDiode.isDiode(state))
            && this.world.getCollisionBoxes(this, this.getEntityBoundingBox()).isEmpty()
            && this.world.getEntitiesInAABBexcluding(this, this.getEntityBoundingBox(),
                EntityHanging.class::isInstance).isEmpty();
    }

    @Override
    protected void entityInit() {
        GHOSTS.forEach(ghost -> this.dataManager.register(ghost, ItemStack.EMPTY));
    }

    public ItemStack getGhost(int slot) {
        return this.dataManager.get(GHOSTS.get(slot));
    }

    public void setGhost(int slot, ItemStack stack) {
        this.dataManager.set(GHOSTS.get(slot), stack);
    }

    @Override
    public int getWidthPixels() {
        return 16;
    }

    @Override
    public int getHeightPixels() {
        return 16;
    }

    @Override
    public void onBroken(net.minecraft.entity.Entity breaker) {
        if (this.world.getGameRules().getBoolean("doEntityDrops")) {
            this.entityDropItem(new ItemStack(AllItems.CRAFTING_BLUEPRINT.get()), 0.0F);
        }
    }

    @Override
    public void playPlaceSound() {
        this.playSound(net.minecraft.init.SoundEvents.ENTITY_PAINTING_PLACE, 1.0F, 1.0F);
    }

    @Override
    public boolean processInitialInteract(EntityPlayer player, EnumHand hand) {
        if (this.world.isRemote) {
            return true;
        }
        if (player.isSneaking()) {
            this.write(player.getHeldItem(hand));
            return true;
        }
        this.craft(player);
        return true;
    }

    /** Sneaking with an item in hand fills the next free slot of the recipe. */
    private void write(ItemStack held) {
        for (int slot = 0; slot < SLOTS; slot++) {
            if (this.getGhost(slot).isEmpty() && !held.isEmpty()) {
                ItemStack ghost = held.copy();
                ghost.setCount(1);
                this.setGhost(slot, ghost);
                return;
            }
        }
        for (int slot = 0; slot < SLOTS; slot++) {
            this.setGhost(slot, ItemStack.EMPTY);
        }
    }

    /** Crafts the recipe once, out of what the player is carrying, or takes nothing at all. */
    private void craft(EntityPlayer player) {
        InventoryCrafting grid = new InventoryCrafting(
            new net.minecraft.inventory.Container() {
                @Override
                public boolean canInteractWith(EntityPlayer target) {
                    return true;
                }
            }, 3, 3);
        int[] taken = new int[player.inventory.getSizeInventory()];
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack needed = this.getGhost(slot);
            if (needed.isEmpty()) {
                continue;
            }
            int source = findIngredient(player, needed, taken);
            if (source == -1) {
                return;
            }
            taken[source]++;
            grid.setInventorySlotContents(slot, ItemHandlerHelper.copyStackWithSize(
                player.inventory.getStackInSlot(source), 1));
        }

        ForgeHooks.setCraftingPlayer(player);
        ItemStack result = CraftingManager.findMatchingResult(grid, this.world);
        NonNullList<ItemStack> remaining = CraftingManager.getRemainingItems(grid, this.world);
        ForgeHooks.setCraftingPlayer(null);
        if (result.isEmpty()) {
            return;
        }

        for (int slot = 0; slot < taken.length; slot++) {
            player.inventory.decrStackSize(slot, taken[slot]);
        }
        result.onCrafting(this.world, player, result.getCount());
        FMLCommonHandler.instance().firePlayerCraftingEvent(player, result, grid);
        ItemHandlerHelper.giveItemToPlayer(player, result);
        for (ItemStack left : remaining) {
            if (!left.isEmpty()) {
                ItemHandlerHelper.giveItemToPlayer(player, left);
            }
        }
    }

    private static int findIngredient(EntityPlayer player, ItemStack needed, int[] taken) {
        for (int slot = 0; slot < taken.length; slot++) {
            ItemStack stack = player.inventory.getStackInSlot(slot);
            if (stack.getCount() > taken[slot] && FilterItemStack.of(needed).test(stack)) {
                return slot;
            }
        }
        return -1;
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeByte(this.facingDirection.getIndex());
        buffer.writeByte(this.verticalOrientation.getIndex());
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        EnumFacing facing = EnumFacing.byIndex(buffer.readByte());
        this.verticalOrientation = EnumFacing.byIndex(buffer.readByte());
        this.updateFacingWithBoundingBox(facing);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        NBTTagList list = new NBTTagList();
        for (int slot = 0; slot < SLOTS; slot++) {
            list.appendTag(this.getGhost(slot).writeToNBT(new NBTTagCompound()));
        }
        tag.setTag("Ghosts", list);
        super.writeEntityToNBT(tag);

        // The superclass saves a horizontal index, which has no value for up or down.
        if (this.facingDirection.getAxis().isVertical()) {
            tag.setByte("VerticalFacing", (byte) this.facingDirection.getIndex());
            tag.setByte("Orientation", (byte) this.verticalOrientation.getIndex());
        }
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        NBTTagList list = tag.getTagList("Ghosts", 10);
        for (int slot = 0; slot < Math.min(SLOTS, list.tagCount()); slot++) {
            this.setGhost(slot, new ItemStack(list.getCompoundTagAt(slot)));
        }
        super.readEntityFromNBT(tag);
        if (tag.hasKey("VerticalFacing")) {
            this.verticalOrientation = EnumFacing.byIndex(tag.getByte("Orientation"));
            this.updateFacingWithBoundingBox(EnumFacing.byIndex(tag.getByte("VerticalFacing")));
        }
    }
}
