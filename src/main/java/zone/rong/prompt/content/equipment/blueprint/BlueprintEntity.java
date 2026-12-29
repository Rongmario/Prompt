/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.blueprint;

import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import net.minecraft.block.BlockRedstoneDiode;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityHanging;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.registry.IEntityAdditionalSpawnData;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.kinetics.deployer.DeployerFakePlayer;
import zone.rong.prompt.content.logistics.filter.FilterItemStack;
import zone.rong.prompt.infrastructure.gui.PromptGuiHandler;

/**
 * Recipes pinned to a wall, a floor or a ceiling, on a sheet one, two or three blocks across. Each
 * block of the sheet is a section with its own recipe, crafted from the player's inventory when
 * clicked.
 */
public class BlueprintEntity extends EntityHanging implements IEntityAdditionalSpawnData {

    /** A section's slots. The nine before these two are the crafting grid. */
    public static final int DISPLAY = 9;

    public static final int SECONDARY = 10;

    public static final int SLOTS = 11;

    private static final String INFERRED = "Inferred";

    private static final DataParameter<NBTTagCompound> SECTIONS = EntityDataManager.createKey(
        BlueprintEntity.class, DataSerializers.COMPOUND_TAG);

    /** How far the middle of the sheet lies behind the middle of its block. */
    private static final double DEPTH = 0.46875D;

    /** The sections read so far, kept until the synced data changes. */
    private final ItemStackHandler[] read = new ItemStackHandler[9];

    private int size = 1;

    /** The way the sheet is turned on a floor or a ceiling. */
    private EnumFacing verticalOrientation = EnumFacing.DOWN;

    public BlueprintEntity(World world) {
        super(world);
    }

    /** Takes the largest size that the surface has room for. */
    public BlueprintEntity(World world, BlockPos pos, EnumFacing facing,
                           EnumFacing verticalOrientation) {
        super(world, pos);
        this.verticalOrientation = verticalOrientation;
        for (this.size = 3; this.size > 1; this.size--) {
            this.updateFacingWithBoundingBox(facing);
            if (this.onValidSurface()) {
                return;
            }
        }
        this.updateFacingWithBoundingBox(facing);
    }

    public int size() {
        return this.size;
    }

    private EnumFacing right() {
        return this.facingDirection.getAxis().isHorizontal() ? this.facingDirection.rotateYCCW()
            : this.verticalOrientation.rotateY();
    }

    private EnumFacing up() {
        if (this.facingDirection.getAxis().isHorizontal()) {
            return EnumFacing.UP;
        }
        return this.facingDirection == EnumFacing.UP ? this.verticalOrientation
            : this.verticalOrientation.getOpposite();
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
        // An even sheet is centred half a block along from the block that was clicked.
        double shift = this.size == 2 ? 0.5D : 0;
        this.posX = this.hangingPosition.getX() + 0.5D
            + shift * (this.right().getXOffset() + this.up().getXOffset());
        this.posY = this.hangingPosition.getY() + 0.5D - this.facingDirection.getYOffset() * DEPTH;
        this.posZ = this.hangingPosition.getZ() + 0.5D
            + shift * (this.right().getZOffset() + this.up().getZOffset());
        this.setEntityBoundingBox(new AxisAlignedBB(this.posX, this.posY, this.posZ,
            this.posX, this.posY, this.posZ)
            .grow(this.size / 2.0, 0.5D - DEPTH, this.size / 2.0));
    }

    @Override
    public boolean onValidSurface() {
        if (this.facingDirection.getAxis().isHorizontal()) {
            return super.onValidSurface();
        }
        BlockPos support = this.hangingPosition.offset(this.facingDirection.getOpposite());
        int first = (this.size - 1) / -2;
        for (int column = 0; column < this.size; column++) {
            for (int row = 0; row < this.size; row++) {
                BlockPos pos = support.offset(this.right(), column + first)
                    .offset(this.up(), row + first);
                IBlockState state = this.world.getBlockState(pos);
                if (!state.isSideSolid(this.world, pos, this.facingDirection)
                    && !state.getMaterial().isSolid() && !BlockRedstoneDiode.isDiode(state)) {
                    return false;
                }
            }
        }
        return this.world.getCollisionBoxes(this, this.getEntityBoundingBox()).isEmpty()
            && this.world.getEntitiesInAABBexcluding(this, this.getEntityBoundingBox(),
                EntityHanging.class::isInstance).isEmpty();
    }

