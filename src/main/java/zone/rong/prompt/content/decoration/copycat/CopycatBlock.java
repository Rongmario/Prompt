/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.decoration.copycat;

import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.block.BlockBreakable;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.BlockCactus;
import net.minecraft.block.BlockCauldron;
import net.minecraft.block.BlockDirt;
import net.minecraft.block.BlockSilverfish;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.SoundType;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Explosion;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.property.ExtendedBlockState;
import net.minecraftforge.common.property.IExtendedBlockState;
import net.minecraftforge.common.property.IUnlistedProperty;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.level.block.PropertyLookup;
import zone.rong.prompt.AllOreDictionary;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.backport.block.Surroundings;

/**
 * What every copycat shares: a block it wears, and that block's sound, light, grip and strength.
 *
 * <p>The material is held by the block entity and handed to the model through an unlisted
 * property, which is how a 1.12.2 block feeds the baker something that is not in its state.
 */
public abstract class CopycatBlock extends BaseBlock implements IWrenchable {

    public static final IUnlistedProperty<IBlockState> MATERIAL = new MaterialProperty();

    protected CopycatBlock(BlockProperties properties) {
        super(properties);
    }

    /** The copycat's own properties, with the material slot added. */
    protected BlockStateContainer extendedState(IProperty<?>... listed) {
        return new ExtendedBlockState(this, listed, new IUnlistedProperty<?>[] { MATERIAL, Surroundings.PROPERTY });
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new CopycatBlockEntity();
    }

    /** Every layer is asked for, because only the model knows what is worn. */
    @Override
    public boolean canRenderInLayer(IBlockState state, BlockRenderLayer layer) {
        return layer != BlockRenderLayer.SOLID;
    }

    /** Two alike wearing the same glass drop the faces between them. */
    @Override
    @SideOnly(Side.CLIENT)
    public boolean shouldSideBeRendered(IBlockState state, IBlockAccess world, BlockPos pos,
                                        EnumFacing side) {
        IBlockState next = world.getBlockState(pos.offset(side));
        IBlockState material = getMaterial(world, pos);
        if (next.getBlock() == this && this.getMetaFromState(next) == this.getMetaFromState(state)
            && material != null && material.getBlock() instanceof BlockBreakable
            && material == getMaterial(world, pos.offset(side))) {
            // The two only meet face to face where the shape runs the whole way across.
            AxisAlignedBB box = this.getBoundingBox(state, world, pos);
            double span = switch (side.getAxis()) {
                case X -> box.maxX - box.minX;
                case Y -> box.maxY - box.minY;
                case Z -> box.maxZ - box.minZ;
            };
            if (span == 1) {
                return false;
            }
        }
        return super.shouldSideBeRendered(state, world, pos, side);
    }

    @Override
    public IBlockState getExtendedState(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state instanceof IExtendedBlockState extended
            ? Surroundings.fill(extended.withProperty(MATERIAL, getMaterial(world, pos)), world, pos)
            : state;
    }

    /**
     * How the block at {@code at} looks to a texture connecting from {@code from}, which for a
     * copycat may be what it wears.
     */
    public static IBlockState appearance(IBlockAccess world, BlockPos at, BlockPos from, EnumFacing face) {
        IBlockState state = world.getBlockState(at).getActualState(world, at);
        if (!(state.getBlock() instanceof CopycatBlock copycat)
            || copycat.ignoresConnectivity(world, state, face, at, from)) {
            return state;
        }
        IBlockState material = getMaterial(world, at);
        return material == null ? state : material;
    }

    /** Whether a texture connecting from {@code to} sees this copycat and not what it wears. */
    protected boolean ignoresConnectivity(IBlockAccess world, IBlockState state, EnumFacing face,
                                          BlockPos from, BlockPos to) {
        return true;
    }

    /** Whether what the copycat at {@code from} wears may connect its texture toward {@code to}. */
    public boolean connectsTexturesToward(IBlockAccess world, BlockPos from, BlockPos to, IBlockState state) {
        return false;
    }

