/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.util.List;

import baubles.api.BaubleType;
import baubles.api.BaublesApi;
import baubles.api.cap.IBaublesItemHandler;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.equipment.armor.BacktankUtil;
import zone.rong.prompt.content.equipment.goggles.GogglesItem;
import zone.rong.prompt.content.fluids.spout.SpoutBlockEntity;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipes;
import zone.rong.prompt.selfcheck.WorldCheck;

/** What Prompt does for other mods. Each part is skipped without its mod, see {@code -Pcompatmods}. */
public final class CompatCheck implements WorldCheck {

    @Override
    public void build(WorldServer world, BlockPos plot) {
        if (Loader.isModLoaded("tconstruct")) {
            // The basin, which needs no cast to take iron.
            Block casting = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("tconstruct", "casting"));
            world.setBlockState(plot, casting.getStateFromMeta(1));
            world.setBlockState(plot.up(2), AllBlocks.SPOUT.getDefaultState());
            SpoutBlockEntity spout = (SpoutBlockEntity) world.getTileEntity(plot.up(2));
            spout.getTank().getPrimaryHandler().fill(new FluidStack(FluidRegistry.getFluid("iron"), 1000), true);
        }
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        if (Loader.isModLoaded("tconstruct")) {
            SpoutBlockEntity spout = (SpoutBlockEntity) world.getTileEntity(plot.up(2));
            for (int tick = 0; tick < 40; tick++) {
                spout.tick();
            }
            if (spout.getTank().getPrimaryHandler().getFluidAmount() != 0) {
                failures.add("a spout poured nothing into a casting basin");
            }
        }
        if (Loader.isModLoaded("baubles")) {
            wearsBaubles(world.playerEntities.get(0), failures);
        }
        expect(failures, "immersiveengineering", ProcessingRecipes.FILLING, "prompt:filling/treated_wood");
        expect(failures, "appliedenergistics2", ProcessingRecipes.MIXING, "prompt:mixing/fluix_crystal");
        expect(failures, "aether_legacy", ProcessingRecipes.CRUSHING, "prompt:crushing/zanite_ore");
    }

    private static void wearsBaubles(EntityPlayer player, List<String> failures) {
        IBaublesItemHandler slots = BaublesApi.getBaublesHandler(player);
        int head = BaubleType.HEAD.getValidSlots()[0];
        int body = BaubleType.BODY.getValidSlots()[0];
        ItemStack goggles = AllItems.GOGGLES.asStack();
        ItemStack backtank = AllItems.COPPER_BACKTANK.asStack();
        BacktankUtil.setAir(backtank, 100);
        if (!slots.isItemValidForSlot(head, goggles, player) || !slots.isItemValidForSlot(body, backtank, player)) {
            failures.add("Baubles will not take the goggles or the backtank");
            return;
        }
        slots.setStackInSlot(head, goggles);
        slots.setStackInSlot(body, backtank);
        if (!GogglesItem.isWearingGoggles(player) || BacktankUtil.getAllWithAir(player).size() != 1) {
            failures.add("goggles and a backtank in Baubles slots do nothing");
        }
        slots.setStackInSlot(head, ItemStack.EMPTY);
        slots.setStackInSlot(body, ItemStack.EMPTY);
    }

    private static void expect(List<String> failures, String mod, ProcessingRecipes machine, String recipe) {
        if (Loader.isModLoaded(mod) && ProcessingRecipes.get(new ResourceLocation(recipe)) == null) {
            failures.add("with " + mod + " there is no " + recipe);
        }
    }
}
