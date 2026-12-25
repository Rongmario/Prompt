/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.util.List;
import java.util.Objects;

import net.minecraft.block.BlockFarmland;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.PotionTypes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionType;
import net.minecraft.potion.PotionUtils;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllFluids;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.fluids.potion.PotionFluid;
import zone.rong.prompt.content.fluids.transfer.ItemFluids;
import zone.rong.prompt.content.kinetics.base.DirectionalAxisKineticBlock;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.deployer.DeployerBlockEntity.Mode;
import zone.rong.prompt.content.kinetics.deployer.DeployerFakePlayer;
import zone.rong.prompt.content.kinetics.deployer.DeployerHandler;
import zone.rong.prompt.content.kinetics.fan.FanProcessingType;
import zone.rong.prompt.content.kinetics.motor.CreativeMotorBlockEntity;
import zone.rong.prompt.content.kinetics.saw.SawBlockEntity;
import zone.rong.prompt.content.kinetics.saw.TreeCutter;
import zone.rong.prompt.content.processing.recipe.HeatCondition;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipes;
import zone.rong.prompt.selfcheck.WorldCheck;

/**
 * What the production machines hand to each other, and what they reach into the world to do.
 */
public final class ProductionCheck implements WorldCheck {

    private WorldServer world;
    private BlockPos plot;

