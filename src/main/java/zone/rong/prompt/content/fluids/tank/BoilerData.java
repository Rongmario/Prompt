/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.tank;

import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.AllSoundEvents;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.SoundCategory;
import net.minecraft.init.SoundEvents;
import java.util.Map;
import java.util.EnumMap;
import java.util.Collections;
import java.util.ArrayList;
import zone.rong.prompt.content.kinetics.steamWhistle.WhistleBlockEntity;
import java.util.Set;
import java.util.HashSet;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.FluidTankProperties;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;

import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.kinetics.steamEngine.SteamEngineBlock;
import zone.rong.prompt.content.kinetics.steamWhistle.WhistleBlock;
import zone.rong.prompt.foundation.utility.LangBuilder;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.api.stress.BlockStressValues;

/**
 * A tank with engines or whistles on it. Its level is the least of what its heaters, its water and
 * its size allow, and the engines share it.
 */
public class BoilerData {

    private static final int SAMPLE_RATE = 5;
    private static final int WATER_PER_LEVEL = 10;
    private static final int MAX_LEVEL = 18;
    private static final float PASSIVE_EFFICIENCY = 1 / 8f;

    private int gatheredSupply;
    private final float[] supplyOverTime = new float[10];
    private int ticksUntilSample;
    private int currentIndex;

    private boolean passiveHeat;
    private int activeHeat;
    private float waterSupply;
    private int attachedEngines;
    private int attachedWhistles;

    /** Client only. Where the needles of the gauges stand, from 0 to 1. */
    public final LerpedFloat gauge = LerpedFloat.linear();

    /** Client only. The sides, by horizontal index, with something in the way of a gauge. */
    public final boolean[] occluded = { true, true, true, true };

    /** Client only. The engines on each side that have puffed since its sound last played. */
    private final Map<EnumFacing, List<BlockPos>> puffs = new EnumMap<>(EnumFacing.class);

    private int puffTicks;

    public boolean isActive() {
        return this.attachedEngines > 0 || this.attachedWhistles > 0;
    }

    void tick(FluidTankBlockEntity controller) {
        if (!this.isActive() || this.ticksUntilSample-- > 0) {
            return;
        }
        this.ticksUntilSample = SAMPLE_RATE - 1;
        float previousSupply = this.waterSupply;
        boolean heatChanged = this.updateTemperature(controller);

        this.supplyOverTime[this.currentIndex] = this.gatheredSupply / (float) SAMPLE_RATE;
        this.waterSupply = Math.max(this.waterSupply, this.supplyOverTime[this.currentIndex]);
        this.currentIndex = (this.currentIndex + 1) % this.supplyOverTime.length;
        this.gatheredSupply = 0;
        if (this.currentIndex == 0) {
            this.waterSupply = 0;
            for (float supply : this.supplyOverTime) {
                this.waterSupply = Math.max(supply, this.waterSupply);
            }
        }
        if (controller instanceof CreativeFluidTankBlockEntity) {
            this.waterSupply = WATER_PER_LEVEL * 20;
        }
        if (this.level(controller.getWidth() * controller.getWidth() * controller.getHeight()) == MAX_LEVEL) {
            controller.award(AllAdvancements.STEAM_ENGINE_MAXED);
        }
        if (heatChanged || previousSupply != this.waterSupply) {
            controller.notifyUpdate();
        }
    }

    private boolean updateTemperature(FluidTankBlockEntity controller) {
        boolean wasPassive = this.passiveHeat;
        int wasActive = this.activeHeat;
        this.passiveHeat = false;
        this.activeHeat = 0;
        for (int x = 0; x < controller.getWidth(); x++) {
            for (int z = 0; z < controller.getWidth(); z++) {
                BlockPos below = controller.getPos().add(x, -1, z);
                int heat = BoilerHeat.of(controller.getWorld().getBlockState(below));
                if (heat == BoilerHeat.PASSIVE) {
                    this.passiveHeat = true;
                } else if (heat > 0) {
                    this.activeHeat += heat;
                }
            }
        }
        this.passiveHeat &= this.activeHeat == 0;
        return wasActive != this.activeHeat || wasPassive != this.passiveHeat;
    }

