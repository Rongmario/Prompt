/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck;

import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.block.BlockDoor;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.vecmath.Matrix4f;
import javax.vecmath.Point3f;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.render.BufferSource;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import net.minecraft.block.Block;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.item.Item;
import zone.rong.prompt.AllItems;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumHand;
import net.minecraft.item.EnumDyeColor;
import zone.rong.prompt.content.equipment.extendoGrip.ExtendoGripItem;
import zone.rong.prompt.client.ClipboardScreen;
import zone.rong.prompt.client.ToolboxScreen;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.nbt.NBTTagCompound;
import zone.rong.prompt.content.equipment.clipboard.ClipboardBlock;
import zone.rong.prompt.content.equipment.clipboard.ClipboardBlockEntity;
import zone.rong.prompt.content.equipment.clipboard.ClipboardEditPacket;
import zone.rong.prompt.content.equipment.clipboard.ClipboardEntry;
import zone.rong.prompt.content.equipment.toolbox.ToolboxBlockEntity;
import zone.rong.prompt.content.equipment.toolbox.ToolboxContainer;
import zone.rong.prompt.content.equipment.toolbox.ToolboxHandler;
import zone.rong.prompt.content.equipment.goggles.IHaveGoggleInformation;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import net.minecraft.client.renderer.BlockModelShapes;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.translation.LanguageMap;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.client.lang.PromptLangLoader;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.content.kinetics.belt.BeltBlockEntity;
import zone.rong.prompt.content.kinetics.belt.item.BeltConnectorItem;
import zone.rong.prompt.content.kinetics.belt.transport.BeltInventory;
import zone.rong.prompt.content.kinetics.belt.transport.TransportedItemStack;
import zone.rong.prompt.content.kinetics.chainDrive.ChainDriveBlock.Part;
import zone.rong.prompt.content.kinetics.chainDrive.ChainDriveBlockEntity;
import zone.rong.prompt.content.kinetics.waterwheel.WaterWheelBlockEntity;
import zone.rong.prompt.content.kinetics.simpleRelays.encased.EncasedCogwheelBlock;
import zone.rong.prompt.selfcheck.world.RelayRenderingCheck;
import org.lwjgl.input.Keyboard;
import zone.rong.imaginebreaker.Index;
import zone.rong.prompt.client.ScheduleScreen;
import zone.rong.prompt.content.trains.schedule.Schedule;
import zone.rong.prompt.content.trains.schedule.ScheduleEntry;
import zone.rong.prompt.content.trains.schedule.condition.ScheduledDelay;
import zone.rong.prompt.content.trains.schedule.destination.DestinationInstruction;
import zone.rong.prompt.foundation.gui.AllGuiTextures;

/**
 * Drives a client through a flat world, builds one kinetic chain and reads the speeds back.
 *
 * <p>{@code RotationPropagator} and {@code KineticNetwork} only run against a real world, so they
 * cannot be covered by the headless checks. This runs the whole thing for real instead, and also
 * puts the renderers in front of a camera, which is the only way the batched draw path gets
 * watched. Enable it with {@code -Dprompt.worldcheck=true}.
 *
 * <p>Speeds are asserted against the motor's own, not against literals, because the sign the motor
 * produces depends on which way it faces.
 */
@SideOnly(Side.CLIENT)
public final class WorldSelfCheck {

    public static final String PROPERTY = "prompt.worldcheck";

    private static final Logger LOGGER = LogManager.getLogger("PromptWorldCheck");

    private static final String WORLD = "prompt-worldcheck";

    private static final BlockPos MOTOR = new BlockPos(0, 5, 0);

    private static final BlockPos CHAIN = new BlockPos(4, 5, 2);

    private static final BlockPos TOOLBOX = new BlockPos(0, 5, -8);

    private static final BlockPos CLIPBOARD = new BlockPos(4, 5, -8);

    /** The start of the belt run, which is also where its driving shaft was. */
    private static final BlockPos BELT = new BlockPos(0, 5, -3);

    private static final int BELT_LENGTH = 5;

    private static final BlockPos WHEEL = new BlockPos(0, 5, 8);

    private static final BlockPos OUTLINES = new BlockPos(-8, 30, 0);

    private static final double CAMERA_X = 3.5D;

    private static final double CAMERA_Y = 7.0D;

    private static final double CAMERA_Z = 10.0D;

    // The belt sits behind the chain rig from the first camera, so it gets a shot of its own.
    private static final double BELT_CAMERA_X = 2.5D;

    private static final double BELT_CAMERA_Y = 7.0D;

    private static final double BELT_CAMERA_Z = -8.0D;

    // The wheel spins around X, so its face only reads from along that axis, and from the bank
    // the stream does not spill over, since water in front of it writes depth.
    private static final double WHEEL_CAMERA_X = -4.0D;

    private static final double WHEEL_CAMERA_Y = 6.2D;

    private static final double WHEEL_CAMERA_Z = 8.5D;

    private enum Phase { MENU, LOADING, MOVING, BUILDING, SETTLING, LOADING_BELT, RIDING, READING,
        FRAMING, SHOOTING, SHOOTING_BELT, SHOOTING_WHEEL, SHOOTING_RELAYS,
        RIDING_TURNTABLE, SHOOTING_GOGGLES, AIMING_OUTLINES, SHOOTING_TOOLBOX, SHOOTING_CLIPBOARD,
        SHOOTING_SCHEDULE, SHOOTING_RECIPES, DONE }

    private static Phase phase = Phase.MENU;

    private static int ticksInPhase;

    private static long verticesAtFraming;

    private static Schedule scheduled;

    /** Both threads report here. */
    private static final List<String> FAILURES = Collections.synchronizedList(new ArrayList<>());

    private WorldSelfCheck() {}

