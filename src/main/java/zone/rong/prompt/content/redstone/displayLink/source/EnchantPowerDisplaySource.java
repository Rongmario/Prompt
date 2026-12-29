/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.source;

import java.util.Random;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityEnchantmentTable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTargetStats;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.SingleLineDisplaySource;

public class EnchantPowerDisplaySource extends SingleLineDisplaySource {

    public EnchantPowerDisplaySource() {
        super("max_enchant_level");
    }

    @Override
    public boolean isValidFor(DisplayLinkContext context) {
        return context.getSourceBlockEntity() instanceof TileEntityEnchantmentTable;
    }

    @Override
    protected String flapCycle(DisplayLinkContext context) {
        return "numeric";
    }

    @Override
    protected String provideLine(DisplayLinkContext context, DisplayTargetStats stats) {
        World world = context.world();
        BlockPos table = context.sourcePos();
        float power = 0;
        // The bookshelves an enchanting table counts, two blocks out past a gap of air.
        for (int z = -1; z <= 1; z++) {
            for (int x = -1; x <= 1; x++) {
                if ((x == 0 && z == 0) || !world.isAirBlock(table.add(x, 0, z))
                    || !world.isAirBlock(table.add(x, 1, z))) {
                    continue;
                }
                for (int y = 0; y <= 1; y++) {
                    power += ForgeHooks.getEnchantPower(world, table.add(x * 2, y, z * 2));
                    if (x != 0 && z != 0) {
                        power += ForgeHooks.getEnchantPower(world, table.add(x * 2, y, z));
                        power += ForgeHooks.getEnchantPower(world, table.add(x, y, z * 2));
                    }
                }
            }
        }
        return String.valueOf(EnchantmentHelper.calcItemStackEnchantability(new Random(), 2,
            (int) power, new ItemStack(Items.DIAMOND_PICKAXE)));
    }
}