    /** Counts what stands on the tank. */
    boolean evaluate(FluidTankBlockEntity controller) {
        World world = controller.getWorld();
        int engines = 0;
        int whistles = 0;
        int width = controller.getWidth();
        for (BlockPos pos : BlockPos.getAllInBox(controller.getPos(),
            controller.getPos().add(width - 1, controller.getHeight() - 1, width - 1))) {
            if (!(world.getBlockState(pos).getBlock() instanceof FluidTankBlock)) {
                continue;
            }
            for (EnumFacing side : EnumFacing.VALUES) {
                IBlockState attached = world.getBlockState(pos.offset(side));
                if (attached.getBlock() instanceof SteamEngineBlock
                    && attached.getValue(SteamEngineBlock.FACING) == side) {
                    engines++;
                }
                if (attached.getBlock() instanceof WhistleBlock
                    && WhistleBlock.getAttachedDirection(attached) == side.getOpposite()) {
                    whistles++;
                }
            }
        }
        boolean changed = engines != this.attachedEngines || whistles != this.attachedWhistles;
        this.attachedEngines = engines;
        this.attachedWhistles = whistles;
        this.ticksUntilSample = 0;
        return changed;
    }

    public boolean isHeated() {
        return this.passiveHeat || this.activeHeat > 0;
    }

    /** Twelve whistles of different notes on one tank. */
    public void checkPipeOrganAdvancement(FluidTankBlockEntity controller) {
        World world = controller.getWorld();
        Set<Integer> notes = new HashSet<>();
        int width = controller.getWidth();
        for (BlockPos pos : BlockPos.getAllInBox(controller.getPos(),
            controller.getPos().add(width - 1, controller.getHeight() - 1, width - 1))) {
            for (EnumFacing side : EnumFacing.VALUES) {
                BlockPos at = pos.offset(side);
                IBlockState attached = world.getBlockState(at);
                if (attached.getBlock() instanceof WhistleBlock
                    && WhistleBlock.getAttachedDirection(attached) == side.getOpposite()
                    && world.getTileEntity(at) instanceof WhistleBlockEntity whistle) {
                    notes.add(whistle.getPitchId());
                }
            }
        }
        if (notes.size() >= 12) {
            controller.award(AllAdvancements.PIPE_ORGAN);
        }
    }

    private int levelForSize(int blocks) {
        return Math.min(MAX_LEVEL, blocks / 4);
    }

    private int levelForWater() {
        return Math.min(MAX_LEVEL, MathHelper.ceil(this.waterSupply) / WATER_PER_LEVEL);
    }

    private boolean isPassive(int blocks) {
        return this.passiveHeat && this.levelForSize(blocks) > 0 && this.levelForWater() > 0;
    }

    private int level(int blocks) {
        return Math.min(this.activeHeat, Math.min(this.levelForWater(), this.levelForSize(blocks)));
    }

    /** The share of full output each engine gets. */
    public float getEngineEfficiency(int blocks) {
        if (this.attachedEngines == 0) {
            return 0;
        }
        if (this.isPassive(blocks)) {
            return PASSIVE_EFFICIENCY / this.attachedEngines;
        }
        int level = this.level(blocks);
        return this.attachedEngines <= level ? 1 : (float) level / this.attachedEngines;
    }

