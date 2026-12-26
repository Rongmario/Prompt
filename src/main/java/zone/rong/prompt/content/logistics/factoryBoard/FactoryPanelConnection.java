/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.factoryBoard;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.foundation.utility.VecHelper;

/** One arrow into a panel, from another panel or from a link. */
public class FactoryPanelConnection {

    public FactoryPanelPosition from;

    /** How many of the source's item one request takes. */
    public int amount;

    /** Which of the four ways the arrow bends, or -1 to take the first that misses blocks. */
    public int arrowBendMode = -1;

    /** Whether the last request over this arrow found its items. */
    public boolean success = true;

    private final List<EnumFacing> path = new ArrayList<>();

    private int pathMode;

    public FactoryPanelConnection(FactoryPanelPosition from, int amount) {
        this.from = from;
        this.amount = amount;
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = this.from.write();
        tag.setInteger("Amount", this.amount);
        tag.setInteger("Bend", this.arrowBendMode);
        return tag;
    }

    public static FactoryPanelConnection read(NBTTagCompound tag) {
        FactoryPanelConnection connection = new FactoryPanelConnection(
            FactoryPanelPosition.read(tag), tag.getInteger("Amount"));
        connection.arrowBendMode = tag.getInteger("Bend");
        return connection;
    }

    /** Where {@code to} sits from the source, in blocks across the surface both are on. */
    public Vec3d pathDiff(IBlockState state, FactoryPanelPosition to) {
        EnumFacing front = state.getValue(FactoryPanelBlock.FACING).getOpposite();
        Vec3d diff = new Vec3d(to.pos().subtract(this.from.pos()));
        diff = VecHelper.rotate(diff, -PanelSlot.yRot(front), EnumFacing.Axis.Y);
        diff = VecHelper.rotate(diff, -PanelSlot.xRot(front) - 90, EnumFacing.Axis.X);
        diff = VecHelper.rotate(diff, -180, EnumFacing.Axis.Y);
        return new Vec3d(diff.x + (to.slot().xOffset - this.from.slot().xOffset) * 0.5, 0,
            diff.z + (to.slot().yOffset - this.from.slot().yOffset) * 0.5);
    }

    /** The half block steps of the arrow, starting at {@code to}. */
    public List<EnumFacing> getPath(World world, IBlockState state, FactoryPanelPosition to) {
        if (!this.path.isEmpty() && this.pathMode == this.arrowBendMode) {
            return this.path;
        }
        this.pathMode = this.arrowBendMode;
        EnumFacing front = state.getValue(FactoryPanelBlock.FACING).getOpposite();
        Vec3d diff = this.pathDiff(state, to);
        Vec3d start = to.slot().centre(front, 2 / 16.0).add(new Vec3d(to.pos()));
        int totalX = MathHelper.floor(diff.x * 2 + 0.1);
        int totalZ = MathHelper.floor(diff.z * 2 + 0.1);

        // The last mode is taken when every other one runs through a block
        for (int mode = 0; mode <= 4; mode++) {
            if (this.arrowBendMode != -1 && mode != this.arrowBendMode) {
                continue;
            }
            this.path.clear();
            int[][] legs = { { 0, 0 }, { totalX, totalZ } };
            if (mode > 1) {
                boolean flipX = diff.x > 0 ^ mode % 2 == 1;
                boolean flipZ = diff.z > 0 ^ mode % 2 == 0;
                int lowX = Math.floorDiv(totalX, 2);
                int lowZ = Math.floorDiv(totalZ, 2);
                int highX = Math.ceilDiv(totalX, 2);
                int highZ = Math.ceilDiv(totalZ, 2);
                legs[0] = new int[] { flipX ? lowX : highX, flipZ ? lowZ : highZ };
                legs[1] = new int[] { flipX ? highX : lowX, flipZ ? highZ : lowZ };
            }
            this.walk(legs, mode);
            if (this.arrowBendMode != -1 || mode == 4 || this.isClear(world, front, start)) {
                break;
            }
        }
        return this.path;
    }

    private void walk(int[][] legs, int mode) {
        EnumFacing last = null;
        for (int[] leg : legs) {
            int x = leg[0];
            int z = leg[1];
            boolean zFirst = mode == 4 ? Math.abs(z) > Math.abs(x) : mode % 2 == 1;
            EnumFacing[] order = zFirst
                ? new EnumFacing[] { EnumFacing.SOUTH, EnumFacing.NORTH, EnumFacing.WEST,
                    EnumFacing.EAST }
                : new EnumFacing[] { EnumFacing.WEST, EnumFacing.EAST, EnumFacing.SOUTH,
                    EnumFacing.NORTH };
            for (int step = 0; step < 100 && (x != 0 || z != 0); step++) {
                EnumFacing best = null;
                int bestDistance = Integer.MAX_VALUE;
                for (EnumFacing way : order) {
                    int distance = Math.abs(x + way.getXOffset()) + Math.abs(z + way.getZOffset());
                    if ((last == null || way != last.getOpposite()) && distance < bestDistance) {
                        best = way;
                        bestDistance = distance;
                    }
                }
                last = best;
                x += best.getXOffset();
                z += best.getZOffset();
                this.path.add(best);
            }
        }
    }

    private boolean isClear(World world, EnumFacing front, Vec3d start) {
        int x = 0;
        int z = 0;
        for (int index = 0; index < this.path.size() - 1; index++) {
            x += this.path.get(index).getXOffset();
            z += this.path.get(index).getZOffset();
            Vec3d offset = new Vec3d(x * 0.5, 0, z * 0.5);
            offset = VecHelper.rotate(offset, 180, EnumFacing.Axis.Y);
            offset = VecHelper.rotate(offset, PanelSlot.xRot(front) + 90, EnumFacing.Axis.X);
            offset = VecHelper.rotate(offset, PanelSlot.yRot(front), EnumFacing.Axis.Y);
            Vec3d point = start.add(offset);
            if (!world.getCollisionBoxes(null,
                new AxisAlignedBB(point.x, point.y, point.z, point.x, point.y, point.z)
                    .grow(1 / 128.0)).isEmpty()) {
                return false;
            }
        }
        return true;
    }
}