    @Override
    public void build(WorldServer world, BlockPos plot) {
        this.world = world;
        this.plot = plot;

        // A saw with a depot on either side hands over instead of throwing.
        this.put(3, 1, 2, AllBlocks.MECHANICAL_SAW.getDefaultState()
            .withProperty(DirectionalAxisKineticBlock.FACING, EnumFacing.UP)
            .withProperty(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, false));
        this.put(2, 1, 2, AllBlocks.DEPOT.getDefaultState());
        this.put(4, 1, 2, AllBlocks.DEPOT.getDefaultState());
        this.motor(3, 1, 1, 128);
        ((SawBlockEntity) world.getTileEntity(this.at(3, 1, 2))).getFiltering()
            .setFilter(new ItemStack(item("andesite_ladder")));
        this.items(3, 1, 2).insertItem(0, new ItemStack(item("andesite_alloy")), false);

        // A drill over a hopper, between water and lava.
        for (int x = 8; x <= 11; x++) {
            for (int z = 1; z <= 3; z++) {
                this.put(x, 2, z, Blocks.GLASS.getDefaultState());
            }
        }
        this.put(9, 1, 2, Blocks.HOPPER.getDefaultState());
        this.put(10, 2, 2, Blocks.COBBLESTONE.getDefaultState());
        this.put(10, 1, 2, Blocks.HOPPER.getDefaultState());
        this.put(10, 2, 1, Blocks.WATER.getDefaultState());
        this.put(10, 2, 3, Blocks.LAVA.getDefaultState());
        this.put(9, 2, 2, AllBlocks.MECHANICAL_DRILL.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.EAST));
        this.put(8, 2, 2, AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.EAST));
        ((CreativeMotorBlockEntity) world.getTileEntity(this.at(8, 2, 2))).setGeneratedSpeed(128);

        // A spout two blocks over dry farmland.
        // Bone dry farmland with nothing on it turns to dirt on any random tick.
        this.put(14, 0, 2, Blocks.FARMLAND.getDefaultState().withProperty(BlockFarmland.MOISTURE, 1));
        this.put(14, 2, 2, AllBlocks.SPOUT.getDefaultState());
        world.getTileEntity(this.at(14, 2, 2))
            .getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY,
                EnumFacing.UP)
            .fill(new FluidStack(FluidRegistry.WATER, 1000), true);
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        int ladders = this.items(2, 1, 2).getStackInSlot(0).getCount()
            + this.items(4, 1, 2).getStackInSlot(0).getCount();
        expect(failures, "ladders a saw handed to a depot", ladders, 2);
        expect(failures, "items a saw threw", this.entities(3, 1, 2), 0);

        expect(failures, "something in the hopper under a drill",
            !this.items(10, 1, 2).getStackInSlot(0).isEmpty(), true);
        expect(failures, "items a drill over a hopper dropped", this.entities(10, 2, 2), 0);

        expect(failures, "moisture of farmland under a spout",
            world.getBlockState(this.at(14, 0, 2)).getValue(BlockFarmland.MOISTURE), 7);

        this.checkTree(failures);
        this.checkDeployer(failures);
        this.checkBrewing(failures);
        this.checkContainers(failures);

        expect(failures, "raw porkchop out of a smoking fan",
            FanProcessingType.SMOKING.process(new ItemStack(Items.PORKCHOP), world).get(0).getItem(),
            Items.COOKED_PORKCHOP);
        expect(failures, "raw porkchop out of a blasting fan",
            FanProcessingType.BLASTING.process(new ItemStack(Items.PORKCHOP), world).size(), 0);
    }

    private void checkTree(List<String> failures) {
        BlockPos base = this.at(4, 1, 12);
        for (int y = 0; y < 4; y++) {
            this.world.setBlockState(base.up(y), Blocks.LOG.getDefaultState());
        }
        this.world.setBlockState(base.up(4), Blocks.LEAVES.getDefaultState());
        IBlockState log = this.world.getBlockState(base);
        this.world.setBlockToAir(base);
        int[] dropped = new int[1];
        TreeCutter.fell(this.world, base, log, (pos, stack) -> {
            if (stack.getItem() == Item.getItemFromBlock(Blocks.LOG)) {
                dropped[0] += stack.getCount();
            }
        });
        expect(failures, "logs felled above a cut", dropped[0], 3);
        expect(failures, "leaves left on a felled tree", this.world.isAirBlock(base.up(4)), true);

        BlockPos flower = this.at(7, 1, 12);
        this.world.setBlockState(flower.down(), Blocks.GRASS.getDefaultState());
        this.world.setBlockState(flower, Blocks.YELLOW_FLOWER.getDefaultState());
        expect(failures, "a saw cutting a dandelion",
            SawBlockEntity.isSawable(this.world, flower, this.world.getBlockState(flower)), false);
    }

    private void checkDeployer(List<String> failures) {
        DeployerFakePlayer player = new DeployerFakePlayer(this.world);
        BlockPos from = this.at(12, 1, 12);
        BlockPos target = from.east(2);
        Vec3d center = new Vec3d(from).add(0.5D, 0.5D, 0.5D);
        Vec3d east = new Vec3d(1, 0, 0);
        player.rotationYaw = EnumFacing.EAST.getHorizontalAngle();

        this.world.setBlockState(target, Blocks.STONE.getDefaultState());
        player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
        for (int swing = 0; swing < 200 && !this.world.isAirBlock(target); swing++) {
            DeployerHandler.activate(player, center, target, east, Mode.PUNCH);
        }
        expect(failures, "cobblestone a punching deployer kept",
            player.inventory.hasItemStack(new ItemStack(Blocks.COBBLESTONE)), true);

        player.inventory.clear();
        player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        DeployerHandler.activate(player, center, target, east, Mode.USE);
        expect(failures, "water where a deployer poured", this.world.getBlockState(target).getMaterial(),
            Material.WATER);
        expect(failures, "bucket left in a deployer", player.getHeldItemMainhand().getItem(), Items.BUCKET);
        this.world.setBlockToAir(target);

        EntitySheep sheep = new EntitySheep(this.world);
        sheep.setPosition(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D);
        this.world.spawnEntity(sheep);
        player.inventory.clear();
        player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        DeployerHandler.activate(player, center, target, east, Mode.USE);
        expect(failures, "wool a shearing deployer kept",
            player.inventory.hasItemStack(new ItemStack(Blocks.WOOL)), true);
        sheep.setDead();
    }

    private void checkBrewing(List<String> failures) {
        ItemStack awkward = PotionUtils.addPotionToItemStack(new ItemStack(Items.POTIONITEM), PotionTypes.AWKWARD);
        FluidStack wanted = PotionFluid.of(awkward, 1000);
        boolean brews = ProcessingRecipes.MIXING.all().stream().anyMatch(recipe ->
            recipe.getRequiredHeat() == HeatCondition.HEATED
                && recipe.getItemIngredients().size() == 1
                && recipe.getItemIngredients().get(0).apply(new ItemStack(Items.NETHER_WART))
                && recipe.getFluidIngredients().get(0).test(new FluidStack(FluidRegistry.WATER, 1000))
                && recipe.getFluidResults().stream().anyMatch(wanted::isFluidStackIdentical));
        expect(failures, "a heated recipe for awkward potion", brews, true);
    }

    private void checkContainers(List<String> failures) {
        for (PotionFluid.Bottle bottle : PotionFluid.Bottle.values()) {
            for (PotionType type : ForgeRegistries.POTION_TYPES) {
                ItemStack potion = PotionUtils.addPotionToItemStack(new ItemStack(bottle.item), type);
                ItemFluids.Emptied emptied = ItemFluids.empty(potion, this.world.rand);
                ItemStack refilled = emptied == null ? ItemStack.EMPTY : ItemFluids.fill(
                    new ItemStack(Items.GLASS_BOTTLE), tank(emptied.fluid()), this.world.rand);
                // Plain water carries no potion tag, so it cannot say which bottle it came from.
                if ((type != PotionTypes.WATER || bottle != PotionFluid.Bottle.REGULAR)
                    && !ItemStack.areItemStacksEqual(potion, refilled)) {
                    failures.add("emptying and filling " + potion.getTagCompound() + " in a " + bottle
                        + " gave " + refilled);
                }
            }
        }

        ItemFluids.Emptied milk = ItemFluids.empty(new ItemStack(Items.MILK_BUCKET), this.world.rand);
        expect(failures, "milk from a bucket", milk == null ? null : milk.fluid().getFluid(), AllFluids.MILK);
        expect(failures, "tea filled into a bottle", ItemFluids.fill(new ItemStack(Items.GLASS_BOTTLE),
            tank(new FluidStack(AllFluids.TEA, 1000)), this.world.rand).getItem(), item("builders_tea"));
    }

    private static FluidTank tank(FluidStack fluid) {
        return new FluidTank(fluid.copy(), fluid.amount);
    }

    private void motor(int x, int y, int z, int speed) {
        this.put(x, y, z, AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.SOUTH));
        ((CreativeMotorBlockEntity) this.world.getTileEntity(this.at(x, y, z))).setGeneratedSpeed(speed);
    }

    private void put(int x, int y, int z, IBlockState state) {
        this.world.setBlockState(this.at(x, y, z), state);
    }

    private BlockPos at(int x, int y, int z) {
        return this.plot.add(x, y, z);
    }

    private IItemHandler items(int x, int y, int z) {
        return this.world.getTileEntity(this.at(x, y, z))
            .getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, EnumFacing.NORTH);
    }

    private int entities(int x, int y, int z) {
        return this.world.getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(this.at(x, y, z)).grow(2))
            .size();
    }

    private static Item item(String name) {
        return Item.REGISTRY.getObject(new ResourceLocation(Prompt.ID, name));
    }

    private static void expect(List<String> failures, String what, Object found, Object wanted) {
        if (!Objects.equals(found, wanted)) {
            failures.add(what + " is " + found + ", expected " + wanted);
        }
    }
}
