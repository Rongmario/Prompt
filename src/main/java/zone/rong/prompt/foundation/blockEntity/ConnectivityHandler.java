/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;

/**
 * Merges and splits multiblocks of identical parts. The search picks the largest square cross
 * section it can fill, then the tallest run of those squares along the part's own axis.
 *
 * <p>Create identifies parts by their block entity type. 1.12 has no such registry object, so this
 * keys on the part's class instead.
 */
public final class ConnectivityHandler {

    private ConnectivityHandler() {}

    public static <T extends TileEntity & IMultiBlockEntityContainer> void formMulti(T blockEntity) {
        SearchCache<T> cache = new SearchCache<>();
        List<T> frontier = new ArrayList<>();
        frontier.add(blockEntity);
        formMulti(blockEntity.getClass(), blockEntity.getWorld(), cache, frontier);
    }

    private static <T extends TileEntity & IMultiBlockEntityContainer> void formMulti(
        Class<?> type, IBlockAccess world, SearchCache<T> cache, List<T> frontier) {
        PriorityQueue<Entry<T>> creationQueue =
            new PriorityQueue<>((one, two) -> two.amount - one.amount);
        Set<BlockPos> visited = new HashSet<>();
        EnumFacing.Axis mainAxis = frontier.get(0).getMainConnectionAxis();

        // A vertical multi is unbounded in Y and bounded in X and Z, and a horizontal one the
        // other way about, so the search only clamps the axes that limit it.
        boolean vertical = mainAxis == EnumFacing.Axis.Y;
        int minX = vertical ? Integer.MAX_VALUE : Integer.MIN_VALUE;
        int minY = vertical ? Integer.MIN_VALUE : Integer.MAX_VALUE;
        int minZ = vertical ? Integer.MAX_VALUE : Integer.MIN_VALUE;
        for (T part : frontier) {
            BlockPos pos = part.getPos();
            minX = Math.min(pos.getX(), minX);
            minY = Math.min(pos.getY(), minY);
            minZ = Math.min(pos.getZ(), minZ);
        }
        int maxWidth = frontier.get(0).getMaxWidth();
        if (vertical) {
            minX -= maxWidth;
            minZ -= maxWidth;
        } else {
            minY -= maxWidth;
        }

        while (!frontier.isEmpty()) {
            T part = frontier.remove(0);
            BlockPos partPos = part.getPos();
            if (!visited.add(partPos)) {
                continue;
            }
            int amount = tryToFormNewMulti(part, cache, true);
            if (amount > 1) {
                creationQueue.add(new Entry<>(amount, part));
            }
            for (EnumFacing.Axis axis : EnumFacing.Axis.values()) {
                BlockPos next = partPos.offset(
                    EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.NEGATIVE, axis));
                if (next.getX() <= minX || next.getY() <= minY || next.getZ() <= minZ) {
                    continue;
                }
                if (visited.contains(next)) {
                    continue;
                }
                T nextPart = partAt(type, world, next);
                if (nextPart != null && !nextPart.isInvalid()) {
                    frontier.add(nextPart);
                }
            }
        }

