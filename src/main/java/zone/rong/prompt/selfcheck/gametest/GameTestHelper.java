package zone.rong.prompt.selfcheck.gametest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockButton;
import net.minecraft.block.BlockDirectional;
import net.minecraft.block.BlockLever;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import zone.rong.prompt.content.redstone.nixieTube.NixieTubeBlockEntity;

/**
 * What one running test sees. Positions are the ones Create's tests are written with, which count from
 * one block below the structure.
 */
final class GameTestHelper {

    static final class Failure extends RuntimeException {

        Failure(String message) {
            super(message, null, false, false);
        }
    }

    final WorldServer world;

    private final BlockPos origin;

    private final Map<Long, List<Runnable>> scheduled = new HashMap<>();

    private @Nullable Runnable check;

    private long tick;

    private String lastFailure = "never succeeded";

    GameTestHelper(WorldServer world, BlockPos origin) {
        this.world = world;
        this.origin = origin;
    }

    /** Null while running, an empty string once passed, else why it failed. */
    @Nullable String tick(int timeout) {
        this.tick++;
        try {
            this.scheduled.getOrDefault(this.tick, List.of()).forEach(Runnable::run);
            if (this.check != null) {
                this.check.run();
                return "";
            }
        } catch (Failure failure) {
            this.lastFailure = failure.getMessage();
        }
        return this.tick >= timeout ? this.lastFailure : null;
    }

    // time

    void succeedWhen(Runnable check) {
        this.check = check;
    }

    void runAt(long tick, Runnable task) {
        this.scheduled.computeIfAbsent(tick, key -> new ArrayList<>()).add(task);
    }

    void whenSecondsPassed(int seconds, Runnable task) {
        this.runAt(seconds * 20L, task);
    }

    void assertSecondsPassed(int seconds) {
        this.check(this.tick >= seconds * 20L, "waiting for " + seconds + " seconds to pass");
    }

    /** Create's own helper takes the remainder here too. */
    long secondsPassed() {
        return this.tick % 20;
    }

    void fail(String message) {
        throw new Failure(message);
    }

    void check(boolean condition, String message) {
        if (!condition) {
            throw new Failure(message);
        }
    }

    // blocks

    BlockPos absolute(BlockPos pos) {
        return this.origin.add(pos.getX(), pos.getY() - 1, pos.getZ());
    }

    IBlockState state(BlockPos pos) {
        return this.world.getBlockState(this.absolute(pos));
    }

    void setBlock(BlockPos pos, IBlockState state) {
        this.world.setBlockState(this.absolute(pos), state, 3);
    }

    void assertBlock(Block block, BlockPos pos) {
        Block found = this.state(pos).getBlock();
        this.check(found == block, "expected " + block.getRegistryName() + " at " + text(pos) + ", found "
            + found.getRegistryName());
    }

    void assertNotBlock(Block block, BlockPos pos) {
        this.check(this.state(pos).getBlock() != block,
            "did not expect " + block.getRegistryName() + " at " + text(pos));
    }

    <T extends Comparable<T>> void assertProperty(BlockPos pos, IProperty<T> property, T value) {
        // Modern states hold everything, so read what the port only works out on demand too.
        IBlockState state = this.state(pos).getActualState(this.world, this.absolute(pos));
        this.check(state.getPropertyKeys().contains(property) && state.getValue(property).equals(value),
            "expected " + property.getName() + "=" + value + " at " + text(pos) + ", found " + state);
    }

    private boolean isWater(BlockPos pos) {
        Block block = this.state(pos).getBlock();
        return block == Blocks.WATER || block == Blocks.FLOWING_WATER;
    }

    void assertWater(BlockPos pos, boolean expected) {
        this.check(this.isWater(pos) == expected,
            (expected ? "no water at " : "water at ") + text(pos) + ", " + this.state(pos));
    }

    void assertLamp(BlockPos pos, boolean lit) {
        this.assertBlock(lit ? Blocks.LIT_REDSTONE_LAMP : Blocks.REDSTONE_LAMP, pos);
    }

