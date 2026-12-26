/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import zone.rong.prompt.content.redstone.link.controller.LinkedControllerItem;
import zone.rong.prompt.content.redstone.link.controller.LinkedControllerBindPacket;
import zone.rong.prompt.content.redstone.link.controller.LinkedControllerContainer;
import zone.rong.prompt.content.logistics.box.PackageItem;
import com.cleanroommc.lwjgly.LWJGLY;
import com.cleanroommc.lwjgly.rt.Scancodes;
import com.cleanroommc.lwjgly.spi.WindowBridge;
import com.mojang.authlib.GameProfile;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.BlockRailBase.EnumRailDirection;
import net.minecraft.block.BlockRedstoneComparator;
import net.minecraft.block.BlockRedstoneWire;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.ClickType;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.tileentity.TileEntityComparator;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IWorldEventListener;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllFluids;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.contraptions.elevator.ElevatorColumn;
import zone.rong.prompt.content.contraptions.elevator.ElevatorContactBlock;
import zone.rong.prompt.content.decoration.placard.PlacardBlock;
import zone.rong.prompt.content.decoration.placard.PlacardBlockEntity;
import zone.rong.prompt.content.equipment.symmetryWand.SymmetryWandItem;
import zone.rong.prompt.content.equipment.symmetryWand.mirror.PlaneMirror;
import zone.rong.prompt.content.equipment.toolbox.ToolboxBlockEntity;
import zone.rong.prompt.content.equipment.toolbox.ToolboxContainer;
import zone.rong.prompt.content.fluids.pipes.FluidPipeBlock;
import zone.rong.prompt.content.fluids.tank.FluidTankBlockEntity;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.content.kinetics.belt.BeltBlock;
import zone.rong.prompt.content.kinetics.belt.BeltPart;
import zone.rong.prompt.content.kinetics.belt.BeltSlope;
import zone.rong.prompt.content.kinetics.belt.item.BeltConnectorItem;
import zone.rong.prompt.content.kinetics.crafter.MechanicalCrafterBlock;
import zone.rong.prompt.content.kinetics.crafter.MechanicalCrafterBlockEntity;
import zone.rong.prompt.content.kinetics.deployer.DeployerBlockEntity;
import zone.rong.prompt.content.kinetics.fan.FanProcessingType;
import zone.rong.prompt.content.kinetics.motor.CreativeMotorBlockEntity;
import zone.rong.prompt.content.kinetics.steamEngine.SteamEngineBlock;
import zone.rong.prompt.content.processing.basin.BasinBlockEntity;
import zone.rong.prompt.content.processing.burner.BlazeBurnerBlock;
import zone.rong.prompt.content.processing.burner.HeatLevel;
import zone.rong.prompt.content.redstone.RoseQuartzLampBlock;
import zone.rong.prompt.content.redstone.analogLever.AnalogLeverBlock;
import zone.rong.prompt.content.redstone.analogLever.AnalogLeverBlockEntity;
import zone.rong.prompt.content.redstone.deskBell.DeskBellBlock;
import zone.rong.prompt.content.redstone.diodes.AbstractDiodeBlock;
import zone.rong.prompt.content.redstone.diodes.BrassDiodeBlock;
import zone.rong.prompt.content.redstone.DirectedDirectionalBlock;
import zone.rong.prompt.content.redstone.diodes.PoweredLatchBlock;
import zone.rong.prompt.content.redstone.displayLink.DisplayLinkBlock;
import zone.rong.prompt.content.redstone.displayLink.DisplayLinkBlockEntity;
import zone.rong.prompt.content.redstone.link.RedstoneLinkBlock;
import zone.rong.prompt.content.redstone.link.RedstoneLinkBlockEntity;
import zone.rong.prompt.content.redstone.link.controller.LinkedControllerClientHandler;
import zone.rong.prompt.content.redstone.nixieTube.NixieTubeBlock;
import zone.rong.prompt.content.redstone.nixieTube.NixieTubeBlockEntity;
import zone.rong.prompt.content.redstone.rail.ControllerRailBlock;
import zone.rong.prompt.content.redstone.smartObserver.SmartObserverBlock;
import zone.rong.prompt.content.redstone.thresholdSwitch.ThresholdSwitchBlock;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import zone.rong.prompt.foundation.item.SmartInventory;
import zone.rong.prompt.selfcheck.WorldCheck;

/**
 * Diodes, links, tubes, rails, bells and lamps, and small fixes from all over that have no check of
 * their own. Each part builds its own corner of the plot and then flips inputs and reads outputs at
 * fixed ticks after the build.
 */
public final class RedstoneCheck implements WorldCheck {

    private static final GameProfile PROFILE =
        new GameProfile(UUID.fromString("b6f6c1de-5d0e-4b1e-8a36-6a2a2f7f0c51"), "redstone");

    private static final IBlockState AIR = Blocks.AIR.getDefaultState();

    private static final IBlockState STONE = Blocks.STONE.getDefaultState();

    private static final IBlockState POWER = Blocks.REDSTONE_BLOCK.getDefaultState();

    private static final int RAILS = 10;

    private static final int HELD_TICKS = 40;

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

