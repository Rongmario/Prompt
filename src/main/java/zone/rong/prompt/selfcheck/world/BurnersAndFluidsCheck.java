/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDispenser;
import net.minecraft.block.BlockSourceImpl;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.dispenser.IBehaviorDispenseItem;
import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.projectile.EntityEgg;
import net.minecraft.entity.projectile.EntityPotion;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.PotionTypes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionUtils;
import net.minecraft.tileentity.TileEntityDispenser;
import net.minecraft.tileentity.TileEntityMobSpawner;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllFluids;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.fluids.pipes.FluidNetwork;
import zone.rong.prompt.content.fluids.pipes.FluidPipeBlock;
import zone.rong.prompt.content.fluids.tank.FluidTankBlockEntity;
import zone.rong.prompt.content.fluids.valve.FluidValveBlock;
import zone.rong.prompt.content.kinetics.base.DirectionalAxisKineticBlock;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.content.kinetics.mixer.MechanicalMixerBlockEntity;
import zone.rong.prompt.content.kinetics.motor.CreativeMotorBlockEntity;
import zone.rong.prompt.content.processing.basin.BasinBlockEntity;
import zone.rong.prompt.content.processing.basin.BasinRecipe;
import zone.rong.prompt.content.processing.burner.BlazeBurnerBlock;
import zone.rong.prompt.content.processing.burner.BlazeBurnerBlockEntity;
import zone.rong.prompt.content.processing.burner.HeatLevel;
import zone.rong.prompt.content.processing.burner.LitBlazeBurnerBlock;
import zone.rong.prompt.content.processing.burner.LitBlazeBurnerBlock.FlameType;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipe;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipes;
import zone.rong.prompt.selfcheck.WorldCheck;

/**
 * Burners, buckets, the basin's output tanks, valves and stacked tanks. What needs the world to run
 * happens at fixed ticks after the build.
 */
public final class BurnersAndFluidsCheck implements WorldCheck {

    private static final GameProfile PROFILE =
        new GameProfile(UUID.fromString("0f9f2c0a-51d6-4b53-9d0e-8c1c5d0b7a11"), "burners");

    private static final IBlockState AIR = Blocks.AIR.getDefaultState();

    private static final IBlockState STONE = Blocks.STONE.getDefaultState();

    private static final ProcessingRecipe MELT = ProcessingRecipe.builder()
        .require(new ItemStack(Items.NETHER_STAR)).output(new ItemStack(Items.CLAY_BALL))
        .output(new FluidStack(FluidRegistry.WATER, 500)).build();

    private WorldServer world;

    private BlockPos plot;

    private FakePlayer player;

    private int serverTicks;

    private final Map<Integer, List<Runnable>> steps = new HashMap<>();

    private final List<String> problems = new ArrayList<>();