        visited.clear();
        while (!creationQueue.isEmpty()) {
            T toCreate = creationQueue.poll().part;
            if (visited.add(toCreate.getPos())) {
                tryToFormNewMulti(toCreate, cache, false);
            }
        }
    }

    private static <T extends TileEntity & IMultiBlockEntityContainer> int tryToFormNewMulti(
        T blockEntity, SearchCache<T> cache, boolean simulate) {
        if (!blockEntity.isController()) {
            return 0;
        }
        int bestWidth = 1;
        int bestAmount = -1;
        for (int width = 1; width <= blockEntity.getMaxWidth(); width++) {
            int amount = tryToFormNewMultiOfWidth(blockEntity, width, cache, true);
            if (amount >= bestAmount) {
                bestWidth = width;
                bestAmount = amount;
            }
        }
        if (!simulate) {
            int width = blockEntity.getWidth();
            if (width == bestWidth
                && width * width * blockEntity.getHeight() == bestAmount) {
                return bestAmount;
            }
            splitMultiAndInvalidate(blockEntity, cache, false);
            if (blockEntity instanceof IMultiBlockEntityContainer.Fluid tank) {
                tank.setTankSize(bestAmount);
            }
            tryToFormNewMultiOfWidth(blockEntity, bestWidth, cache, false);
            blockEntity.preventConnectivityUpdate();
            blockEntity.setWidth(bestWidth);
            blockEntity.setHeight(bestAmount / bestWidth / bestWidth);
            blockEntity.notifyMultiUpdated();
        }
        return bestAmount;
    }

    private static <T extends TileEntity & IMultiBlockEntityContainer> int tryToFormNewMultiOfWidth(
        T blockEntity, int width, SearchCache<T> cache, boolean simulate) {
        World world = blockEntity.getWorld();
        if (world == null) {
            return 0;
        }
        Class<?> type = blockEntity.getClass();
        BlockPos origin = blockEntity.getPos();
        EnumFacing.Axis axis = blockEntity.getMainConnectionAxis();
        int amount = 0;
        int height = 0;
        // Tanks of different fluids never merge.
        FluidStack held = fluidOf(blockEntity);

        search:
        for (int length = 0; length < blockEntity.getMaxLength(axis, width); length++) {
            for (int first = 0; first < width; first++) {
                for (int second = 0; second < width; second++) {
                    BlockPos pos = offset(origin, axis, length, first, second);
                    Optional<T> part = cache.getOrCache(type, world, pos);
                    if (!part.isPresent()) {
                        break search;
                    }
                    T controller = part.get();
                    int otherWidth = controller.getWidth();
                    if (otherWidth > width) {
                        break search;
                    }
                    if (otherWidth == width
                        && controller.getHeight() == blockEntity.getMaxLength(axis, width)) {
                        break search;
                    }
                    if (axis != controller.getMainConnectionAxis()) {
                        break search;
                    }
                    BlockPos controllerPos = controller.getPos();
                    if (!controllerPos.equals(origin)
                        && !fitsWithin(axis, origin, controllerPos, width, otherWidth)) {
                        break search;
                    }
                    FluidStack other = fluidOf(controller);
                    if (held == null) {
                        held = other;
                    } else if (other != null && !held.isFluidEqual(other)) {
                        break search;
                    }
                }
            }
            amount += width * width;
            height++;
        }

        if (simulate) {
            return amount;
        }

        for (int length = 0; length < height; length++) {
            for (int first = 0; first < width; first++) {
                for (int second = 0; second < width; second++) {
                    BlockPos pos = offset(origin, axis, length, first, second);
                    T part = partAt(type, world, pos);
                    if (part == null || part == blockEntity) {
                        continue;
                    }
                    // Split first, since a multiblock reaching in from below hands its fluid to
                    // this part, and only then can it be taken.
                    splitMultiAndInvalidate(part, cache, false);
                    FluidStack contents = fluidOf(part);
                    if (contents != null) {
                        ((IMultiBlockEntityContainer.Fluid) blockEntity).takeFluid(contents);
                        ((IMultiBlockEntityContainer.Fluid) part).getTank().setFluid(null);
                    }
                    part.setController(origin);
                    part.preventConnectivityUpdate();
                    cache.put(pos, blockEntity);
                    part.setHeight(height);
                    part.setWidth(width);
                    part.notifyMultiUpdated();
                }
            }
        }
        return amount;
    }

    /**
     * Whether a neighbouring controller's own square sits inside the square being tried here.
     */
    private static boolean fitsWithin(EnumFacing.Axis axis, BlockPos origin, BlockPos other,
                                      int width, int otherWidth) {
        if (axis == EnumFacing.Axis.Y) {
            return other.getX() >= origin.getX() && other.getZ() >= origin.getZ()
                && other.getX() + otherWidth <= origin.getX() + width
                && other.getZ() + otherWidth <= origin.getZ() + width;
        }
        if (other.getY() < origin.getY() || other.getY() + otherWidth > origin.getY() + width) {
            return false;
        }
        if (axis == EnumFacing.Axis.Z) {
            return other.getX() >= origin.getX()
                && other.getX() + otherWidth <= origin.getX() + width;
        }
        return other.getZ() >= origin.getZ()
            && other.getZ() + otherWidth <= origin.getZ() + width;
    }

    private static BlockPos offset(BlockPos origin, EnumFacing.Axis axis, int length, int first,
                                   int second) {
        switch (axis) {
            case X:
                return origin.add(length, first, second);
            case Z:
                return origin.add(first, second, length);
            default:
                return origin.add(first, length, second);
        }
    }

    public static <T extends TileEntity & IMultiBlockEntityContainer> void splitMulti(T blockEntity) {
        splitMultiAndInvalidate(blockEntity, null, false);
    }

    private static <T extends TileEntity & IMultiBlockEntityContainer> void splitMultiAndInvalidate(
        T blockEntity, @Nullable SearchCache<T> cache, boolean tryReconnect) {
        World world = blockEntity.getWorld();
        if (world == null) {
            return;
        }
        T controller = blockEntity.getControllerBlockEntity();
        if (controller == null) {
            return;
        }
        int height = controller.getHeight();
        int width = controller.getWidth();
        if (width == 1 && height == 1) {
            return;
        }
        BlockPos origin = controller.getPos();
        EnumFacing.Axis axis = controller.getMainConnectionAxis();
        List<T> frontier = new ArrayList<>();

        // The controller keeps one block's worth if it stays, and the other parts share the rest.
        FluidStack spread = fluidOf(controller);
        int share = 0;
        if (controller instanceof IMultiBlockEntityContainer.Fluid tank) {
            if (spread != null) {
                spread = spread.copy();
            }
            tank.setTankSize(1);
            share = tank.getTank().getCapacity();
            if (spread != null && !controller.isInvalid()) {
                spread.amount -= share;
            }
        }

        for (int length = 0; length < height; length++) {
            for (int first = 0; first < width; first++) {
                for (int second = 0; second < width; second++) {
                    BlockPos pos = offset(origin, axis, length, first, second);
                    T part = partAt(controller.getClass(), world, pos);
                    if (part == null || !part.getController().equals(origin)) {
                        continue;
                    }
                    part.removeController(true);
                    if (spread != null && spread.amount > 0 && part != controller) {
                        FluidStack portion = spread.copy();
                        portion.amount = Math.min(share, spread.amount);
                        spread.amount -= portion.amount;
                        ((IMultiBlockEntityContainer.Fluid) part).takeFluid(portion);
                    }
                    if (tryReconnect) {
                        frontier.add(part);
                        part.preventConnectivityUpdate();
                    }
                    if (cache != null) {
                        cache.put(pos, part);
                    }
                }
            }
        }

        if (tryReconnect) {
            formMulti(controller.getClass(), world,
                cache == null ? new SearchCache<>() : cache, frontier);
        }
    }

    @Nullable
    private static FluidStack fluidOf(TileEntity blockEntity) {
        if (!(blockEntity instanceof IMultiBlockEntityContainer.Fluid tank)) {
            return null;
        }
        FluidStack held = tank.getTank().getFluid();
        return held == null || held.amount <= 0 ? null : held;
    }

    @Nullable
    public static <T extends TileEntity & IMultiBlockEntityContainer> T partAt(
        Class<?> type, IBlockAccess world, BlockPos pos) {
        TileEntity blockEntity = world.getTileEntity(pos);
        return blockEntity != null && blockEntity.getClass() == type && !blockEntity.isInvalid()
            ? checked(blockEntity) : null;
    }

    public static boolean isConnected(IBlockAccess world, BlockPos pos, BlockPos other) {
        IMultiBlockEntityContainer one = checked(world.getTileEntity(pos));
        IMultiBlockEntityContainer two = checked(world.getTileEntity(other));
        return one != null && two != null && one.getController().equals(two.getController());
    }

    @Nullable
    @SuppressWarnings("unchecked")
    private static <T> T checked(@Nullable TileEntity blockEntity) {
        return blockEntity instanceof IMultiBlockEntityContainer ? (T) blockEntity : null;
    }

    private static final class Entry<T> {

        private final int amount;

        private final T part;

        private Entry(int amount, T part) {
            this.amount = amount;
            this.part = part;
        }
    }

    private static final class SearchCache<T extends TileEntity & IMultiBlockEntityContainer> {

        private final Map<BlockPos, Optional<T>> controllers = new HashMap<>();

        void put(BlockPos pos, T target) {
            this.controllers.put(pos, Optional.of(target));
        }

        Optional<T> getOrCache(Class<?> type, IBlockAccess world, BlockPos pos) {
            Optional<T> cached = this.controllers.get(pos);
            if (cached != null) {
                return cached;
            }
            T part = partAt(type, world, pos);
            T controller = part == null ? null : checked(world.getTileEntity(part.getController()));
            Optional<T> found = Optional.ofNullable(controller);
            this.controllers.put(pos, found);
            return found;
        }
    }
}
