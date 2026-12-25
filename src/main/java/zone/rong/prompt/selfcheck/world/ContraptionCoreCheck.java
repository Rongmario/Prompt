/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import com.mojang.authlib.GameProfile;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.block.BlockChest;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockLadder;
import net.minecraft.block.BlockTripWireHook;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.PlaySoundAtEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.api.behaviour.MovementBehaviour;
import zone.rong.prompt.backport.render.BufferSource;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.client.ContraptionEntityRenderer;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.content.contraptions.AssemblyException;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.contraptions.ContraptionCollider;
import zone.rong.prompt.content.contraptions.ContraptionWorld;
import zone.rong.prompt.content.contraptions.ControlledContraptionEntity;
import zone.rong.prompt.content.contraptions.OrientedContraptionEntity;
import zone.rong.prompt.content.contraptions.StructureTransform;
import zone.rong.prompt.content.contraptions.actors.AttachedActorBlock;
import zone.rong.prompt.content.contraptions.bearing.BearingContraption;
import zone.rong.prompt.content.contraptions.bearing.MechanicalBearingBlock;
import zone.rong.prompt.content.contraptions.bearing.MechanicalBearingBlockEntity;
import zone.rong.prompt.content.contraptions.bearing.SailBlock;
import zone.rong.prompt.content.contraptions.bearing.WindmillBearingBlockEntity;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.content.contraptions.chassis.StickerBlock;
import zone.rong.prompt.content.contraptions.chassis.StickerBlockEntity;
import zone.rong.prompt.content.contraptions.gantry.GantryContraption;
import zone.rong.prompt.content.contraptions.glue.SuperGlueEntity;
import zone.rong.prompt.content.contraptions.mounted.MinecartContraptionItem;
import zone.rong.prompt.content.contraptions.mounted.MountedContraption;
import zone.rong.prompt.content.equipment.bell.AbstractBellBlock;
import zone.rong.prompt.content.equipment.clipboard.ClipboardBlock;
import zone.rong.prompt.content.equipment.toolbox.ToolboxBlockEntity;
import zone.rong.prompt.content.fluids.tank.FluidTankBlockEntity;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.content.kinetics.belt.BeltBlock;
import zone.rong.prompt.content.kinetics.belt.BeltBlockEntity;
import zone.rong.prompt.content.kinetics.belt.item.BeltConnectorItem;
import zone.rong.prompt.content.kinetics.belt.transport.TransportedItemStack;
import zone.rong.prompt.content.kinetics.deployer.DeployerBlockEntity.Mode;
import zone.rong.prompt.content.logistics.depot.DepotBlockEntity;
import zone.rong.prompt.content.logistics.vault.ItemVaultBlockEntity;
import zone.rong.prompt.content.redstone.analogLever.AnalogLeverBlock;
import zone.rong.prompt.content.redstone.link.RedstoneLinkBlock;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.utility.VecHelper;
import zone.rong.prompt.infrastructure.config.FluidsConfig;
import zone.rong.prompt.infrastructure.config.LogisticsConfig;
import zone.rong.prompt.selfcheck.WorldCheck;

/** What a contraption keeps of itself, of its inventories and of the structures riding it. */
public final class ContraptionCoreCheck implements WorldCheck {

    private static final Logger LOGGER = LogManager.getLogger("PromptWorldCheck");

    private static final int BELT_LENGTH = 4;

    private static final int WATER = 20_000;

    /** Where each inventory stands, relative to the corner of the glued floor under them. */
    private static final BlockPos CHEST = new BlockPos(0, 1, 0);
    private static final BlockPos TANK = new BlockPos(1, 1, 0);
    private static final BlockPos VAULT = new BlockPos(2, 1, 0);
    private static final BlockPos FURNACE = new BlockPos(4, 1, 0);
    private static final BlockPos TOOLBOX = new BlockPos(4, 1, 1);
    private static final BlockPos DEPOT = new BlockPos(5, 1, 0);
    private static final BlockPos DROPPER = new BlockPos(5, 1, 1);
    private static final BlockPos SHULKER_BOX = new BlockPos(6, 1, 0);
    private static final BlockPos CRATE = new BlockPos(6, 1, 1);

    private final List<String> clientFailures = Collections.synchronizedList(new ArrayList<>());

    private final DrawnActor drawnActor = new DrawnActor();

    private volatile boolean clientDone;

    @Override
    public void build(WorldServer world, BlockPos plot) {
        this.buildStorage(world, storage(plot));
        createBelt(world, belt(plot), BELT_LENGTH);
        this.buildWheel(world, wheel(plot));
        this.drawActor(world, plot.add(12, 200, 12));
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        this.checkBounds(world, plot.add(18, 1, 4), failures);
        this.checkWheel(world, wheel(plot), failures);
        this.checkStorage(world, storage(plot), failures);
        this.checkBelt(world, belt(plot), failures);
        this.checkPayloadLimits(world, plot.add(14, 1, 16), failures);
        this.checkTurnedTanks(world, plot.add(12, 20, 12), failures);
        this.checkTurnedBelts(world, plot.add(12, 30, 12), failures);
        this.checkTurnedVaults(world, plot.add(12, 40, 12), failures);
        this.checkBells(world, plot.add(12, 50, 12), failures);
        this.checkAttached(world, plot.add(12, 60, 12), failures);
        this.checkCrowdedTanks(world, plot.add(12, 70, 12), failures);

        BlockPos pos = plot.add(12, 90, 12);
        this.checkLeftBehind(world, pos, failures);
        this.checkSupport(world, pos, failures);
        this.checkStickyFaces(world, pos, failures);
        this.checkWindmill(world, pos, failures);
        this.checkPushed(world, pos, failures);
        this.checkCarriedAlong(world, pos, failures);
        this.checkClimbed(world, pos, failures);
        this.checkCarts(world, pos, failures);
        this.checkBlocked(world, pos, failures);
        this.checkDeployer(world, pos, failures);
        this.checkDisabledActors(world, pos, failures);
        this.checkSound(world, pos, failures);

        MovementBehaviour.REGISTRY.remove(AllBlocks.CUCKOO_CLOCK.get());
        if (!this.clientDone) {
            failures.add("the client never drew the actor");
        }
        failures.addAll(this.clientFailures);
    }

    /** Has the client draw a block both ways, by its block entity and by its movement. */
    private void drawActor(WorldServer world, BlockPos pos) {
        MovementBehaviour.REGISTRY.put(AllBlocks.CUCKOO_CLOCK.get(), this.drawnActor);
        world.setBlockState(pos, AllBlocks.CUCKOO_CLOCK.getDefaultState());
        NBTTagCompound tag = assemble(world, pos).writeNBT(new NBTTagCompound(), true);
        world.setBlockToAir(pos);

        Minecraft client = Minecraft.getMinecraft();
        client.addScheduledTask(() -> {
            try {
                for (boolean drawsItself : new boolean[] { false, true }) {
                    this.drawnActor.drawsItself = drawsItself;
                    this.drawnActor.drawn = 0;
                    OrientedContraptionEntity entity = new OrientedContraptionEntity(client.world);
                    entity.setContraption(Contraption.fromNBT(client.world, tag.copy(), true));
                    BufferSource buffers = new BufferSource();
                    int[] asked = { 0 };
                    new ContraptionEntityRenderer<OrientedContraptionEntity>().render(entity, 0, 1,
                        new PoseStack(), type -> {
                            asked[0]++;
                            return buffers.getBuffer(type);
                        }, 0);
                    expect(this.clientFailures, "times an actor was drawn by its movement", 1,
                        this.drawnActor.drawn);
                    // The blocks take two buffers, and the block entity asks for its own on top.
                    if (drawsItself == asked[0] > 2) {
                        this.clientFailures.add("an actor's block entity was drawn "
                            + (drawsItself ? "although its movement draws it" : "by nothing at all"));
                    }
                }
            } catch (RuntimeException | LinkageError error) {
                LOGGER.error("drawing an actor threw", error);
                this.clientFailures.add("drawing an actor threw " + error);
            }
            this.clientDone = true;
        });
    }