    boolean addToGoggleTooltip(List<ITextComponent> tooltip, int blocks) {
        if (!this.isActive()) {
            return false;
        }
        int size = this.levelForSize(blocks);
        int water = this.levelForWater();
        int heat = this.passiveHeat ? 1 : this.activeHeat;
        int low = Math.min(heat, Math.min(water, size));
        int high = Math.max(heat, Math.max(water, size));
        int level = this.level(blocks);

        LangBuilder status = this.isPassive(blocks) ? PromptLang.translate("boiler.passive")
            : level == 0 ? PromptLang.translate("boiler.idle")
            : level == MAX_LEVEL ? PromptLang.translate("boiler.max_lvl")
            : PromptLang.translate("boiler.lvl", String.valueOf(level));
        PromptLang.translate("boiler.status", status.style(TextFormatting.GREEN).component())
            .forGoggles(tooltip);
        bar("size", size, low, high).forGoggles(tooltip, 1);
        bar("water", water, low, high).forGoggles(tooltip, 1);
        bar("heat", heat, low, high).forGoggles(tooltip, 1);
        if (this.attachedEngines == 0) {
            return true;
        }

        PromptLang.text("").forGoggles(tooltip);
        if (size > 0 && water == 0 && heat > 0) {
            PromptLang.translate("boiler.water_input_rate").style(TextFormatting.GRAY)
                .forGoggles(tooltip);
            PromptLang.number(this.waterSupply).translate("generic.unit.millibuckets")
                .style(TextFormatting.BLUE)
                .add(PromptLang.text(" / ").style(TextFormatting.GRAY))
                .add(PromptLang.translate("boiler.per_tick", PromptLang.number(WATER_PER_LEVEL)
                        .translate("generic.unit.millibuckets").component())
                    .style(TextFormatting.DARK_GRAY))
                .forGoggles(tooltip, 1);
            return true;
        }
        double stress = this.getEngineEfficiency(blocks) * 16
            * Math.max(level, this.attachedEngines)
            * BlockStressValues.getCapacity(AllBlocks.STEAM_ENGINE.get());
        PromptLang.translate("tooltip.capacityProvided").style(TextFormatting.GRAY)
            .forGoggles(tooltip);
        PromptLang.number(stress).translate("generic.unit.stress").style(TextFormatting.AQUA)
            .add(PromptLang.text(" "))
            .add((this.attachedEngines == 1 ? PromptLang.translate("boiler.via_one_engine")
                : PromptLang.translate("boiler.via_engines", this.attachedEngines))
                .style(TextFormatting.DARK_GRAY))
            .forGoggles(tooltip, 1);
        return true;
    }

    /** What a display shows of the boiler, a heading and then a bar each. */
    public List<String> displayLines(int blocks) {
        int size = this.levelForSize(blocks);
        int water = this.levelForWater();
        int heat = this.passiveHeat ? 1 : this.activeHeat;
        int level = this.level(blocks);
        String status = this.isPassive(blocks) ? word("passive")
            : level == 0 ? word("idle")
            : level == MAX_LEVEL ? word("max") : word("level", level);
        return List.of(word("status", status), word("size") + " " + "|".repeat(size),
            word("water") + " " + "|".repeat(water), word("heat") + " " + "|".repeat(heat));
    }

    private static String word(String key, Object... args) {
        return PromptLang.translateDirect("display_text.boiler." + key, args).getString();
    }

    /** Green up to the boiler's level, red from there to the most any one of the three allows. */
    private static LangBuilder bar(String label, int value, int low, int high) {
        return PromptLang.translate("boiler." + label).style(TextFormatting.GRAY)
            .add(PromptLang.translate("boiler." + label + "_dots").style(TextFormatting.DARK_GRAY))
            .add(bars(low - 1, TextFormatting.DARK_GREEN))
            .add(bars(low > 0 ? 1 : 0, TextFormatting.GREEN))
            .add(bars(value - low, TextFormatting.DARK_GREEN))
            .add(bars(high - value, TextFormatting.DARK_RED))
            .add(bars(Math.min(MAX_LEVEL - high, (high / 5 + 1) * 5 - high), TextFormatting.DARK_GRAY));
    }

    private static LangBuilder bars(int count, TextFormatting color) {
        return PromptLang.text("|".repeat(Math.max(0, count))).style(color);
    }