    @Override
    protected void entityInit() {
        this.dataManager.register(SECTIONS, new NBTTagCompound());
    }

    @Override
    public void notifyDataManagerChange(DataParameter<?> key) {
        super.notifyDataManagerChange(key);
        if (SECTIONS.equals(key)) {
            Arrays.fill(this.read, null);
        }
    }

    /** A copy of a section's slots. */
    public ItemStackHandler getSection(int section) {
        ItemStackHandler items = new ItemStackHandler(SLOTS);
        NBTTagCompound all = this.dataManager.get(SECTIONS);
        String key = Integer.toString(section);
        if (all.hasKey(key)) {
            items.deserializeNBT(all.getCompoundTag(key));
        }
        return items;
    }

    public ItemStack getStack(int section, int slot) {
        if (this.read[section] == null) {
            this.read[section] = this.getSection(section);
        }
        return this.read[section].getStackInSlot(slot);
    }

    /** Whether the display item is the one the recipe makes rather than one the player chose. */
    public boolean isInferred(int section) {
        return this.dataManager.get(SECTIONS).getCompoundTag(Integer.toString(section))
            .getBoolean(INFERRED);
    }

    public void setSection(int section, ItemStackHandler items, boolean inferred) {
        NBTTagCompound all = this.dataManager.get(SECTIONS).copy();
        NBTTagCompound tag = items.serializeNBT();
        tag.setBoolean(INFERRED, inferred);
        all.setTag(Integer.toString(section), tag);
        this.dataManager.set(SECTIONS, all);
    }

    /** The section at a point given from the middle of the sheet, counted from the bottom left. */
    public int sectionAt(Vec3d hit) {
        return this.cell(hit, this.right()) + this.cell(hit, this.up()) * this.size;
    }

    private int cell(Vec3d hit, EnumFacing axis) {
        double along = hit.x * axis.getXOffset() + hit.y * axis.getYOffset()
            + hit.z * axis.getZOffset();
        return MathHelper.clamp(MathHelper.floor(along + this.size / 2.0), 0, this.size - 1);
    }

    @Override
    public int getWidthPixels() {
        return 16 * this.size;
    }

    @Override
    public int getHeightPixels() {
        return 16 * this.size;
    }

    @Override
    public void onBroken(Entity breaker) {
        if (this.world.getGameRules().getBoolean("doEntityDrops")) {
            this.entityDropItem(new ItemStack(AllItems.CRAFTING_BLUEPRINT.get()), 0.0F);
        }
    }

    @Override
    public void playPlaceSound() {
        this.playSound(net.minecraft.init.SoundEvents.ENTITY_PAINTING_PLACE, 1.0F, 1.0F);
    }

    /** Punching a section that has a recipe clears it, and leaves the sheet up. */
    @Override
    public boolean hitByEntity(Entity attacker) {
        if (attacker instanceof EntityPlayer player) {
            Vec3d eyes = player.getPositionEyes(1.0F);
            RayTraceResult hit = this.getEntityBoundingBox().grow(0.01D)
                .calculateIntercept(eyes, eyes.add(player.getLookVec().scale(6)));
            if (hit != null) {
                int section = this.sectionAt(hit.hitVec.subtract(this.posX, this.posY, this.posZ));
                if (!this.getStack(section, DISPLAY).isEmpty()) {
                    if (!this.world.isRemote) {
                        this.setSection(section, new ItemStackHandler(SLOTS), false);
                    }
                    return true;
                }
            }
        }
        return super.hitByEntity(attacker);
    }

    @Override
    public EnumActionResult applyPlayerInteraction(EntityPlayer player, Vec3d hit,
                                                   EnumHand hand) {
        if (player instanceof DeployerFakePlayer) {
            return EnumActionResult.PASS;
        }
        if (this.world.isRemote) {
            return EnumActionResult.SUCCESS;
        }
        int section = this.sectionAt(hit);
        boolean wrench = player.getHeldItem(hand).getItem() == AllItems.WRENCH.get();
        if (!wrench && !this.getStack(section, DISPLAY).isEmpty()) {
            this.craft(player, section);
        } else {
            player.openGui(Prompt.INSTANCE, PromptGuiHandler.BLUEPRINT, this.world,
                this.getEntityId(), section, 0);
        }
        return EnumActionResult.SUCCESS;
    }