        this.checkDiodes();
        this.checkLatch();
        this.checkDisplayLinks();
        this.checkObservers();
        this.checkNixieTubes();
        this.checkRails();
        this.checkSupports();
        this.checkBells();
        this.checkLamps();
        this.checkController();
        this.checkVerticalBelt();
        this.checkToolbox();
        this.checkLinkSlots();
        this.checkDiodeTiming();
        this.checkTankSplits();
        this.checkBuckets();
        this.checkFanBurners();
        this.checkLavaReactions();
        this.checkBurnerBox();
        this.checkModelBounds();
        this.checkPlacard();
        this.checkEngineBoxes();
        this.checkCrafters();
        this.checkMotor();
        this.checkPumpArms();
        this.checkSymmetryEffect();
        this.checkUnloads();

        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        this.serverTicks++;
        this.steps.getOrDefault(this.serverTicks, List.of()).forEach(Runnable::run);
        this.sampleController();
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        MinecraftForge.EVENT_BUS.unregister(this);
        this.readController();
        failures.addAll(this.problems);
    }

    /** Source, diode, stone and lamp in a line, for each facing and each kind of diode. */
    private void checkDiodes() {
        for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL) {
            this.checkDiode(facing, 1, AllBlocks.PULSE_EXTENDER.get(), false);
            this.checkDiode(facing, 5, AllBlocks.PULSE_REPEATER.get(), false);
            this.checkDiode(facing, 9, AllBlocks.POWERED_TOGGLE_LATCH.get(), true);
        }
    }

    private void checkDiode(EnumFacing facing, int y, Block block, boolean holds) {
        BlockPos diode = this.pos(2 + 5 * facing.getHorizontalIndex(), y, 2);
        BlockPos source = diode.offset(facing);
        BlockPos lamp = diode.offset(facing, -2);
        String name = block.getRegistryName() + " facing " + facing;
        this.put(diode.down(), STONE);
        this.put(diode, block.getDefaultState().withProperty(AbstractDiodeBlock.FACING, facing));
        this.put(diode.offset(facing, -1), STONE);
        this.put(lamp, Blocks.REDSTONE_LAMP.getDefaultState());

        this.after(20, () -> this.put(source, POWER));
        boolean[] lit = new boolean[1];
        for (int tick = 21; tick < 40; tick++) {
            this.after(tick, () -> lit[0] |= this.isLit(lamp));
        }
        this.after(40, () -> {
            this.expect("lamp behind a powered " + name + " ever lit", lit[0], true);
            this.expect("lamp behind a held " + name, this.isLit(lamp),
                block != AllBlocks.PULSE_REPEATER.get());
            this.put(source, AIR);
        });
        this.after(60, () -> {
            this.expect("lamp behind a released " + name, this.isLit(lamp), holds);
            this.put(diode.down(), AIR);
        });
        this.after(70, () -> {
            this.expect(name + " still there without its floor", !this.world.isAirBlock(diode),
                false);
            this.expect(name + " dropped", this.dropped(diode, block), 1);
            this.expect("lamp behind a dropped " + name, this.isLit(lamp), false);
        });
    }

    /** The back comes from a redstone block, the side from dust that runs past the latch. */
    private void checkLatch() {
        BlockPos latch = this.pos(1, 0, 8);
        BlockPos back = latch.north();
        BlockPos dust = latch.east();
        BlockPos side = dust.south(2);
        Supplier<Boolean> on = () ->
            this.world.getBlockState(latch).getValue(PoweredLatchBlock.POWERING);
        this.put(latch, AllBlocks.POWERED_LATCH.get().getDefaultState()
            .withProperty(AbstractDiodeBlock.FACING, EnumFacing.NORTH));
        this.put(dust, Blocks.REDSTONE_WIRE.getDefaultState());
        this.put(dust.south(), Blocks.REDSTONE_WIRE.getDefaultState());

        this.after(20, () -> {
            this.expect("dust bends to the latch's reset side", this.reaches(dust,
                BlockRedstoneWire.WEST), true);
            this.put(back, POWER);
            this.expect("latch on in the tick it is set", on.get(), false);
        });
        this.after(24, () -> {
            this.expect("latch on after being set", on.get(), true);
            this.put(side, POWER);
        });
        this.after(28, () -> {
            this.expect("latch on after a reset over a held set", on.get(), false);
            this.put(back, AIR);
        });
        this.after(32, () -> this.put(side, AIR));
        this.after(36, () -> {
            this.expect("latch on after both were let go", on.get(), false);
            this.click(latch, ItemStack.EMPTY, false);
            this.expect("latch on after a click", on.get(), true);
            this.put(side, POWER);
        });
        this.after(40, () -> {
            this.expect("latch on after a reset", on.get(), false);
            this.click(latch, ItemStack.EMPTY, false);
            this.expect("latch on after a click against a held reset", on.get(), false);
            this.put(back, POWER);
        });
        this.after(44, () ->
            this.expect("latch on after a set over a held reset", on.get(), true));
    }

    /** Chest, threshold switch, link and sign in a line, once per link facing. */
    private void checkDisplayLinks() {
        this.checkDisplayLink(this.pos(5, 1, 7), EnumFacing.EAST);
        this.checkDisplayLink(this.pos(6, 1, 9), EnumFacing.WEST);
        this.checkDisplayLink(this.pos(10, 1, 8), EnumFacing.SOUTH);
        this.checkDisplayLink(this.pos(12, 1, 9), EnumFacing.NORTH);
        this.checkDisplayLink(this.pos(14, 1, 7), EnumFacing.UP);
        this.checkDisplayLink(this.pos(14, 5, 10), EnumFacing.DOWN);

        BlockPos tube = this.pos(16, 0, 7);
        this.put(tube, AllBlocks.ORANGE_NIXIE_TUBE.get().getDefaultState());
        BlockPos sign = this.linkToSign(tube, EnumFacing.UP, "nixie_tube");
        this.after(30, () -> {
            ((NixieTubeBlockEntity) this.world.getTileEntity(tube)).displayCustomText("Hi", 0);
            this.expect("sign linked to a tube given text", this.readSign(sign), "Hi");
        });
    }

    private void checkDisplayLink(BlockPos stock, EnumFacing facing) {
        BlockPos chest = stock.offset(facing, -1);
        this.put(chest, Blocks.CHEST.getDefaultState());
        this.put(stock, AllBlocks.THRESHOLD_SWITCH.get().getDefaultState()
            .withProperty(ThresholdSwitchBlock.FACING,
                facing.getAxis().isHorizontal() ? facing.getOpposite() : EnumFacing.NORTH)
            .withProperty(ThresholdSwitchBlock.TARGET, facing == EnumFacing.UP
                ? DirectedDirectionalBlock.Target.FLOOR
                : facing == EnumFacing.DOWN ? DirectedDirectionalBlock.Target.CEILING
                    : DirectedDirectionalBlock.Target.WALL));
        BlockPos sign = this.linkToSign(stock, facing, "fill_level");
        this.after(30, () -> {
            for (int slot = 0; slot < 14; slot++) {
                this.fill(chest, slot, new ItemStack(Blocks.COBBLESTONE, 64));
            }
        });
        // The switch counts every ten ticks and the link looks by itself every hundred.
        this.after(48, () -> this.expect("sign linked " + facing + " of a half full switch",
            this.readSign(sign), "51%"));
    }

    /** Puts a link on the source, points it at a sign past it, and starts it reading. */
    private BlockPos linkToSign(BlockPos source, EnumFacing facing, String reading) {
        BlockPos link = source.offset(facing);
        BlockPos sign = link.offset(facing, facing == EnumFacing.UP ? 2 : 1);
        this.put(link, AllBlocks.DISPLAY_LINK.get().getDefaultState()
            .withProperty(DisplayLinkBlock.FACING, facing));
        this.put(sign.down(), STONE);
        this.put(sign, Blocks.STANDING_SIGN.getDefaultState());
        this.after(20, () -> {
            DisplayLinkBlockEntity gatherer =
                (DisplayLinkBlockEntity) this.world.getTileEntity(link);
            gatherer.setTarget(sign);
            gatherer.configure(reading, new NBTTagCompound(), 0);
        });
        return sign;
    }

    private void checkObservers() {
        BlockPos chest = this.pos(4, 1, 11);
        this.put(chest, Blocks.CHEST.getDefaultState());
        this.fill(chest, 0, new ItemStack(Items.IRON_INGOT, 5));
        this.fill(chest, 1, new ItemStack(Blocks.COBBLESTONE, 7));
        this.observe(chest.east(), Items.IRON_INGOT);
        BlockPos sign = this.linkToSign(chest.east(), EnumFacing.EAST, "count_items");
        this.after(40, () -> this.expect("sign linked to an observer filtered for iron",
            this.readSign(sign), "5"));
        this.checkPackageAddress();

        BlockPos spawner = this.pos(4, 1, 13);
        this.put(spawner, Blocks.MOB_SPAWNER.getDefaultState());
        this.observe(spawner.east(), Item.getItemFromBlock(Blocks.MOB_SPAWNER));
        this.after(40, () -> this.expect("observer of a mob spawner powered", this.world
            .getBlockState(spawner.east()).getActualState(this.world, spawner.east())
            .getValue(SmartObserverBlock.POWERED), true));
    }

    private void checkPackageAddress() {
        BlockPos chest = this.pos(9, 1, 11);
        this.put(chest, Blocks.CHEST.getDefaultState());
        ItemStack box = PackageItem.containing(Collections.singletonList(
            new ItemStack(Items.APPLE)));
        PackageItem.addAddress(box, "Base");
        this.fill(chest, 0, box);
        this.put(chest.east(), AllBlocks.CONTENT_OBSERVER.get().getDefaultState()
            .withProperty(SmartObserverBlock.FACING, EnumFacing.WEST));
        BlockPos sign =
            this.linkToSign(chest.east(), EnumFacing.EAST, "read_package_address");
        this.after(40, () -> this.expect("sign linked to an observer reading a package",
            this.readSign(sign), "Base"));
    }

    private void observe(BlockPos pos, Item filter) {
        this.put(pos, AllBlocks.CONTENT_OBSERVER.get().getDefaultState()
            .withProperty(SmartObserverBlock.FACING, EnumFacing.WEST));
        BlockEntityBehaviour.get(this.world, pos, FilteringBehaviour.TYPE)
            .setFilter(new ItemStack(filter));
    }

    private void checkNixieTubes() {
        NixieTubeBlock block = AllBlocks.ORANGE_NIXIE_TUBE.get();
        BlockPos torch = this.pos(18, 0, 7);
        this.put(torch, Blocks.REDSTONE_TORCH.getDefaultState());
        this.after(20, () -> {
            this.put(torch.east(), block.getDefaultState());
            this.expect("tube placed beside a torch", this.strength(torch.east()), 15);
        });

        BlockPos dust = this.pos(18, 0, 10);
        BlockPos beside = dust.east(2).south();
        this.put(beside, block.getDefaultState());
        this.put(beside.north(2), block.getDefaultState());
        for (int x = 0; x < 4; x++) {
            this.put(dust.east(x), Blocks.REDSTONE_WIRE.getDefaultState());
        }
        this.after(20, () -> this.put(dust.west(), POWER));
        this.after(24, () -> {
            this.expect("tube south of passing dust", this.strength(beside), 13);
            this.expect("tube north of passing dust", this.strength(beside.north(2)), 13);
            this.expect("dust joins a tube", this.reaches(dust.east(2), BlockRedstoneWire.SOUTH),
                true);
        });

        for (EnumFacing look : EnumFacing.Plane.HORIZONTAL) {
            this.player.rotationYaw = look.getHorizontalAngle();
            for (EnumFacing side : new EnumFacing[] { EnumFacing.UP, EnumFacing.DOWN }) {
                IBlockState placed = block.getStateForPlacement(this.world, torch.up(5), side, 0, 0,
                    0, 0, this.player, EnumHand.MAIN_HAND);
                this.expect("first tube of a row placed looking " + look,
                    NixieTubeBlock.getLeftNixieDirection(placed), look.rotateYCCW());
                AxisAlignedBB box = placed.getBoundingBox(this.world, torch.up(5));
                boolean alongX = look.getAxis() == EnumFacing.Axis.Z;
                this.expect("tube's box is wider along x, looking " + look,
                    box.maxX - box.minX > box.maxZ - box.minZ, alongX);
                this.expectHugs(placed, side);
            }
            this.expectHugs(block.getDefaultState()
                .withProperty(NixieTubeBlock.FACE, NixieTubeBlock.Face.WALL)
                .withProperty(NixieTubeBlock.FACING, look), look);
        }
    }

    /** Ten rails running north, the fifth of them climbing. */
    private void checkRails() {
        for (int rail = 5; rail < RAILS; rail++) {
            this.put(this.rail(rail).down(), STONE);
        }
        for (int rail = 0; rail < RAILS; rail++) {
            this.put(this.rail(rail), AllBlocks.CONTROLLER_RAIL.get().getDefaultState()
                .withProperty(ControllerRailBlock.SHAPE, rail == 4
                    ? EnumRailDirection.ASCENDING_NORTH : EnumRailDirection.NORTH_SOUTH));
        }
        BlockPos comparator = this.rail(2).east();
        this.put(comparator, Blocks.UNPOWERED_COMPARATOR.getDefaultState()
            .withProperty(BlockRedstoneComparator.FACING, EnumFacing.WEST));
        BlockPos strong = this.rail(0).south();
        BlockPos weak = this.rail(RAILS - 1).north();
        this.put(weak.down(), STONE);
        this.put(weak, AllBlocks.ANALOG_LEVER.get().getDefaultState()
            .withProperty(AnalogLeverBlock.FACE, AnalogLeverBlock.Face.FLOOR));

        this.after(20, () -> this.put(strong, POWER));
        this.after(24, () -> {
            for (int rail = 0; rail < RAILS; rail++) {
                this.expectRail("powered from one end", rail, rail <= 8 ? 15 : 0);
            }
            for (int click = 0; click < 5; click++) {
                ((AnalogLeverBlockEntity) this.world.getTileEntity(weak)).changeState(false);
            }
        });
        this.after(44, () -> {
            int last = RAILS - 1;
            for (int rail = 0; rail < RAILS; rail++) {
                this.expectRail("between 15 and 5", rail,
                    (15 * (last - rail) + 5 * rail + last - 1) / last);
            }
            this.expect("comparator beside the third rail",
                ((TileEntityComparator) this.world.getTileEntity(comparator)).getOutputSignal(),
                13);
            this.put(strong, AIR);
            this.put(weak, AIR);
        });
        this.after(48, () -> {
            for (int rail = 0; rail < RAILS; rail++) {
                this.expectRail("unpowered again", rail, 0);
            }
        });

        BlockPos turned = this.pos(4, 0, 16);
        IBlockState straight = AllBlocks.CONTROLLER_RAIL.get().getDefaultState();
        this.put(turned, straight);
        AllBlocks.CONTROLLER_RAIL.get().onWrenched(straight, this.world, turned, EnumFacing.UP,
            this.player);
        this.expect("wrenched rail", this.world.getBlockState(turned),
            straight.withRotation(Rotation.CLOCKWISE_90));
    }

    private BlockPos rail(int index) {
        return this.pos(1, index > 4 ? 1 : 0, 22 - index);
    }

    private void expectRail(String when, int rail, int power) {
        this.expect("rail " + rail + " " + when,
            ControllerRailBlock.getPower(this.world, this.rail(rail)), power);
    }

    private void checkSupports() {
        this.checkSupport(this.pos(7, 2, 17), AllBlocks.REDSTONE_LINK.get());
        this.checkSupport(this.pos(11, 2, 17), AllBlocks.ANALOG_LEVER.get());
        for (EnumFacing facing : EnumFacing.VALUES) {
            this.expectHugs(AllBlocks.DISPLAY_LINK.get().getDefaultState()
                .withProperty(DisplayLinkBlock.FACING, facing), facing);
            this.expectHugs(AllBlocks.DESK_BELL.get().getDefaultState()
                .withProperty(DeskBellBlock.FACING, facing), facing);
        }

        BlockPos link = this.pos(14, 0, 14);
        this.put(link, AllBlocks.REDSTONE_LINK.get().getDefaultState());
        this.click(link, ItemStack.EMPTY, true);
        this.expect("link clicked by a sneaking empty hand receives",
            this.world.getBlockState(link).getValue(RedstoneLinkBlock.RECEIVER), true);
    }

    /** One of the block on each side of a floating stone, which then goes. */
    private void checkSupport(BlockPos support, Block block) {
        this.put(support, STONE);
        for (EnumFacing side : EnumFacing.VALUES) {
            IBlockState state = block.getStateForPlacement(this.world, support.offset(side), side,
                0, 0, 0, 0, this.player, EnumHand.MAIN_HAND);
            this.expectHugs(state, side);
            this.expect(block.getRegistryName() + " fits the " + side + " side",
                block.canPlaceBlockOnSide(this.world, support.offset(side), side), true);
            this.put(support.offset(side), state);
        }
        this.after(20, () -> {
            this.expect(block.getRegistryName() + "s dropped by a held support",
                this.dropped(support, block), 0);
            this.put(support, AIR);
        });
        this.after(24, () -> {
            this.expect(block.getRegistryName() + "s dropped with their support",
                this.dropped(support, block), 6);
            this.expect(block.getRegistryName() + " fits against air",
                block.canPlaceBlockOnSide(this.world, support.up(), EnumFacing.UP), false);
        });
    }

    /** The box starts at the face it hangs on and stops short of the one across. */
    private void expectHugs(IBlockState state, EnumFacing facing) {
        AxisAlignedBB box = state.getBoundingBox(this.world, this.plot);
        double min = facing.getAxis() == EnumFacing.Axis.X ? box.minX
            : facing.getAxis() == EnumFacing.Axis.Y ? box.minY : box.minZ;
        double max = facing.getAxis() == EnumFacing.Axis.X ? box.maxX
            : facing.getAxis() == EnumFacing.Axis.Y ? box.maxY : box.maxZ;
        boolean positive = facing.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE;
        if (positive ? min != 0 || max >= 1 : max != 1 || min <= 0) {
            this.problems.add("the box of " + state + " is " + box + ", away from its " + facing
                + " face");
        }
    }

    /** Bell, stone and lamp in a column, with one bell broken while it rings. */
    private void checkBells() {
        for (int x : new int[] { 16, 18 }) {
            BlockPos lamp = this.pos(x, 1, 14);
            this.put(lamp, Blocks.REDSTONE_LAMP.getDefaultState());
            this.put(lamp.up(), STONE);
            this.put(lamp.up(2), AllBlocks.DESK_BELL.get().getDefaultState());
            this.after(20, () -> this.click(lamp.up(2), ItemStack.EMPTY, false));
            this.after(24, () -> {
                this.expect("lamp under a ringing bell", this.isLit(lamp), true);
                if (x == 18) {
                    this.put(lamp.up(2), AIR);
                }
            });
            this.after(32, () ->
                this.expect("lamp under bell " + x + " later", this.isLit(lamp), x == 16));
            this.after(50, () ->
                this.expect("lamp under a silent bell", this.isLit(lamp), false));
        }
    }

    /** A sheet of lit lamps, of which powering one corner darkens the ones within reach. */
    private void checkLamps() {
        IBlockState dark = AllBlocks.ROSE_QUARTZ_LAMP.get().getDefaultState();
        IBlockState lit = dark.withProperty(RoseQuartzLampBlock.POWERING, true);
        BlockPos corner = this.pos(6, 16, 6);
        for (int x = 0; x < 12; x++) {
            for (int z = 0; z < 12; z++) {
                this.world.setBlockState(corner.add(x, 0, z), lit, 2);
            }
        }
        this.after(20, () -> this.put(corner.up(), POWER));
        this.after(24, () -> {
            for (int x = 0; x < 12; x++) {
                for (int z = 0; z < 12; z++) {
                    this.expect("lamp " + x + " " + z + " off the powered corner is lit",
                        this.world.getBlockState(corner.add(x, 0, z))
                            .getValue(RoseQuartzLampBlock.POWERING),
                        x + z == 0 || x + z > 16);
                }
            }
        });

        BlockPos wrenched = this.pos(20, 0, 14);
        this.put(wrenched, dark);
        this.player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(AllItems.WRENCH.get()));
        this.player.setSneaking(false);
        this.player.getHeldItemMainhand().onItemUse(this.player, this.world, wrenched,
            EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 1, 0.5F);
        this.expect("wrenched lamp is lit", this.world.getBlockState(wrenched)
            .getValue(RoseQuartzLampBlock.POWERING), true);
    }

    private BlockPos forward;

    private BlockPos back;

    private int heldFor;

    private int gaps;

    private int backLatency;

    private int releaseLatency;

    private volatile int clientTicks = -1;

    private WindowBridge bridge;

    private volatile KeyBinding[] held = {};

    /** Binds two receivers to the first two keys and hands the client the controller. */
    private void checkController() {
        this.forward = this.pos(16, 0, 18);
        this.back = this.pos(18, 0, 18);
        ItemStack controller = new ItemStack(AllItems.LINKED_CONTROLLER.get());
        controller.setStackDisplayName("Remote");
        this.bindReceiver(0, this.forward, Items.IRON_INGOT, controller);
        this.bindReceiver(1, this.back, Items.GOLD_INGOT, controller);

        ItemStack bound = controller.copy();
        EntityPlayer real = this.realPlayer();
        this.after(10, () -> real.setHeldItem(EnumHand.OFF_HAND, bound));

        this.player.setHeldItem(EnumHand.MAIN_HAND, controller);
        new LinkedControllerContainer(this.player)
            .enchantItem(this.player, LinkedControllerContainer.CLEAR);
        this.expect("name of a cleared controller", controller.getDisplayName(), "Remote");
        this.expect("frequency left on a cleared controller",
            LinkedControllerItem.getFrequencyItem(controller, 0).isEmpty(), true);
    }

    private void bindReceiver(int key, BlockPos pos, Item frequency, ItemStack controller) {
        this.put(pos, AllBlocks.REDSTONE_LINK.get().getDefaultState()
            .withProperty(RedstoneLinkBlock.RECEIVER, true));
        ((RedstoneLinkBlockEntity) this.world.getTileEntity(pos))
            .tuneTo(this.player, new ItemStack(frequency), false);
        this.player.setHeldItem(EnumHand.MAIN_HAND, controller);
        this.player.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        new LinkedControllerBindPacket(key, pos).handle(this.player);
    }

    /** Holds the forward key for two seconds, with the back key joining a tick later. */
    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (event.phase != TickEvent.Phase.START || minecraft.player == null
            || this.clientTicks < 0 && minecraft.player.getHeldItemOffhand().getItem()
                != AllItems.LINKED_CONTROLLER.get()) {
            return;
        }
        GameSettings settings = minecraft.gameSettings;
        switch (this.clientTicks + 1) {
            case 0 -> {
                LinkedControllerClientHandler.toggleActive();
                this.bridge = LWJGLY.windowBridge();
                LWJGLY.setWindowBridge(this.withHeldKeys(this.bridge));
                this.hold(settings.keyBindForward);
            }
            case 1 -> this.hold(settings.keyBindForward, settings.keyBindBack);
            case HELD_TICKS -> this.hold();
            case HELD_TICKS + 10 -> {
                LinkedControllerClientHandler.toggleActive();
                LWJGLY.setWindowBridge(this.bridge);
            }
            default -> { }
        }
        this.clientTicks++;
    }

    /** The game hears of a key once when it goes down and once when it comes up. */
    private void hold(KeyBinding... keys) {
        for (KeyBinding key : keys) {
            if (!List.of(this.held).contains(key)) {
                KeyBinding.setKeyBindState(key.getKeyCode(), true);
            }
        }
        this.held = keys;
    }

    private WindowBridge withHeldKeys(WindowBridge real) {
        return (WindowBridge) Proxy.newProxyInstance(WindowBridge.class.getClassLoader(),
            new Class<?>[] { WindowBridge.class }, (proxy, method, arguments) -> {
                if (method.getName().equals("keyDown")) {
                    for (KeyBinding key : this.held) {
                        if (arguments[0].equals(Scancodes.toSdl(key.getKeyCode()))) {
                            return true;
                        }
                    }
                }
                return method.invoke(real, arguments);
            });
    }

    private void sampleController() {
        int ticks = this.clientTicks;
        boolean receiving = this.received(this.forward) > 0;
        if (ticks > 4 && ticks < HELD_TICKS - 2) {
            this.heldFor++;
            this.gaps += receiving ? 0 : 1;
        }
        if (ticks >= 1 && this.received(this.back) == 0 && ticks < HELD_TICKS) {
            this.backLatency++;
        }
        if (ticks >= HELD_TICKS && receiving) {
            this.releaseLatency++;
        }
    }

    private void readController() {
        this.realPlayer().setHeldItem(EnumHand.OFF_HAND, ItemStack.EMPTY);
        this.expect("the controller's keys were let go", this.clientTicks > HELD_TICKS + 10, true);
        if (this.heldFor < HELD_TICKS / 2 || this.gaps > 0) {
            this.problems.add("a held key left its receiver dark for " + this.gaps + " of "
                + this.heldFor + " ticks");
        }
        if (this.backLatency > 3) {
            this.problems.add("a second key took " + this.backLatency + " ticks to arrive");
        }
        if (this.releaseLatency > 3) {
            this.problems.add("a receiver stayed on for " + this.releaseLatency
                + " ticks after its key");
        }
    }

    /** Two upright shafts with a third between them. */
    private void checkVerticalBelt() {
        BlockPos start = this.pos(0, 24, 0);
        for (int z = 0; z <= 4; z += 2) {
            this.put(start.south(z), AllBlocks.SHAFT.getDefaultState()
                .withProperty(RotatedPillarKineticBlock.AXIS, EnumFacing.Axis.Y));
        }
        BeltConnectorItem.createBelts(this.world, start, start.south(4));
        BeltPart[] parts = { BeltPart.START, BeltPart.MIDDLE, BeltPart.PULLEY, BeltPart.MIDDLE,
            BeltPart.END };
        for (int z = 0; z < parts.length; z++) {
            IBlockState state = this.world.getBlockState(start.south(z));
            this.expect("block of segment " + z + " between upright shafts", state.getBlock(),
                AllBlocks.belt(BeltSlope.SIDEWAYS));
            this.expect("part of segment " + z + " between upright shafts",
                state.getValue(BeltBlock.PART), parts[z]);
        }
    }

    private void checkToolbox() {
        BlockPos pos = this.pos(2, 24, 0);
        Block box = AllBlocks.toolbox(EnumDyeColor.RED).get();
        this.put(pos, box.getDefaultState());
        ToolboxContainer container = new ToolboxContainer(this.player.inventory,
            (ToolboxBlockEntity) this.world.getTileEntity(pos));
        for (int click = 0; click < 5; click++) {
            this.player.inventory.setItemStack(new ItemStack(Blocks.COBBLESTONE, 64));
            container.slotClick(0, 0, ClickType.PICKUP, this.player);
        }
        this.expect("cobblestone clicked into a compartment", container.compartmentCount(0), 256);
        this.expect("cobblestone left on the cursor",
            this.player.inventory.getItemStack().getCount(), 64);
        this.player.inventory.setItemStack(ItemStack.EMPTY);

        this.player.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        for (Block block : Block.REGISTRY) {
            if (block.getRegistryName().getNamespace().equals(Prompt.ID)
                && "axe".equals(block.getHarvestTool(block.getDefaultState()))) {
                this.expect("a bare hand harvests " + block.getRegistryName(),
                    block.getDefaultState().getMaterial().isToolNotRequired(), true);
            }
        }
        this.put(pos, AIR);
    }

    /**
     * A receiver on the side of a stone with a lamp behind it. Both links take their frequencies
     * from the real player, because a fake one always gets the nearer slot.
     */
    private void checkLinkSlots() {
        BlockPos support = this.pos(5, 24, 2);
        BlockPos receiver = support.east();
        BlockPos lamp = support.west();
        BlockPos transmitter = this.pos(8, 24, 2);
        this.put(support, STONE);
        this.put(lamp, Blocks.REDSTONE_LAMP.getDefaultState());
        this.put(receiver, AllBlocks.REDSTONE_LINK.get().getDefaultState()
            .withProperty(RedstoneLinkBlock.FACING, EnumFacing.EAST)
            .withProperty(RedstoneLinkBlock.RECEIVER, true));
        this.put(transmitter.down(), STONE);
        this.put(transmitter, AllBlocks.REDSTONE_LINK.get().getDefaultState());

        double near = 5.5D / 16.0D;
        double far = 10.5D / 16.0D;
        double out = 3.0D / 16.0D;
        this.after(5, () -> {
            this.tune(receiver, EnumFacing.EAST, Items.DIAMOND, new Vec3d(out, far, 0.5D));
            this.tune(receiver, EnumFacing.EAST, Items.EMERALD, new Vec3d(out, near, 0.5D));
            this.tune(receiver, EnumFacing.EAST, Items.STICK, new Vec3d(out, 0.1D, 0.2D));
            this.tune(transmitter, EnumFacing.UP, Items.DIAMOND, new Vec3d(0.5D, out, far));
            this.tune(transmitter, EnumFacing.UP, Items.EMERALD, new Vec3d(0.5D, out, near));
            for (BlockPos pos : new BlockPos[] { receiver, transmitter }) {
                RedstoneLinkBlockEntity link =
                    (RedstoneLinkBlockEntity) this.world.getTileEntity(pos);
                this.expect("first frequency clicked onto a link", link.getFirstFrequency().getItem(),
                    Items.DIAMOND);
                this.expect("second frequency clicked onto a link",
                    link.getSecondFrequency().getItem(), Items.EMERALD);
            }
            this.put(transmitter.east(), POWER);
        });
        this.after(12, () -> {
            this.expect("lamp behind a receiver's support", this.isLit(lamp), true);
            this.put(transmitter.east(), AIR);
        });
        this.after(24, () -> {
            this.expect("lamp behind the support of a silent receiver", this.isLit(lamp), false);
            this.put(transmitter.east(), POWER);
        });
        this.after(32, () -> {
            this.expect("lamp behind a receiver's support again", this.isLit(lamp), true);
            this.put(receiver, AIR);
        });
        this.after(44, () ->
            this.expect("lamp once its receiver broke", this.isLit(lamp), false));
    }

    private void tune(BlockPos pos, EnumFacing side, Item item, Vec3d hit) {
        EntityPlayerMP real = this.realPlayer();
        ItemStack before = real.getHeldItemMainhand();
        ItemStack stack = new ItemStack(item);
        real.setHeldItem(EnumHand.MAIN_HAND, stack);
        real.interactionManager.processRightClickBlock(real, this.world, stack, EnumHand.MAIN_HAND,
            pos, side, (float) hit.x, (float) hit.y, (float) hit.z);
        real.setHeldItem(EnumHand.MAIN_HAND, before);
    }

    private EntityPlayerMP realPlayer() {
        return this.world.getMinecraftServer().getPlayerList().getPlayers().get(0);
    }

    /** Create's diodes see a change two ticks after it, and hold a short pulse for two more. */
    private void checkDiodeTiming() {
        BlockPos extender = this.timedDiode(11, AllBlocks.PULSE_EXTENDER.get());
        this.after(20, () -> this.put(extender.north(), POWER));
        this.after(30, () -> this.put(extender.north(), AIR));
        this.expectPowering("extender, held from 20 to 30", extender, 20, 40,
            22, 23, 24, 25, 26, 27, 28, 29, 30, 31, 32);
        this.after(40, () -> this.put(extender.north(), POWER));
        this.after(41, () -> this.put(extender.north(), AIR));
        this.expectPowering("extender, given a pulse at 40", extender, 40, 55, 42, 43, 44);

        BlockPos repeater = this.timedDiode(13, AllBlocks.PULSE_REPEATER.get());
        this.after(20, () -> this.put(repeater.north(), POWER));
        this.after(30, () -> this.put(repeater.north(), AIR));
        this.expectPowering("repeater, held from 20 to 30", repeater, 20, 40, 22, 23);

        BlockPos timer = this.timedDiode(15, AllBlocks.PULSE_TIMER.get());
        this.put(timer.north(), POWER);
        this.after(20, () -> this.put(timer.north(), AIR));
        this.expectPowering("timer, let go at 20", timer, 10, 50, 22, 41, 42);
    }

    private BlockPos timedDiode(int x, Block block) {
        BlockPos diode = this.pos(x, 24, 2);
        this.put(diode.down(), STONE);
        this.put(diode, block.getDefaultState()
            .withProperty(AbstractDiodeBlock.FACING, EnumFacing.NORTH));
        return diode;
    }

    private void expectPowering(String what, BlockPos diode, int from, int to, Integer... wanted) {
        List<Integer> on = new ArrayList<>();
        for (int tick = from; tick < to; tick++) {
            int now = tick;
            this.after(tick, () -> {
                if (this.world.getBlockState(diode).getValue(BrassDiodeBlock.POWERING)) {
                    on.add(now);
                }
            });
        }
        this.after(to, () -> this.expect("ticks on of a pulse " + what, on, List.of(wanted)));
    }

    /** Three columns of three, each part filled, that lose a different tank. */
    private void checkTankSplits() {
        for (int broken = 0; broken < 3; broken++) {
            BlockPos column = this.pos(19 + 2 * broken, 24, 0);
            for (int y = 0; y < 3; y++) {
                this.put(column.up(y), AllBlocks.FLUID_TANK.getDefaultState());
            }
            FluidTankBlockEntity bottom = (FluidTankBlockEntity) this.world.getTileEntity(column);
            bottom.lazyTick();
            bottom.getTank().setFluid(new FluidStack(FluidRegistry.WATER, 14_000));
            this.put(column.up(broken), AIR);

            int gone = broken;
            this.after(20, () -> {
                int[] held = new int[3];
                for (int y = 0; y < 3; y++) {
                    if (this.world.getTileEntity(column.up(y)) instanceof FluidTankBlockEntity tank
                        && tank.isController()) {
                        held[y] = tank.getTank().getFluidAmount();
                    }
                }
                this.expect("water by height without tank " + gone, List.of(held[0], held[1],
                    held[2]), gone == 0 ? List.of(0, 14_000, 0) : gone == 1
                        ? List.of(8000, 0, 6000) : List.of(14_000, 0, 0));
            });
        }
    }

    private void checkBuckets() {
        for (Fluid fluid : new Fluid[] { AllFluids.HONEY, AllFluids.CHOCOLATE }) {
            Item bucket = fluid == AllFluids.HONEY ? AllItems.HONEY_BUCKET.get()
                : AllItems.CHOCOLATE_BUCKET.get();
            int z = fluid == AllFluids.HONEY ? 7 : 9;
            BlockPos spout = this.pos(4, 25, z);
            BlockPos depot = spout.down(2);
            this.put(depot, AllBlocks.DEPOT.getDefaultState());
            BlockPos tank = this.pos(0, 24, z);
            this.put(tank, AllBlocks.FLUID_TANK.getDefaultState());
            this.pour(tank, fluid);
            // A survival player's bucket gets nothing out of a tank.
            this.click(tank, new ItemStack(Items.BUCKET), false);
            this.expect("fluid left in a tank of " + fluid.getName(),
                this.fluids(tank).drain(Fluid.BUCKET_VOLUME, false) != null, true);
            BlockPos basin = this.pos(2, 24, z);
            this.put(basin, AllBlocks.BASIN.getDefaultState());
            ((BasinBlockEntity) this.world.getTileEntity(basin)).acceptOutputs(List.of(),
                List.of(new FluidStack(fluid, Fluid.BUCKET_VOLUME)), false);
            this.fillBucket(basin, bucket);
            this.put(spout, AllBlocks.SPOUT.getDefaultState());
            this.pour(spout, fluid);
            this.fillBucket(spout, bucket);

            this.pour(spout, fluid);
            IItemHandler items = this.world.getTileEntity(depot)
                .getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, EnumFacing.UP);
            items.insertItem(0, new ItemStack(Items.BUCKET), false);
            this.after(60, () -> this.expect("bucket under a spout of " + fluid.getName(),
                items.getStackInSlot(0).getItem(), bucket));
        }
    }

    private void fillBucket(BlockPos pos, Item bucket) {
        this.click(pos, new ItemStack(Items.BUCKET), false);
        this.expect("bucket filled from " + this.name(pos),
            this.player.getHeldItemMainhand().getItem(), bucket);
        this.expect("whether " + this.name(pos) + " gave its fluid to the bucket",
            this.fluids(pos).drain(1, false) == null, true);
    }

    private void pour(BlockPos pos, Fluid fluid) {
        this.fluids(pos).fill(new FluidStack(fluid, Fluid.BUCKET_VOLUME), true);
    }

    private IFluidHandler fluids(BlockPos pos) {
        return this.world.getTileEntity(pos)
            .getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, EnumFacing.UP);
    }

    /** Every heat a burner can have, and then an ore on the far side of a fed one. */
    private void checkFanBurners() {
        BlockPos pos = this.pos(8, 24, 7);
        for (HeatLevel heat : HeatLevel.values()) {
            this.put(pos, AllBlocks.BLAZE_BURNER.getDefaultState()
                .withProperty(BlazeBurnerBlock.HEAT_LEVEL, heat));
            this.expect("a fan over a burner that is " + heat + " blasts",
                FanProcessingType.getAt(this.world, pos) == FanProcessingType.BLASTING,
                heat.isAtLeast(HeatLevel.FADING));
        }
        this.put(pos, AllBlocks.LIT_BLAZE_BURNER.getDefaultState());
        this.expect("a fan over a lit burner blasts",
            FanProcessingType.getAt(this.world, pos) == FanProcessingType.BLASTING, false);
        this.put(pos, AIR);

        BlockPos motor = this.pos(0, 24, 12);
        BlockPos burner = motor.east(2);
        this.put(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.EAST));
        ((CreativeMotorBlockEntity) this.world.getTileEntity(motor)).setGeneratedSpeed(256);
        this.put(motor.east(), AllBlocks.ENCASED_FAN.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.EAST));
        this.put(burner, AllBlocks.BLAZE_BURNER.getDefaultState()
            .withProperty(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.SMOULDERING));
        this.click(burner, new ItemStack(Items.COAL), false);
        for (int x = 3; x <= 5; x++) {
            this.put(motor.east(x).down(), STONE);
        }
        this.put(motor.east(6), STONE);
        BlockPos stream = motor.east(4);
        EntityItem ore = new EntityItem(this.world, stream.getX() + 0.5D, stream.getY(),
            stream.getZ() + 0.5D, new ItemStack(Blocks.IRON_ORE));
        ore.motionX = ore.motionY = ore.motionZ = 0;
        this.world.spawnEntity(ore);
        this.after(40, () -> this.expect("ore behind a fed burner is blasted", ore.getEntityData()
            .getCompoundTag("PromptFanProcessing").getInteger("Type"),
            FanProcessingType.BLASTING.ordinal() + 1));
    }

    /** A source of each fluid with still lava, running lava and falling lava against it. */
    private void checkLavaReactions() {
        for (Fluid fluid : new Fluid[] { AllFluids.HONEY, AllFluids.CHOCOLATE }) {
            BlockPos source = this.pos(fluid == AllFluids.HONEY ? 11 : 16, 24, 10);
            for (EnumFacing side : new EnumFacing[] { EnumFacing.DOWN, EnumFacing.NORTH,
                EnumFacing.SOUTH }) {
                this.put(source.offset(side), STONE);
            }
            for (EnumFacing side : EnumFacing.Plane.HORIZONTAL) {
                this.put(source.up().offset(side), STONE);
            }
            this.put(source, fluid.getBlock().getDefaultState());
            this.put(source.east(), Blocks.LAVA.getDefaultState());
            this.put(source.west(), Blocks.FLOWING_LAVA.getDefaultState()
                .withProperty(BlockLiquid.LEVEL, 2));

            String made = fluid == AllFluids.HONEY ? "prompt:limestone" : "prompt:scoria";
            this.expect("still lava beside " + fluid.getName(), this.name(source.east()),
                "minecraft:obsidian");
            this.expect("running lava beside " + fluid.getName(), this.name(source.west()), made);
            this.put(source.up(), Blocks.FLOWING_LAVA.getDefaultState());
            this.after(80, () -> {
                this.expect("lava falling onto " + fluid.getName(), this.name(source), made);
                this.put(source.up(), STONE);
            });
        }
    }

    private String name(BlockPos pos) {
        return this.world.getBlockState(pos).getBlock().getRegistryName().toString();
    }

    private void checkBurnerBox() {
        for (Block burner : new Block[] { AllBlocks.BLAZE_BURNER.get(),
            AllBlocks.LIT_BLAZE_BURNER.get() }) {
            this.expect("top of " + burner.getRegistryName(),
                burner.getDefaultState().getBoundingBox(this.world, this.plot).maxY, 14 / 16.0D);
        }
        this.expect("item of a lit burner",
            Item.getItemFromBlock(AllBlocks.LIT_BLAZE_BURNER.get()), Items.AIR);
    }

    /** What is drawn fills the box of a bare step, and a straight pipe runs from side to side. */
    private void checkModelBounds() {
        for (IBlockState state : AllBlocks.COPYCAT_STEP.get().getBlockState().getValidStates()) {
            this.expectDrawn(state, state.getBoundingBox(this.world, this.plot));
        }
        IBlockState pipe = AllBlocks.FLUID_PIPE.getDefaultState();
        for (EnumFacing side : EnumFacing.VALUES) {
            Vec3d along = new Vec3d(side.getDirectionVec()).scale(0.25D);
            AxisAlignedBB core = new AxisAlignedBB(0.25D, 0.25D, 0.25D, 0.75D, 0.75D, 0.75D);
            IBlockState arm = pipe.withProperty(FluidPipeBlock.propertyOf(side), true);
            this.expectDrawn(arm, core.expand(along.x, along.y, along.z));
            this.expectDrawn(arm.withProperty(FluidPipeBlock.propertyOf(side.getOpposite()), true),
                core.expand(along.x, along.y, along.z).expand(-along.x, -along.y, -along.z));
        }
    }

    private void expectDrawn(IBlockState state, AxisAlignedBB wanted) {
        IBakedModel model = Minecraft.getMinecraft().getBlockRendererDispatcher()
            .getBlockModelShapes().getModelForState(state);
        List<BakedQuad> quads = new ArrayList<>(model.getQuads(state, null, 0));
        for (EnumFacing side : EnumFacing.VALUES) {
            quads.addAll(model.getQuads(state, side, 0));
        }
        double[] min = { 9, 9, 9 };
        double[] max = { -9, -9, -9 };
        for (BakedQuad quad : quads) {
            int[] data = quad.getVertexData();
            for (int vertex = 0; vertex < 4; vertex++) {
                for (int axis = 0; axis < 3; axis++) {
                    float at = Float.intBitsToFloat(data[vertex * data.length / 4 + axis]);
                    min[axis] = Math.min(min[axis], at);
                    max[axis] = Math.max(max[axis], at);
                }
            }
        }
        AxisAlignedBB drawn = new AxisAlignedBB(min[0], min[1], min[2], max[0], max[1], max[2]);
        if (!drawn.grow(0.001D).intersect(wanted).equals(wanted)
            || !wanted.grow(0.001D).intersect(drawn).equals(drawn)) {
            this.problems.add(state + " is drawn in " + drawn + ", expected " + wanted);
        }
    }

    private void checkPlacard() {
        BlockPos pos = this.pos(10, 24, 17);
        Block placard = AllBlocks.PLACARD.get();
        this.put(pos.north(), STONE);
        this.put(pos, placard.getDefaultState().withProperty(PlacardBlock.FACING, EnumFacing.SOUTH));
        ((PlacardBlockEntity) this.world.getTileEntity(pos))
            .setHeldItem(new ItemStack(Items.EMERALD));

        this.player.inventory.clear();
        ItemStack wrench = new ItemStack(AllItems.WRENCH.get());
        this.player.setHeldItem(EnumHand.MAIN_HAND, wrench);
        this.player.setSneaking(true);
        wrench.onItemUse(this.player, this.world, pos, EnumHand.MAIN_HAND, EnumFacing.SOUTH, 0.5F,
            0.5F, 0.9F);
        this.player.setSneaking(false);
        this.expect("placard gone after a sneaking wrench", this.world.isAirBlock(pos), true);
        this.expect("placards from a sneaking wrench", this.player.inventory.clearMatchingItems(
            Item.getItemFromBlock(placard), -1, -1, null) + this.dropped(pos, placard), 1);
        this.expect("emeralds from a sneaking wrench", this.dropped(pos, Items.EMERALD), 1);
        this.player.inventory.clear();
    }

    private void checkEngineBoxes() {
        for (EnumFacing facing : EnumFacing.VALUES) {
            this.expectHugs(AllBlocks.STEAM_ENGINE.getDefaultState()
                .withProperty(SteamEngineBlock.FACING, facing), facing);
        }
    }

    /** Nine ingots in the middle of a grid five wide, and an ingot taken back by hand. */
    private void checkCrafters() {
        BlockPos chest = this.pos(3, 24, 16);
        this.put(chest, Blocks.CHEST.getDefaultState());
        for (int x = -2; x <= 2; x++) {
            for (int y = 1; y <= 3; y++) {
                BlockPos pos = chest.add(x, y, 0);
                this.put(pos, crafter(x < 0 ? EnumFacing.EAST : x > 0 ? EnumFacing.WEST
                    : EnumFacing.DOWN));
                if (Math.abs(x) < 2) {
                    ((MechanicalCrafterBlockEntity) this.world.getTileEntity(pos)).getInventory()
                        .insertItem(0, new ItemStack(Items.IRON_INGOT), false);
                }
            }
        }
        BlockPos cog = chest.up(4);
        this.put(cog, AllBlocks.COGWHEEL.getDefaultState()
            .withProperty(RotatedPillarKineticBlock.AXIS, EnumFacing.Axis.Z));
        this.put(cog.south(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.NORTH));
        ((CreativeMotorBlockEntity) this.world.getTileEntity(cog.south())).setGeneratedSpeed(256);
        this.after(10, () -> this.put(chest.add(-3, 3, 0), POWER));
        this.after(110, () -> this.expect("crafted from nine ingots in a grid five wide",
            ((TileEntityChest) this.world.getTileEntity(chest)).getStackInSlot(0).getItem(),
            Item.getItemFromBlock(Blocks.IRON_BLOCK)));

        BlockPos lone = this.pos(8, 24, 16);
        this.put(lone, crafter(EnumFacing.DOWN));
        SmartInventory inventory =
            ((MechanicalCrafterBlockEntity) this.world.getTileEntity(lone)).getInventory();
        inventory.insertItem(0, new ItemStack(Items.GOLD_INGOT), false);
        this.player.inventory.clear();
        this.player.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        IBlockState state = this.world.getBlockState(lone);
        state.getBlock().onBlockActivated(this.world, lone, state, this.player, EnumHand.MAIN_HAND,
            EnumFacing.NORTH, 0.5F, 0.5F, 0);
        this.expect("left in a crafter emptied by hand", inventory.getStackInSlot(0).getItem(),
            Items.AIR);
        this.expect("ingots taken out of a crafter", this.player.inventory.clearMatchingItems(
            Items.GOLD_INGOT, -1, -1, null), 1);
    }

    private static IBlockState crafter(EnumFacing target) {
        for (IBlockState state : AllBlocks.MECHANICAL_CRAFTER.get().getBlockState()
            .getValidStates()) {
            if (state.getValue(HorizontalKineticBlock.HORIZONTAL_FACING) == EnumFacing.NORTH
                && MechanicalCrafterBlock.getTargetDirection(state) == target) {
                return state;
            }
        }
        throw new AssertionError("no crafter points " + target);
    }

    private void checkMotor() {
        BlockPos pos = this.pos(12, 24, 16);
        this.put(pos, AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.UP));
        this.after(20, () -> this.expect("speed of a new motor",
            Math.abs(((CreativeMotorBlockEntity) this.world.getTileEntity(pos)).getSpeed()),
            16.0F));
    }

    /** A pipe on every side of a pump that pushes east. */
    private void checkPumpArms() {
        BlockPos pump = this.pos(15, 24, 16);
        this.put(pump, AllBlocks.MECHANICAL_PUMP.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.EAST));
        for (EnumFacing side : EnumFacing.VALUES) {
            BlockPos pos = pump.offset(side);
            this.put(pos, AllBlocks.FLUID_PIPE.getDefaultState());
            this.expect("arm towards a pump from its " + side, this.world.getBlockState(pos)
                .getActualState(this.world, pos)
                .getValue(FluidPipeBlock.propertyOf(side.getOpposite())),
                side.getAxis() == EnumFacing.Axis.X);
        }
    }

    /** Mirrors a stone high above the real player, whose client draws a line to either end. */
    private void checkSymmetryEffect() {
        List<Integer> particles = Collections.synchronizedList(new ArrayList<>());
        BlockPos centre = new BlockPos(this.realPlayer().posX, 60, this.realPlayer().posZ);
        Minecraft minecraft = Minecraft.getMinecraft();
        this.after(10, () -> minecraft.addScheduledTask(() ->
            minecraft.world.addEventListener(listener("spawnParticle", arguments -> {
                if (Math.abs((double) arguments[3] - centre.getY()) < 2) {
                    particles.add((int) arguments[0]);
                }
            }))));
        this.after(15, () -> {
            PlaneMirror mirror = new PlaneMirror(new Vec3d(centre));
            mirror.setOrientation(PlaneMirror.Align.YZ.ordinal());
            ItemStack wand = new ItemStack(AllItems.WAND_OF_SYMMETRY.get());
            SymmetryWandItem.setMirror(wand, mirror);
            SymmetryWandItem.setEnabled(wand, true);
            this.player.inventory.clear();
            this.player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Blocks.STONE));
            this.put(centre.east(6), STONE);
            this.expect("copies of a stone", SymmetryWandItem.apply(this.world, wand, this.player,
                centre.east(6), STONE), List.of(centre.west(6)));
        });
        this.after(40, () -> {
            this.put(centre.east(6), AIR);
            this.put(centre.west(6), AIR);
            this.expect("dust from a mirror to two stones", Collections.frequency(particles,
                EnumParticleTypes.REDSTONE.getParticleID()), 6);
            this.expect("sparks from a mirror to two stones", Collections.frequency(particles,
                EnumParticleTypes.END_ROD.getParticleID()), 4);
        });
    }

    /** Hears one kind of world event. */
    private static IWorldEventListener listener(String event, Consumer<Object[]> action) {
        return (IWorldEventListener) Proxy.newProxyInstance(RedstoneCheck.class.getClassLoader(),
            new Class<?>[] { IWorldEventListener.class }, (proxy, method, arguments) -> {
                if (method.getName().equals(event)) {
                    action.accept(arguments);
                }
                return null;
            });
    }

    /** A chunk unload has to take the cracks off the blocks being broken, and the floor off the lift. */
    private void checkUnloads() {
        BlockPos deployer = this.pos(18, 24, 16);
        BlockPos drill = this.pos(20, 24, 16);
        BlockPos contact = this.pos(22, 24, 16);
        this.put(deployer, AllBlocks.DEPLOYER.getDefaultState());
        this.put(drill, AllBlocks.MECHANICAL_DRILL.getDefaultState());
        this.put(contact, AllBlocks.ELEVATOR_CONTACT.getDefaultState());
        List<BlockPos> cleared = new ArrayList<>();
        this.world.addEventListener(listener("sendBlockBreakProgress", arguments -> {
            if ((int) arguments[2] == -1) {
                cleared.add((BlockPos) arguments[1]);
            }
        }));

        this.after(20, () -> {
            ((DeployerBlockEntity) this.world.getTileEntity(deployer)).getPlayer().breakingPos =
                deployer.up();
            TileEntity breaker = this.world.getTileEntity(drill);
            NBTTagCompound tag = breaker.writeToNBT(new NBTTagCompound());
            tag.setInteger("Progress", 5);
            tag.setTag("Breaking", NBTUtil.createPosTag(drill.up()));
            breaker.readFromNBT(tag);
            ElevatorColumn.ColumnCoords coords =
                ElevatorContactBlock.getColumnCoords(this.world, contact);
            this.expect("a loaded contact has a column",
                ElevatorColumn.get(this.world, coords) != null, true);

            for (BlockPos pos : new BlockPos[] { deployer, drill, contact }) {
                this.world.getTileEntity(pos).onChunkUnload();
            }
            this.expect("cracks cleared by an unloading deployer", cleared.contains(deployer.up()),
                true);
            this.expect("cracks cleared by an unloading drill", cleared.contains(drill.up()), true);
            this.expect("an unloaded contact has a column",
                ElevatorColumn.get(this.world, coords) != null, false);
            for (BlockPos pos : new BlockPos[] { deployer, drill, contact }) {
                this.put(pos, AIR);
            }
        });
    }

    private int received(BlockPos pos) {
        return ((RedstoneLinkBlockEntity) this.world.getTileEntity(pos)).getReceivedSignal();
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

    private void click(BlockPos pos, ItemStack held, boolean sneaking) {
        this.player.setHeldItem(EnumHand.MAIN_HAND, held);
        this.player.setSneaking(sneaking);
        IBlockState state = this.world.getBlockState(pos);
        state.getBlock().onBlockActivated(this.world, pos, state, this.player, EnumHand.MAIN_HAND,
            EnumFacing.UP, 0.5F, 0.5F, 0.5F);
        this.player.setSneaking(false);
    }

    private boolean isLit(BlockPos lamp) {
        return this.world.getBlockState(lamp).getBlock() == Blocks.LIT_REDSTONE_LAMP;
    }

    /** Whether dust draws a line towards that side. */
    private boolean reaches(BlockPos dust, IProperty<?> side) {
        return this.world.getBlockState(dust).getActualState(this.world, dust).getProperties()
            .get(side).toString().equals("side");
    }

    private int strength(BlockPos tube) {
        return ((NixieTubeBlockEntity) this.world.getTileEntity(tube)).getRedstoneStrength();
    }

    private String readSign(BlockPos sign) {
        return ((TileEntitySign) this.world.getTileEntity(sign)).signText[0].getUnformattedText();
    }

    private void fill(BlockPos chest, int slot, ItemStack stack) {
        ((TileEntityChest) this.world.getTileEntity(chest)).setInventorySlotContents(slot, stack);
    }

    private int dropped(BlockPos pos, Block block) {
        return this.dropped(pos, Item.getItemFromBlock(block));
    }

    private int dropped(BlockPos pos, Item item) {
        int total = 0;
        for (EntityItem entity : this.world.getEntitiesWithinAABB(EntityItem.class,
            new AxisAlignedBB(pos).grow(2, 12, 2))) {
            if (entity.getItem().getItem() == item) {
                total += entity.getItem().getCount();
            }
        }
        return total;
    }
}
