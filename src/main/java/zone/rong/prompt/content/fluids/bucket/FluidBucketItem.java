/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.bucket;

import java.util.IdentityHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.block.BlockDispenser;
import net.minecraft.dispenser.BehaviorDefaultDispenseItem;
import net.minecraft.dispenser.IBehaviorDispenseItem;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBucket;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntityDispenser;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.fluids.DispenseFluidContainer;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidActionResult;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;
import net.minecraftforge.fluids.capability.wrappers.FluidBucketWrapper;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.AllFluids;
import zone.rong.prompt.Prompt;

/**
 * A bucket of one of Create's fluids. It pours like a water bucket, and Forge's fluid handler is
 * what the spout, the drain and the pipes read.
 *
 * <p>Forge can only fill an empty bucket into its own universal one, and only where some mod turned
 * that on, so taking one of these fluids off the ground or out of a machine is done here.
 */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public class FluidBucketItem extends ItemBucket {

    private static final Map<Fluid, Item> BUCKETS = new IdentityHashMap<>();

    static {
        BlockDispenser.DISPENSE_BEHAVIOR_REGISTRY.putObject(Items.BUCKET, new ScoopBehaviour(
            BlockDispenser.DISPENSE_BEHAVIOR_REGISTRY.getObject(Items.BUCKET)));
    }

    private final Fluid fluid;

    public FluidBucketItem(Fluid fluid) {
        super(fluid.getBlock());
        this.fluid = fluid;
        this.setContainerItem(Items.BUCKET);
        BUCKETS.put(fluid, this);
        BlockDispenser.DISPENSE_BEHAVIOR_REGISTRY.putObject(this,
            DispenseFluidContainer.getInstance());
    }

    public FluidStack getFluid() {
        return new FluidStack(this.fluid, Fluid.BUCKET_VOLUME);
    }

    @Override
    public @Nullable ICapabilityProvider initCapabilities(ItemStack stack,
                                                          @Nullable NBTTagCompound tag) {
        return new FluidBucketWrapper(stack) {

            @Override
            public FluidStack getFluid() {
                return this.container.getItem() == FluidBucketItem.this
                    ? FluidBucketItem.this.getFluid() : super.getFluid();
            }
        };
    }

    /**
     * Fills an empty vanilla bucket from the first tank that has enough. Forge only fills one with a
     * vanilla fluid or as its universal bucket, so it is left with every fluid that is not Create's.
     */
    public static FluidActionResult tryFill(ItemStack container, IFluidHandler source) {
        if (container.getItem() != Items.BUCKET) {
            return FluidActionResult.FAILURE;
        }
        for (IFluidTankProperties tank : source.getTankProperties()) {
            FluidStack held = tank.getContents();
            if (held == null || held.amount < Fluid.BUCKET_VOLUME) {
                continue;
            }
            Item bucket = BUCKETS.get(held.getFluid());
            if (bucket == null) {
                return FluidActionResult.FAILURE;
            }
            FluidStack wanted = new FluidStack(held, Fluid.BUCKET_VOLUME);
            FluidStack drained = source.drain(wanted, false);
            if (drained != null && drained.amount == Fluid.BUCKET_VOLUME) {
                source.drain(wanted, true);
                return new FluidActionResult(new ItemStack(bucket));
            }
        }
        return FluidActionResult.FAILURE;
    }

    /** {@link FluidUtil#interactWithFluidHandler} with Create's fluids tried first. */
    public static boolean interact(EntityPlayer player, EnumHand hand, IFluidHandler handler) {
        ItemStack held = player.getHeldItem(hand);
        FluidActionResult filled = tryFill(held, handler);
        if (!filled.isSuccess()) {
            return FluidUtil.interactWithFluidHandler(player, hand, handler);
        }
        Fluid fluid = ((FluidBucketItem) filled.getResult().getItem()).fluid;
        player.world.playSound(null, player.posX, player.posY + 0.5D, player.posZ,
            fluid.getFillSound(), SoundCategory.BLOCKS, 1.0F, 1.0F);
        if (player.isCreative()) {
            return true;
        }
        held.shrink(1);
        if (held.isEmpty()) {
            player.setHeldItem(hand, filled.getResult());
        } else {
            ItemHandlerHelper.giveItemToPlayer(player, filled.getResult());
        }
        return true;
    }

    /** Takes a source of one of Create's fluids out of the world, or gives an empty stack. */
    private static ItemStack scoop(World world, BlockPos pos) {
        if (!(world.getBlockState(pos).getBlock() instanceof AllFluids.FluidBlock block)
            || !block.canDrain(world, pos)) {
            return ItemStack.EMPTY;
        }
        block.drain(world, pos, true);
        return new ItemStack(BUCKETS.get(block.getFluid()));
    }

    /**
     * Runs ahead of Forge's universal bucket, which would take the fluid itself. That one listens at
     * low priority, so this leaves the higher ones to whoever wants to refuse.
     */
    @SubscribeEvent
    public static void onFillBucket(FillBucketEvent event) {
        RayTraceResult hit = event.getTarget();
        EntityPlayer player = event.getEntityPlayer();
        World world = event.getWorld();
        if (event.getEmptyBucket().getItem() != Items.BUCKET || hit == null
            || hit.typeOfHit != RayTraceResult.Type.BLOCK
            || !world.isBlockModifiable(player, hit.getBlockPos())
            || !player.canPlayerEdit(hit.getBlockPos().offset(hit.sideHit), hit.sideHit,
                event.getEmptyBucket())) {
            return;
        }
        ItemStack filled = scoop(world, hit.getBlockPos());
        if (!filled.isEmpty()) {
            Fluid fluid = ((FluidBucketItem) filled.getItem()).fluid;
            player.playSound(fluid.getFillSound(), 1.0F, 1.0F);
            event.setFilledBucket(filled);
            event.setResult(Event.Result.ALLOW);
        }
    }

    /** What a dispenser does with an empty bucket, with Create's fluids tried first. */
    private record ScoopBehaviour(IBehaviorDispenseItem other) implements IBehaviorDispenseItem {

        private static final IBehaviorDispenseItem DROP = new BehaviorDefaultDispenseItem();

        @Override
        public ItemStack dispense(IBlockSource source, ItemStack stack) {
            BlockPos front = source.getBlockPos()
                .offset(source.getBlockState().getValue(BlockDispenser.FACING));
            ItemStack filled = scoop(source.getWorld(), front);
            if (filled.isEmpty()) {
                return this.other.dispense(source, stack);
            }
            Fluid fluid = ((FluidBucketItem) filled.getItem()).fluid;
            source.getWorld().playSound(null, front, fluid.getFillSound(), SoundCategory.BLOCKS,
                1.0F, 1.0F);
            stack.shrink(1);
            if (stack.isEmpty()) {
                return filled;
            }
            if (source.<TileEntityDispenser>getBlockTileEntity().addItemStack(filled) < 0) {
                DROP.dispense(source, filled);
            }
            return stack;
        }
    }
}