    /** What collides with nothing comes along anyway, and hooks and string keep their run. */
    private void checkLeftBehind(WorldServer world, BlockPos pos, List<String> failures) {
        IBlockState planks = Blocks.PLANKS.getDefaultState();
        IBlockState hook = Blocks.TRIPWIRE_HOOK.getDefaultState();
        for (int angle : new int[] { 0, 90 }) {
            BlockPos wire = pos.south();
            world.setBlockState(pos, planks);
            world.setBlockState(pos.east(),
                Blocks.OAK_FENCE_GATE.getDefaultState().withProperty(BlockFenceGate.OPEN, true));
            world.setBlockState(pos.east(2), Blocks.WEB.getDefaultState());
            world.setBlockState(wire, planks);
            world.setBlockState(wire.east(4), planks);
            world.setBlockState(wire.east(), hook.withProperty(BlockTripWireHook.FACING, EnumFacing.EAST));
            world.setBlockState(wire.east(3),
                hook.withProperty(BlockTripWireHook.FACING, EnumFacing.WEST));
            world.setBlockState(wire.east(2), Blocks.TRIPWIRE.getDefaultState());
            glue(world, pos, wire.east(4));

            String how = "a web, a gate and a tripwire turned " + angle + " degrees";
            Contraption contraption = assemble(world, pos);
            expect(failures, "blocks around " + how, 8, contraption.getBlocks().size());
            StructureTransform transform = land(world, contraption, 0, angle, 0);
            contraption.getBlocks().forEach((local, info) -> {
                IBlockState landed = world.getBlockState(transform.apply(local));
                if (landed.getBlock() != info.state().getBlock()) {
                    failures.add(info.state() + " landed as " + landed + " with " + how);
                }
            });
            expect(failures, "items dropped by " + how, 0, drops(world, new AxisAlignedBB(pos).grow(6)));
            sweep(world, pos);
        }

        world.setBlockState(pos, planks);
        world.setBlockState(pos.east(), AllBlocks.TRACK_STATION.getDefaultState());
        glue(world, pos, pos.east());
        expect(failures, "blocks glued to a track station", 1, assemble(world, pos).getBlocks().size());
        sweep(world, pos);
    }

    private void checkSupport(WorldServer world, BlockPos pos, List<String> failures) {
        IBlockState slime = Blocks.SLIME_BLOCK.getDefaultState();
        IBlockState planks = Blocks.PLANKS.getDefaultState();
        for (boolean extended : new boolean[] { false, true }) {
            for (IBlockState held : new IBlockState[] { slime, planks }) {
                expect(failures, held + " in front of a sticker, extended: " + extended, extended ? 2 : 1,
                    held(world, pos, held, sticker(EnumFacing.WEST), extended));
            }
            expect(failures, "slime behind a sticker, extended: " + extended, 2,
                held(world, pos, slime, sticker(EnumFacing.EAST), extended));
        }
        expect(failures, "slime in front of a roller", 2, held(world, pos, slime,
            AllBlocks.MECHANICAL_ROLLER.getDefaultState()
                .withProperty(AttachedActorBlock.FACING, EnumFacing.WEST), false));
        expect(failures, "slime in front of a harvester", 1, held(world, pos, slime,
            AllBlocks.MECHANICAL_HARVESTER.getDefaultState()
                .withProperty(AttachedActorBlock.FACING, EnumFacing.WEST), false));
    }

    /** How many blocks move when {@code held} does, with {@code holder} to the east of it. */
    private static int held(WorldServer world, BlockPos pos, IBlockState held, IBlockState holder,
                            boolean extended) {
        world.setBlockState(pos, held);
        world.setBlockState(pos.east(), holder, 2);
        if (world.getTileEntity(pos.east()) instanceof StickerBlockEntity sticker) {
            sticker.setExtended(extended);
        }
        int blocks = assemble(world, pos).getBlocks().size();
        sweep(world, pos);
        return blocks;
    }

    private static IBlockState sticker(EnumFacing facing) {
        return AllBlocks.STICKER.getDefaultState().withProperty(StickerBlock.FACING, facing);
    }

    private void checkStickyFaces(WorldServer world, BlockPos pos, List<String> failures) {
        world.setBlockState(pos.down(), Blocks.STONE.getDefaultState());
        for (IBlockState state : new IBlockState[] {
            AllBlocks.STICKY_MECHANICAL_PISTON.getDefaultState()
                .withProperty(DirectionalKineticBlock.FACING, EnumFacing.UP),
            AllBlocks.GANTRY_CARRIAGE.getDefaultState()
                .withProperty(DirectionalKineticBlock.FACING, EnumFacing.UP),
            bearing(), AllBlocks.CART_ASSEMBLER.getDefaultState() }) {
            world.setBlockState(pos, state, 2);
            for (EnumFacing side : new EnumFacing[] { EnumFacing.UP, EnumFacing.NORTH }) {
                if (SuperGlueEntity.isSideSticky(world, pos, side) != (side == EnumFacing.UP)) {
                    failures.add(state + " is wrong about whether it sticks " + side);
                }
            }
        }
        sweep(world, pos);
    }

    /** Its sails are a structure of their own, so they have to be blocks before anything lifts them. */
    private void checkWindmill(WorldServer world, BlockPos pos, List<String> failures) {
        world.setBlockState(pos, AllBlocks.WINDMILL_BEARING.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.UP));
        for (BlockPos at : BlockPos.getAllInBox(pos.add(-1, 1, -1), pos.add(1, 1, 1))) {
            world.setBlockState(at, AllBlocks.SAIL.getDefaultState()
                .withProperty(SailBlock.FACING, EnumFacing.UP));
        }
        WindmillBearingBlockEntity windmill = (WindmillBearingBlockEntity) world.getTileEntity(pos);
        windmill.assembleNextTick = true;
        windmill.update();
        if (!windmill.isRunning()) {
            failures.add("the windmill never assembled");
        }

