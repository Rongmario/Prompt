/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.mounted;

import zone.rong.prompt.foundation.advancement.AllAdvancements;
import zone.rong.prompt.foundation.blockEntity.behaviour.scrollValue.ScrollOptionBehaviour;
import zone.rong.prompt.content.contraptions.MoverValueBox;
import net.minecraft.util.math.Vec3i;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.redstone.rail.ControllerRailBlock;
import zone.rong.prompt.content.contraptions.IDisplayAssemblyExceptions;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.block.BlockRailBase;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityMinecartFurnace;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.content.contraptions.AssemblyException;
import zone.rong.prompt.content.contraptions.OrientedContraptionEntity;
import zone.rong.prompt.content.contraptions.minecart.CouplingHandler;
import zone.rong.prompt.content.contraptions.minecart.capability.CapabilityMinecartController;
import zone.rong.prompt.content.contraptions.minecart.capability.MinecartController;
import zone.rong.prompt.content.contraptions.mounted.CartAssemblerBlock.CartAssemblerAction;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * Builds and takes apart the structure standing on its rail.
 *
 * <p>A cart arriving triggers this through the block, and the work happens on the next tick rather
 * than inside the cart's own movement, because assembling pulls blocks out of the world.
 *
 * <p>The cooldown stops a cart that is sitting still from being assembled and disassembled on
 * alternating ticks.
 */