    void clientTick(FluidTankBlockEntity controller) {
        if (!this.isActive()) {
            return;
        }
        int size = controller.getWidth() * controller.getWidth() * controller.getHeight();
        int forSize = this.levelForSize(size);
        float target = this.isPassive(size) ? PASSIVE_EFFICIENCY : forSize == 0 ? 0
            : Math.min(this.activeHeat, Math.min(this.levelForWater(), forSize)) / (float) forSize;
        this.gauge.chase(target, 0.125D, LerpedFloat.Chaser.EXP);
        this.gauge.tickChaser();
        World world = controller.getWorld();
        float needle = this.gauge.getValue(1);
        if (needle > 1 && world.rand.nextBoolean()) {
            this.gauge.setValue(needle - (needle - 1) * world.rand.nextFloat());
        }

        // Engines that puff together share a few sounds, rather than saturating the mixer.
        if (this.puffs.isEmpty() || ++this.puffTicks < 2) {
            return;
        }
        this.puffTicks = 0;
        float volume = 3.0F / Math.max(2, this.attachedEngines / 6);
        this.puffs.values().forEach(positions -> {
            Collections.shuffle(positions, world.rand);
            for (BlockPos pos : positions.subList(0, Math.min(4, positions.size()))) {
                world.playSound(pos.getX(), pos.getY(), pos.getZ(), SoundEvents.BLOCK_FIRE_EXTINGUISH,
                    SoundCategory.BLOCKS, volume / 8, 1.18F - world.rand.nextFloat() * 0.25F, false);
                AllSoundEvents.STEAM.playAt(world, pos, volume / 16, 0.8F, false);
            }
        });
        this.puffs.clear();
    }

    /** Client only. */
    public void queuePuff(BlockPos pos, EnumFacing side) {
        this.puffs.computeIfAbsent(side, key -> new ArrayList<>()).add(pos);
    }

    /** Client only. */
    void updateOcclusion(FluidTankBlockEntity controller) {
        if (!this.isActive()) {
            return;
        }
        float half = controller.getWidth() / 2.0F;
        for (EnumFacing side : EnumFacing.HORIZONTALS) {
            AxisAlignedBB room = new AxisAlignedBB(controller.getPos())
                .offset(half - 0.5D, 0, half - 0.5D)
                .shrink(5 / 8.0D)
                .offset(side.getXOffset() * (half + 0.25D), 0, side.getZOffset() * (half + 0.25D))
                .grow(Math.abs(side.getZOffset()) / 2.0D, 0.25D, Math.abs(side.getXOffset()) / 2.0D);
            this.occluded[side.getHorizontalIndex()] =
                !controller.getWorld().getCollisionBoxes(null, room).isEmpty();
        }
    }

    NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setFloat("Supply", this.waterSupply);
        tag.setInteger("ActiveHeat", this.activeHeat);
        tag.setBoolean("PassiveHeat", this.passiveHeat);
        tag.setInteger("Engines", this.attachedEngines);
        tag.setInteger("Whistles", this.attachedWhistles);
        return tag;
    }

    void read(NBTTagCompound tag) {
        this.waterSupply = tag.getFloat("Supply");
        this.activeHeat = tag.getInteger("ActiveHeat");
        this.passiveHeat = tag.getBoolean("PassiveHeat");
        this.attachedEngines = tag.getInteger("Engines");
        this.attachedWhistles = tag.getInteger("Whistles");
        java.util.Arrays.fill(this.supplyOverTime, this.waterSupply);
    }

    /** While engines are on, the tank takes only water, and uses it up. */
    IFluidHandler createHandler() {
        return new IFluidHandler() {
            @Override
            public IFluidTankProperties[] getTankProperties() {
                return new IFluidTankProperties[] {new FluidTankProperties(null, 10000, true, false)};
            }

            @Override
            public int fill(FluidStack resource, boolean doFill) {
                if (resource == null || resource.getFluid() != FluidRegistry.WATER) {
                    return 0;
                }
                if (doFill) {
                    BoilerData.this.gatheredSupply += resource.amount;
                }
                return resource.amount;
            }

            @Override
            public @Nullable FluidStack drain(FluidStack resource, boolean doDrain) {
                return null;
            }

            @Override
            public @Nullable FluidStack drain(int maxDrain, boolean doDrain) {
                return null;
            }
        };
    }
}