    boolean leverPowered(BlockPos pos) {
        this.assertBlock(Blocks.LEVER, pos);
        return this.state(pos).getValue(BlockLever.POWERED);
    }

    private FakePlayer player() {
        return FakePlayerFactory.getMinecraft(this.world);
    }

    /** Uses the block as a player with an empty hand would. */
    void use(BlockPos pos) {
        BlockPos at = this.absolute(pos);
        IBlockState state = this.world.getBlockState(at);
        state.getBlock().onBlockActivated(this.world, at, state, this.player(), EnumHand.MAIN_HAND,
            EnumFacing.UP, 0.5F, 0.5F, 0.5F);
    }

    void pullLever(BlockPos pos) {
        this.assertBlock(Blocks.LEVER, pos);
        this.use(pos);
    }

    void powerLever(BlockPos pos) {
        if (!this.leverPowered(pos)) {
            this.use(pos);
        }
    }

    void unpowerLever(BlockPos pos) {
        if (this.leverPowered(pos)) {
            this.use(pos);
        }
    }

    /** As in modern game tests, the neighbours hear of a press even while the button is still in. */
    void pressButton(BlockPos pos) {
        IBlockState state = this.state(pos);
        this.check(state.getBlock() instanceof BlockButton, "no button at " + text(pos));
        if (!state.getValue(BlockButton.POWERED)) {
            this.use(pos);
            return;
        }
        BlockPos at = this.absolute(pos);
        this.world.notifyNeighborsOfStateChange(at, state.getBlock(), false);
        this.world.notifyNeighborsOfStateChange(at.offset(state.getValue(BlockDirectional.FACING).getOpposite()),
            state.getBlock(), false);
    }

    void flip(BlockPos pos) {
        IBlockState state = this.state(pos);
        this.setBlock(pos, state.withProperty(BlockDirectional.FACING,
            state.getValue(BlockDirectional.FACING).getOpposite()));
    }

    // block entities

    <T> T blockEntity(BlockPos pos, Class<T> type) {
        TileEntity found = this.world.getTileEntity(this.absolute(pos));
        this.check(type.isInstance(found), "expected " + type.getSimpleName() + " at " + text(pos) + ", found "
            + (found == null ? "none" : found.getClass().getSimpleName()));
        return type.cast(found);
    }

    void assertNixiePower(BlockPos pos, int strength) {
        int found = this.blockEntity(pos, NixieTubeBlockEntity.class).getRedstoneStrength();
        this.check(found == strength, "expected power " + strength + " at " + text(pos) + ", found " + found);
    }

    // items