        world.setBlockState(pos.down(), Blocks.PLANKS.getDefaultState());
        glue(world, pos.down(), pos);
        Contraption contraption = assemble(world, pos.down());
        expect(failures, "blocks lifted with a running windmill", 11, contraption.getBlocks().size());
        land(world, contraption, 0, 0, 0);
        WindmillBearingBlockEntity landed = (WindmillBearingBlockEntity) world.getTileEntity(pos);
        for (int tick = 0; tick < 5; tick++) {
            landed.update();
        }
        if (!landed.isRunning()) {
            failures.add("a windmill that was carried did not start again");
        }
        expect(failures, "items dropped by a carried windmill", 0,
            drops(world, new AxisAlignedBB(pos).grow(6)));
        landed.disassemble();
        sweep(world, pos);
    }

    /** One pig in front of a moving wall and one on a moving floor, with stone at the end of both. */
    private void checkPushed(WorldServer world, BlockPos pos, List<String> failures) {
        for (boolean riding : new boolean[] { false, true }) {
            for (BlockPos stone : BlockPos.getAllInBox(pos.add(3, 0, -1), pos.add(3, 2, 1))) {
                world.setBlockState(stone, Blocks.STONE.getDefaultState());
            }
            world.setBlockState(pos, Blocks.PLANKS.getDefaultState());
            ControlledContraptionEntity structure = hang(world, pos);
            EntityPig pig = pig(world, pos.getX() + (riding ? 0.5 : 1.6), pos.getY() + (riding ? 1 : 0),
                pos.getZ() + 0.5);
            String what = riding ? "a pig on a moving floor" : "a pig in front of a moving wall";
            double furthest = 0;
            for (int step = 0; step < 24; step++) {
                structure.onUpdate();
                structure.move(0.1, 0, 0);
                pig.motionY = riding ? -0.08 : 0;
                ContraptionCollider.collideEntities(structure);
                furthest = Math.max(furthest, pig.getEntityBoundingBox().maxX - pos.getX());
            }
            if (furthest < 2.9 || furthest > 3.001) {
                failures.add(what + " got " + furthest + " blocks far, with stone 3 blocks away");
            }
            sweep(world, pos);
        }
    }

    /** A structure has no last position the tick it appears, and it has to carry things even then. */
    private void checkCarriedAlong(WorldServer world, BlockPos pos, List<String> failures) {
        world.setBlockState(pos, Blocks.PLANKS.getDefaultState());
        ControlledContraptionEntity structure = hang(world, pos);
        EntityPig pig = pig(world, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5);
        pig.onGround = false;
        pig.motionY = -0.08;
        ContraptionCollider.collideEntities(structure);
        if (!pig.onGround || Math.abs(pig.motionY) > 0.01
            || Math.abs(pig.posY - pos.getY() - 1) > 0.01) {
            failures.add("a new structure did not hold up the pig on it, which is at " + pig.posY
                + " and falls at " + pig.motionY + ", on ground: " + pig.onGround);
        }
        sweep(world, pos);

        world.setBlockState(pos, Blocks.PLANKS.getDefaultState());
        Contraption contraption = assemble(world, pos);
        OrientedContraptionEntity turned =
            OrientedContraptionEntity.create(world, contraption, EnumFacing.NORTH);
        turned.setPosition(pos.getX() + 3, pos.getY(), pos.getZ());
        AxisAlignedBB bounds = contraption.bounds.offset(turned.getAnchorVec());
        if (!turned.getEntityBoundingBox().equals(bounds)) {
            failures.add("a structure that was moved has its bounds at " + turned.getEntityBoundingBox()
                + ", expected " + bounds);
        }
        sweep(world, pos);
    }

    private void checkClimbed(WorldServer world, BlockPos pos, List<String> failures) {
        for (boolean ladder : new boolean[] { true, false }) {
            world.setBlockState(pos, Blocks.PLANKS.getDefaultState());
            if (ladder) {
                world.setBlockState(pos.west(),
                    Blocks.LADDER.getDefaultState().withProperty(BlockLadder.FACING, EnumFacing.WEST));
            }
            ControlledContraptionEntity structure = hang(world, pos);
            structure.onUpdate();
            EntityPig pig = pig(world, pos.getX() - (ladder ? 0.6 : 0.42), pos.getY() + 0.2,
                pos.getZ() + 0.5);
            pig.fallDistance = 5;
            ContraptionCollider.collideEntities(structure);
            double climbed = pig.posY - pos.getY() - 0.2;
            if (ladder != climbed > 0.09 || ladder != (pig.fallDistance == 0)) {
                failures.add("a pig against " + (ladder ? "a ladder" : "planks") + " rose " + climbed
                    + " and still falls " + pig.fallDistance);
            }
            sweep(world, pos);
        }
    }

    private void checkCarts(WorldServer world, BlockPos pos, List<String> failures) {
        EntityMinecart cart = EntityMinecart.create(world, pos.getX() + 0.5, pos.getY(),
            pos.getZ() + 0.5, EntityMinecart.Type.RIDEABLE);
        for (Contraption contraption : new Contraption[] { new MountedContraption(),
            new BearingContraption(false, EnumFacing.UP) }) {
            ControlledContraptionEntity structure = new ControlledContraptionEntity(world);
            structure.setContraption(contraption);
            boolean mounted = contraption instanceof MountedContraption;
            if (structure.canCollideWith(cart) == mounted) {
                failures.add("a cart is wrong about being pushed by a structure "
                    + (mounted ? "on another cart" : "on a bearing"));
            }
        }
    }

    private void checkBlocked(WorldServer world, BlockPos pos, List<String> failures) {
        ControlledContraptionEntity[] structures = new ControlledContraptionEntity[2];
        for (int i = 0; i < 2; i++) {
            BlockPos at = pos.east(3 * i);
            world.setBlockState(at, Blocks.PLANKS.getDefaultState());
            GantryContraption contraption = new GantryContraption(EnumFacing.DOWN);
            try {
                contraption.assemble(world, at);
            } catch (AssemblyException e) {
                throw new IllegalStateException(e);
            }
            structures[i] = hang(world, contraption);
            structures[i].setContraptionMotion(new Vec3d(i == 0 ? 0.1 : -0.1, 0, 0));
            world.spawnEntity(structures[i]);
        }
        for (double gap : new double[] { 3, 1.1 }) {
            structures[1].setPosition(pos.getX() + gap, pos.getY(), pos.getZ());
            if (ContraptionCollider.collideBlocks(structures[0]) != gap < 2) {
                failures.add("two structures driven at each other from " + gap + " blocks apart "
                    + (gap < 2 ? "kept going" : "stopped"));
            }
        }
        for (ControlledContraptionEntity structure : structures) {
            world.removeEntityDangerously(structure);
        }

        world.setBlockState(pos.east(), Blocks.COCOA.getDefaultState(), 2);
        if (ContraptionCollider.collideBlocks(structures[0])) {
            failures.add("a cocoa pod stopped a structure");
        }
        world.setBlockState(pos.east(), Blocks.STONE.getDefaultState());
        if (!ContraptionCollider.collideBlocks(structures[0])) {
            failures.add("stone did not stop a structure");
        }
        sweep(world, pos);
    }

    private void checkDeployer(WorldServer world, BlockPos pos, List<String> failures) {
        world.setBlockState(pos, Blocks.CHEST.getDefaultState());
        fill(world, pos, 0, Item.getItemFromBlock(Blocks.DIRT), 64);
        fill(world, pos, 1, Item.getItemFromBlock(Blocks.COBBLESTONE), 64);
        Contraption contraption = this.moveDeployer(world, pos, Mode.USE, "Filter",
            new ItemStack(Blocks.COBBLESTONE));
        expect(failures, "dirt left by a deployer that may only take cobblestone", 64,
            count(contraption.getStorage().getItems(), Item.getItemFromBlock(Blocks.DIRT)));
        int placed = 0;
        for (BlockPos at : BlockPos.getAllInBox(pos.add(2, 1, 0), pos.add(2, 1, 4))) {
            placed += world.getBlockState(at).getBlock() == Blocks.COBBLESTONE ? 1 : 0;
        }
        expect(failures, "cobblestone placed by a moving deployer", 5, placed);
        sweep(world, pos);

        world.setBlockState(pos, Blocks.PLANKS.getDefaultState());
        contraption = this.moveDeployer(world, pos, Mode.PUNCH, "HeldItem",
            new ItemStack(Items.DIAMOND_HOE));
        expect(failures, "tools dropped by a deployer with nowhere to put them", 0,
            drops(world, new AxisAlignedBB(pos).grow(8)));
        ItemStack kept = new ItemStack(contraption.getBlocks().get(BlockPos.ORIGIN.up()).nbt()
            .getCompoundTag("HeldItem"));
        if (kept.getItem() != Items.DIAMOND_HOE) {
            failures.add("a deployer that held a hoe came to rest with " + kept);
        }
        sweep(world, pos);

        world.setBlockState(pos, Blocks.PLANKS.getDefaultState());
        contraption = this.moveDeployer(world, pos, Mode.USE, "HeldItem",
            new ItemStack(Blocks.COBBLESTONE, 64));
        expect(failures, "cobblestone in a deployer stopped twice after placing 5 of 64", 59,
            new ItemStack(contraption.getBlocks().get(BlockPos.ORIGIN.up()).nbt()
                .getCompoundTag("HeldItem")).getCount());
        sweep(world, pos);
    }

    /** Takes a deployer on top of {@code pos} four blocks south, reaching east. */
    private Contraption moveDeployer(WorldServer world, BlockPos pos, Mode mode, String slot,
                                     ItemStack stack) {
        world.setBlockState(pos.up(), AllBlocks.DEPLOYER.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.EAST));
        glue(world, pos, pos.up());
        Contraption contraption = assemble(world, pos);
        NBTTagCompound data = contraption.getBlocks().get(BlockPos.ORIGIN.up()).nbt();
        data.setInteger("Mode", mode.ordinal());
        data.setTag(slot, stack.writeToNBT(new NBTTagCompound()));
        ControlledContraptionEntity structure = hang(world, contraption);
        contraption.writeNBT(new NBTTagCompound(), true);
        structure.onUpdate();
        for (int step = 0; step < 16; step++) {
            structure.move(0, 0, 0.25);
            structure.onUpdate();
        }
        contraption.stop(world);
        contraption.stop(world);
        structure.setDead();
        return contraption;
    }

    private void checkDisabledActors(WorldServer world, BlockPos pos, List<String> failures) {
        world.setBlockState(pos, Blocks.PLANKS.getDefaultState());
        world.setBlockState(pos.east(), AllBlocks.MECHANICAL_DRILL.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.EAST));
        world.setBlockState(pos.up(), AllBlocks.MECHANICAL_SAW.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.UP));
        glue(world, pos, pos.east());
        glue(world, pos, pos.up());
        Contraption contraption = assemble(world, pos);
        ItemStack drill = new ItemStack(AllBlocks.MECHANICAL_DRILL.get());
        contraption.forEachActor((behaviour, context) -> context.stall = true);
        contraption.getDisabledActors().add(drill);
        contraption.setActorsActive(drill, false);
        expectActors(contraption, 1, "a structure", failures);
        contraption.forEachActor((behaviour, context) -> {
            if (context.stall == context.disabled) {
                failures.add(context.state + " holds the structure up although it is switched off");
            }
        });
        for (boolean spawnPacket : new boolean[] { false, true }) {
            Contraption restored = copy(world, contraption, spawnPacket);
            expectActors(restored, 1, spawnPacket ? "a client's structure" : "a reloaded structure",
                failures);
            if (!restored.isActorTypeDisabled(drill)
                || restored.isActorTypeDisabled(new ItemStack(AllBlocks.MECHANICAL_SAW.get()))) {
                failures.add("a structure came back with " + restored.getDisabledActors()
                    + " switched off");
            }
        }
        contraption.setActorsActive(ItemStack.EMPTY, true);
        expectActors(contraption, 0, "a structure with everything switched on", failures);
        sweep(world, pos);
    }

    private static void expectActors(Contraption contraption, int disabled, String how,
                                     List<String> failures) {
        int[] found = { 0, 0 };
        contraption.forEachActor((behaviour, context) -> found[context.disabled ? 1 : 0]++);
        expect(failures, "actors switched off on " + how, disabled, found[1]);
        expect(failures, "actors left running on " + how, 2 - disabled, found[0]);
    }

    private void checkSound(WorldServer world, BlockPos pos, List<String> failures) {
        world.setBlockState(pos, Blocks.PLANKS.getDefaultState());
        ControlledContraptionEntity structure = hang(world, pos);
        DisassemblySounds sounds = new DisassemblySounds();
        MinecraftForge.EVENT_BUS.register(sounds);
        try {
            structure.disassemble();
        } finally {
            MinecraftForge.EVENT_BUS.unregister(sounds);
        }
        expect(failures, "sounds of a structure coming apart", 1, sounds.heard);
        sweep(world, pos);
    }

    private void checkBounds(WorldServer world, BlockPos pos, List<String> failures) {
        for (int x = -4; x <= 4; x++) {
            world.setBlockState(pos.east(x), Blocks.SLIME_BLOCK.getDefaultState());
        }
        Contraption contraption = assemble(world, pos);
        for (boolean spawnPacket : new boolean[] { false, true }) {
            Contraption restored = copy(world, contraption, spawnPacket);
            if (!restored.bounds.equals(contraption.bounds)) {
                failures.add("bounds " + contraption.bounds + " came back as " + restored.bounds
                    + (spawnPacket ? " on the client" : " from the save"));
            }
        }
    }

    /**
     * A slime cross turned by a bearing, with a stabilized bearing holding one plank at the end of
     * each arm. The belt on top is there for the client to draw.
     */
    private void buildWheel(WorldServer world, BlockPos bearing) {
        BlockPos hub = bearing.up();
        world.setBlockState(hub, Blocks.SLIME_BLOCK.getDefaultState());
        for (EnumFacing arm : EnumFacing.HORIZONTALS) {
            world.setBlockState(hub.offset(arm), Blocks.SLIME_BLOCK.getDefaultState());
            world.setBlockState(hub.offset(arm, 2), bearing());
            world.setBlockState(hub.offset(arm, 2).up(), Blocks.PLANKS.getDefaultState());
        }

        BlockPos belt = hub.up().west();
        createBelt(world, belt, 3);
        tick(world, belt, 3);
        ((BeltBlockEntity) world.getTileEntity(belt)).getInventory()
            .addItem(new TransportedItemStack(new ItemStack(Items.GOLD_INGOT)));

        world.setBlockState(bearing, bearing());
        world.setBlockState(bearing.down(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.UP));
    }

    private void checkWheel(WorldServer world, BlockPos bearing, List<String> failures) {
        AbstractContraptionEntity wheel =
            ((MechanicalBearingBlockEntity) world.getTileEntity(bearing)).getMovedContraption();
        if (wheel == null) {
            failures.add("the wheel never assembled");
            return;
        }
        expect(failures, "stabilized structures on the wheel", 4, wheel.getPassengers().size());

        for (Entity passenger : wheel.getPassengers()) {
            BlockPos connected = wheel.getContraption().getStabilizedSubContraptions()
                .get(passenger.getUniqueID()).connectedPos();
            Vec3d place = wheel.toGlobalVector(VecHelper.getCenterOf(connected), 1.0F)
                .subtract(0, 0.5, 0);
            // The wheel can be a tick of turning ahead of what rides it.
            if (place.distanceTo(passenger.getPositionVector()) > 0.5) {
                failures.add("a stabilized structure rides at " + passenger.getPositionVector()
                    + ", expected " + place);
            }
        }

        if (wheel.isStalled()) {
            failures.add("the wheel stalled with nothing in its way");
        }
        for (Entity passenger : wheel.getPassengers()) {
            ((OrientedContraptionEntity) passenger).getContraption().stalled = true;
            wheel.onUpdate();
            if (!wheel.isStalled()) {
                failures.add("the wheel kept turning with a stalled structure on it");
            }
            ((OrientedContraptionEntity) passenger).getContraption().stalled = false;
        }
    }

    private void buildStorage(WorldServer world, BlockPos floor) {
        for (BlockPos pos : BlockPos.getAllInBox(floor, floor.add(6, 0, 1))) {
            world.setBlockState(pos, Blocks.PLANKS.getDefaultState());
        }
        IBlockState chest = Blocks.CHEST.getDefaultState()
            .withProperty(BlockChest.FACING, EnumFacing.WEST);
        world.setBlockState(floor.add(CHEST), chest, 2);
        world.setBlockState(floor.add(CHEST).south(), chest, 2);
        for (int y = 0; y < 3; y++) {
            world.setBlockState(floor.add(TANK).up(y), AllBlocks.FLUID_TANK.getDefaultState());
        }
        BlockPos vault = floor.add(VAULT);
        for (BlockPos pos : BlockPos.getAllInBox(vault, vault.add(1, 1, 1))) {
            world.setBlockState(pos, AllBlocks.ITEM_VAULT.getDefaultState());
        }
        world.setBlockState(floor.add(FURNACE), Blocks.FURNACE.getDefaultState());
        world.setBlockState(floor.add(TOOLBOX),
            AllBlocks.toolbox(EnumDyeColor.BLUE).getDefaultState());
        world.setBlockState(floor.add(DEPOT), AllBlocks.DEPOT.getDefaultState());
        world.setBlockState(floor.add(DROPPER), Blocks.DROPPER.getDefaultState());
        world.setBlockState(floor.add(SHULKER_BOX), Blocks.BLUE_SHULKER_BOX.getDefaultState());
        world.setBlockState(floor.add(CRATE), AllBlocks.CREATIVE_CRATE.getDefaultState());
        world.spawnEntity(new SuperGlueEntity(world, SuperGlueEntity.span(floor, floor.add(6, 3, 1))));
    }

    private void checkStorage(WorldServer world, BlockPos floor, List<String> failures) {
        fill(world, floor.add(CHEST), 0, Items.DIAMOND, 64);
        fill(world, floor.add(CHEST), 30, Items.DIAMOND, 64);
        IItemHandlerModifiable vault =
            (IItemHandlerModifiable) handler(world, floor.add(VAULT));
        expect(failures, "slots in the vault", 160, vault.getSlots());
        for (int slot = 0; slot < vault.getSlots(); slot += 20) {
            vault.setStackInSlot(slot, new ItemStack(Items.IRON_INGOT, 10));
        }
        ((FluidTankBlockEntity) world.getTileEntity(floor.add(TANK))).getTank()
            .setFluid(new FluidStack(FluidRegistry.WATER, WATER));
        ((TileEntityFurnace) world.getTileEntity(floor.add(FURNACE)))
            .setInventorySlotContents(1, new ItemStack(Items.COAL, 10));
        fill(world, floor.add(TOOLBOX), 0, Items.EMERALD, 32);
        fill(world, floor.add(DEPOT), 0, Items.GOLD_INGOT, 5);
        fill(world, floor.add(DROPPER), 0, Items.REDSTONE, 9);
        fill(world, floor.add(SHULKER_BOX), 0, Items.QUARTZ, 7);

        ((SmartBlockEntity) world.getTileEntity(floor.add(CRATE))).getBehaviour(FilteringBehaviour.TYPE)
            .setFilter(new ItemStack(Blocks.COBBLESTONE));

        Contraption contraption = assemble(world, floor);
        contraption.removeBlocksFromWorld(world, BlockPos.ORIGIN);
        this.checkCarried(contraption, "a lifted", failures);

        if (!contraption.writeNBT(new NBTTagCompound(), false).toString().contains("diamond")) {
            failures.add("the save lost what the chest holds");
        }
        if (contraption.writeNBT(new NBTTagCompound(), true).toString().contains("diamond")) {
            failures.add("the spawn payload carries what the chest holds");
        }

        contraption = copy(world, contraption, false);
        this.checkCarried(contraption, "a reloaded", failures);
        IItemHandler items = contraption.getStorage().getItems();
        take(items, Items.DIAMOND, 70);
        take(items, Items.IRON_INGOT, 25);
        take(items, Items.EMERALD, 32);
        take(items, Items.GOLD_INGOT, 5);
        contraption.getStorage().getFluids().drain(5000, true);
        take(items, Item.getItemFromBlock(Blocks.COBBLESTONE), 100);

        this.checkStorageSync(world, contraption, failures);
        this.moveThroughScreen(world, contraption, floor, failures);

        BlockPos landed = floor.south(5);
        contraption.addBlocksToWorld(world, new StructureTransform(landed, 0, 0, 0));

        BlockPos chest = landed.add(CHEST);
        expect(failures, "diamonds where the screen put them", 58,
            ((TileEntityChest) world.getTileEntity(chest.south())).getStackInSlot(26).getCount());
        expect(failures, "diamonds landed", 58, count(handler(world, chest), Items.DIAMOND));
        int iron = 0;
        BlockPos corner = landed.add(VAULT);
        for (BlockPos pos : BlockPos.getAllInBox(corner, corner.add(1, 1, 1))) {
            iron += count(((ItemVaultBlockEntity) world.getTileEntity(pos)).getInventoryOfBlock(),
                Items.IRON_INGOT);
        }
        expect(failures, "iron landed", 55, iron);
        int water = 0;
        for (int y = 0; y < 3; y++) {
            water += ((FluidTankBlockEntity) world.getTileEntity(landed.add(TANK).up(y))).getTank()
                .getFluidAmount();
        }
        expect(failures, "water landed", WATER - 5000, water);
        expect(failures, "coal landed", 10,
            ((TileEntityFurnace) world.getTileEntity(landed.add(FURNACE))).getStackInSlot(1).getCount());
        expect(failures, "emeralds landed", 0, count(handler(world, landed.add(TOOLBOX)), Items.EMERALD));
        if (((ToolboxBlockEntity) world.getTileEntity(landed.add(TOOLBOX))).inventory.filters.get(0)
            .getItem() != Items.EMERALD) {
            failures.add("the emptied toolbox forgot what its compartment is for");
        }
        expect(failures, "gold landed", 0, count(handler(world, landed.add(DEPOT)), Items.GOLD_INGOT));
        expect(failures, "redstone landed", 9, count(handler(world, landed.add(DROPPER)), Items.REDSTONE));
        expect(failures, "quartz landed", 7, count(handler(world, landed.add(SHULKER_BOX)), Items.QUARTZ));
        expect(failures, "items dropped by the inventories", 0,
            drops(world, new AxisAlignedBB(floor, landed.add(7, 4, 2))));
    }

    /** A client built from the spawn payload, then told of what has changed since. */
    private void checkStorageSync(WorldServer world, Contraption contraption, List<String> failures) {
        contraption.getStorage().takeChanges();
        Contraption shown = copy(world, contraption, true);
        contraption.getStorage().getFluids().drain(1000, true);
        NBTTagCompound changes = contraption.getStorage().takeChanges();
        if (changes == null) {
            failures.add("draining a mounted tank changed nothing for clients");
            return;
        }
        shown.getStorage().handleSync(changes);
        FluidStack water = shown.getStorage().getFluids().drain(Integer.MAX_VALUE, false);
        expect(failures, "water a client sees", WATER - 6000, water == null ? 0 : water.amount);
        contraption.getStorage().getFluids()
            .fill(new FluidStack(FluidRegistry.WATER, 1000), true);
    }

    /** Opens the double chest on the structure and moves what is in it to the far end. */
    private void moveThroughScreen(WorldServer world, Contraption contraption, BlockPos floor,
                                   List<String> failures) {
        OrientedContraptionEntity carrier = new OrientedContraptionEntity(world);
        carrier.setContraption(contraption);
        EntityPlayerMP viewer = (EntityPlayerMP) world.playerEntities.get(0);
        BlockPos local = floor.add(CHEST).subtract(contraption.anchor);
        if (!carrier.handlePlayerInteraction(viewer, EnumHand.MAIN_HAND, local)
            || !(viewer.openContainer instanceof ContainerChest screen)) {
            failures.add("a chest on a contraption did not open");
            return;
        }
        IInventory shown = screen.getLowerChestInventory();
        expect(failures, "slots on screen for a double chest", 54, shown.getSizeInventory());
        for (int slot = 0; slot < shown.getSizeInventory() - 1; slot++) {
            if (shown.getStackInSlot(slot).getItem() == Items.DIAMOND) {
                shown.setInventorySlotContents(53, shown.removeStackFromSlot(slot));
                break;
            }
        }
        viewer.closeScreen();
    }

    private void checkCarried(Contraption contraption, String how, List<String> failures) {
        IItemHandler items = contraption.getStorage().getItems();
        expect(failures, "diamonds on " + how + " contraption", 128, count(items, Items.DIAMOND));
        expect(failures, "iron on " + how + " contraption", 80, count(items, Items.IRON_INGOT));
        expect(failures, "coal on " + how + " contraption", 0, count(items, Items.COAL));
        expect(failures, "emeralds on " + how + " contraption", 32, count(items, Items.EMERALD));
        expect(failures, "gold on " + how + " contraption", 5, count(items, Items.GOLD_INGOT));
        expect(failures, "redstone within reach on " + how + " contraption", 0, count(items, Items.REDSTONE));
        expect(failures, "quartz on " + how + " contraption", 7, count(items, Items.QUARTZ));
        expect(failures, "cobblestone from the crate on " + how + " contraption", 64,
            count(items, Item.getItemFromBlock(Blocks.COBBLESTONE)));
        FluidStack water = contraption.getStorage().getFluids().drain(Integer.MAX_VALUE, false);
        expect(failures, "water on " + how + " contraption", WATER, water == null ? 0 : water.amount);
    }

    private void checkBelt(WorldServer world, BlockPos start, List<String> failures) {
        ((BeltBlockEntity) world.getTileEntity(start)).getInventory()
            .addItem(new TransportedItemStack(new ItemStack(Items.GOLD_INGOT, 3)));

        Contraption contraption = assemble(world, start);
        expect(failures, "belts on the contraption", BELT_LENGTH, contraption.getBlocks().size());
        contraption.removeBlocksFromWorld(world, BlockPos.ORIGIN);
        AxisAlignedBB around = new AxisAlignedBB(start, start.add(BELT_LENGTH, 1, 1)).grow(1);
        expect(failures, "items dropped by a lifted belt", 0, drops(world, around));
        for (int i = 0; i < BELT_LENGTH; i++) {
            if (!world.isAirBlock(start.east(i))) {
                failures.add("the lifted belt left " + world.getBlockState(start.east(i)) + " behind");
            }
        }

        contraption.addBlocksToWorld(world, new StructureTransform(contraption.anchor, 0, 0, 0));
        for (int i = 0; i < BELT_LENGTH; i++) {
            if (!BeltBlock.isBelt(world.getBlockState(start.east(i)))) {
                failures.add("the belt landed as " + world.getBlockState(start.east(i)));
                return;
            }
        }
        tick(world, start, BELT_LENGTH);
        expect(failures, "length of the landed belt", BELT_LENGTH,
            ((BeltBlockEntity) world.getTileEntity(start)).beltLength);

        world.setBlockToAir(start.east());
        expect(failures, "items from the broken belt", 3, drops(world, around));
        if (BeltBlock.isBelt(world.getBlockState(start))) {
            failures.add("breaking one belt left the rest of the run standing");
        }
    }

    /** Stands a column on its head, then lays it flat, where it is three tanks of one block each. */
    private void checkTurnedTanks(WorldServer world, BlockPos pos, List<String> failures) {
        for (int angle : new int[] { 180, 90 }) {
            String how = "a tank column turned " + angle + " degrees";
            for (int y = 0; y < 3; y++) {
                world.setBlockState(pos.up(y), AllBlocks.FLUID_TANK.getDefaultState());
            }
            FluidTankBlockEntity controller = (FluidTankBlockEntity) world.getTileEntity(pos);
            controller.lazyTick();
            controller.getTank().setFluid(new FluidStack(FluidRegistry.WATER, WATER));
            Contraption contraption = assemble(world, pos);
            expect(failures, "blocks of " + how, 3, contraption.getBlocks().size());

            StructureTransform transform = land(world, contraption, angle, 0, 0);
            BlockPos last = transform.apply(new BlockPos(0, 2, 0));
            for (String when : new String[] { " as it landed", " after a while" }) {
                expect(failures, "water in " + how + when, WATER, angle == 180 ? water(world, last)
                    : water(world, pos) + water(world, transform.apply(BlockPos.ORIGIN.up()))
                        + water(world, last));
                tickAll(world, contraption, transform);
            }
            clear(world, pos);
        }

        for (int angle : new int[] { 0, 180 }) {
            for (int y = 0; y < 2; y++) {
                world.setBlockState(pos.up(y), AllBlocks.CREATIVE_FLUID_TANK.getDefaultState());
            }
            ((FluidTankBlockEntity) world.getTileEntity(pos)).getTank()
                .setFluid(new FluidStack(FluidRegistry.WATER, 1));
            Contraption contraption = assemble(world, pos);
            contraption.getStorage().getFluids().drain(Integer.MAX_VALUE, true);
            StructureTransform transform = land(world, contraption, angle, 0, 0);
            ((FluidTankBlockEntity) world.getTileEntity(pos)).getControllerBlockEntity().lazyTick();
            expect(failures, "water in a drained creative tank turned " + angle + " degrees", 16_000,
                water(world, transform.apply(BlockPos.ORIGIN.up())));
            clear(world, pos);
        }
    }

    /** Fluid that its own column cannot hold any more goes elsewhere, and none of it is lost. */
    private void checkCrowdedTanks(WorldServer world, BlockPos pos, List<String> failures) {
        BlockPos single = pos.south();
        for (int angle : new int[] { 90, 270 }) {
            for (int y = 0; y < 3; y++) {
                world.setBlockState(pos.up(y), AllBlocks.FLUID_TANK.getDefaultState());
            }
            world.setBlockState(single, AllBlocks.FLUID_TANK.getDefaultState());
            for (BlockPos tank : new BlockPos[] { pos, single }) {
                FluidTankBlockEntity controller = (FluidTankBlockEntity) world.getTileEntity(tank);
                controller.lazyTick();
                controller.getTank().setFluid(
                    new FluidStack(FluidRegistry.WATER, controller.getTank().getCapacity()));
            }
            SuperGlueEntity glue = new SuperGlueEntity(world, SuperGlueEntity.span(pos, single));
            world.spawnEntity(glue);
            Contraption contraption = assemble(world, pos);
            expect(failures, "blocks of two glued tanks", 4, contraption.getBlocks().size());
            StructureTransform transform = land(world, contraption, angle, 0, 0);
            int total = 0;
            for (BlockPos local : contraption.getBlocks().keySet()) {
                FluidTankBlockEntity tank =
                    (FluidTankBlockEntity) world.getTileEntity(transform.apply(local));
                total += tank.isController() ? tank.getTank().getFluidAmount() : 0;
            }
            expect(failures, "water in full tanks turned " + angle + " degrees", 32_000, total);
            world.getEntitiesWithinAABB(SuperGlueEntity.class, new AxisAlignedBB(pos).grow(6))
                .forEach(SuperGlueEntity::setDead);
            clear(world, pos);
        }

        this.checkResizedTank(world, pos, failures);

        BlockPos top = pos.up();
        for (boolean creative : new boolean[] { false, true }) {
            world.setBlockState(top, creative ? AllBlocks.CREATIVE_FLUID_TANK.getDefaultState()
                : AllBlocks.FLUID_TANK.getDefaultState());
            FluidTankBlockEntity lifted = (FluidTankBlockEntity) world.getTileEntity(top);
            lifted.lazyTick();
            lifted.getTank().setFluid(new FluidStack(FluidRegistry.WATER, 8_000));
            Contraption contraption = assemble(world, top);
            contraption.removeBlocksFromWorld(world, BlockPos.ORIGIN);
            world.setBlockState(pos, AllBlocks.FLUID_TANK.getDefaultState());
            FluidTankBlockEntity standing = (FluidTankBlockEntity) world.getTileEntity(pos);
            standing.getTank().setFluid(new FluidStack(FluidRegistry.LAVA, 8_000));
            contraption.addBlocksToWorld(world, new StructureTransform(contraption.anchor, 0, 0, 0));

            String what = creative ? "a creative tank" : "a water tank";
            FluidStack below = standing.getTank().getFluid();
            if (below == null || below.getFluid() != FluidRegistry.LAVA || below.amount != 8_000) {
                failures.add(what + " set down on a lava tank left it holding "
                    + (below == null ? "nothing" : below.amount + " " + below.getFluid().getName()));
            }
            world.setBlockToAir(pos);
            ((FluidTankBlockEntity) world.getTileEntity(top)).lazyTick();
            expect(failures, "water back in " + what + " with the lava tank gone", 8_000,
                water(world, top));
            clear(world, pos);
        }
    }

    /** Fluid that was lifted before the capacity of a tank was doubled still comes down. */
    private void checkResizedTank(WorldServer world, BlockPos pos, List<String> failures) {
        world.setBlockState(pos, AllBlocks.FLUID_TANK.getDefaultState());
        FluidTankBlockEntity tank = (FluidTankBlockEntity) world.getTileEntity(pos);
        tank.lazyTick();
        tank.getTank().setFluid(new FluidStack(FluidRegistry.WATER, 8_000));
        Contraption contraption = assemble(world, pos);
        int capacity = FluidsConfig.FLUID_TANK_CAPACITY;
        FluidsConfig.FLUID_TANK_CAPACITY = 2 * capacity;
        try {
            land(world, contraption, 0, 0, 0);
            expect(failures, "water in a tank whose capacity was doubled in the air", 8_000,
                water(world, pos));
        } finally {
            FluidsConfig.FLUID_TANK_CAPACITY = capacity;
        }
        clear(world, pos);
    }

    /** Every kind of run, in both directions, after every turn that leaves it a belt. */
    private void checkTurnedBelts(WorldServer world, BlockPos pos, List<String> failures) {
        Vec3i[] runs = { new Vec3i(3, 0, 0), new Vec3i(0, 0, 3), new Vec3i(0, 3, 0),
            new Vec3i(3, 3, 0), new Vec3i(0, 3, 3), new Vec3i(3, -3, 0), new Vec3i(0, -3, 3) };
        for (Vec3i run : runs) {
            for (EnumFacing.Axis shaft : EnumFacing.Axis.values()) {
                boolean diagonal = run.getY() != 0 && run.getX() + run.getZ() != 0;
                int alongShaft = switch (shaft) {
                    case X -> run.getX();
                    case Y -> diagonal ? 1 : run.getY();
                    case Z -> run.getZ();
                };
                if (alongShaft != 0) {
                    continue;
                }
                for (boolean backwards : new boolean[] { false, true }) {
                    for (EnumFacing.Axis axis : EnumFacing.Axis.values()) {
                        for (int angle = 90; angle < 360; angle += 90) {
                            boolean climbsSideways = diagonal && angle != 180
                                && axis != EnumFacing.Axis.Y && axis != shaft;
                            if (!climbsSideways) {
                                this.checkTurnedBelt(world, pos, pos.add(run), shaft, backwards, axis,
                                    angle, failures);
                            }
                        }
                    }
                }
            }
        }
    }

    private void checkTurnedBelt(WorldServer world, BlockPos one, BlockPos other, EnumFacing.Axis shaft,
                                 boolean backwards, EnumFacing.Axis axis, int angle,
                                 List<String> failures) {
        IBlockState shaftState = AllBlocks.SHAFT.getDefaultState()
            .withProperty(RotatedPillarKineticBlock.AXIS, shaft);
        world.setBlockState(one, shaftState);
        world.setBlockState(other, shaftState);
        if (shaft == EnumFacing.Axis.Y) {
            // The connector only lays a segment on its side where there is a shaft.
            for (BlockPos pos : BlockPos.getAllInBox(one, other)) {
                world.setBlockState(pos, shaftState);
            }
        }
        BlockPos start = backwards ? other : one;
        BeltConnectorItem.createBelts(world, start, backwards ? one : other);
        String how = "a " + BeltBlock.getSlope(world.getBlockState(start)) + " belt towards "
            + (backwards ? one.subtract(other) : other.subtract(one)) + " with its shaft along " + shaft
            + ", turned " + angle + " degrees about " + axis;
        ((SmartBlockEntity) world.getTileEntity(start)).update();

        Contraption contraption =
            assemble(world, start, backwards ? EnumFacing.DOWN : EnumFacing.UP);
        StructureTransform transform = land(world, contraption,
            axis == EnumFacing.Axis.X ? angle : 0, axis == EnumFacing.Axis.Y ? angle : 0,
            axis == EnumFacing.Axis.Z ? angle : 0);
        tickAll(world, contraption, transform);
        for (BlockPos local : contraption.getBlocks().keySet()) {
            BlockPos at = transform.apply(local);
            IBlockState state = world.getBlockState(at);
            if (!BeltBlock.isBelt(state)) {
                failures.add(how + ", landed as " + state);
                break;
            }
            expect(failures, "length of " + how, 4, ((BeltBlockEntity) world.getTileEntity(at)).beltLength);
            if (((BeltBlock) state.getBlock()).getRotationAxis(state) != transform.rotateAxis(shaft)) {
                failures.add(how + ", has its shafts across " + state);
            }
        }
        expect(failures, "items dropped by " + how, 0, drops(world, new AxisAlignedBB(start).grow(6)));
        clear(world, start);
    }

    private void checkTurnedVaults(WorldServer world, BlockPos pos, List<String> failures) {
        for (int[] turn : new int[][] { { 0, 180, 0 }, { 0, 90, 0 }, { 0, 0, 180 }, { 0, 0, 90 } }) {
            String how = "a vault turned by " + turn[0] + ", " + turn[1] + ", " + turn[2];
            for (int x = 0; x < 3; x++) {
                world.setBlockState(pos.east(x), AllBlocks.ITEM_VAULT.getDefaultState());
            }
            for (int i = 0; i < 9; i++) {
                ((SmartBlockEntity) world.getTileEntity(pos.east(i % 3))).update();
            }
            for (int x = 0; x < 3; x++) {
                fill(world, pos, x * LogisticsConfig.VAULT_CAPACITY, Items.IRON_INGOT, x + 1);
            }

            Contraption contraption = assemble(world, pos);
            expect(failures, "blocks of " + how, 3, contraption.getBlocks().size());
            StructureTransform transform = land(world, contraption, turn[0], turn[1], turn[2]);
            BlockPos end = transform.apply(new BlockPos(2, 0, 0));
            if (turn[2] == 0) {
                expect(failures, "slots as it landed in " + how, 60, handler(world, end).getSlots());
            }
            for (int i = 0; i < 3; i++) {
                tickAll(world, contraption, transform);
            }
            if (turn[2] == 90) {
                int iron = 0;
                for (BlockPos local : contraption.getBlocks().keySet()) {
                    iron += count(handler(world, transform.apply(local)), Items.IRON_INGOT);
                }
                expect(failures, "iron in " + how, 6, iron);
            } else {
                for (BlockPos at : new BlockPos[] { pos, end }) {
                    expect(failures, "slots in " + how, 60, handler(world, at).getSlots());
                    expect(failures, "iron in " + how, 6, count(handler(world, at), Items.IRON_INGOT));
                }
            }
            clear(world, pos);
        }
    }

    private void checkBells(WorldServer world, BlockPos pos, List<String> failures) {
        IBlockState planks = Blocks.PLANKS.getDefaultState();
        IBlockState bell = AllBlocks.PECULIAR_BELL.getDefaultState();
        IBlockState hanging = bell.withProperty(AbstractBellBlock.ATTACHMENT,
            AbstractBellBlock.Attachment.CEILING);

        // In the order a structure keeps these, the bell comes before what it hangs from.
        world.setBlockState(pos, planks);
        world.setBlockState(pos.add(-2, 0, 0), planks);
        world.setBlockState(pos.add(-1, 1, 0), planks);
        world.setBlockState(pos.add(-1, 0, 0), hanging);
        world.spawnEntity(new SuperGlueEntity(world, SuperGlueEntity.span(pos.add(-2, 0, 0), pos.up())));
        Contraption contraption = assemble(world, pos);
        expect(failures, "blocks glued to a bell", 4, contraption.getBlocks().size());
        land(world, contraption, 0, 0, 0);
        if (world.getBlockState(pos.add(-1, 0, 0)) != hanging) {
            failures.add("a hanging bell landed as " + world.getBlockState(pos.add(-1, 0, 0)));
        }
        expect(failures, "items dropped by a landed bell", 0, drops(world, new AxisAlignedBB(pos).grow(4)));
        for (SuperGlueEntity glue : world.getEntitiesWithinAABB(SuperGlueEntity.class,
            new AxisAlignedBB(pos).grow(4))) {
            glue.setDead();
        }
        clear(world, pos);

        world.setBlockState(pos, planks);
        world.setBlockState(pos.up(), bell);
        world.setBlockState(pos.down(), hanging);
        world.setBlockState(pos.east(), bell.withProperty(AbstractBellBlock.FACING, EnumFacing.EAST)
            .withProperty(AbstractBellBlock.ATTACHMENT, AbstractBellBlock.Attachment.SINGLE_WALL));
        contraption = assemble(world, pos, EnumFacing.NORTH);
        expect(failures, "bells carried by the block they are on", 4, contraption.getBlocks().size());
        StructureTransform transform = land(world, contraption, 0, 90, 0);
        world.notifyNeighborsOfStateChange(pos, Blocks.PLANKS, false);
        for (BlockPos local : contraption.getBlocks().keySet()) {
            if (world.isAirBlock(transform.apply(local))) {
                failures.add("a bell at " + local + " fell off the block it was turned with");
            }
        }
        clear(world, pos);
        drops(world, new AxisAlignedBB(pos).grow(4));
    }

    /** None of these is glued, and each falls off if its support or its own facing goes missing. */
    private void checkAttached(WorldServer world, BlockPos pos, List<String> failures) {
        for (int angle : new int[] { 0, 90, 180, 270 }) {
            world.setBlockState(pos, Blocks.PLANKS.getDefaultState());
            world.setBlockState(pos.up(), AllBlocks.PULSE_REPEATER.getDefaultState());
            world.setBlockState(pos.east(), AllBlocks.REDSTONE_LINK.getDefaultState()
                .withProperty(RedstoneLinkBlock.FACING, EnumFacing.EAST));
            world.setBlockState(pos.west(), AllBlocks.ANALOG_LEVER.getDefaultState()
                .withProperty(AnalogLeverBlock.FACE, AnalogLeverBlock.Face.WALL)
                .withProperty(AnalogLeverBlock.FACING, EnumFacing.WEST));
            world.setBlockState(pos.north(), AllBlocks.CLIPBOARD.getDefaultState()
                .withProperty(ClipboardBlock.FACE, ClipboardBlock.Face.WALL)
                .withProperty(ClipboardBlock.FACING, EnumFacing.NORTH));
            Contraption contraption = assemble(world, pos);
            expect(failures, "blocks carried by the planks they hang on", 5,
                contraption.getBlocks().size());
            StructureTransform transform = land(world, contraption, 0, angle, 0);
            world.notifyNeighborsOfStateChange(pos, Blocks.PLANKS, false);
            contraption.getBlocks().forEach((local, info) -> {
                BlockPos landed = transform.apply(local);
                if (world.getBlockState(landed).getBlock() != info.state().getBlock()) {
                    failures.add(info.state() + " turned " + angle + " degrees landed as "
                        + world.getBlockState(landed));
                }
            });
            expect(failures, "items dropped by attached blocks turned " + angle + " degrees", 0,
                drops(world, new AxisAlignedBB(pos).grow(4)));
            clear(world, pos);
        }
    }

    /**
     * Neither structure is spawned, because the held items are more than the client accepts for the
     * depot they came from.
     */
    private void checkPayloadLimits(WorldServer world, BlockPos pos, List<String> failures) {
        // Empty strings are two bytes each to send and far more to a client counting what it reads.
        NBTTagList many = new NBTTagList();
        for (int i = 0; i < 100_000; i++) {
            many.appendTag(new NBTTagString(""));
        }
        OrientedContraptionEntity detailed = this.depotHolding(world, pos, many);
        ByteBuf buffer = Unpooled.buffer();
        detailed.writeSpawnData(buffer);
        OrientedContraptionEntity received = new OrientedContraptionEntity(world);
        received.readSpawnData(buffer);
        if (received.getContraption() == null) {
            failures.add("a detailed structure never reached the client");
        }

        List<ITextComponent> messages = new ArrayList<>();
        FakePlayer player = pickUp(world, pos, detailed, messages);
        if (detailed.isDead || !player.inventory.isEmpty()) {
            failures.add("a cart contraption too large for its item was picked up");
        }
        if (messages.size() != 1 || !(messages.get(0) instanceof TextComponentTranslation message)
            || !message.getKey().equals("prompt.contraption.minecart_contraption_too_big")) {
            failures.add("the refused pickup said " + messages);
        }

        NBTTagList large = new NBTTagList();
        for (int i = 0; i < 20; i++) {
            large.appendTag(new NBTTagString("x".repeat(60_000)));
        }
        buffer = Unpooled.buffer();
        this.depotHolding(world, pos, large).writeSpawnData(buffer);
        if (buffer.readableBytes() > 1_048_576) {
            failures.add("the spawn payload grew to " + buffer.readableBytes() + " bytes");
        }
        received = new OrientedContraptionEntity(world);
        received.readSpawnData(buffer);
        if (received.getContraption() != null) {
            failures.add("a structure over the limit was sent to the client");
        }

        messages.clear();
        OrientedContraptionEntity small = this.depotHolding(world, pos, new NBTTagList());
        player = pickUp(world, pos, small, messages);
        if (!small.isDead || !messages.isEmpty() || player.inventory.getStackInSlot(0).isEmpty()) {
            failures.add("a small cart contraption could not be picked up");
        }
    }

    private OrientedContraptionEntity depotHolding(WorldServer world, BlockPos pos, NBTTagList data) {
        world.setBlockState(pos, AllBlocks.DEPOT.getDefaultState());
        ItemStack stack = new ItemStack(Items.DIAMOND);
        stack.setTagInfo("Data", data);
        ((DepotBlockEntity) world.getTileEntity(pos)).setHeldItem(stack);
        Contraption contraption = assemble(world, pos);
        contraption.removeBlocksFromWorld(world, BlockPos.ORIGIN);
        return OrientedContraptionEntity.create(world, contraption, EnumFacing.NORTH);
    }

    private static FakePlayer pickUp(WorldServer world, BlockPos pos, OrientedContraptionEntity entity,
                                     List<ITextComponent> messages) {
        EntityMinecart cart = EntityMinecart.create(world, pos.getX() + 0.5, pos.getY(),
            pos.getZ() + 0.5, EntityMinecart.Type.RIDEABLE);
        entity.startRiding(cart);
        FakePlayer player =
            new FakePlayer(world, new GameProfile(UUID.randomUUID(), "[Prompt check]")) {
                @Override
                public void sendStatusMessage(ITextComponent message, boolean actionBar) {
                    messages.add(message);
                }
            };
        player.setSneaking(true);
        MinecartContraptionItem.onPickUpCartContraption(
            new PlayerInteractEvent.EntityInteract(player, EnumHand.MAIN_HAND, cart));
        return player;
    }

    private static BlockPos wheel(BlockPos plot) {
        return plot.add(4, 1, 4);
    }

    private static BlockPos storage(BlockPos plot) {
        return plot.add(1, 1, 10);
    }

    private static BlockPos belt(BlockPos plot) {
        return plot.add(14, 1, 10);
    }

    private static IBlockState bearing() {
        return AllBlocks.MECHANICAL_BEARING.getDefaultState()
            .withProperty(MechanicalBearingBlock.FACING, EnumFacing.UP);
    }

    private static void createBelt(WorldServer world, BlockPos start, int length) {
        IBlockState shaft = AllBlocks.SHAFT.getDefaultState()
            .withProperty(RotatedPillarKineticBlock.AXIS, EnumFacing.Axis.Z);
        world.setBlockState(start, shaft);
        world.setBlockState(start.east(length - 1), shaft);
        BeltConnectorItem.createBelts(world, start, start.east(length - 1));
    }

    private static void tick(WorldServer world, BlockPos start, int length) {
        for (int i = 0; i < length; i++) {
            ((SmartBlockEntity) world.getTileEntity(start.east(i))).update();
        }
    }

    /** Lifts what holds onto {@code pos} and leaves it hanging there, with nothing moving it. */
    private static ControlledContraptionEntity hang(WorldServer world, BlockPos pos) {
        return hang(world, assemble(world, pos));
    }

    private static ControlledContraptionEntity hang(WorldServer world, Contraption contraption) {
        contraption.removeBlocksFromWorld(world, BlockPos.ORIGIN);
        ControlledContraptionEntity entity = new ControlledContraptionEntity(world);
        entity.setContraption(contraption);
        entity.setPosition(contraption.anchor.getX(), contraption.anchor.getY(),
            contraption.anchor.getZ());
        return entity;
    }

    private static EntityPig pig(WorldServer world, double x, double y, double z) {
        EntityPig pig = new EntityPig(world);
        pig.setPosition(x, y, z);
        world.spawnEntity(pig);
        return pig;
    }

    private static void glue(WorldServer world, BlockPos from, BlockPos to) {
        world.spawnEntity(new SuperGlueEntity(world, SuperGlueEntity.span(from, to)));
    }

    /** Clears the blocks and everything but players. */
    private static void sweep(WorldServer world, BlockPos center) {
        clear(world, center);
        for (Entity entity : world.getEntitiesWithinAABB(Entity.class,
            new AxisAlignedBB(center).grow(8), entity -> !(entity instanceof EntityPlayer))) {
            world.removeEntityDangerously(entity);
        }
    }

    /** Lifts a structure and sets it down turned about its anchor. */
    private static StructureTransform land(WorldServer world, Contraption contraption, float x, float y,
                                           float z) {
        contraption.removeBlocksFromWorld(world, BlockPos.ORIGIN);
        StructureTransform transform = new StructureTransform(contraption.anchor, x, y, z);
        contraption.addBlocksToWorld(world, transform);
        return transform;
    }

    private static void tickAll(WorldServer world, Contraption contraption, StructureTransform transform) {
        for (BlockPos local : contraption.getBlocks().keySet()) {
            if (world.getTileEntity(transform.apply(local)) instanceof SmartBlockEntity blockEntity) {
                blockEntity.update();
            }
        }
    }

    private static void clear(WorldServer world, BlockPos center) {
        for (BlockPos pos : BlockPos.getAllInBox(center.add(-4, -4, -4), center.add(4, 4, 4))) {
            world.setBlockToAir(pos);
        }
        drops(world, new AxisAlignedBB(center).grow(6));
    }

    private static int water(WorldServer world, BlockPos pos) {
        FluidStack held = world.getTileEntity(pos)
            .getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null)
            .drain(Integer.MAX_VALUE, false);
        return held == null ? 0 : held.amount;
    }

    /** Assembles whatever holds onto {@code pos}, as a bearing underneath it would. */
    private static Contraption assemble(WorldServer world, BlockPos pos) {
        return assemble(world, pos, EnumFacing.UP);
    }

    private static Contraption assemble(WorldServer world, BlockPos pos, EnumFacing bearing) {
        BearingContraption contraption = new BearingContraption(false, bearing);
        try {
            if (!contraption.assemble(world, pos.offset(bearing.getOpposite()))) {
                throw new IllegalStateException("nothing to assemble at " + pos);
            }
        } catch (AssemblyException e) {
            throw new IllegalStateException(e);
        }
        return contraption;
    }

    private static Contraption copy(WorldServer world, Contraption contraption, boolean spawnPacket) {
        return Contraption.fromNBT(world, contraption.writeNBT(new NBTTagCompound(), spawnPacket),
            spawnPacket);
    }

    private static IItemHandler handler(WorldServer world, BlockPos pos) {
        return world.getTileEntity(pos)
            .getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, EnumFacing.UP);
    }

    private static void fill(WorldServer world, BlockPos pos, int slot, Item item, int count) {
        handler(world, pos).insertItem(slot, new ItemStack(item, count), false);
    }

    private static void take(IItemHandler inventory, Item item, int count) {
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            if (inventory.getStackInSlot(slot).getItem() == item) {
                count -= inventory.extractItem(slot, count, false).getCount();
            }
        }
    }

    private static int count(IItemHandler inventory, Item item) {
        int count = 0;
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            count += stack.getItem() == item ? stack.getCount() : 0;
        }
        return count;
    }

    /** Counts the items lying in {@code area} and clears them. */
    private static int drops(WorldServer world, AxisAlignedBB area) {
        int count = 0;
        for (EntityItem drop : world.getEntitiesWithinAABB(EntityItem.class, area, drop -> !drop.isDead)) {
            count += drop.getItem().getCount();
            drop.setDead();
        }
        return count;
    }

    private static void expect(List<String> failures, String what, int expected, int found) {
        if (expected != found) {
            failures.add(what + ": expected " + expected + ", found " + found);
        }
    }

    private static final class DrawnActor implements MovementBehaviour {

        private boolean drawsItself;

        private int drawn;

        @Override
        public boolean disableBlockEntityRendering() {
            return this.drawsItself;
        }

        @Override
        public void renderInContraption(MovementContext context, ContraptionWorld renderWorld,
                                        PoseStack pose, MultiBufferSource buffer, float partialTick,
                                        int packedLight) {
            this.drawn++;
        }
    }

    public static final class DisassemblySounds {

        private int heard;

        @SubscribeEvent
        public void onSound(PlaySoundAtEntityEvent event) {
            if (FMLCommonHandler.instance().getEffectiveSide() == Side.SERVER
                && event.getSound().getRegistryName().getPath().equals("contraption_disassemble")) {
                this.heard++;
            }
        }
    }
}