public class CartAssemblerBlockEntity extends SmartBlockEntity
    implements IDisplayAssemblyExceptions {

    private static final int ASSEMBLY_COOLDOWN = 8;

    private ScrollOptionBehaviour<CartMovementMode> movementMode;

    private int ticksSinceMinecartUpdate = ASSEMBLY_COOLDOWN;
    private @Nullable EntityMinecart cartToAssemble;
    private @Nullable AssemblyException lastException;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        this.registerAwardables(behaviours, AllAdvancements.CONTRAPTION_ACTORS);
        // On the two sides the rail does not run out of, just clear of the block.
        behaviours.add(this.movementMode = new ScrollOptionBehaviour<>(CartMovementMode.class,
            "prompt.contraptions.cart_movement_mode", this,
            new MoverValueBox(7, 17.5, (state, side) -> side.getAxis().isHorizontal()
                && side.getAxis() != MountedContraption.railAxis(state))));
    }

    @Override
    public @Nullable AssemblyException getLastAssemblyException() {
        return this.lastException;
    }

    public void assembleNextTick(EntityMinecart cart) {
        if (this.cartToAssemble == null) {
            this.cartToAssemble = cart;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.ticksSinceMinecartUpdate < ASSEMBLY_COOLDOWN) {
            this.ticksSinceMinecartUpdate++;
        }
        if (this.cartToAssemble != null) {
            this.tryAssemble(this.cartToAssemble);
            this.cartToAssemble = null;
        }
    }

    public void tryAssemble(EntityMinecart cart) {
        if (this.ticksSinceMinecartUpdate < ASSEMBLY_COOLDOWN) {
            return;
        }
        this.ticksSinceMinecartUpdate = 0;

        IBlockState state = this.world.getBlockState(this.pos);
        if (!(state.getBlock() instanceof CartAssemblerBlock)) {
            return;
        }

        CartAssemblerAction action = CartAssemblerBlock.getActionForCart(state, cart);
        if (action.shouldAssemble()) {
            this.assemble(this.world, this.pos, cart);
        }
        if (action.shouldDisassemble()) {
            this.disassemble(cart);
        }

        switch (action) {
            case ASSEMBLE_ACCELERATE -> this.accelerate(state, cart);
            case ASSEMBLE_ACCELERATE_DIRECTIONAL -> {
                Vec3i way = ControllerRailBlock.getAccelerationVector(AllBlocks.CONTROLLER_RAIL
                    .getDefaultState()
                    .withProperty(ControllerRailBlock.SHAPE, state.getValue(CartAssemblerBlock.RAIL_SHAPE))
                    .withProperty(ControllerRailBlock.BACKWARDS,
                        state.getValue(ControllerCartAssemblerBlock.BACKWARDS)));
                float speed = cart.getMaxCartSpeedOnRail();
                cart.motionX = way.getX() * speed;
                cart.motionY = 0.0D;
                cart.motionZ = way.getZ() * speed;
            }
            // Pulls the cart onto the rail's centre so the structure lands on the grid.
            case DISASSEMBLE_BRAKE -> {
                Vec3d diff = VecHelper.getCenterOf(this.pos).subtract(cart.getPositionVector());
                cart.motionX = diff.x / 16.0D;
                cart.motionY = 0.0D;
                cart.motionZ = diff.z / 16.0D;
            }
            default -> { }
        }
    }

    /**
     * Pushes the cart along the rail it is on, away from whatever is behind it, so a structure
     * leaving an assembler does not stall on the block it was built against.
     */
    private void accelerate(IBlockState state, EntityMinecart cart) {
        if (new Vec3d(cart.motionX, cart.motionY, cart.motionZ).length() <= 1 / 128.0F) {
            return;
        }

        EnumFacing facing = cart.getHorizontalFacing();
        EnumFacing.Axis axis = MountedContraption.railAxis(state);
        for (EnumFacing side : EnumFacing.values()) {
            if (side.getAxis() != axis) {
                continue;
            }
            BlockPos neighbour = this.pos.offset(side);
            if (this.world.getBlockState(neighbour).isNormalCube()) {
                facing = side.getOpposite();
            }
        }

        float speed = cart.getMaxCartSpeedOnRail();
        cart.motionX = facing.getXOffset() * speed;
        cart.motionY = facing.getYOffset() * speed;
        cart.motionZ = facing.getZOffset() * speed;
    }

    protected void assemble(World world, BlockPos pos, EntityMinecart cart) {
        if (!cart.getPassengers().isEmpty()) {
            return;
        }
        MinecartController controller = CapabilityMinecartController.controllerOf(cart);
        if (controller != null && controller.isCoupledThroughContraption()) {
            return;
        }

        MountedContraption contraption = new MountedContraption(this.movementMode.get());
        try {
            if (!contraption.assemble(world, pos)) {
                return;
            }
            this.lastException = null;
            this.sendData();
        } catch (AssemblyException e) {
            this.lastException = e;
            this.sendData();
            return;
        }

        // The carts are coupled before the structure leaves the world, so a failed coupling
        // leaves the build standing rather than half taken apart.
        boolean coupled = contraption.connectedCart != null;
        if (coupled) {
            cart.setPosition(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
            if (!CouplingHandler.tryToCoupleCarts(null, world, cart.getEntityId(),
                contraption.connectedCart.getEntityId())) {
                return;
            }
        }

        contraption.removeBlocksFromWorld(world, BlockPos.ORIGIN);
        contraption.startMoving(world);
        contraption.expandBoundsAroundAxis(EnumFacing.Axis.Y);

        EnumFacing orientation = this.initialOrientation(world, pos, contraption, cart);
        OrientedContraptionEntity entity =
            OrientedContraptionEntity.create(world, contraption, orientation);
        if (coupled) {
            entity.setCouplingId(cart.getUniqueID());
        }
        entity.setPosition(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        world.spawnEntity(entity);
        entity.startRiding(cart);
        if (contraption.containsBlockBreakers()) {
            this.award(AllAdvancements.CONTRAPTION_ACTORS);
        }

        // A furnace cart under a structure is driven by the rail, not by its own push.
        if (cart instanceof EntityMinecartFurnace furnace) {
            furnace.pushX = 0.0D;
            furnace.pushZ = 0.0D;
        }
    }

    /**
     * A two-cart structure faces along the line between its carts. A single cart faces along its
     * own rail.
     */
    private EnumFacing initialOrientation(World world, BlockPos pos, MountedContraption contraption,
                                          EntityMinecart cart) {
        if (contraption.connectedCart == null) {
            IBlockState state = world.getBlockState(pos);
            return state.getValue(CartAssemblerBlock.RAIL_SHAPE)
                == BlockRailBase.EnumRailDirection.NORTH_SOUTH
                ? EnumFacing.SOUTH : EnumFacing.EAST;
        }
        Vec3d diff = contraption.connectedCart.getPositionVector()
            .subtract(cart.getPositionVector());
        return EnumFacing.fromAngle(MathHelper.atan2(diff.z, diff.x) * 180 / Math.PI);
    }

    protected void disassemble(EntityMinecart cart) {
        if (cart.getPassengers().isEmpty()) {
            return;
        }
        Entity passenger = cart.getPassengers().get(0);
        if (!(passenger instanceof OrientedContraptionEntity contraption)) {
            return;
        }
        if (contraption.getCouplingId() == null) {
            // Lands square on the rail rather than wherever the swing had got to.
            contraption.yaw =
                this.world.getBlockState(this.pos).getValue(CartAssemblerBlock.RAIL_SHAPE)
                    == BlockRailBase.EnumRailDirection.NORTH_SOUTH ? 0.0F : 90.0F;
            disassembleCart(cart);
            return;
        }

        // A structure across two carts only comes down once both stand on an assembler that takes
        // it apart.
        MinecartController[] coupled = contraption.getCoupledCartsIfPresent();
        if (coupled == null) {
            return;
        }
        for (MinecartController controller : coupled) {
            EntityMinecart other = controller.cart();
            if (other == cart) {
                continue;
            }
            IBlockState state = this.world.getBlockState(other.getPosition());
            if (!(state.getBlock() instanceof CartAssemblerBlock)
                || !CartAssemblerBlock.getActionForCart(state, other).shouldDisassemble()) {
                return;
            }
        }
        coupled[0].removeConnection(true);
        coupled[1].removeConnection(false);
        disassembleCart(cart);
    }

    /** A furnace cart drives off again the way it was going, after its push was taken away. */
    private static void disassembleCart(EntityMinecart cart) {
        cart.removePassengers();
        if (cart instanceof EntityMinecartFurnace furnace) {
            furnace.pushX = cart.motionX;
            furnace.pushZ = cart.motionZ;
        }
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        if (this.lastException != null) {
            tag.setTag("LastException", this.lastException.serialize());
        }
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        this.lastException = tag.hasKey("LastException")
            ? AssemblyException.deserialize(tag.getCompoundTag("LastException")) : null;
        super.read(tag, clientPacket);
    }
}