    IItemHandler items(BlockPos pos) {
        TileEntity found = this.blockEntity(pos, TileEntity.class);
        IItemHandler handler = found.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null);
        this.check(handler != null, "no item handler at " + text(pos));
        return handler;
    }

    private List<ItemStack> stacks(BlockPos pos) {
        IItemHandler handler = this.items(pos);
        List<ItemStack> stacks = new ArrayList<>();
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack stack = handler.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                stacks.add(stack);
            }
        }
        return stacks;
    }

    Map<String, Integer> content(BlockPos pos) {
        Map<String, Integer> content = new HashMap<>();
        for (ItemStack stack : this.stacks(pos)) {
            content.merge(stack.getItem().getRegistryName() + "@" + stack.getMetadata(), stack.getCount(),
                Integer::sum);
        }
        return content;
    }

    void assertContent(Map<String, Integer> expected, BlockPos pos) {
        Map<String, Integer> found = this.content(pos);
        this.check(found.equals(expected), "expected " + expected + " at " + text(pos) + ", found " + found);
    }

    int total(BlockPos pos) {
        return this.stacks(pos).stream().mapToInt(ItemStack::getCount).sum();
    }

    void assertEmpty(BlockPos pos) {
        this.check(this.stacks(pos).isEmpty(), "expected nothing at " + text(pos) + ", found " + this.content(pos));
    }

    void assertContains(BlockPos pos, ItemStack expected) {
        int found = this.stacks(pos).stream()
            .filter(stack -> stack.isItemEqual(expected) && ItemStack.areItemStackTagsEqual(stack, expected))
            .mapToInt(ItemStack::getCount)
            .sum();
        this.check(found >= expected.getCount(), "expected " + expected + " " + tag(expected) + " at "
            + text(pos) + ", found " + this.content(pos));
    }

    void assertContains(BlockPos pos, Item item) {
        this.assertContains(pos, new ItemStack(item));
    }

    void assertContains(BlockPos pos, Block block) {
        this.assertContains(pos, new ItemStack(block));
    }

    void assertAnyContained(BlockPos pos, Item... items) {
        this.check(this.stacks(pos).stream().anyMatch(stack -> List.of(items).contains(stack.getItem())),
            "none of the items at " + text(pos) + ", found " + this.content(pos));
    }

    // fluids

    IFluidHandler fluids(BlockPos pos) {
        TileEntity found = this.blockEntity(pos, TileEntity.class);
        IFluidHandler handler = found.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null);
        this.check(handler != null, "no fluid handler at " + text(pos));
        return handler;
    }

    @Nullable FluidStack tank(BlockPos pos) {
        return this.fluids(pos).drain(Integer.MAX_VALUE, false);
    }

    int fluidIn(BlockPos... tanks) {
        int total = 0;
        for (BlockPos pos : tanks) {
            FluidStack stack = this.tank(pos);
            total += stack == null ? 0 : stack.amount;
        }
        return total;
    }

    void assertFluid(FluidStack expected, BlockPos pos) {
        FluidStack found = this.tank(pos);
        this.check(found != null && found.isFluidStackIdentical(expected), "expected " + describe(expected)
            + " at " + text(pos) + ", found " + describe(found));
    }

    void assertTankEmpty(BlockPos pos) {
        FluidStack found = this.tank(pos);
        this.check(found == null || found.amount == 0, "tank at " + text(pos) + " holds " + describe(found));
    }

    // entities

    <T extends Entity> List<T> entities(Class<T> type, BlockPos from, BlockPos to) {
        BlockPos first = this.absolute(from);
        BlockPos second = this.absolute(to);
        AxisAlignedBB box = new AxisAlignedBB(first, second).expand(1, 1, 1);
        return this.world.getEntitiesWithinAABB(type, box, entity -> box.contains(entity.getPositionVector()));
    }

    <T extends Entity> T firstEntity(Class<T> type, BlockPos pos) {
        List<T> found = this.entities(type, pos.add(-1, -1, -1), pos.add(1, 1, 1));
        this.check(!found.isEmpty(), "no " + type.getSimpleName() + " at " + text(pos));
        return found.get(0);
    }

    /** Anything whose box reaches into the block counts, as in modern game tests. */
    <T extends Entity> int count(Class<T> type, BlockPos pos) {
        return this.world.getEntitiesWithinAABB(type, new AxisAlignedBB(this.absolute(pos))).size();
    }

    <T extends Entity> T spawn(T entity, BlockPos pos) {
        BlockPos at = this.absolute(pos);
        entity.setPosition(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D);
        this.world.spawnEntity(entity);
        return entity;
    }

    void spawnItems(BlockPos pos, Item item, int amount) {
        BlockPos at = this.absolute(pos);
        for (int left = amount; left > 0; left -= item.getItemStackLimit(new ItemStack(item))) {
            EntityItem entity = new EntityItem(this.world, at.getX() + 0.5D, at.getY() + 0.5D, at.getZ() + 0.5D,
                new ItemStack(item, Math.min(left, item.getItemStackLimit(new ItemStack(item)))));
            entity.motionX = entity.motionY = entity.motionZ = 0;
            this.world.spawnEntity(entity);
        }
    }

    static String text(BlockPos pos) {
        return "(" + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + ")";
    }

    private static String tag(ItemStack stack) {
        return stack.hasTagCompound() ? stack.getTagCompound().toString() : "";
    }

    private static String describe(@Nullable FluidStack stack) {
        return stack == null ? "nothing" : stack.amount + " " + stack.getFluid().getName()
            + (stack.tag == null ? "" : " " + stack.tag);
    }
}
