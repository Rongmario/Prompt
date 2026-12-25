/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.items.CapabilityItemHandler;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.content.kinetics.belt.BeltBlockEntity;
import zone.rong.prompt.content.kinetics.belt.item.BeltConnectorItem;
import zone.rong.prompt.content.kinetics.motor.CreativeMotorBlockEntity;
import zone.rong.prompt.content.logistics.chute.ChuteBlock;
import zone.rong.prompt.content.logistics.chute.ChuteBlockEntity;
import zone.rong.prompt.content.logistics.depot.EjectorBlockEntity;
import zone.rong.prompt.content.logistics.depot.EjectorTriggerPacket;
import zone.rong.prompt.content.logistics.funnel.BeltFunnelBlock;
import zone.rong.prompt.content.logistics.funnel.FunnelBlock;
import zone.rong.prompt.content.logistics.funnel.FunnelBlockEntity;
import zone.rong.prompt.content.logistics.tunnel.BeltTunnelBlockEntity;
import zone.rong.prompt.content.logistics.tunnel.BrassTunnelBlockEntity;
import zone.rong.prompt.content.logistics.tunnel.BrassTunnelBlockEntity.SelectionMode;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import zone.rong.prompt.selfcheck.WorldCheck;

/**
 * Chutes, funnels, tunnels and the ejector. Items go onto the belts once the belts turn, and the
 * flaps and the thrown player are read off the client while the world runs.
 */
public final class ItemTransportCheck implements WorldCheck {

    private static final int BELT_LAST = 7;

    private static final int THROWN_ID = -7312;

    private BlockPos plot;

    private WorldServer world;

    private int serverTicks;

    private boolean stoodPlayer;

    private boolean sawHalfReleased;

    private boolean tookItemsMidRelease;

    private final Swing beltFunnelFlap = new Swing();

    private final Swing idleFunnelFlap = new Swing();

    private final Swing tunnelEntry = new Swing();

    private final Swing tunnelExit = new Swing();

    private EntityOtherPlayerMP thrown;

    /** What the client's ejector gave the player on it, once it has. */
    private volatile String throwResult = "no player was put on the ejector";

    @Override
    public void build(WorldServer world, BlockPos plot) {
        this.world = world;
        this.plot = plot;
        this.buildChutes();
        this.buildFunnels();

        // One run with a funnel and a tunnel on it.
        this.buildBelts(10, 1);
        this.put(4, 1, 9, Blocks.CHEST.getDefaultState());
        this.put(4, 1, 10, AllBlocks.BRASS_BELT_FUNNEL.get().getDefaultState()
            .withProperty(BeltFunnelBlock.HORIZONTAL_FACING, EnumFacing.SOUTH)
            .withProperty(BeltFunnelBlock.SHAPE, BeltFunnelBlock.Shape.PULLING));
        this.setExactFilter(this.at(4, 1, 10), 5);
        this.put(7, 1, 10, AllBlocks.ANDESITE_TUNNEL.get().getDefaultState());

        // Two pairs of runs, each pair joined by brass tunnels.
        for (int z : new int[] {13, 18}) {
            this.buildBelts(z, 2);
            this.put(5, 1, z, AllBlocks.BRASS_TUNNEL.get().getDefaultState());
            this.put(5, 1, z + 1, AllBlocks.BRASS_TUNNEL.get().getDefaultState());
        }
        this.filter(this.at(5, 1, 14)).setFilter(new ItemStack(Items.IRON_INGOT));

        this.put(17, 0, 12, AllBlocks.DEPOT.get().getDefaultState());
        this.put(14, 0, 12, AllBlocks.WEIGHTED_EJECTOR.get().getDefaultState()
            .withProperty(HorizontalKineticBlock.HORIZONTAL_FACING, EnumFacing.EAST));
        this.motor(14, 0, 11);

        MinecraftForge.EVENT_BUS.register(this);
    }

