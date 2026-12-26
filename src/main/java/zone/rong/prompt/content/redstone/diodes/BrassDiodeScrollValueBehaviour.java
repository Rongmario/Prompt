/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.diodes;

import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueBoxTransform;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueSettings;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueSettingsBoard;
import zone.rong.prompt.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import zone.rong.prompt.foundation.utility.AngleHelper;

/**
 * A diode's interval, set in ticks, seconds or minutes on a box on its top. A click on the box
 * still inverts the diode.
 */
public class BrassDiodeScrollValueBehaviour extends ScrollValueBehaviour {

    private static final int[] UNITS = {1, 20, 60 * 20};

    public BrassDiodeScrollValueBehaviour(SmartBlockEntity blockEntity) {
        super("prompt.logistics.redstone_interval", blockEntity, new Slot());
        this.between(2, 60 * UNITS[2]).withFormatter(BrassDiodeScrollValueBehaviour::format);
    }

    /** Takes a saved interval without telling anyone. */
    void restore(int ticks) {
        this.value = ticks;
    }

    @Override
    public ValueSettingsBoard createBoard() {
        return new ValueSettingsBoard("prompt.logistics.redstone_interval", 60, 10,
            List.of("prompt.generic.unit.ticks", "prompt.generic.unit.seconds",
                "prompt.generic.unit.minutes"),
            settings -> format(toTicks(settings)));
    }

    @Override
    public void setValueSettings(EntityPlayer player, ValueSettings settings, boolean ctrlDown) {
        if (settings.equals(this.getValueSettings())) {
            return;
        }
        this.setValue(toTicks(settings));
        this.playFeedbackSound(this);
    }

    @Override
    public ValueSettings getValueSettings() {
        int row = this.value > UNITS[2] ? 2 : this.value > 60 ? 1 : 0;
        return new ValueSettings(row, this.value / UNITS[row]);
    }

    @Override
    public void onShortInteract(EntityPlayer player, EnumHand hand, EnumFacing side) {
        if (this.getWorld().getBlockState(this.getPos()).getBlock() instanceof BrassDiodeBlock diode) {
            diode.invert(this.getWorld(), this.getPos());
        }
    }

    @Override
    public boolean bypassesInput(ItemStack held) {
        return held.getItem() == AllItems.WRENCH.get();
    }

    private static int toTicks(ValueSettings settings) {
        return Math.max(2, Math.max(1, settings.value()) * UNITS[settings.row()]);
    }

    private static String format(int ticks) {
        if (ticks <= 60) {
            return ticks + "t";
        }
        int seconds = ticks / 20;
        return ticks <= UNITS[2] ? "0:" + (seconds < 10 ? "0" : "") + seconds
            : ticks / UNITS[2] + ":00";
    }

    private static final class Slot extends ValueBoxTransform {

        private static final Vec3d TOP = new Vec3d(8, 2.6, 8).scale(1 / 16.0);

        @Override
        public Vec3d getLocalOffset(IBlockState state, EnumFacing side) {
            return TOP;
        }

        @Override
        public void rotate(IBlockState state, EnumFacing side, Matrix4f matrix) {
            rotateY(matrix, AngleHelper.horizontalAngle(state.getValue(AbstractDiodeBlock.FACING)) + 180);
            rotateX(matrix, 90);
        }
    }
}
