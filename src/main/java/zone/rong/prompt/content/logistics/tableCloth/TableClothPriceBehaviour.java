/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.tableCloth;

import java.util.Collections;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import zone.rong.prompt.content.logistics.filter.FilterItem;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueBoxTransform;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueSettings;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueSettingsBoard;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import zone.rong.prompt.foundation.utility.AngleHelper;
import zone.rong.prompt.foundation.utility.VecHelper;

/** What one purchase costs. Only the shop's owner may set it. */
public class TableClothPriceBehaviour extends FilteringBehaviour {

    private static final int MAX_AMOUNT = 100;

    private final TableClothBlockEntity cloth;

    TableClothPriceBehaviour(TableClothBlockEntity cloth) {
        super(cloth, new Slot(cloth));
        this.cloth = cloth;
        this.count = 1;
        this.upTo = false;
        this.withLabel("prompt.table_cloth.price_per_order");
        this.withPredicate(stack -> !(stack.getItem() instanceof FilterItem)
            && !(stack.getItem() instanceof ShoppingListItem));
        this.showCountWhen(() -> !this.isEmpty());
        this.onlyActiveWhen(cloth::isShop);
    }

    @Override
    public boolean isCountVisible() {
        return !this.isEmpty();
    }

    @Override
    public boolean mayInteract(EntityPlayer player) {
        return this.cloth.isOwner(player);
    }

    @Override
    public boolean setFilter(ItemStack stack) {
        int amount = this.count;
        boolean set = super.setFilter(stack);
        this.count = amount;
        return set;
    }

    public void setPriceCount(int amount) {
        this.count = MathHelper.clamp(amount, 1, MAX_AMOUNT);
        this.blockEntity.markDirty();
        this.blockEntity.sendData();
    }

    @Override
    public ValueSettingsBoard createBoard() {
        return new ValueSettingsBoard("prompt.table_cloth.price_per_order", MAX_AMOUNT, 10,
            Collections.singletonList("prompt.table_cloth.amount"),
            settings -> String.valueOf(Math.max(1, settings.value())));
    }

    @Override
    public void setValueSettings(EntityPlayer player, ValueSettings settings, boolean ctrlDown) {
        this.count = MathHelper.clamp(settings.value(), 1, MAX_AMOUNT);
        this.blockEntity.markDirty();
        this.blockEntity.sendData();
        this.playFeedbackSound(this);
    }

    @Override
    public ValueSettings getValueSettings() {
        return new ValueSettings(0, this.count);
    }

    /** The price tag lies on the cloth, along the edge facing whoever set the shop up. */
    private static class Slot extends ValueBoxTransform {

        private static final Vec3d SOUTH = new Vec3d(8 / 16.0D, 1.25D / 16.0D, 14.25D / 16.0D);

        private final TableClothBlockEntity cloth;

        Slot(TableClothBlockEntity cloth) {
            this.cloth = cloth;
        }

        @Override
        public Vec3d getLocalOffset(IBlockState state, EnumFacing side) {
            return VecHelper.rotateCentered(SOUTH,
                AngleHelper.horizontalAngle(this.cloth.getFacing()), EnumFacing.Axis.Y);
        }

        @Override
        public void rotate(IBlockState state, EnumFacing side, Matrix4f matrix) {
            rotateY(matrix, AngleHelper.horizontalAngle(this.cloth.getFacing()) + 180);
            rotateX(matrix, 90);
        }
    }
}
