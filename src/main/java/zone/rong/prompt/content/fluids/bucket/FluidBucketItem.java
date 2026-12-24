/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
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
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.fluids.DispenseFluidContainer;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.wrappers.FluidBucketWrapper;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import zone.rong.prompt.AllFluids;
import zone.rong.prompt.Prompt;

/**
 * A bucket of one of Create's fluids. It pours like a water bucket, and Forge's fluid handler is
 * what the spout, the drain and the pipes read.
 *
 * <p>Forge can only fill an empty bucket into its own universal one, and only where some mod turned
 * that on, so scooping one of these fluids off the ground is done here.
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
