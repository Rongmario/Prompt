/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.selfcheck.world;

import com.cleanroommc.lwjgly.LWJGLY;
import com.cleanroommc.lwjgly.rt.Scancodes;
import com.cleanroommc.lwjgly.spi.WindowBridge;
import com.mojang.authlib.GameProfile;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLever;
import net.minecraft.block.BlockRailBase.EnumRailDirection;
import net.minecraft.block.BlockRedstoneComparator;
import net.minecraft.block.BlockRedstoneWire;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.tileentity.TileEntityComparator;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.redstone.RoseQuartzLampBlock;
import zone.rong.prompt.content.redstone.analogLever.AnalogLeverBlock;
import zone.rong.prompt.content.redstone.analogLever.AnalogLeverBlockEntity;
import zone.rong.prompt.content.redstone.deskBell.DeskBellBlock;
import zone.rong.prompt.content.redstone.diodes.AbstractDiodeBlock;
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
import zone.rong.prompt.selfcheck.WorldCheck;

/**
 * Diodes, links, tubes, rails, bells and lamps. Each part builds its own corner of the plot and
 * then flips inputs and reads outputs at fixed ticks after the build.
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
        BlockPos sign = this.linkToSign(tube, EnumFacing.UP);
        this.after(30, () -> {
            ((NixieTubeBlockEntity) this.world.getTileEntity(tube)).displayCustomText("Hi", 0);
            this.expect("sign linked to a tube given text", this.readSign(sign), "Hi");
        });
    }

    private void checkDisplayLink(BlockPos stock, EnumFacing facing) {
        BlockPos chest = stock.offset(facing, -1);
        this.put(chest, Blocks.CHEST.getDefaultState());
        this.put(stock, AllBlocks.THRESHOLD_SWITCH.get().getDefaultState()
            .withProperty(ThresholdSwitchBlock.FACING, facing.getOpposite()));
        BlockPos sign = this.linkToSign(stock, facing);
        this.after(30, () -> {
            for (int slot = 0; slot < 14; slot++) {
                this.fill(chest, slot, new ItemStack(Blocks.COBBLESTONE, 64));
            }
        });
        // The switch counts every ten ticks and the link looks by itself every hundred.
        this.after(48, () -> this.expect("sign linked " + facing + " of a half full switch",
            this.readSign(sign), "51%"));
    }

    /** Puts a link on the source and a sign in front of it, and starts it reading. */
    private BlockPos linkToSign(BlockPos source, EnumFacing facing) {
        BlockPos link = source.offset(facing);
        BlockPos sign = link.offset(facing, facing == EnumFacing.UP ? 2 : 1);
        this.put(link, AllBlocks.DISPLAY_LINK.get().getDefaultState()
            .withProperty(DisplayLinkBlock.FACING, facing));
        this.put(sign.down(), STONE);
        this.put(sign, Blocks.STANDING_SIGN.getDefaultState());
        this.after(20, () -> ((DisplayLinkBlockEntity) this.world.getTileEntity(link))
            .cycleSource(this.player));
        return sign;
    }

    private void checkObservers() {
        BlockPos chest = this.pos(4, 1, 11);
        this.put(chest, Blocks.CHEST.getDefaultState());
        this.fill(chest, 0, new ItemStack(Items.IRON_INGOT, 5));
        this.fill(chest, 1, new ItemStack(Blocks.COBBLESTONE, 7));
        this.observe(chest.east(), Items.IRON_INGOT);
        BlockPos sign = this.linkToSign(chest.east(), EnumFacing.EAST);
        this.after(40, () -> this.expect("sign linked to an observer filtered for iron",
            this.readSign(sign), "5"));

        BlockPos spawner = this.pos(4, 1, 13);
        this.put(spawner, Blocks.MOB_SPAWNER.getDefaultState());
        this.observe(spawner.east(), Item.getItemFromBlock(Blocks.MOB_SPAWNER));
        this.after(40, () -> this.expect("observer of a mob spawner powered", this.world
            .getBlockState(spawner.east()).getValue(SmartObserverBlock.POWERED), true));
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

        BlockPos fed = this.pos(20, 0, 17);
        this.put(fed, dark.withProperty(RoseQuartzLampBlock.POWERED, true));
        this.put(fed.up(), Blocks.LEVER.getDefaultState()
            .withProperty(BlockLever.FACING, BlockLever.EnumOrientation.UP_Z)
            .withProperty(BlockLever.POWERED, true));
        this.expect("power through a dark lamp",
            this.world.getRedstonePower(fed, EnumFacing.EAST), 0);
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
        this.bindReceiver(this.forward, Items.IRON_INGOT, controller);
        this.bindReceiver(this.back, Items.GOLD_INGOT, controller);

        ItemStack bound = controller.copy();
        EntityPlayer real = this.world.getMinecraftServer().getPlayerList().getPlayers().get(0);
        this.after(10, () -> real.setHeldItem(EnumHand.OFF_HAND, bound));

        this.player.setHeldItem(EnumHand.MAIN_HAND, controller);
        this.player.setSneaking(true);
        controller.useItemRightClick(this.world, this.player, EnumHand.MAIN_HAND);
        this.player.setSneaking(false);
        this.expect("name of a cleared controller", controller.getDisplayName(), "Remote");
        this.expect("bindings left on a cleared controller",
            controller.hasTagCompound() && controller.getTagCompound().hasKey("Frequencies"),
            false);
    }

    private void bindReceiver(BlockPos pos, Item frequency, ItemStack controller) {
        this.put(pos, AllBlocks.REDSTONE_LINK.get().getDefaultState()
            .withProperty(RedstoneLinkBlock.RECEIVER, true));
        ((RedstoneLinkBlockEntity) this.world.getTileEntity(pos))
            .tuneTo(this.player, new ItemStack(frequency), false);
        this.player.setHeldItem(EnumHand.MAIN_HAND, controller);
        this.player.setSneaking(false);
        controller.getItem().onItemUseFirst(this.player, this.world, pos, EnumFacing.UP, 0.5F, 0.5F,
            0.5F, EnumHand.MAIN_HAND);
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
        this.world.getMinecraftServer().getPlayerList().getPlayers().get(0)
            .setHeldItem(EnumHand.OFF_HAND, ItemStack.EMPTY);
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
        int total = 0;
        for (EntityItem entity : this.world.getEntitiesWithinAABB(EntityItem.class,
            new AxisAlignedBB(pos).grow(2, 12, 2))) {
            if (entity.getItem().getItem() == Item.getItemFromBlock(block)) {
                total += entity.getItem().getCount();
            }
        }
        return total;
    }
}