    @Override
    public void build(WorldServer world, BlockPos plot) {
        this.world = world;
        this.plot = plot;
        this.player = FakePlayerFactory.get(world, PROFILE);

        this.checkFuel();
        this.checkCakes();
        this.checkHeat();
        this.checkCapture();
        this.checkBurnerItems();
        this.checkLitBurner();
        this.checkThrown();
        this.checkBuckets();
        this.checkFlow();
        this.checkBasin();
        this.checkValves();
        this.checkValvePlacement();
        this.checkStackedTanks();

        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            this.serverTicks++;
            this.steps.getOrDefault(this.serverTicks, List.of()).forEach(Runnable::run);
        }
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        MinecraftForge.EVENT_BUS.unregister(this);
        ProcessingRecipes.MIXING.all().remove(MELT);
        failures.addAll(this.problems);
    }

    private void checkFuel() {
        BlockPos pos = this.pos(1, 0, 1);
        for (Item fuel : new Item[] { Items.COAL, Item.getItemFromBlock(Blocks.LOG),
            Items.BLAZE_ROD, Items.LAVA_BUCKET }) {
            this.burner(pos, HeatLevel.SMOULDERING);
            this.expect("click with " + fuel.getRegistryName(),
                this.click(pos, new ItemStack(fuel)), true);
            this.expect("heat from " + fuel.getRegistryName(), this.heat(pos), HeatLevel.KINDLED);
            this.expect("left in hand after " + fuel.getRegistryName(), this.held().getItem(),
                fuel == Items.LAVA_BUCKET ? Items.BUCKET : Items.AIR);
        }

        this.burner(pos, HeatLevel.SMOULDERING);
        this.click(pos, new ItemStack(Items.COAL));
        this.expect("comparator on a kindled burner", this.world.getBlockState(pos)
            .getComparatorInputOverride(this.world, pos), 2);
        this.burn(pos, 1600 - 501);
        this.expect("a machine topping up a burner with 501 ticks left",
            this.click(pos, new ItemStack(Items.COAL)), false);
        this.burn(pos, 1);
        this.expect("a machine topping up a burner with 500 ticks left",
            this.click(pos, new ItemStack(Items.COAL)), true);
        this.expect("burn time topped up", this.at(pos).getRemainingBurnTime(), 2100);
        this.at(pos).tryFeed(new ItemStack(Items.COAL), true);
        this.expect("burn time piled up by hand", this.at(pos).getRemainingBurnTime(), 3700);

        this.burn(pos, 3700 - 125);
        this.expect("heat with 125 ticks left", this.heat(pos), HeatLevel.KINDLED);
        this.burn(pos, 1);
        this.expect("heat with 124 ticks left", this.heat(pos), HeatLevel.FADING);
        this.burn(pos, 123);
        this.expect("heat with one tick left", this.heat(pos), HeatLevel.FADING);
        this.burn(pos, 1);
        this.expect("heat with nothing left", this.heat(pos), HeatLevel.SMOULDERING);
    }

    private void checkCakes() {
        BlockPos pos = this.pos(3, 0, 1);
        this.burner(pos, HeatLevel.SMOULDERING);
        this.click(pos, AllItems.BLAZE_CAKE.asStack());
        this.expect("burn time of a blaze cake", this.at(pos).getRemainingBurnTime(), 3200);
        this.expect("coal on top of a blaze cake", this.click(pos, new ItemStack(Items.COAL)),
            false);
        this.burn(pos, 3199);
        this.expect("heat at the end of a blaze cake", this.heat(pos), HeatLevel.SEETHING);
        this.burn(pos, 1);
        this.expect("heat after a blaze cake", this.heat(pos), HeatLevel.KINDLED);

        this.burner(pos, HeatLevel.SMOULDERING);
        for (HeatLevel next : new HeatLevel[] { HeatLevel.KINDLED, HeatLevel.SEETHING,
            HeatLevel.SMOULDERING, HeatLevel.KINDLED }) {
            this.click(pos, AllItems.CREATIVE_BLAZE_CAKE.asStack());
            this.burn(pos, 10_000);
            this.expect("heat after a creative cake", this.heat(pos), next);
            this.expect("creative cakes left", this.held().getCount(), 1);
        }
    }

    /** A recipe that wants heat takes a fading burner and refuses a smouldering one. */
    private void checkHeat() {
        ProcessingRecipe heated = ProcessingRecipe.builder().require(new ItemStack(Items.NETHER_STAR))
            .output(new ItemStack(Items.CLAY_BALL)).requiresHeat().build();
        BlockPos pos = this.pos(22, 0, 8);
        this.put(pos.up(), AllBlocks.BASIN.getDefaultState());
        BasinBlockEntity basin = (BasinBlockEntity) this.world.getTileEntity(pos.up());
        basin.getInputInventory().insertItem(0, new ItemStack(Items.NETHER_STAR), false);
        for (HeatLevel heat : HeatLevel.values()) {
            this.burner(pos, heat);
            this.expect("a heated recipe over a burner that is " + heat,
                BasinRecipe.match(basin, heated), heat.isAtLeast(HeatLevel.FADING));
        }
        this.put(pos.up(), AIR);
        this.put(pos, AIR);
    }

    private void checkCapture() {
        BlockPos pos = this.pos(5, 0, 1);
        for (int count = 1; count <= 2; count++) {
            this.player.inventory.clear();
            this.hold(new ItemStack(AllItems.EMPTY_BLAZE_BURNER.get(), count));
            EntityBlaze blaze = new EntityBlaze(this.world);
            blaze.setPosition(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
            this.world.spawnEntity(blaze);
            this.player.interactOn(blaze, EnumHand.MAIN_HAND);
            this.expect("blaze caught with " + count, blaze.isDead, true);
            this.expectCaught("a blaze and " + count + " empty burners", count);
            blaze.setDead();
        }

        for (String mob : new String[] { "blaze", "pig" }) {
            this.put(pos, Blocks.MOB_SPAWNER.getDefaultState());
            ((TileEntityMobSpawner) this.world.getTileEntity(pos)).getSpawnerBaseLogic()
                .setEntityId(new ResourceLocation(mob));
            this.player.inventory.clear();
            this.use(pos, new ItemStack(AllItems.EMPTY_BLAZE_BURNER.get()));
            if (mob.equals("blaze")) {
                this.expectCaught("a blaze spawner", 1);
            } else {
                this.expect("on a pig spawner", this.world.getBlockState(pos.up()),
                    AllBlocks.BLAZE_BURNER.getDefaultState());
            }
            this.put(pos.up(), AIR);
            this.put(pos, AIR);
        }
    }

    private void expectCaught(String how, int count) {
        int filled = 0;
        int empty = 0;
        for (ItemStack stack : this.player.inventory.mainInventory) {
            filled += stack.getItem() == item(AllBlocks.BLAZE_BURNER.get()) ? stack.getCount() : 0;
            empty += stack.getItem() == AllItems.EMPTY_BLAZE_BURNER.get() ? stack.getCount() : 0;
        }
        this.expect("burners with a blaze from " + how, filled, 1);
        this.expect("empty burners left by " + how, empty, count - 1);
    }

    private void checkBurnerItems() {
        BlockPos pos = this.pos(7, 0, 1);
        this.put(pos, AIR);
        this.use(pos.down(), new ItemStack(AllBlocks.BLAZE_BURNER.get()));
        this.expect("heat of a placed burner", this.heat(pos), HeatLevel.SMOULDERING);
        this.expectDrop("a burner", pos, item(AllBlocks.BLAZE_BURNER.get()));

        this.put(pos, AIR);
        this.use(pos.down(), new ItemStack(AllItems.EMPTY_BLAZE_BURNER.get()));
        this.expect("heat of a placed empty burner", this.heat(pos), HeatLevel.NONE);
        this.expectDrop("an empty burner", pos, AllItems.EMPTY_BLAZE_BURNER.get());
        this.click(pos, new ItemStack(Items.BLAZE_ROD));
        this.expect("heat of an empty burner given a blaze rod", this.heat(pos), HeatLevel.NONE);
    }

    private void checkLitBurner() {
        BlockPos pos = this.pos(9, 0, 1);
        this.put(pos, AllBlocks.BLAZE_BURNER.getDefaultState());
        this.click(pos, new ItemStack(Items.FLINT_AND_STEEL));
        this.expectFlame("flint and steel", pos, FlameType.REGULAR, 12);
        this.click(pos, new ItemStack(Items.COAL));
        this.expectFlame("coal", pos, FlameType.REGULAR, 12);
        this.click(pos, new ItemStack(Blocks.SOUL_SAND));
        this.expectFlame("soul sand", pos, FlameType.SOUL, 9);
        this.click(pos, new ItemStack(Items.IRON_SHOVEL));
        this.expect("a lit burner after a shovel", this.world.getBlockState(pos),
            AllBlocks.BLAZE_BURNER.getDefaultState());
        this.expect("wear on the shovel", this.held().getItemDamage(), 1);
    }

    private void expectFlame(String after, BlockPos pos, FlameType flame, int light) {
        IBlockState state = this.world.getBlockState(pos);
        this.expect("a lit burner after " + after, state, AllBlocks.LIT_BLAZE_BURNER
            .getDefaultState().withProperty(LitBlazeBurnerBlock.FLAME_TYPE, flame));
        this.expect("light after " + after, state.getLightValue(this.world, pos), light);
        this.expectDrop("a lit burner after " + after, pos, AllItems.EMPTY_BLAZE_BURNER.get());
    }

    /** An egg feeds a burner for four seconds, and a water bottle puts a lit one out. */
    private void checkThrown() {
        BlockPos fed = this.pos(11, 0, 1);
        BlockPos lit = this.pos(13, 0, 1);
        this.burner(fed, HeatLevel.SMOULDERING);
        this.put(lit, AllBlocks.LIT_BLAZE_BURNER.getDefaultState());
        this.after(5, () -> {
            this.drop(new EntityEgg(this.world), fed);
            this.drop(new EntityPotion(this.world, this.player, PotionUtils.addPotionToItemStack(
                new ItemStack(Items.SPLASH_POTION), PotionTypes.WATER)), lit);
        });
        this.after(30, () -> {
            this.expect("heat from an egg", this.heat(fed), HeatLevel.FADING);
            this.expect("a lit burner after a splash of water", this.world.getBlockState(lit),
                AllBlocks.BLAZE_BURNER.getDefaultState());
        });
    }

    private void drop(Entity thrown, BlockPos onto) {
        thrown.setPosition(onto.getX() + 0.5D, onto.getY() + 2, onto.getZ() + 0.5D);
        this.world.spawnEntity(thrown);
    }

    private void checkBuckets() {
        BlockPos ground = this.pos(1, 0, 4);
        Map<Item, Block> fluids = Map.of(AllItems.HONEY_BUCKET.get(), AllBlocks.HONEY.get(),
            AllItems.CHOCOLATE_BUCKET.get(), AllBlocks.CHOCOLATE.get());
        fluids.forEach((bucket, fluid) -> {
            String name = bucket.getRegistryName().toString();
            this.player.setPositionAndRotation(ground.getX() + 0.5D, ground.getY() + 1,
                ground.getZ() + 0.5D, 0, 90);
            this.expect("left of " + name, this.rightClick(new ItemStack(bucket)).getItem(),
                Items.BUCKET);
            this.expect("poured from " + name, this.world.getBlockState(ground),
                fluid.getDefaultState());
            this.expect("a glass bottle dipped in " + name,
                this.rightClick(new ItemStack(Items.GLASS_BOTTLE)).getItem(), Items.GLASS_BOTTLE);
            this.expect("scooped up again from " + name,
                this.rightClick(new ItemStack(Items.BUCKET)).getItem(), bucket);
            this.expect("left on the ground by " + name, this.world.isAirBlock(ground), true);

            IFluidHandlerItem handler = new ItemStack(bucket).getCapability(
                CapabilityFluidHandler.FLUID_HANDLER_ITEM_CAPABILITY, null);
            this.expect("drained from " + name, handler.drain(1000, true).amount, 1000);
            this.expect("left by draining " + name, handler.getContainer().getItem(),
                Items.BUCKET);

            BlockPos dispenser = this.pos(3, 0, 4);
            BlockPos front = dispenser.east();
            this.put(dispenser, Blocks.DISPENSER.getDefaultState()
                .withProperty(BlockDispenser.FACING, EnumFacing.EAST));
            this.expect("left in a dispenser of " + name,
                this.dispense(dispenser, new ItemStack(bucket)).getItem(), Items.BUCKET);
            this.expect("dispensed from " + name, this.world.getBlockState(front),
                fluid.getDefaultState());
            this.expect("scooped up by a dispenser from " + name,
                this.dispense(dispenser, new ItemStack(Items.BUCKET)).getItem(), bucket);

            this.put(front, fluid.getDefaultState());
            ItemStack rest = this.dispense(dispenser, new ItemStack(Items.BUCKET, 3));
            this.expect("empty buckets left in a dispenser", rest.getCount(), 2);
            this.expect("put in the dispenser from " + name,
                ((TileEntityDispenser) this.world.getTileEntity(dispenser)).getStackInSlot(0)
                    .getItem(), bucket);
            this.put(front, AIR);
            this.put(dispenser, AIR);
        });
    }

    private ItemStack rightClick(ItemStack stack) {
        this.hold(stack);
        if (ForgeHooks.onItemRightClick(this.player, EnumHand.MAIN_HAND) == null) {
            this.hold(stack.useItemRightClick(this.world, this.player, EnumHand.MAIN_HAND)
                .getResult());
        }
        return this.held();
    }

    private ItemStack dispense(BlockPos pos, ItemStack stack) {
        IBehaviorDispenseItem behaviour =
            BlockDispenser.DISPENSE_BEHAVIOR_REGISTRY.getObject(stack.getItem());
        return behaviour.dispense(new BlockSourceImpl(this.world, pos), stack);
    }

    /** A source at the end of a trench, which goes three blocks at a block every 25 ticks. */
    private void checkFlow() {
        BlockPos source = this.pos(8, 0, 4);
        for (int x = -1; x <= 7; x++) {
            this.put(source.add(x, 0, -1), STONE);
            this.put(source.add(x, 0, 1), STONE);
        }
        this.put(source.west(), STONE);
        this.put(source.east(7), STONE);
        Block honey = AllBlocks.HONEY.get();
        this.put(source, honey.getDefaultState());
        this.after(20, () -> this.expect("honey one block out after a second",
            this.world.getBlockState(source.east()).getBlock() == honey, false));
        this.after(125, () -> {
            this.expect("honey three blocks out",
                this.world.getBlockState(source.east(3)).getBlock() == honey, true);
            this.expect("honey four blocks out",
                this.world.getBlockState(source.east(4)).getBlock() == honey, false);
        });
    }

    /** A mixer that has nowhere to pour, until something drains the basin. */
    private void checkBasin() {
        ProcessingRecipes.MIXING.add(MELT);
        BlockPos pos = this.pos(19, 0, 2);
        this.put(pos, AllBlocks.BASIN.getDefaultState());
        this.put(pos.up(2), AllBlocks.MECHANICAL_MIXER.getDefaultState());
        BlockPos cog = pos.up(2).east();
        this.put(cog, AllBlocks.COGWHEEL.getDefaultState()
            .withProperty(RotatedPillarKineticBlock.AXIS, EnumFacing.Axis.Y));
        this.put(cog.down(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.UP));
        ((CreativeMotorBlockEntity) this.world.getTileEntity(cog.down())).setGeneratedSpeed(32);

        BasinBlockEntity basin = (BasinBlockEntity) this.world.getTileEntity(pos);
        basin.getOutputTanks().forEach(segment -> segment.getTank()
            .setFluid(new FluidStack(FluidRegistry.WATER, segment.getTank().getCapacity())));
        this.after(10, () ->
            basin.getInputInventory().insertItem(0, new ItemStack(Items.NETHER_STAR), false));
        MechanicalMixerBlockEntity mixer =
            (MechanicalMixerBlockEntity) this.world.getTileEntity(pos.up(2));
        this.after(50, () -> {
            this.expect("the mixer turns", mixer.getSpeed() != 0, true);
            this.expect("a mixer over full output tanks runs", mixer.isRunning(), false);
            basin.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, EnumFacing.DOWN)
                .drain(2000, true);
        });
        this.after(70, () ->
            this.expect("a mixer runs a second after the drain", mixer.isRunning(), true));

        BlockPos idle = this.pos(22, 0, 5);
        this.put(idle, AllBlocks.BASIN.getDefaultState());
        BasinBlockEntity waiting = (BasinBlockEntity) this.world.getTileEntity(idle);
        waiting.getInputInventory().insertItem(0, new ItemStack(Items.NETHER_STAR), false);
        waiting.clearContentsChanged();
        for (int i = 0; i < 21; i++) {
            waiting.lazyTick();
        }
        this.expect("a basin asks for another look by itself", waiting.isContentsChanged(), true);
    }

    /** For each pipe axis, a valve in the middle of a run with a motor on its shaft. */
    private void checkValves() {
        for (EnumFacing.Axis pipe : EnumFacing.Axis.values()) {
            BlockPos valve = this.pos(4 + 7 * pipe.ordinal(), 3, 11);
            EnumFacing out = EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, pipe);
            IBlockState shut = valve(pipe);
            EnumFacing shaft = EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE,
                AllBlocks.FLUID_VALVE.get().getRotationAxis(shut));
            String name = "a valve along " + pipe;

            this.put(valve.offset(out, -2), AllBlocks.FLUID_TANK.getDefaultState());
            this.put(valve.offset(out, -1), AllBlocks.FLUID_PIPE.getDefaultState());
            this.put(valve, shut);
            this.put(valve.offset(out), AllBlocks.FLUID_PIPE.getDefaultState());
            this.put(valve.offset(out, 2), AllBlocks.FLUID_TANK.getDefaultState());
            this.expect("a pipe reaches for " + name, this.world.getBlockState(valve.offset(out))
                .getActualState(this.world, valve.offset(out))
                .getValue(FluidPipeBlock.propertyOf(
                    out.getOpposite())), true);

            BlockPos motor = valve.offset(shaft, -1);
            this.put(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .withProperty(DirectionalKineticBlock.FACING, shaft));
            CreativeMotorBlockEntity drive =
                (CreativeMotorBlockEntity) this.world.getTileEntity(motor);
            drive.setGeneratedSpeed(16);

            this.after(15, () -> this.expectValve(name + " on its way open", valve, out, false));
            this.after(40, () -> {
                this.expectValve(name + " turned open", valve, out, true);
                for (EnumFacing side : EnumFacing.VALUES) {
                    if (side.getAxis() != pipe) {
                        this.expect("ends " + name + " reaches from " + side, FluidNetwork
                            .findHandlers(this.world, valve, side).size(), 0);
                    }
                }
                drive.setGeneratedSpeed(-16);
            });
            this.after(55, () -> this.expectValve(name + " on its way shut", valve, out, true));
            this.after(80, () -> this.expectValve(name + " turned shut", valve, out, false));
        }
    }

    private void expectValve(String what, BlockPos valve, EnumFacing out, boolean open) {
        this.expect(what, FluidValveBlock.isOpen(this.world.getBlockState(valve)), open);
        List<IFluidHandler> far =
            FluidNetwork.findHandlers(this.world, valve.offset(out, -1), out.getOpposite());
        this.expect("tanks past " + what, far.size(), open ? 1 : 0);
    }

    private static IBlockState valve(EnumFacing.Axis pipe) {
        for (IBlockState state : AllBlocks.FLUID_VALVE.get().getBlockState().getValidStates()) {
            if (!state.getValue(FluidValveBlock.ENABLED)
                && FluidValveBlock.getPipeAxis(state) == pipe) {
                return state;
            }
        }
        throw new AssertionError("no valve state has its pipe along " + pipe);
    }

    private void checkValvePlacement() {
        FluidValveBlock block = AllBlocks.FLUID_VALVE.get();
        for (IBlockState state : block.getBlockState().getValidStates()) {
            IBlockState loaded = block.getStateFromMeta(block.getMetaFromState(state));
            for (IProperty<?> property : new IProperty<?>[] { FluidValveBlock.ENABLED,
                DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE }) {
                this.expect(property.getName() + " of a saved " + state,
                    loaded.getValue(property), state.getValue(property));
            }
            this.expect("pipe axis of a saved " + state, FluidValveBlock.getPipeAxis(loaded),
                FluidValveBlock.getPipeAxis(state));
        }

        BlockPos pos = this.pos(12, 8, 18);
        for (EnumFacing look : EnumFacing.VALUES) {
            for (EnumFacing.Axis pipe : EnumFacing.Axis.values()) {
                if (look.getAxis() == pipe) {
                    continue;
                }
                BlockPos beside = pos.offset(
                    EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, pipe));
                this.put(beside, AllBlocks.FLUID_PIPE.getDefaultState());
                this.player.rotationYaw = look.getAxis().isHorizontal() ? look.getHorizontalAngle() : 0;
                this.player.rotationPitch = -90 * look.getYOffset();
                IBlockState placed = block.getStateForPlacement(this.world, pos, EnumFacing.UP, 0, 0,
                    0, 0, this.player, EnumHand.MAIN_HAND);
                this.expect("pipe axis of a valve placed looking " + look + " beside a pipe on "
                    + pipe, FluidValveBlock.getPipeAxis(placed), pipe);
                this.put(beside, AIR);
            }
        }

        IBlockState open = valve(EnumFacing.Axis.X).withProperty(FluidValveBlock.ENABLED, true);
        this.put(pos, open);
        block.onWrenched(open, this.world, pos, EnumFacing.EAST, this.player);
        IBlockState turned = this.world.getBlockState(pos);
        this.expect("a wrenched valve stays open", FluidValveBlock.isOpen(turned), true);
        this.expect("a wrenched valve turned", turned.equals(open), false);
        this.put(pos, AIR);
    }

    /** Tanks that join pool their fluid, and stay apart where the two do not mix. */
    private void checkStackedTanks() {
        for (Fluid below : new Fluid[] { null, FluidRegistry.WATER, FluidRegistry.LAVA }) {
            BlockPos pos = this.pos(below == null ? 1 : below == FluidRegistry.WATER ? 3 : 5, 0, 20);
            this.put(pos, AllBlocks.FLUID_TANK.getDefaultState());
            if (below != null) {
                this.tank(pos).getTank().setFluid(new FluidStack(below, 1000));
            }
            // The top tank stands apart until the one between joins the two.
            this.put(pos.up(2), AllBlocks.FLUID_TANK.getDefaultState());
            this.tank(pos.up(2)).getTank().setFluid(new FluidStack(FluidRegistry.WATER, 8_000));
            this.put(pos.up(), AllBlocks.FLUID_TANK.getDefaultState());
            boolean mixes = below != FluidRegistry.LAVA;
            String what = " with " + (below == null ? "nothing" : below.getName()) + " under it";
            this.after(20, () -> {
                // Which pair merges first is a tie with unlike fluids, so ask each end's controller.
                this.expect("bottom of a column" + what, this.held(pos),
                    below == null ? 8_000 : mixes ? 9_000 : 1000);
                this.expect("top of a column" + what, this.held(pos.up(2)), mixes && below != null
                    ? 9_000 : 8_000);
            });
        }
    }

    private int held(BlockPos pos) {
        return this.tank(pos).getControllerBlockEntity().getTank().getFluidAmount();
    }

    private FluidTankBlockEntity tank(BlockPos pos) {
        return (FluidTankBlockEntity) this.world.getTileEntity(pos);
    }

    private void burner(BlockPos pos, HeatLevel heat) {
        this.put(pos, AIR);
        this.put(pos, AllBlocks.BLAZE_BURNER.getDefaultState()
            .withProperty(BlazeBurnerBlock.HEAT_LEVEL, heat));
    }

    private BlazeBurnerBlockEntity at(BlockPos pos) {
        return (BlazeBurnerBlockEntity) this.world.getTileEntity(pos);
    }

    private HeatLevel heat(BlockPos pos) {
        return this.world.getBlockState(pos).getValue(BlazeBurnerBlock.HEAT_LEVEL);
    }

    private void burn(BlockPos pos, int ticks) {
        for (int i = 0; i < ticks; i++) {
            this.at(pos).tick();
        }
    }

    private void expectDrop(String what, BlockPos pos, Item item) {
        IBlockState state = this.world.getBlockState(pos);
        NonNullList<ItemStack> drops = NonNullList.create();
        state.getBlock().getDrops(drops, this.world, pos, state, 0);
        this.expect("drop of " + what, drops.size() == 1 ? drops.get(0).getItem() : drops, item);
    }

    private static Item item(Block block) {
        return Item.getItemFromBlock(block);
    }

    private void hold(ItemStack stack) {
        this.player.setHeldItem(EnumHand.MAIN_HAND, stack);
    }

    private ItemStack held() {
        return this.player.getHeldItem(EnumHand.MAIN_HAND);
    }

    private boolean click(BlockPos pos, ItemStack stack) {
        this.hold(stack);
        IBlockState state = this.world.getBlockState(pos);
        return state.getBlock().onBlockActivated(this.world, pos, state, this.player,
            EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 0.5F, 0.5F);
    }

    private void use(BlockPos pos, ItemStack stack) {
        this.hold(stack);
        stack.onItemUse(this.player, this.world, pos, EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 1,
            0.5F);
    }

    private void after(int ticks, Runnable step) {
        this.steps.computeIfAbsent(ticks, key -> new ArrayList<>()).add(step);
    }

    private void expect(String what, Object actual, Object expected) {
        if (!actual.equals(expected)) {
            this.problems.add(what + ": " + actual + ", expected " + expected);
        }
    }

    private BlockPos pos(int x, int y, int z) {
        return this.plot.add(x, y, z);
    }

    private void put(BlockPos pos, IBlockState state) {
        this.world.setBlockState(pos, state);
    }
}