    /** What the copycat there is wearing, or null. */
    public static @Nullable IBlockState getMaterial(IBlockAccess world, BlockPos pos) {
        return world.getTileEntity(pos) instanceof CopycatBlockEntity copycat
            && copycat.hasMaterial() ? copycat.getMaterial() : null;
    }

    /**
     * Whether two states come from the same item, whichever way round they lie. Podzol drops dirt
     * and every infested block drops the same, so those go by their variant.
     */
    static boolean isSameMaterial(IBlockState first, IBlockState second) {
        Block block = first.getBlock();
        if (block != second.getBlock()
            || block.damageDropped(first) != block.damageDropped(second)) {
            return false;
        }
        return block instanceof BlockDirt
            ? first.getValue(BlockDirt.VARIANT) == second.getValue(BlockDirt.VARIANT)
            : !(block instanceof BlockSilverfish)
            || first.getValue(BlockSilverfish.VARIANT) == second.getValue(BlockSilverfish.VARIANT);
    }

    /**
     * An empty copycat puts the held block on. The block it already wears turns round, and any
     * other is left to be placed.
     */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        ItemStack held = player.getHeldItem(hand);
        IBlockState material = this.getAcceptedBlockState(world, pos, held, facing);
        if (material == null
            || !(world.getTileEntity(pos) instanceof CopycatBlockEntity copycat)) {
            return false;
        }
        if (isSameMaterial(copycat.getMaterial(), material)) {
            if (!copycat.cycleMaterial()) {
                return false;
            }
            world.playSound(null, pos, SoundEvents.ENTITY_ITEMFRAME_ADD_ITEM, SoundCategory.BLOCKS,
                0.75F, 0.95F);
            return true;
        }
        if (copycat.hasMaterial()) {
            return false;
        }
        if (world.isRemote) {
            return true;
        }