    /** Crafts once, or up to a stack of the result while sneaking. */
    private void craft(EntityPlayer player, int section) {
        int made = 0;
        do {
            int crafted = this.craftOnce(player, section, 64 - made);
            if (crafted == 0) {
                return;
            }
            made += crafted;
        } while (player.isSneaking());
    }

    /**
     * Crafts a section's recipe out of what the player is carrying, or takes nothing at all.
     *
     * @return how many items came out
     */
    private int craftOnce(EntityPlayer player, int section, int room) {
        InventoryCrafting grid = new InventoryCrafting(new Container() {
            @Override
            public boolean canInteractWith(EntityPlayer target) {
                return true;
            }
        }, 3, 3);
        int[] taken = new int[player.inventory.getSizeInventory()];
        for (int slot = 0; slot < DISPLAY; slot++) {
            ItemStack needed = this.getStack(section, slot);
            if (needed.isEmpty()) {
                continue;
            }
            int source = findIngredient(player, needed, taken);
            if (source == -1) {
                return 0;
            }
            taken[source]++;
            grid.setInventorySlotContents(slot, ItemHandlerHelper.copyStackWithSize(
                player.inventory.getStackInSlot(source), 1));
        }

        ForgeHooks.setCraftingPlayer(player);
        ItemStack result = CraftingManager.findMatchingResult(grid, this.world);
        NonNullList<ItemStack> remaining = CraftingManager.getRemainingItems(grid, this.world);
        ForgeHooks.setCraftingPlayer(null);
        int count = result.getCount();
        if (result.isEmpty() || count > room) {
            return 0;
        }

        for (int slot = 0; slot < taken.length; slot++) {
            player.inventory.decrStackSize(slot, taken[slot]);
        }
        result.onCrafting(this.world, player, count);
        FMLCommonHandler.instance().firePlayerCraftingEvent(player, result, grid);
        ItemHandlerHelper.giveItemToPlayer(player, result);
        for (ItemStack left : remaining) {
            if (!left.isEmpty()) {
                ItemHandlerHelper.giveItemToPlayer(player, left);
            }
        }
        return count;
    }

    /** @return an inventory slot with one more of {@code needed} than is {@code taken} from it, or -1 */
    public static int findIngredient(EntityPlayer player, ItemStack needed, int[] taken) {
        for (int slot = 0; slot < taken.length; slot++) {
            ItemStack stack = player.inventory.getStackInSlot(slot);
            if (stack.getCount() > taken[slot] && FilterItemStack.of(needed).test(stack)) {
                return slot;
            }
        }
        return -1;
    }

    /** The sheet never moves, and a correction by its middle would shift the block it hangs in. */
    @SideOnly(Side.CLIENT)
    @Override
    public void setPositionAndRotationDirect(double x, double y, double z, float yaw, float pitch,
                                             int increments, boolean teleport) {}

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeByte(this.facingDirection.getIndex());
        buffer.writeByte(this.verticalOrientation.getIndex());
        buffer.writeByte(this.size);
        buffer.writeLong(this.hangingPosition.toLong());
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        EnumFacing facing = EnumFacing.byIndex(buffer.readByte());
        this.verticalOrientation = EnumFacing.byIndex(buffer.readByte());
        this.size = buffer.readByte();
        this.hangingPosition = BlockPos.fromLong(buffer.readLong());
        this.updateFacingWithBoundingBox(facing);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        tag.setTag("Sections", this.dataManager.get(SECTIONS).copy());
        tag.setByte("Size", (byte) this.size);
        super.writeEntityToNBT(tag);
        // The superclass saves a horizontal index, which has no value for up or down.
        if (this.facingDirection.getAxis().isVertical()) {
            tag.setByte("VerticalFacing", (byte) this.facingDirection.getIndex());
            tag.setByte("Orientation", (byte) this.verticalOrientation.getIndex());
        }
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        this.dataManager.set(SECTIONS, tag.getCompoundTag("Sections").copy());
        this.size = MathHelper.clamp(tag.getByte("Size"), 1, 3);
        super.readEntityFromNBT(tag);
        if (tag.hasKey("VerticalFacing")) {
            this.verticalOrientation = EnumFacing.byIndex(tag.getByte("Orientation"));
            this.updateFacingWithBoundingBox(EnumFacing.byIndex(tag.getByte("VerticalFacing")));
        }
    }
}