    public static boolean enabled() {
        return Boolean.getBoolean(PROPERTY);
    }

    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        ticksInPhase++;
        Minecraft mc = Minecraft.getMinecraft();
        // An unattended window can lose focus, and a paused single player world stops ticking,
        // which would read every component as stopped.
        mc.gameSettings.pauseOnLostFocus = false;
        switch (phase) {
            case MENU -> menu(mc);
            case LOADING -> loading(mc);
            case MOVING -> moving(mc);
            case BUILDING -> building(mc);
            case SETTLING -> settling();
            case LOADING_BELT -> loadingBelt(mc);
            case RIDING -> riding();
            case READING -> reading(mc);
            case FRAMING -> framing(mc);
            case SHOOTING -> shooting(mc);
            case SHOOTING_BELT -> shootingBelt(mc);
            case SHOOTING_WHEEL -> shootingWheel(mc);
            case SHOOTING_RELAYS -> shootingRelays(mc);
            case RIDING_TURNTABLE -> ridingTurntable(mc);
            case SHOOTING_GOGGLES -> shootingGoggles(mc);
            case AIMING_OUTLINES -> aimingOutlines(mc);
            case SHOOTING_TOOLBOX -> shootingToolbox(mc);
            case SHOOTING_CLIPBOARD -> shootingClipboard(mc);
            case SHOOTING_SCHEDULE -> shootingSchedule(mc);
            case SHOOTING_RECIPES -> shootingRecipes(mc);
            case DONE -> { }
        }
    }

    private static void advance(Phase next) {
        phase = next;
        ticksInPhase = 0;
    }

    private static void menu(Minecraft mc) {
        if (!(mc.currentScreen instanceof GuiMainMenu) || ticksInPhase < 20) {
            return;
        }
        LOGGER.info("creating a fresh flat world");
        mc.getSaveLoader().deleteWorldDirectory(WORLD);
        WorldSettings settings =
            new WorldSettings(0L, GameType.CREATIVE, false, false, WorldType.FLAT).enableCommands();
        mc.launchIntegratedServer(WORLD, WORLD, settings);
        advance(Phase.LOADING);
    }

    private static void loading(Minecraft mc) {
        if (server(mc) == null || mc.world == null || mc.player == null) {
            abortIfStuck("world never loaded");
            return;
        }
        advance(Phase.MOVING);
    }

    /**
     * A flat world's spawn is nowhere near the origin, and a client is only sent the chunks it is
     * standing near, so the player has to be moved before anything is built.
     */
    private static void moving(Minecraft mc) {
        MinecraftServer server = server(mc);
        if (server == null) {
            return;
        }
        if (ticksInPhase == 1) {
            server.addScheduledTask(() -> {
                for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
                    player.capabilities.isFlying = true;
                    player.setPositionAndUpdate(CAMERA_X, CAMERA_Y, CAMERA_Z);
                }
            });
            return;
        }
        if (ticksInPhase >= 60) {
            advance(Phase.BUILDING);
        }
    }

    /**
     * Everything that touches the world runs on the server thread, because the integrated server
     * is a thread of its own and a block placed from the client thread races its tick.
     */
    private static void building(Minecraft mc) {
        MinecraftServer server = server(mc);
        if (server == null) {
            return;
        }
        advance(Phase.SETTLING);
        server.addScheduledTask(() -> WorldChecks.guard("world self-check", FAILURES, () -> {
            WorldServer world = server.getWorld(0);
            world.setWorldTime(6000L);
            // A wandering animal is nothing to do with this check, and Vanillin's horse visual
            // throws when one comes into range.
            world.getGameRules().setOrCreateGameRule("doMobSpawning", "false");
            world.getEntities(net.minecraft.entity.passive.EntityAnimal.class, animal -> true)
                .forEach(net.minecraft.entity.Entity::setDead);

            place(world, MOTOR, AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .withProperty(DirectionalKineticBlock.FACING, EnumFacing.EAST));
            place(world, MOTOR.east(1), shaft(EnumFacing.Axis.X));
            place(world, MOTOR.east(2), axis(AllBlocks.ANDESITE_ENCASED_SHAFT.getDefaultState(),
                EnumFacing.Axis.X));
            place(world, MOTOR.east(3), shaft(EnumFacing.Axis.X));
            place(world, MOTOR.east(4), axis(AllBlocks.GEARBOX.getDefaultState(), EnumFacing.Axis.Y));
            place(world, MOTOR.east(5), shaft(EnumFacing.Axis.X));
            place(world, MOTOR.east(4).south(), shaft(EnumFacing.Axis.Z));
            place(world, MOTOR.east(6), axis(AllBlocks.COGWHEEL.getDefaultState(), EnumFacing.Axis.X));
            place(world, MOTOR.east(6).up(), axis(AllBlocks.COGWHEEL.getDefaultState(), EnumFacing.Axis.X));
            place(world, MOTOR.east(6).up(2), encasedCog(EnumFacing.Axis.X));

            // A chain row climbing off the gearbox's side shaft, with a gearshift on top and a
            // redstone block feeding it full signal.
            place(world, CHAIN, axis(AllBlocks.ENCASED_CHAIN_DRIVE.getDefaultState(), EnumFacing.Axis.Z));
            place(world, CHAIN.up(1), axis(AllBlocks.ENCASED_CHAIN_DRIVE.getDefaultState(),
                EnumFacing.Axis.Z));
            place(world, CHAIN.up(2), axis(AllBlocks.ENCASED_CHAIN_DRIVE.getDefaultState(),
                EnumFacing.Axis.Z));
            place(world, CHAIN.up(3), axis(AllBlocks.ADJUSTABLE_CHAIN_GEARSHIFT.getDefaultState(),
                EnumFacing.Axis.Z));
            place(world, CHAIN.up(3).east(), Blocks.REDSTONE_BLOCK.getDefaultState());

            // A belt run between two shafts, walled in at both ends so a carried item has to stop
            // rather than fall off, whichever way the run turns out to travel.
            place(world, BELT.north(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .withProperty(DirectionalKineticBlock.FACING, EnumFacing.SOUTH));
            place(world, BELT, shaft(EnumFacing.Axis.Z));
            place(world, BELT.east(BELT_LENGTH - 1), shaft(EnumFacing.Axis.Z));
            BeltConnectorItem.createBelts(world, BELT, BELT.east(BELT_LENGTH - 1));
            place(world, BELT.east(-1), Blocks.STONE.getDefaultState());
            place(world, BELT.east(BELT_LENGTH), Blocks.STONE.getDefaultState());

            // A water wheel sunk into a stream bed, which is the build Create's own wheel wants.
            // Only flow over the top rim is tangential to the wheel, so the bed is walled in to
            // keep the stream in one line and the other three rims dry.
            place(world, WHEEL, AllBlocks.WATER_WHEEL.getDefaultState()
                .withProperty(DirectionalKineticBlock.FACING, EnumFacing.EAST));
            for (int z = -3; z <= 2; z++) {
                BlockPos bed = WHEEL.south(z);
                if (z != 0) {
                    place(world, bed, Blocks.STONE.getDefaultState());
                }
                // Flow along the wheel's own axis cannot turn it, so the bank over the wheel is
                // only closed on one side. The stream spills off the other, which leaves the
                // wheel's face clear to look at.
                place(world, bed.up().east(), Blocks.STONE.getDefaultState());
                if (z < 0) {
                    place(world, bed.up().west(), Blocks.STONE.getDefaultState());
                }
            }
            // Walls the stream in at its head so it can only run south, over the wheel.
            place(world, WHEEL.up().north(3), Blocks.STONE.getDefaultState());
            // Flowing water rather than still, because a static source only spreads once something
            // schedules it a tick and nothing here would.
            place(world, WHEEL.up().north(2), Blocks.FLOWING_WATER.getDefaultState());

            MachinesWorldSelfCheck.build(world);
            WorldChecks.build(world, FAILURES);

            LOGGER.info("built the chain in dim {}, server sees {} at the motor",
                world.provider.getDimension(), world.getBlockState(MOTOR));
        }));
    }

    private static void settling() {
        if (ticksInPhase >= 60) {
            advance(Phase.LOADING_BELT);
        }
    }

    /**
     * Puts one item on the middle of the belt through the segment's own item handler, which is the
     * same path a hopper would take.
     */
    private static void loadingBelt(Minecraft mc) {
        MinecraftServer server = server(mc);
        if (server == null) {
            return;
        }
        advance(Phase.RIDING);
        server.addScheduledTask(() -> WorldChecks.guard("world self-check", FAILURES, () -> {
            WorldServer world = server.getWorld(0);
            BlockPos middle = BELT.east(BELT_LENGTH / 2);
            TileEntity blockEntity = world.getTileEntity(middle);
            if (!(blockEntity instanceof BeltBlockEntity belt)) {
                FAILURES.add("no belt block entity at " + middle);
                return;
            }
            IItemHandler handler =
                belt.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, EnumFacing.UP);
            if (handler == null) {
                FAILURES.add("the belt segment at " + middle + " exposed no item handler");
                return;
            }
            ItemStack remainder = handler.insertItem(0, new ItemStack(Items.IRON_INGOT), false);
            if (!remainder.isEmpty()) {
                FAILURES.add("the belt refused an item inserted into segment " + belt.index);
                return;
            }
            LOGGER.info("put an iron ingot onto belt segment {}", belt.index);
        }));
    }

    private static void riding() {
        if (ticksInPhase >= 80) {
            advance(Phase.READING);
        }
    }

    private static void reading(Minecraft mc) {
        MinecraftServer server = server(mc);
        if (server == null) {
            return;
        }
        advance(Phase.FRAMING);
        server.addScheduledTask(() -> WorldChecks.guard("world self-check", FAILURES, () -> {
            WorldServer world = server.getWorld(0);
            float motor = speed(world, MOTOR);
            LOGGER.info("motor speed {}", motor);
            if (motor == 0) {
                FAILURES.add("the motor produced no speed at all");
            }

            expect(world, MOTOR.east(1), motor, "shaft next to the motor");
            expect(world, MOTOR.east(2), motor, "andesite encased shaft");
            expect(world, MOTOR.east(3), motor, "shaft past the encased shaft");
            // A gearbox reverses a through connection and keeps the sign across a turn, so the two
            // shafts leaving it must disagree.
            expect(world, MOTOR.east(5), -motor, "shaft straight through the gearbox");
            expect(world, MOTOR.east(4).south(), motor, "shaft turned by the gearbox");
            expect(world, MOTOR.east(6), -motor, "cogwheel on the end of the shaft");
            expect(world, MOTOR.east(6).up(), motor, "cogwheel meshed with the first");
            expect(world, MOTOR.east(6).up(2), -motor, "andesite encased cogwheel meshed above");

            expect(world, CHAIN, motor, "chain drive on the end of the side shaft");
            expect(world, CHAIN.up(1), motor, "chain drive one above in the row");
            expect(world, CHAIN.up(2), motor, "chain drive two above in the row");
            // Signal 15 stretches the chain to a ratio of two, so the gearshift turns half as fast
            // as the row driving it.
            expect(world, CHAIN.up(3), motor / 2, "chain gearshift at full signal");

            readBelt(world);
            expectRow(world, CHAIN, Part.START, "bottom of the chain row");
            expectRow(world, CHAIN.up(1), Part.MIDDLE, "middle of the chain row");
            expectRow(world, CHAIN.up(2), Part.MIDDLE, "second middle of the chain row");
            expectRow(world, CHAIN.up(3), Part.END, "top of the chain row");
            readWaterWheel(world);
            checkWrench(world);
            checkEquipment(world);
            checkToolbox(world);
            checkClipboard(world);
            MachinesWorldSelfCheck.read(world, FAILURES);
            WorldChecks.read(world, FAILURES);
        }));
    }

    /**
     * A clipboard should keep what is written on it through block and item, and say on its model
     * whether anything is written at all.
     */
    private static void checkClipboard(WorldServer world) {
        world.setBlockState(CLIPBOARD.north(), Blocks.STONE.getDefaultState());
        world.setBlockState(CLIPBOARD, AllBlocks.CLIPBOARD.get().getDefaultState()
            .withProperty(ClipboardBlock.FACE, ClipboardBlock.Face.WALL)
            .withProperty(ClipboardBlock.FACING, EnumFacing.SOUTH));
        if (!(world.getTileEntity(CLIPBOARD) instanceof ClipboardBlockEntity board)) {
            FAILURES.add("no clipboard block entity at " + CLIPBOARD);
            return;
        }

        List<List<ClipboardEntry>> pages = new ArrayList<>();
        pages.add(new ArrayList<>(Arrays.asList(new ClipboardEntry(false, "haul andesite"),
            new ClipboardEntry(true, "lay track"))));
        NBTTagCompound data = new NBTTagCompound();
        ClipboardEntry.writePages(data, pages);

        EntityPlayerMP player = world.getMinecraftServer().getPlayerList().getPlayers().get(0);
        player.setPositionAndUpdate(CLIPBOARD.getX() + 0.5D, CLIPBOARD.getY(),
            CLIPBOARD.getZ() + 2.5D);
        new ClipboardEditPacket(player.inventory.currentItem, CLIPBOARD, data).handle(player);

        if (!world.getBlockState(CLIPBOARD).getActualState(world, CLIPBOARD)
            .getValue(ClipboardBlock.WRITTEN)) {
            FAILURES.add("the clipboard does not show as written after being written on");
        }

        ItemStack taken = board.toItem(new ItemStack(AllBlocks.CLIPBOARD.get()));
        List<List<ClipboardEntry>> read = ClipboardEntry.readPages(taken);
        if (read.size() != 1 || read.get(0).size() != 2) {
            FAILURES.add("the clipboard item came back with " + read.size() + " pages");
            return;
        }
        ClipboardEntry second = read.get(0).get(1);
        LOGGER.info("the clipboard item reads '{}' and '{}', the second {}",
            read.get(0).get(0).text, second.text, second.checked ? "ticked" : "unticked");
        if (!second.checked || !"lay track".equals(second.text)) {
            FAILURES.add("the clipboard lost what was written on it");
        }
    }

    /**
     * A toolbox should take an item into one compartment, keep a borrowed hotbar slot stocked and
     * take the rest back when the player gives it up.
     */
    private static void checkToolbox(WorldServer world) {
        world.setBlockState(TOOLBOX, AllBlocks.toolbox(EnumDyeColor.RED).get().getDefaultState());
        if (!(world.getTileEntity(TOOLBOX) instanceof ToolboxBlockEntity toolbox)) {
            FAILURES.add("no toolbox block entity at " + TOOLBOX);
            return;
        }

        ItemStack cobble = new ItemStack(Blocks.COBBLESTONE, 20);
        ItemStack left = toolbox.inventory.distributeToCompartment(cobble, 0, false);
        toolbox.inventory.settle(0);
        LOGGER.info("the toolbox took {} cobblestone and filters on {}", 20 - left.getCount(),
            toolbox.inventory.filters.get(0).getItem().getRegistryName());
        if (!left.isEmpty()) {
            FAILURES.add("the toolbox turned away " + left.getCount() + " cobblestone");
        }

        ItemStack dirt = new ItemStack(Blocks.DIRT, 1);
        if (toolbox.inventory.distributeToCompartment(dirt, 0, true).isEmpty()) {
            FAILURES.add("the toolbox let dirt into a compartment holding cobblestone");
        }

        EntityPlayerMP player = world.getMinecraftServer().getPlayerList().getPlayers().get(0);
        player.setPositionAndUpdate(TOOLBOX.getX() + 0.5D, TOOLBOX.getY() + 1.0D,
            TOOLBOX.getZ() + 1.5D);
        player.inventory.currentItem = 0;
        player.inventory.setInventorySlotContents(0, ItemStack.EMPTY);

        ToolboxHandler.equip(player, 0, TOOLBOX, 0);
        toolbox.connectPlayer(0, player, 0);
        toolbox.tick();

        ItemStack borrowed = player.inventory.getStackInSlot(0);
        LOGGER.info("the player borrowed {} of {}", borrowed.getCount(),
            borrowed.isEmpty() ? "nothing" : borrowed.getItem().getRegistryName());
        if (borrowed.getCount() != 20) {
            FAILURES.add("the toolbox lent " + borrowed.getCount() + " cobblestone, expected 20");
        }

        ToolboxHandler.unequip(player, 0, false);
        LOGGER.info("after giving it back the toolbox holds {} and the player {}",
            toolbox.inventory.getStackInSlot(0).getCount(),
            player.inventory.getStackInSlot(0).getCount());
        if (!player.inventory.getStackInSlot(0).isEmpty()) {
            FAILURES.add("the player kept " + player.inventory.getStackInSlot(0).getCount()
                + " cobblestone after giving the compartment back");
        }
    }

    /**
     * An extendo grip should reach further, and tree fertilizer should leave a tree behind.
     */
    private static void checkEquipment(WorldServer world) {
        EntityPlayerMP player = world.getMinecraftServer().getPlayerList().getPlayers().get(0);
        IAttributeInstance reach = player.getAttributeMap()
            .getAttributeInstance(EntityPlayer.REACH_DISTANCE);
        double plain = reach.getAttributeValue();

        player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(AllItems.EXTENDO_GRIP.get()));
        ExtendoGripItem.onPlayerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
        double extended = reach.getAttributeValue();
        LOGGER.info("the player reaches {} blocks, {} with the grip", plain, extended);
        if (extended - plain != 3.0D) {
            FAILURES.add("the extendo grip added " + (extended - plain) + " blocks of reach");
        }

        player.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        ExtendoGripItem.onPlayerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
        if (reach.getAttributeValue() != plain) {
            FAILURES.add("the grip's reach stayed after it left the player's hand");
        }

        BlockPos sapling = MOTOR.north(4);
        world.setBlockState(sapling.down(), Blocks.DIRT.getDefaultState());
        world.setBlockState(sapling, Blocks.SAPLING.getDefaultState());
        player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(AllItems.TREE_FERTILIZER.get()));
        AllItems.TREE_FERTILIZER.get().onItemUse(player, world, sapling, EnumHand.MAIN_HAND,
            EnumFacing.UP, 0.5F, 0.5F, 0.5F);
        Block grown = world.getBlockState(sapling).getBlock();
        LOGGER.info("the fertilized sapling turned into {}", grown.getRegistryName());
        if (grown == Blocks.SAPLING) {
            FAILURES.add("the tree fertilizer left the sapling standing");
        }
        player.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
    }

    /**
     * A wrench should turn a shaft off its axis, and take it away when the player sneaks.
     */
    private static void checkWrench(WorldServer world) {
        BlockPos pos = MOTOR.up(4);
        IBlockState shaft = AllBlocks.SHAFT.get().getDefaultState()
            .withProperty(RotatedPillarKineticBlock.AXIS, EnumFacing.Axis.Y);
        world.setBlockState(pos, shaft);

        IWrenchable wrenchable = (IWrenchable) shaft.getBlock();
        wrenchable.onWrenched(world.getBlockState(pos), world, pos, EnumFacing.EAST, null);
        EnumFacing.Axis turned = world.getBlockState(pos).getValue(RotatedPillarKineticBlock.AXIS);
        LOGGER.info("the wrench turned the shaft from {} to {}", EnumFacing.Axis.Y, turned);
        if (turned == EnumFacing.Axis.Y) {
            FAILURES.add("the wrench left the shaft on its own axis");
        }

        EntityPlayerMP player = world.getMinecraftServer().getPlayerList().getPlayers().get(0);
        player.setGameType(net.minecraft.world.GameType.SURVIVAL);
        player.inventory.clear();
        wrenchable.onSneakWrenched(world.getBlockState(pos), world, pos, player);
        boolean gone = world.isAirBlock(pos);
        boolean picked = player.inventory.hasItemStack(
            new ItemStack(Item.getItemFromBlock(AllBlocks.SHAFT.get())));
        LOGGER.info("the sneaking wrench left air {} and handed the shaft back {}", gone, picked);
        if (!gone) {
            FAILURES.add("the sneaking wrench left the shaft in place");
        }
        if (!picked) {
            FAILURES.add("the sneaking wrench dropped the shaft instead of handing it over");
        }
        player.setGameType(net.minecraft.world.GameType.CREATIVE);
    }

    /**
     * Puts the camera on the chain so the renderers actually draw it, and hides the HUD so the
     * screenshot is only the world.
     */
    private static void framing(Minecraft mc) {
        if (ticksInPhase < 10) {
            return;
        }
        MinecraftServer server = server(mc);
        if (server != null) {
            server.addScheduledTask(() -> {
                for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
                    player.capabilities.isFlying = true;
                    player.setPositionAndUpdate(CAMERA_X, CAMERA_Y, CAMERA_Z);
                }
            });
        }
        mc.player.capabilities.isFlying = true;
        mc.gameSettings.hideGUI = true;
        aim(mc);
        verticesAtFraming = BufferSource.verticesDrawn;
        LOGGER.info("client sees {} at the motor", mc.world.getBlockState(MOTOR));
        // The camera jumped hundreds of blocks to get here, so the terrain renderer is rebuilt
        // rather than left to catch up on its own.
        mc.renderGlobal.loadRenderers();
        advance(Phase.SHOOTING);
    }

    private static void shooting(Minecraft mc) {
        // Something downstream resets the player's rotation, so it is re-aimed every tick until
        // the frame is taken rather than once.
        aim(mc);
        // A tick runs before the frame it belongs to, so the buffer only holds the framed view a
        // few ticks later.
        if (ticksInPhase < 60) {
            return;
        }
        long vertices = BufferSource.verticesDrawn - verticesAtFraming;
        LOGGER.info("the batched buffer source uploaded {} vertices while the chain was on screen",
            vertices);
        if (vertices == 0) {
            FAILURES.add("the block entity renderers drew nothing");
        }
        ScreenShotHelper.saveScreenshot(mc.gameDir, "prompt-worldcheck.png", mc.displayWidth,
            mc.displayHeight, mc.getFramebuffer());
        LOGGER.info("saved screenshots/prompt-worldcheck.png");
        advance(Phase.SHOOTING_BELT);
    }

    /**
     * A second shot of the belt run on its own, from the far side, where nothing else is in the
     * way.
     */
    private static void shootingBelt(Minecraft mc) {
        aimBelt(mc);
        if (ticksInPhase == 1) {
            MinecraftServer server = server(mc);
            if (server != null) {
                for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
                    player.setPositionAndUpdate(BELT_CAMERA_X, BELT_CAMERA_Y, BELT_CAMERA_Z);
                }
            }
            mc.renderGlobal.loadRenderers();
        }
        if (ticksInPhase < 60) {
            return;
        }
        ScreenShotHelper.saveScreenshot(mc.gameDir, "prompt-worldcheck-belt.png", mc.displayWidth,
            mc.displayHeight, mc.getFramebuffer());
        LOGGER.info("saved screenshots/prompt-worldcheck-belt.png");
        advance(Phase.SHOOTING_WHEEL);
    }

    /**
     * A third shot of the water wheel, seen along its axis.
     */
    private static void shootingWheel(Minecraft mc) {
        aimAt(mc, WHEEL_CAMERA_X, WHEEL_CAMERA_Y, WHEEL_CAMERA_Z, 270.0F, 5.0F);
        if (ticksInPhase == 1) {
            MinecraftServer server = server(mc);
            if (server != null) {
                for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
                    player.setPositionAndUpdate(WHEEL_CAMERA_X, WHEEL_CAMERA_Y, WHEEL_CAMERA_Z);
                }
            }
            mc.renderGlobal.loadRenderers();
        }
        if (ticksInPhase < 60) {
            return;
        }
        ScreenShotHelper.saveScreenshot(mc.gameDir, "prompt-worldcheck-wheel.png", mc.displayWidth,
            mc.displayHeight, mc.getFramebuffer());
        LOGGER.info("saved screenshots/prompt-worldcheck-wheel.png");
        advance(Phase.SHOOTING_RELAYS);
    }

    /** Two shots of the relay train a few ticks apart, so every part can be seen to have turned. */
    private static void shootingRelays(Minecraft mc) {
        double x = RelayRenderingCheck.front.getX() + 0.5D;
        double y = RelayRenderingCheck.front.getY() + 3.0D;
        double z = RelayRenderingCheck.front.getZ() + 0.5D;
        aimAt(mc, x, y, z, 180.0F, 20.0F);
        if (ticksInPhase == 1) {
            MinecraftServer server = server(mc);
            if (server != null) {
                for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
                    player.setPositionAndUpdate(x, y, z);
                }
            }
            mc.renderGlobal.loadRenderers();
        }
        if (ticksInPhase == 80 || ticksInPhase == 83) {
            String name = "prompt-worldcheck-relays-" + (ticksInPhase == 80 ? 1 : 2) + ".png";
            ScreenShotHelper.saveScreenshot(mc.gameDir, name, mc.displayWidth, mc.displayHeight,
                mc.getFramebuffer());
            LOGGER.info("saved screenshots/{}", name);
        }
        if (ticksInPhase == 80) {
            WorldChecks.guard("the relay renderers", FAILURES,
                () -> RelayRenderingCheck.readClient(FAILURES));
        }
        if (ticksInPhase > 83) {
            advance(Phase.RIDING_TURNTABLE);
        }
    }

    /** Stands the player in the middle of a turntable, which should turn their view. */
    private static void ridingTurntable(Minecraft mc) {
        BlockPos pos = RelayRenderingCheck.turntable;
        if (ticksInPhase == 1) {
            mc.player.capabilities.isFlying = false;
            aimAt(mc, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 0.0F, 0.0F);
        }
        if (ticksInPhase < 40) {
            return;
        }
        LOGGER.info("a turntable turned the view to {}", mc.player.rotationYaw);
        if (mc.player.rotationYaw >= -90) {
            FAILURES.add("a turntable turned the view to " + mc.player.rotationYaw
                + ", expected well past -90");
        }
        mc.player.capabilities.isFlying = true;
        advance(Phase.SHOOTING_GOGGLES);
    }

    /**
     * Wears goggles and looks at the chain drive, close enough for the crosshair to reach it, so
     * the shot carries the overlay the goggles draw.
     */
    private static void shootingGoggles(Minecraft mc) {
        double x = CHAIN.getX() + 0.5D;
        double y = CHAIN.getY() + 1.5D;
        double z = CHAIN.getZ() + 3.5D;
        // Yaw 180 looks north, back at the chain the camera stands south of.
        aimAt(mc, x, y, z, 180.0F, 10.0F);

        if (ticksInPhase == 1) {
            ItemStack goggles = new ItemStack(AllItems.GOGGLES.get());
            mc.player.setItemStackToSlot(EntityEquipmentSlot.HEAD, goggles);
            MinecraftServer server = server(mc);
            if (server != null) {
                for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
                    player.setPositionAndUpdate(x, y, z);
                    player.setItemStackToSlot(EntityEquipmentSlot.HEAD, goggles.copy());
                }
            }
            mc.gameSettings.hideGUI = false;
            mc.renderGlobal.loadRenderers();
        }
        if (ticksInPhase < 40) {
            return;
        }

        RayTraceResult hit = mc.objectMouseOver;
        boolean looking = hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK
            && mc.world.getTileEntity(hit.getBlockPos()) instanceof IHaveGoggleInformation;
        LOGGER.info("the crosshair rests on a machine that talks back: {}", looking);
        if (!looking) {
            FAILURES.add("the goggle shot found no machine under the crosshair");
        }

        ScreenShotHelper.saveScreenshot(mc.gameDir, "prompt-worldcheck-goggles.png", mc.displayWidth,
            mc.displayHeight, mc.getFramebuffer());
        LOGGER.info("saved screenshots/prompt-worldcheck-goggles.png");
        advance(Phase.AIMING_OUTLINES);
    }

    /**
     * Looks straight down past a block's own cell at the part that hangs out of it, high above
     * everything else so that the game's own ray finds nothing there.
     */
    private static void aimingOutlines(Minecraft mc) {
        BlockPos[] targets = { OUTLINES, OUTLINES.east(4), OUTLINES.east(8).up() };
        if (ticksInPhase == 1) {
            MinecraftServer server = server(mc);
            if (server != null) {
                server.addScheduledTask(() -> WorldChecks.guard("world self-check", FAILURES, () -> {
                    WorldServer world = server.getWorld(0);
                    world.setBlockState(targets[0], AllBlocks.CHAIN_CONVEYOR.getDefaultState());
                    world.setBlockState(targets[1], AllBlocks.allTableCloths().iterator().next().getDefaultState());
                    Block door = Block.getBlockFromName(Prompt.ID + ":train_door");
                    world.setBlockState(targets[2].down(2), Blocks.STONE.getDefaultState());
                    world.setBlockState(targets[2].down(), door.getDefaultState()
                        .withProperty(BlockDoor.OPEN, true), 2);
                    world.setBlockState(targets[2], door.getDefaultState()
                        .withProperty(BlockDoor.HALF, BlockDoor.EnumDoorHalf.UPPER), 2);
                }));
            }
        }

        int index = ticksInPhase / 20;
        if (index >= targets.length) {
            advance(Phase.SHOOTING_TOOLBOX);
            return;
        }
        BlockPos target = targets[index];
        AxisAlignedBB box = mc.world.getBlockState(target).getSelectedBoundingBox(mc.world, target);
        double x = box.minX < target.getX() ? (box.minX + target.getX()) / 2
            : (box.maxX + target.getX() + 1) / 2;
        double y = target.getY() + 1.5D;
        double z = (box.minZ + box.maxZ) / 2;
        aimAt(mc, x, y, z, 0.0F, 90.0F);
        if (ticksInPhase % 20 == 0) {
            MinecraftServer server = server(mc);
            if (server != null) {
                for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
                    player.setPositionAndUpdate(x, y, z);
                }
            }
        }
        if (ticksInPhase % 20 == 19) {
            RayTraceResult hit = mc.objectMouseOver;
            if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK
                || !hit.getBlockPos().equals(target)) {
                FAILURES.add("aiming at what hangs out of " + mc.world.getBlockState(target) + " found " + hit);
            } else {
                LOGGER.info("aimed at what hangs out of {}", mc.world.getBlockState(target).getBlock()
                    .getRegistryName());
            }
        }
    }

    /**
     * Opens the toolbox window on the client, so the shot says whether it draws.
     */
    private static void shootingToolbox(Minecraft mc) {
        if (ticksInPhase == 1) {
            mc.player.setItemStackToSlot(EntityEquipmentSlot.HEAD, ItemStack.EMPTY);
            aimAt(mc, TOOLBOX.getX() + 0.5D, TOOLBOX.getY() + 1.0D, TOOLBOX.getZ() + 2.5D,
                180.0F, 25.0F);
            mc.renderGlobal.loadRenderers();
        }
        if (ticksInPhase == 20) {
            if (mc.world.getTileEntity(TOOLBOX) instanceof ToolboxBlockEntity toolbox) {
                mc.displayGuiScreen(new ToolboxScreen(
                    new ToolboxContainer(mc.player.inventory, toolbox), toolbox));
            } else {
                FAILURES.add("the client has no toolbox at " + TOOLBOX);
            }
        }
        if (ticksInPhase < 40) {
            return;
        }

        if (!(mc.currentScreen instanceof ToolboxScreen)) {
            FAILURES.add("the toolbox window did not open");
        }
        ScreenShotHelper.saveScreenshot(mc.gameDir, "prompt-worldcheck-toolbox.png", mc.displayWidth,
            mc.displayHeight, mc.getFramebuffer());
        LOGGER.info("saved screenshots/prompt-worldcheck-toolbox.png");
        advance(Phase.SHOOTING_CLIPBOARD);
    }

    /**
     * Opens the clipboard hung on the wall, so the shot says whether the page draws.
     */
    private static void shootingClipboard(Minecraft mc) {
        if (ticksInPhase == 1) {
            mc.displayGuiScreen(null);
            aimAt(mc, CLIPBOARD.getX() + 0.5D, CLIPBOARD.getY(), CLIPBOARD.getZ() + 2.5D,
                0.0F, 0.0F);
        }
        if (ticksInPhase == 20) {
            mc.displayGuiScreen(new ClipboardScreen(mc.player.inventory.currentItem, CLIPBOARD));
        }
        if (ticksInPhase < 40) {
            return;
        }

        if (!(mc.currentScreen instanceof ClipboardScreen)) {
            FAILURES.add("the clipboard window did not open");
        }

        ItemStack blank = new ItemStack(AllBlocks.CLIPBOARD.get());
        ItemStack written = blank.copy();
        NBTTagCompound pages = new NBTTagCompound();
        ClipboardEntry.writePages(pages, java.util.Collections.singletonList(
            java.util.Collections.singletonList(new ClipboardEntry(false, "haul andesite"))));
        written.setTagCompound(pages);
        if (mc.getRenderItem().getItemModelWithOverrides(blank, mc.world, mc.player)
            == mc.getRenderItem().getItemModelWithOverrides(written, mc.world, mc.player)) {
            FAILURES.add("a written clipboard uses the same model as a blank one");
        }
        ScreenShotHelper.saveScreenshot(mc.gameDir, "prompt-worldcheck-clipboard.png",
            mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
        LOGGER.info("saved screenshots/prompt-worldcheck-clipboard.png");
        advance(Phase.SHOOTING_SCHEDULE);
    }

    /**
     * Opens the schedule editor, edits a condition and adds a stop by clicking where each one is
     * drawn.
     */
    private static void shootingSchedule(Minecraft mc) {
        if (ticksInPhase == 1) {
            scheduled = new Schedule();
            ScheduleEntry first = new ScheduleEntry(new DestinationInstruction("Andesite Yard"));
            first.add(new ScheduledDelay(200));
            ScheduleEntry second = new ScheduleEntry(new DestinationInstruction("Brass Depot"));
            second.add(new ScheduledDelay(100));
            scheduled.entries.add(first);
            scheduled.entries.add(second);
            mc.displayGuiScreen(new ScheduleScreen(EnumHand.MAIN_HAND, scheduled,
                List.of("Andesite Yard", "Brass Depot")));
        }
        if (ticksInPhase < 20) {
            return;
        }
        if (!(mc.currentScreen instanceof ScheduleScreen screen)) {
            FAILURES.add("the schedule window did not open");
            advance(Phase.SHOOTING_RECIPES);
            return;
        }

        int left = (screen.width - AllGuiTextures.SCHEDULE.getWidth()) / 2;
        int top = (screen.height - AllGuiTextures.SCHEDULE.getHeight()) / 2;
        if (ticksInPhase == 20) {
            screenshot(mc, "prompt-worldcheck-schedule.png");
            // The first stop's first condition.
            click(screen, left + 56, top + 58);
        } else if (ticksInPhase == 30) {
            screenshot(mc, "prompt-worldcheck-schedule-editor.png");
            Index.get().invoke(screen, Index.get().declaredMethod(ScheduleScreen.class, "keyTyped",
                char.class, int.class), '\r', Keyboard.KEY_RETURN);
        } else if (ticksInPhase == 32) {
            // The button under the last card, then the editor's tick.
            click(screen, left + 50, top + 180);
            click(screen, left + 233, top + 96);
        } else if (ticksInPhase == 34) {
            if (scheduled.entries.size() != 3) {
                FAILURES.add("adding a stop left the schedule with " + scheduled.entries.size());
            }
            mc.displayGuiScreen(null);
            advance(Phase.SHOOTING_RECIPES);
        }
    }

    private static void click(GuiScreen screen, int x, int y) {
        Index.get().invoke(screen, Index.get().declaredMethod(ScheduleScreen.class, "mouseClicked",
            int.class, int.class, int.class), x, y, 0);
    }

    private static void screenshot(Minecraft mc, String name) {
        ScreenShotHelper.saveScreenshot(mc.gameDir, name, mc.displayWidth, mc.displayHeight,
            mc.getFramebuffer());
        LOGGER.info("saved screenshots/{}", name);
    }

    /** Opens each of Prompt's pages in HEI, when HEI is there. */
    private static void shootingRecipes(Minecraft mc) {
        if (Loader.isModLoaded("jei") && !RecipeViewerCheck.tick(mc, ticksInPhase, FAILURES)) {
            return;
        }

        auditModels(mc);
        auditNames(mc);
        advance(Phase.DONE);
        if (FAILURES.isEmpty()) {
            LOGGER.info("world self-check passed");
        } else {
            FAILURES.forEach(failure -> LOGGER.error("world self-check FAILED: {}", failure));
        }
        mc.shutdown();
    }

    /**
     * Every block state and every item should bake a model. One that does not draws as the purple
     * and black cube, which nothing else here would notice.
     */
    private static void auditModels(Minecraft mc) {
        BlockModelShapes shapes = mc.getBlockRendererDispatcher().getBlockModelShapes();
        IBakedModel missing = shapes.getModelManager().getMissingModel();
        List<String> broken = new ArrayList<>();

        for (Block block : ForgeRegistries.BLOCKS) {
            ResourceLocation name = block.getRegistryName();
            if (name == null || !Prompt.ID.equals(name.getNamespace())) {
                continue;
            }
            for (IBlockState state : block.getBlockState().getValidStates()) {
                if (state.getRenderType() != EnumBlockRenderType.MODEL) {
                    continue;
                }
                IBakedModel model = shapes.getModelForState(state);
                if (model == missing || model.getClass().getName().contains("MissingModel")) {
                    broken.add(state.toString());
                    break;
                }
                if (state.isOpaqueCube() && !fillsCube(state, model)) {
                    FAILURES.add(state + " hides its neighbours' faces but does not fill its cube");
                    break;
                }
                // Create draws the speed controller in the solid layer too.
                if (block != AllBlocks.ROTATION_SPEED_CONTROLLER.get()
                    && block.canRenderInLayer(state, BlockRenderLayer.SOLID) && hasClearPixels(state, model)) {
                    FAILURES.add(state + " draws clear pixels in the solid layer, where they turn black");
                    break;
                }
            }
        }

        LOGGER.info("checked every block's models, {} of them have none", broken.size());
        broken.forEach(state -> FAILURES.add("no model baked for " + state));

        List<String> brokenItems = new ArrayList<>();
        for (Item item : ForgeRegistries.ITEMS) {
            ResourceLocation name = item.getRegistryName();
            if (name == null || !Prompt.ID.equals(name.getNamespace())) {
                continue;
            }
            IBakedModel model = mc.getRenderItem().getItemModelMesher()
                .getItemModel(new ItemStack(item));
            if (model == missing || model.getClass().getName().contains("MissingModel")) {
                brokenItems.add(name.toString());
            } else {
                auditIcon(name, model);
            }
        }
        LOGGER.info("checked every item's model, {} of them have none", brokenItems.size());
        brokenItems.forEach(item -> FAILURES.add("no model baked for the item " + item));
    }

    /** Whether every side is covered. A side may sink in by one pixel, as the redstone contact's does. */
    private static boolean fillsCube(IBlockState state, IBakedModel model) {
        List<BakedQuad> quads = new ArrayList<>(model.getQuads(state, null, 0));
        for (EnumFacing side : EnumFacing.VALUES) {
            quads.addAll(model.getQuads(state, side, 0));
        }
        float[] covered = new float[6];
        for (BakedQuad quad : quads) {
            int[] data = quad.getVertexData();
            Point3f min = new Point3f(1, 1, 1);
            Point3f max = new Point3f();
            for (int i = 0; i < data.length; i += data.length / 4) {
                Point3f corner = new Point3f(Float.intBitsToFloat(data[i]),
                    Float.intBitsToFloat(data[i + 1]), Float.intBitsToFloat(data[i + 2]));
                min.set(Math.min(min.x, corner.x), Math.min(min.y, corner.y), Math.min(min.z, corner.z));
                max.set(Math.max(max.x, corner.x), Math.max(max.y, corner.y), Math.max(max.z, corner.z));
            }
            float x = max.x - min.x;
            float y = max.y - min.y;
            float z = max.z - min.z;
            EnumFacing side = quad.getFace();
            boolean outer = switch (side) {
                case DOWN -> max.y < 0.07F;
                case UP -> min.y > 0.93F;
                case NORTH -> max.z < 0.07F;
                case SOUTH -> min.z > 0.93F;
                case WEST -> max.x < 0.07F;
                case EAST -> min.x > 0.93F;
            };
            if (outer) {
                covered[side.ordinal()] += switch (side.getAxis()) {
                    case X -> y * z;
                    case Y -> x * z;
                    case Z -> x * y;
                };
            }
        }
        for (float area : covered) {
            if (area < 0.99F) {
                return false;
            }
        }
        return true;
    }

    /** Whether a face shows a part of its texture that is fully clear. */
    private static boolean hasClearPixels(IBlockState state, IBakedModel model) {
        List<BakedQuad> quads = new ArrayList<>(model.getQuads(state, null, 0));
        for (EnumFacing side : EnumFacing.VALUES) {
            quads.addAll(model.getQuads(state, side, 0));
        }
        for (BakedQuad quad : quads) {
            TextureAtlasSprite sprite = quad.getSprite();
            int width = sprite.getIconWidth();
            int height = sprite.getIconHeight();
            int[] pixels = sprite.getFrameTextureData(0)[0];
            int[] data = quad.getVertexData();
            float left = width;
            float right = 0;
            float top = height;
            float bottom = 0;
            for (int i = 0; i < data.length; i += data.length / 4) {
                float u = sprite.getUnInterpolatedU(Float.intBitsToFloat(data[i + 4])) * width / 16;
                float v = sprite.getUnInterpolatedV(Float.intBitsToFloat(data[i + 5])) * height / 16;
                left = Math.min(left, u);
                right = Math.max(right, u);
                top = Math.min(top, v);
                bottom = Math.max(bottom, v);
            }
            for (int y = Math.round(top); y < Math.round(bottom); y++) {
                for (int x = Math.round(left); x < Math.round(right); x++) {
                    if (pixels[y * width + x] >>> 24 == 0) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** An icon should draw something, and hang out of its 16 pixel slot by no more than Create's do. */
    private static void auditIcon(ResourceLocation name, IBakedModel model) {
        List<BakedQuad> quads = new ArrayList<>(model.getQuads(null, null, 0));
        for (EnumFacing side : EnumFacing.VALUES) {
            quads.addAll(model.getQuads(null, side, 0));
        }
        if (quads.isEmpty()) {
            FAILURES.add("the icon of " + name + " is empty");
            return;
        }
        Matrix4f gui = model.handlePerspective(ItemCameraTransforms.TransformType.GUI).getRight();
        float reach = 0;
        for (BakedQuad quad : quads) {
            int[] data = quad.getVertexData();
            for (int i = 0; i < data.length; i += data.length / 4) {
                Point3f corner = new Point3f(Float.intBitsToFloat(data[i]) - 0.5F,
                    Float.intBitsToFloat(data[i + 1]) - 0.5F, Float.intBitsToFloat(data[i + 2]) - 0.5F);
                if (gui != null) {
                    gui.transform(corner);
                }
                reach = Math.max(reach, Math.max(Math.abs(corner.x), Math.abs(corner.y)));
            }
        }
        if (reach * 16 > 8 + 3) {
            FAILURES.add("the icon of " + name + " reaches " + reach * 16 + " pixels from its middle");
        }
    }

    /** Both supported languages should name everything, and hold the same keys of Prompt's own. */
    private static void auditNames(Minecraft mc) {
        Set<String> wanted = new TreeSet<>();
        for (Item item : ForgeRegistries.ITEMS) {
            if (Prompt.ID.equals(item.getRegistryName().getNamespace())) {
                wanted.add(new ItemStack(item).getTranslationKey() + ".name");
            }
        }
        for (EntityEntry entity : ForgeRegistries.ENTITIES) {
            if (Prompt.ID.equals(entity.getRegistryName().getNamespace())) {
                wanted.add("entity." + entity.getName() + ".name");
            }
        }
        for (Fluid fluid : FluidRegistry.getRegisteredFluids().values()) {
            if (fluid.getUnlocalizedName().startsWith("fluid." + Prompt.ID)) {
                wanted.add(fluid.getUnlocalizedName());
            }
        }

        List<Map<String, String>> languages = new ArrayList<>();
        for (String language : new String[] { "en_us", "zh_tw" }) {
            Map<String, String> names = new HashMap<>();
            PromptLangLoader.load(mc.getResourceManager(), language, names);
            try (InputStream own = WorldSelfCheck.class.getResourceAsStream(
                "/assets/" + Prompt.ID + "/lang/" + language + ".lang")) {
                Map<String, String> entries = LanguageMap.parseLangFile(own);
                languages.add(entries);
                names.putAll(entries);
            } catch (IOException e) {
                FAILURES.add("no language file for " + language);
            }
            wanted.stream().filter(key -> !names.containsKey(key))
                .forEach(key -> FAILURES.add(language + " has no " + key));
        }
        if (!languages.get(0).keySet().equals(languages.get(1).keySet())) {
            FAILURES.add("the two language files hold different keys");
        }
        LOGGER.info("checked {} names in two languages", wanted.size());
    }

    /**
     * The wheel should be driven by the channel over its rim, at the eight the flow score caps at.
     */
    private static void readWaterWheel(WorldServer world) {
        TileEntity blockEntity = world.getTileEntity(WHEEL);
        if (!(blockEntity instanceof WaterWheelBlockEntity wheel)) {
            FAILURES.add("no water wheel block entity at " + WHEEL);
            return;
        }
        LOGGER.info("the water wheel scores {} and turns at {}", wheel.flowScore, wheel.getSpeed());
        if (wheel.flowScore <= 0) {
            FAILURES.add("the water wheel scores " + wheel.flowScore + ", expected a positive flow");
        }
        if (wheel.getSpeed() != 8.0F) {
            FAILURES.add("the water wheel turns at " + wheel.getSpeed() + ", expected 8.0");
        }
    }

    /**
     * Yaw 180 looks north, which is where the chain is.
     */
    private static void aim(Minecraft mc) {
        mc.player.setPositionAndRotation(CAMERA_X, CAMERA_Y, CAMERA_Z, 180.0F, 15.0F);
        mc.player.prevPosX = mc.player.lastTickPosX = mc.player.posX;
        mc.player.prevPosY = mc.player.lastTickPosY = mc.player.posY;
        mc.player.prevPosZ = mc.player.lastTickPosZ = mc.player.posZ;
        mc.player.prevRotationYaw = mc.player.rotationYaw;
        mc.player.prevRotationPitch = mc.player.rotationPitch;
        mc.player.rotationYawHead = mc.player.prevRotationYawHead = mc.player.rotationYaw;
    }

    /**
     * Yaw 0 looks south, which is where the belt is from this side.
     */
    private static void aimBelt(Minecraft mc) {
        aimAt(mc, BELT_CAMERA_X, BELT_CAMERA_Y, BELT_CAMERA_Z, 0.0F, 20.0F);
    }

    private static void aimAt(Minecraft mc, double x, double y, double z, float yaw, float pitch) {
        mc.player.setPositionAndRotation(x, y, z, yaw, pitch);
        mc.player.prevPosX = mc.player.lastTickPosX = mc.player.posX;
        mc.player.prevPosY = mc.player.lastTickPosY = mc.player.posY;
        mc.player.prevPosZ = mc.player.lastTickPosZ = mc.player.posZ;
        mc.player.prevRotationYaw = mc.player.rotationYaw;
        mc.player.prevRotationPitch = mc.player.rotationPitch;
        mc.player.rotationYawHead = mc.player.prevRotationYawHead = mc.player.rotationYaw;
    }

    private static void expect(WorldServer world, BlockPos pos, float expected, String what) {
        float actual = speed(world, pos);
        LOGGER.info("{} at {} turns at {}, expected {}", what, pos, actual, expected);
        if (actual != expected) {
            FAILURES.add(what + " turns at " + actual + ", expected " + expected);
        }
    }

    /**
     * The belt is read apart from the rest, because what matters is the run rather than one block.
     * Every segment shares one speed, the run numbers itself from its controller, and the item put
     * on it in the middle has travelled.
     */
    private static void readBelt(WorldServer world) {
        BeltBlockEntity start = beltAt(world, BELT);
        if (start == null) {
            return;
        }

        float beltSpeed = start.getSpeed();
        LOGGER.info("belt speed {}", beltSpeed);
        if (beltSpeed == 0) {
            FAILURES.add("the belt run never started turning");
        }
        if (start.beltLength != BELT_LENGTH) {
            FAILURES.add("the belt run is " + start.beltLength + " long, expected " + BELT_LENGTH);
        }
        if (!start.isController()) {
            FAILURES.add("the first belt segment is not the run's controller");
        }

        for (int i = 0; i < BELT_LENGTH; i++) {
            BeltBlockEntity segment = beltAt(world, BELT.east(i));
            if (segment == null) {
                return;
            }
            LOGGER.info("belt segment {} turns at {}, index {}, controller {}", i, segment.getSpeed(),
                segment.index, segment.getController());
            if (segment.getSpeed() != beltSpeed) {
                FAILURES.add("belt segment " + i + " turns at " + segment.getSpeed()
                    + ", expected the whole run at " + beltSpeed);
            }
            if (segment.index != i) {
                FAILURES.add("belt segment " + i + " calls itself index " + segment.index);
            }
            if (!segment.getController().equals(BELT)) {
                FAILURES.add("belt segment " + i + " points at " + segment.getController()
                    + " as its controller, expected " + BELT);
            }
        }

        BeltInventory inventory = start.getInventory();
        if (inventory == null || inventory.getTransportedItems().size() != 1) {
            FAILURES.add("the belt is not carrying exactly one item");
            return;
        }
        TransportedItemStack carried = inventory.getTransportedItems().get(0);
        float travelled = Math.abs(carried.beltPosition - (BELT_LENGTH / 2 + 0.5F));
        LOGGER.info("the carried item sits at {}, having travelled {}", carried.beltPosition, travelled);
        if (travelled < 1.5F) {
            FAILURES.add("the carried item only travelled " + travelled + " blocks");
        }
    }

    private static BeltBlockEntity beltAt(WorldServer world, BlockPos pos) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (blockEntity instanceof BeltBlockEntity belt) {
            return belt;
        }
        FAILURES.add("no belt block entity at " + pos);
        return null;
    }

    /**
     * A chain row is resolved into block entity fields rather than a block state, so the parts are
     * worth asserting on their own.
     */
    private static void expectRow(WorldServer world, BlockPos pos, Part expected, String what) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (!(blockEntity instanceof ChainDriveBlockEntity drive)) {
            FAILURES.add("no chain drive block entity at " + pos);
            return;
        }
        LOGGER.info("{} at {} is {}, expected {}", what, pos, drive.getPart(), expected);
        if (drive.getPart() != expected) {
            FAILURES.add(what + " is " + drive.getPart() + ", expected " + expected);
        }
        if (drive.isConnectedAlongFirst()) {
            FAILURES.add(what + " runs along the first coordinate, expected the second");
        }
    }

    private static float speed(WorldServer world, BlockPos pos) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (!(blockEntity instanceof KineticBlockEntity kinetic)) {
            FAILURES.add("no kinetic block entity at " + pos);
            return Float.NaN;
        }
        return kinetic.getSpeed();
    }

    private static void place(WorldServer world, BlockPos pos, IBlockState state) {
        world.setBlockState(pos, state, 3);
    }

    private static IBlockState shaft(EnumFacing.Axis axis) {
        return axis(AllBlocks.SHAFT.getDefaultState(), axis);
    }

    private static IBlockState encasedCog(EnumFacing.Axis axis) {
        return axis(AllBlocks.ANDESITE_ENCASED_COGWHEEL.getDefaultState(), axis)
            .withProperty(EncasedCogwheelBlock.TOP_SHAFT, false)
            .withProperty(EncasedCogwheelBlock.BOTTOM_SHAFT, false);
    }

    private static IBlockState axis(IBlockState state, EnumFacing.Axis axis) {
        return state.withProperty(RotatedPillarKineticBlock.AXIS, axis);
    }

    private static MinecraftServer server(Minecraft mc) {
        MinecraftServer server = mc.getIntegratedServer();
        return server != null && server.getWorld(0) != null ? server : null;
    }

    private static void abortIfStuck(String why) {
        if (ticksInPhase < 1200) {
            return;
        }
        LOGGER.error("world self-check FAILED: {}", why);
        advance(Phase.DONE);
        Minecraft.getMinecraft().shutdown();
    }
}