        copycat.setMaterial(this.prepareMaterial(state, player, hitY, material));
        copycat.setConsumedItem(held);
        world.playSound(null, pos, this.getSoundType(state, world, pos, player).getPlaceSound(),
            SoundCategory.BLOCKS, 1.0F, 0.75F);
        if (!player.capabilities.isCreativeMode) {
            held.shrink(1);
        }
        return true;
    }

    /** A block in the off hand goes straight on. */
    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state,
                                EntityLivingBase placer, ItemStack stack) {
        super.onBlockPlacedBy(world, pos, state, placer, stack);
        if (world.isRemote || !(world.getTileEntity(pos) instanceof CopycatBlockEntity copycat)
            || copycat.hasMaterial()) {
            return;
        }
        ItemStack offhand = placer.getHeldItemOffhand();
        IBlockState material =
            this.getAcceptedBlockState(world, pos, offhand, getLookingDirection(placer));
        if (material == null) {
            return;
        }
        copycat.setMaterial(material);
        copycat.setConsumedItem(offhand);
        if (!(placer instanceof EntityPlayer player) || !player.capabilities.isCreativeMode) {
            offhand.shrink(1);
        }
    }

    static EnumFacing getLookingDirection(EntityLivingBase entity) {
        Vec3d look = entity.getLookVec();
        return EnumFacing.getFacingFromVector((float) look.x, (float) look.y, (float) look.z);
    }

    /** The wrench takes the material off. */
    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos,
                                       EnumFacing face, EntityPlayer player) {
        if (!(world.getTileEntity(pos) instanceof CopycatBlockEntity copycat)
            || !copycat.hasMaterial()) {
            return EnumActionResult.PASS;
        }
        if (!world.isRemote) {
            if (!player.capabilities.isCreativeMode) {
                ItemHandlerHelper.giveItemToPlayer(player, copycat.getConsumedItem());
            }
            world.playEvent(2001, pos, Block.getStateId(state));
            copycat.setMaterial(Blocks.AIR.getDefaultState());
            copycat.setConsumedItem(ItemStack.EMPTY);
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    public EnumActionResult onSneakWrenched(IBlockState state, World world, BlockPos pos,
                                            EntityPlayer player) {
        this.onWrenched(state, world, pos, EnumFacing.UP, player);
        return IWrenchable.super.onSneakWrenched(state, world, pos, player);
    }

    @Override
    public void onBlockHarvested(World world, BlockPos pos, IBlockState state,
                                 EntityPlayer player) {
        super.onBlockHarvested(world, pos, state, player);
        if (player.capabilities.isCreativeMode
            && world.getTileEntity(pos) instanceof CopycatBlockEntity copycat) {
            copycat.setConsumedItem(ItemStack.EMPTY);
        }
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (world.getTileEntity(pos) instanceof CopycatBlockEntity copycat) {
            spawnAsEntity(world, pos, copycat.getConsumedItem());
        }
        super.breakBlock(world, pos, state);
    }

    /**
     * The state an item stands for, unless no copycat could wear it. Anything with a block entity
     * of its own is out, and so are stairs, whose bounding box claims a full block, except when
     * the ore dictionary allows them.
     */
    public static @Nullable IBlockState materialOf(ItemStack stack) {
        if (!(stack.getItem() instanceof ItemBlock item)) {
            return null;
        }
        Block block = item.getBlock();
        IBlockState state = block.getStateFromMeta(item.getMetadata(stack.getMetadata()));
        return block instanceof CopycatBlock || !AllOreDictionary.COPYCAT_ALLOW.matches(stack)
            && (block instanceof BlockStairs || block.hasTileEntity(state)) ? null : state;
    }

    /**
     * The state to wear for an item, turned to the clicked face, or null when it does not fill its
     * block. A cactus claims a full block without filling it. Cauldrons and anything climbable are
     * refused as Create's deny tag does.
     */
    public @Nullable IBlockState getAcceptedBlockState(World world, BlockPos pos, ItemStack stack,
                                                       EnumFacing face) {
        IBlockState material = materialOf(stack);
        if (material == null) {
            return null;
        }
        if (!this.isAcceptedRegardless(material) && !AllOreDictionary.COPYCAT_ALLOW.matches(stack)
            && (AllOreDictionary.COPYCAT_DENY.matches(stack)
                || material.getBlock() instanceof BlockCauldron
                || material.getBlock() instanceof BlockCactus
                || material.getBlock().isLadder(material, world, pos, null)
                || !material.getBoundingBox(world, pos).equals(FULL_BLOCK_AABB)
                || material.getCollisionBoundingBox(world, pos) == NULL_AABB)) {
            return null;
        }

        PropertyDirection facing = PropertyLookup.direction(material, "facing");
        if (facing != null && facing.getAllowedValues().contains(face)) {
            material = material.withProperty(facing, face);
        }
        IProperty<?> axis = PropertyLookup.find(material, "axis");
        return axis == null ? material : withAxis(material, axis, face.getAxis());
    }

    /** By name, because a log keeps its axis in an enum of its own. */
    private static <T extends Comparable<T>> IBlockState withAxis(
        IBlockState material, IProperty<T> property, EnumFacing.Axis axis) {
        T value = property.parseValue(axis.getName()).orNull();
        return value == null ? material : material.withProperty(property, value);
    }

    /** Whether the material is worn even though it does not fill its block. */
    protected boolean isAcceptedRegardless(IBlockState material) {
        return false;
    }

    protected IBlockState prepareMaterial(IBlockState state, EntityPlayer player, float hitY,
                                          IBlockState material) {
        return material;
    }

    @Override
    public SoundType getSoundType(IBlockState state, World world, BlockPos pos,
                                  @Nullable Entity entity) {
        IBlockState material = getMaterial(world, pos);
        return material == null ? super.getSoundType(state, world, pos, entity)
            : material.getBlock().getSoundType(material, world, pos, entity);
    }

    @Override
    public float getSlipperiness(IBlockState state, IBlockAccess world, BlockPos pos,
                                 @Nullable Entity entity) {
        IBlockState material = getMaterial(world, pos);
        return material == null ? super.getSlipperiness(state, world, pos, entity)
            : material.getBlock().getSlipperiness(material, world, pos, entity);
    }

    @Override
    public int getLightValue(IBlockState state, IBlockAccess world, BlockPos pos) {
        IBlockState material = getMaterial(world, pos);
        return material == null ? super.getLightValue(state, world, pos)
            : material.getLightValue(world, pos);
    }

    /** Forge's own check reads the state in the world, which another block cannot make sense of. */
    @Override
    public boolean canHarvestBlock(IBlockAccess world, BlockPos pos, EntityPlayer player) {
        IBlockState material = getMaterial(world, pos);
        if (material == null) {
            return super.canHarvestBlock(world, pos, player);
        }
        if (material.getMaterial().isToolNotRequired()) {
            return true;
        }
        ItemStack held = player.getHeldItemMainhand();
        String tool = material.getBlock().getHarvestTool(material);
        int level = held.isEmpty() || tool == null ? -1
            : held.getItem().getHarvestLevel(held, tool, player, material);
        return level < 0 ? player.canHarvestBlock(material)
            : level >= material.getBlock().getHarvestLevel(material);
    }

    @Override
    public float getPlayerRelativeBlockHardness(IBlockState state, EntityPlayer player,
                                                World world, BlockPos pos) {
        IBlockState material = getMaterial(world, pos);
        if (material == null) {
            return super.getPlayerRelativeBlockHardness(state, player, world, pos);
        }
        float hardness = material.getBlockHardness(world, pos);
        return hardness < 0 ? 0 : player.getDigSpeed(material, pos) / hardness
            / (this.canHarvestBlock(world, pos, player) ? 30.0F : 100.0F);
    }

    @Override
    public float getExplosionResistance(World world, BlockPos pos, @Nullable Entity exploder,
                                        Explosion explosion) {
        IBlockState material = getMaterial(world, pos);
        return material == null ? super.getExplosionResistance(world, pos, exploder, explosion)
            : material.getBlock().getExplosionResistance(world, pos, exploder, explosion);
    }

    @Override
    public boolean canEntityDestroy(IBlockState state, IBlockAccess world, BlockPos pos,
                                    Entity entity) {
        IBlockState material = getMaterial(world, pos);
        return material == null ? super.canEntityDestroy(state, world, pos, entity)
            : material.getBlock().canEntityDestroy(material, world, pos, entity);
    }

    @Override
    public float getEnchantPowerBonus(World world, BlockPos pos) {
        IBlockState material = getMaterial(world, pos);
        return material == null ? super.getEnchantPowerBonus(world, pos)
            : material.getBlock().getEnchantPowerBonus(world, pos);
    }

    @Override
    public void onFallenUpon(World world, BlockPos pos, Entity entity, float fallDistance) {
        IBlockState material = getMaterial(world, pos);
        if (material == null) {
            super.onFallenUpon(world, pos, entity, fallDistance);
        } else {
            material.getBlock().onFallenUpon(world, pos, entity, fallDistance);
        }
    }

    /** Picks what is worn, or the copycat itself while sneaking. */
    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world,
                                  BlockPos pos, EntityPlayer player) {
        IBlockState material = getMaterial(world, pos);
        return material == null || player.isSneaking() ? new ItemStack(this)
            : material.getBlock().getPickBlock(material, target, world, pos, player);
    }

    /** Carries the worn block to the baker, which is the only thing that reads it. */
    private static final class MaterialProperty implements IUnlistedProperty<IBlockState> {

        @Override
        public String getName() {
            return "material";
        }

        @Override
        public boolean isValid(IBlockState value) {
            return true;
        }

        @Override
        public Class<IBlockState> getType() {
            return IBlockState.class;
        }

        @Override
        public String valueToString(IBlockState value) {
            return String.valueOf(Block.getStateId(value));
        }
    }
}