    /** A vertical chute over a diagonal one over a vertical one over a chest, once per direction. */
    private void buildChutes() {
        for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL) {
            BlockPos chest = this.chuteChest(facing);
            this.world.setBlockState(chest, Blocks.CHEST.getDefaultState());
            this.world.setBlockState(chest.up(), AllBlocks.CHUTE.get().getDefaultState());
            BlockPos diagonal = chest.up(2).offset(facing);
            this.world.setBlockState(diagonal, AllBlocks.CHUTE.get().getDefaultState()
                .withProperty(ChuteBlock.FACING, facing));
            this.world.setBlockState(diagonal.up(), AllBlocks.CHUTE.get().getDefaultState());
            ((ChuteBlockEntity) this.world.getTileEntity(diagonal.up()))
                .setItem(new ItemStack(Items.IRON_INGOT));
        }
    }

    private BlockPos chuteChest(EnumFacing facing) {
        return this.at(3 + 5 * facing.getHorizontalIndex(), 0, 2);
    }

    private void buildFunnels() {
        this.wallFunnel(2, AllBlocks.ANDESITE_FUNNEL.get(), true);
        this.fill(this.at(2, 1, 6), 10);

        this.wallFunnel(7, AllBlocks.BRASS_FUNNEL.get(), true);
        this.setExactFilter(this.at(8, 1, 6), 5);
        this.fill(this.at(7, 1, 6), 12);

        this.wallFunnel(12, AllBlocks.ANDESITE_FUNNEL.get(), false);
        this.put(13, 0, 6, AllBlocks.CHUTE.get().getDefaultState());

        this.wallFunnel(16, AllBlocks.BRASS_FUNNEL.get(), false);
        this.filter(this.at(17, 1, 6)).setFilter(new ItemStack(Items.IRON_INGOT));
        this.put(17, 0, 6, AllBlocks.DEPOT.get().getDefaultState());

        this.wallFunnel(20, AllBlocks.BRASS_FUNNEL.get(), true);
    }

    private void wallFunnel(int x, Block funnel, boolean extracting) {
        this.put(x, 1, 6, Blocks.CHEST.getDefaultState());
        this.put(x + 1, 1, 6, funnel.getDefaultState()
            .withProperty(FunnelBlock.FACING, EnumFacing.EAST)
            .withProperty(FunnelBlock.EXTRACTING, extracting));
    }

    /** Runs side by side that all travel east into a wall. */
    private void buildBelts(int z, int runs) {
        this.motor(2, 0, z - 1);
        IBlockState shaft = AllBlocks.SHAFT.getDefaultState()
            .withProperty(RotatedPillarKineticBlock.AXIS, EnumFacing.Axis.Z);
        for (int run = z; run < z + runs; run++) {
            this.put(2, 0, run, shaft);
            this.put(2 + BELT_LAST, 0, run, shaft);
            BeltConnectorItem.createBelts(this.world, this.at(2, 0, run),
                this.at(2 + BELT_LAST, 0, run));
            this.put(3 + BELT_LAST, 0, run, Blocks.STONE.getDefaultState());
        }
    }

    private void motor(int x, int y, int z) {
        this.put(x, y, z, AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.SOUTH));
        ((CreativeMotorBlockEntity) this.world.getTileEntity(this.at(x, y, z)))
            .setGeneratedSpeed(-128);
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        this.serverTicks++;
        BrassTunnelBlockEntity first = this.tunnel(18);
        BrassTunnelBlockEntity second = this.tunnel(19);
        switch (this.serverTicks) {
            case 10 -> {
                this.setMode(this.tunnel(13), SelectionMode.PREFER_NEAREST);
                this.setMode(first, SelectionMode.SYNCHRONIZE);
            }
            case 20 -> {
                this.load(10, new ItemStack(Blocks.COBBLESTONE, 8));
                this.load(13, new ItemStack(Items.IRON_INGOT));
            }
            case 40, 60 -> this.load(13, new ItemStack(Items.IRON_INGOT));
            case 45 -> {
                first.setStackToDistribute(new ItemStack(Blocks.COBBLESTONE), EnumFacing.WEST);
                second.setStackToDistribute(new ItemStack(Blocks.COBBLESTONE), EnumFacing.WEST);
            }
            case 50 -> this.filter(this.at(21, 1, 6)).setFilter(new ItemStack(Items.IRON_INGOT));
            default -> { }
        }

        if (this.serverTicks > 45 && first.getStackToDistribute().isEmpty()
            != second.getStackToDistribute().isEmpty()) {
            this.sawHalfReleased = true;
            this.tookItemsMidRelease |= first.canTakeItems() || second.canTakeItems();
        }
    }

    private void setMode(BrassTunnelBlockEntity tunnel, SelectionMode mode) {
        for (int step = 0; step < mode.ordinal(); step++) {
            tunnel.cycleSelectionMode(FakePlayerFactory.getMinecraft(this.world));
        }
    }

    private void load(int z, ItemStack stack) {
        this.world.getTileEntity(this.at(2, 0, z))
            .getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, EnumFacing.UP)
            .insertItem(0, stack, false);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        WorldClient client = Minecraft.getMinecraft().world;
        if (event.phase != TickEvent.Phase.END || client == null) {
            return;
        }
        if (client.getTileEntity(this.at(4, 1, 10)) instanceof FunnelBlockEntity funnel) {
            this.beltFunnelFlap.sample(funnel.flap);
        }
        if (client.getTileEntity(this.at(21, 1, 6)) instanceof FunnelBlockEntity funnel) {
            this.idleFunnelFlap.sample(funnel.flap);
        }
        if (client.getTileEntity(this.at(7, 1, 10)) instanceof BeltTunnelBlockEntity tunnel) {
            this.tunnelEntry.sample(tunnel.flaps.get(EnumFacing.WEST));
            this.tunnelExit.sample(tunnel.flaps.get(EnumFacing.EAST));
        }
        this.throwPlayer(client);
    }

    /** Stands a second player on the client's ejector for one tick and reads the push it gets. */
    private void throwPlayer(WorldClient client) {
        BlockPos pos = this.at(14, 0, 12);
        if (this.thrown != null) {
            this.throwResult = this.thrown.motionX > 0.1 && this.thrown.motionY > 0.1
                && Math.abs(this.thrown.motionZ) < 0.01 ? null
                : String.format("the player on it moved by %.3f %.3f %.3f", this.thrown.motionX,
                    this.thrown.motionY, this.thrown.motionZ);
            client.removeEntityFromWorld(THROWN_ID);
            this.thrown = null;
            return;
        }
        if (this.stoodPlayer
            || !(client.getTileEntity(pos) instanceof EjectorBlockEntity ejector)
            || ejector.getState() != EjectorBlockEntity.State.CHARGED) {
            return;
        }
        this.stoodPlayer = true;
        this.thrown = new EntityOtherPlayerMP(client, new GameProfile(UUID.randomUUID(), "thrown"));
        this.thrown.setPosition(pos.getX() + 0.5, pos.getY() + 13 / 16.0, pos.getZ() + 0.5);
        this.thrown.onGround = true;
        client.addEntityToWorld(THROWN_ID, this.thrown);
        client.getBlockState(pos).getBlock().onLanded(client, this.thrown);
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        MinecraftForge.EVENT_BUS.unregister(this);
        for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL) {
            expect(failures, "items through the " + facing + " diagonal chute",
                this.count(this.chuteChest(facing)), 1);
        }
        this.readFunnels(failures);

        expect(failures, "cobblestone a funnel set to exactly 5 took off a belt",
            this.count(this.at(4, 1, 9)), 5);
        expect(failures, "cobblestone left on that belt", this.countOnBelt(10), 3);
        this.beltFunnelFlap.expect(failures, "collecting belt funnel", true, false);
        this.idleFunnelFlap.expect(failures, "funnel that only had its filter set", false, false);
        this.tunnelEntry.expect(failures, "tunnel's entry side", true, false);
        this.tunnelExit.expect(failures, "tunnel's exit side", false, true);

        expect(failures, "iron sent to the open tunnel output", this.countOnBelt(13), 0);
        expect(failures, "iron sent to the iron filtered tunnel output", this.countOnBelt(14), 3);
        if (!this.sawHalfReleased) {
            failures.add("the synchronised tunnels never released one after the other");
        }
        if (this.tookItemsMidRelease) {
            failures.add("a synchronised tunnel took items before its group had released");
        }
        if (!this.tunnel(18).canTakeItems() || !this.tunnel(19).canTakeItems()) {
            failures.add("the synchronised tunnels take no items after releasing");
        }

        if (this.throwResult != null) {
            failures.add("the ejector threw no player on the client: " + this.throwResult);
        }
        this.readEjectorPacket(failures);
    }

    private void readFunnels(List<String> failures) {
        expect(failures, "items the andesite funnel took in one go", this.dropped(3), 1);
        expect(failures, "items left behind the andesite funnel", this.count(this.at(2, 1, 6)), 9);
        expect(failures, "items the brass funnel set to exactly 5 took", this.dropped(8), 5);

        FakePlayer player = FakePlayerFactory.getMinecraft(this.world);
        player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.GOLD_INGOT));
        for (int x : new int[] {3, 21}) {
            BlockPos pos = this.at(x, 1, 6);
            IBlockState state = this.world.getBlockState(pos);
            state.getBlock().onBlockActivated(this.world, pos, state, player, EnumHand.MAIN_HAND,
                EnumFacing.UP, 0.5F, 1, 0.5F);
            boolean took = this.filter(pos).getFilter().getItem() == Items.GOLD_INGOT;
            if (took != (x == 21)) {
                failures.add(state.getBlock().getRegistryName() + (took ? " took" : " refused")
                    + " a filter");
            }
        }
        player.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);

        BlockPos turned = this.at(3, 1, 6);
        IBlockState extracting = this.world.getBlockState(turned);
        ((FunnelBlock) extracting.getBlock()).onWrenched(extracting, this.world, turned,
            EnumFacing.UP, player);
        if (this.world.getBlockState(turned)
            != extracting.withProperty(FunnelBlock.EXTRACTING, false)) {
            failures.add("the wrench turned " + extracting + " into "
                + this.world.getBlockState(turned));
        }

        IBlockState overChute = this.world.getBlockState(this.at(13, 1, 6));
        if (overChute.getBlock() != AllBlocks.ANDESITE_FUNNEL.get()) {
            failures.add("a wall funnel over a chute turned into " + overChute);
        }

        BlockPos overDepot = this.at(17, 1, 6);
        IBlockState onDepot = this.world.getBlockState(overDepot);
        if (onDepot.getBlock() != AllBlocks.BRASS_BELT_FUNNEL.get()) {
            failures.add("a wall funnel over a depot stayed " + onDepot);
        } else if (this.filter(overDepot).isEmpty()) {
            failures.add("a wall funnel lost its filter on turning into a belt funnel");
        }
    }

    /** A player next to the ejector fires it through the packet, one far away does not. */
    private void readEjectorPacket(List<String> failures) {
        BlockPos pos = this.at(14, 0, 12);
        EjectorBlockEntity ejector = (EjectorBlockEntity) this.world.getTileEntity(pos);
        if (ejector.getState() != EjectorBlockEntity.State.CHARGED) {
            failures.add("the ejector was " + ejector.getState() + ", expected it wound up");
            return;
        }
        FakePlayer player = FakePlayerFactory.getMinecraft(this.world);
        for (int distance : new int[] {30, 0}) {
            player.setPosition(pos.getX() + 0.5 + distance, pos.getY() + 1, pos.getZ() + 0.5);
            new EjectorTriggerPacket(pos).handle(player);
            ejector.update();
            boolean fired = ejector.getState() == EjectorBlockEntity.State.LAUNCHING;
            if (fired != (distance == 0)) {
                failures.add("the ejector " + (fired ? "fired" : "did not fire")
                    + " for a player " + distance + " blocks away");
            }
        }
    }

    private static void expect(List<String> failures, String what, int actual, int expected) {
        if (actual != expected) {
            failures.add(what + ": " + actual + ", expected " + expected);
        }
    }

    private BlockPos at(int x, int y, int z) {
        return this.plot.add(x, y, z);
    }

    private void put(int x, int y, int z, IBlockState state) {
        this.world.setBlockState(this.at(x, y, z), state);
    }

    private BrassTunnelBlockEntity tunnel(int z) {
        return (BrassTunnelBlockEntity) this.world.getTileEntity(this.at(5, 1, z));
    }

    private FilteringBehaviour filter(BlockPos pos) {
        return BlockEntityBehaviour.get(this.world, pos, FilteringBehaviour.TYPE);
    }

    /** Nothing in the game sets an exact amount yet, so it goes in the way a save would. */
    private void setExactFilter(BlockPos pos, int amount) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("Filter", new ItemStack(Blocks.COBBLESTONE).writeToNBT(new NBTTagCompound()));
        tag.setInteger("FilterAmount", amount);
        tag.setBoolean("UpTo", false);
        this.filter(pos).read(tag, false);
    }

    private void fill(BlockPos chest, int amount) {
        ((TileEntityChest) this.world.getTileEntity(chest))
            .setInventorySlotContents(0, new ItemStack(Blocks.COBBLESTONE, amount));
    }

    private int count(BlockPos chest) {
        TileEntityChest inventory = (TileEntityChest) this.world.getTileEntity(chest);
        int total = 0;
        for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
            total += inventory.getStackInSlot(slot).getCount();
        }
        return total;
    }

    private int countOnBelt(int z) {
        return ((BeltBlockEntity) this.world.getTileEntity(this.at(2, 0, z))).getInventory()
            .getTransportedItems().stream().mapToInt(item -> item.stack.getCount()).sum();
    }

    private int dropped(int x) {
        return this.world.getEntitiesWithinAABB(EntityItem.class,
            new AxisAlignedBB(this.at(x, 1, 6)).grow(1.5)).stream()
            .mapToInt(item -> item.getItem().getCount()).sum();
    }

    /** How far a flap swung each way. It starts at a quarter open and settles shut. */
    private static final class Swing {

        private volatile float inward;

        private volatile float outward;

        void sample(LerpedFloat flap) {
            if (flap != null) {
                this.inward = Math.min(this.inward, flap.getValue());
                this.outward = Math.max(this.outward, flap.getValue());
            }
        }

        void expect(List<String> failures, String what, boolean in, boolean out) {
            if (this.inward < -0.5F != in || this.outward > 0.5F != out) {
                failures.add("the flap on the " + what + " swung between " + this.inward + " and "
                    + this.outward);
            }
        }
    }
}
