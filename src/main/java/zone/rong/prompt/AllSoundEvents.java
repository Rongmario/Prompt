/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.registries.IForgeRegistry;

/**
 * Create's sounds, with its volumes and pitches. {@code assets/prompt/sounds.json} says whether an
 * event plays one of Create's recordings or a vanilla sound.
 */
public final class AllSoundEvents {

    private static final List<SoundEvent> EVENTS = new ArrayList<>();

    public static final SoundEntry SCHEMATICANNON_LAUNCH_BLOCK =
        create("schematicannon_launch_block", SoundCategory.BLOCKS, layer(0.1F, 1.1F));
    public static final SoundEntry SCHEMATICANNON_FINISH =
        create("schematicannon_finish", SoundCategory.BLOCKS, layer(1, 0.7F));
    public static final SoundEntry DEPOT_SLIDE = create("depot_slide", SoundCategory.BLOCKS, layer(0.125F, 1.5F));
    public static final SoundEntry DEPOT_PLOP = create("depot_plop", SoundCategory.BLOCKS, layer(0.25F, 1.25F));
    public static final SoundEntry FUNNEL_FLAP =
        create("funnel_flap", SoundCategory.BLOCKS, layer(0.125F, 1.5F), layer(0.0425F, 0.75F));
    public static final SoundEntry PACKAGER = create("packager", SoundCategory.BLOCKS, layer(0.5F, 0.75F));
    public static final SoundEntry SLIME_ADDED = create("slime_added", SoundCategory.BLOCKS);
    public static final SoundEntry MECHANICAL_PRESS_ACTIVATION =
        create("mechanical_press_activation", SoundCategory.BLOCKS, layer(0.125F, 1), layer(0.5F, 1));
    public static final SoundEntry MECHANICAL_PRESS_ACTIVATION_ON_BELT =
        create("mechanical_press_activation_belt", SoundCategory.BLOCKS, layer(0.75F, 1), layer(0.15F, 0.75F));
    public static final SoundEntry MIXING =
        create("mixing", SoundCategory.BLOCKS, layer(0.125F, 0.5F), layer(0.125F, 0.5F));
    public static final SoundEntry SPOUTING = create("spout", SoundCategory.BLOCKS);
    public static final SoundEntry CRANKING =
        create("cranking", SoundCategory.BLOCKS, layer(0.075F, 0.5F), layer(0.025F, 0.5F));
    public static final SoundEntry WORLDSHAPER_PLACE = create("worldshaper_place", SoundCategory.PLAYERS);
    public static final SoundEntry SCROLL_VALUE = create("scroll_value", SoundCategory.PLAYERS, layer(0.124F, 1));
    public static final SoundEntry CONFIRM = create("confirm", SoundCategory.PLAYERS, layer(0.5F, 0.8F));
    public static final SoundEntry CONFIRM_2 = create("confirm_2", SoundCategory.PLAYERS);
    public static final SoundEntry DENY = create("deny", SoundCategory.PLAYERS, layer(1, 0.5F));
    public static final SoundEntry COGS = create("cogs", SoundCategory.BLOCKS);
    public static final SoundEntry FWOOMP = create("fwoomp", SoundCategory.PLAYERS);
    public static final SoundEntry CARDBOARD_SWORD = create("cardboard_bonk", SoundCategory.PLAYERS);
    public static final SoundEntry FROGPORT_OPEN = create("frogport_open", SoundCategory.BLOCKS, layer(1, 2));
    public static final SoundEntry FROGPORT_CLOSE = create("frogport_close", SoundCategory.BLOCKS);
    public static final SoundEntry FROGPORT_CATCH = create("frogport_catch", SoundCategory.BLOCKS);
    public static final SoundEntry STOCK_LINK = create("stock_link", SoundCategory.BLOCKS);
    public static final SoundEntry FROGPORT_DEPOSIT = create("frogport_deposit", SoundCategory.BLOCKS);
    public static final SoundEntry POTATO_HIT =
        create("potato_hit", SoundCategory.PLAYERS, layer(0.75F, 0.75F), layer(0.75F, 1.25F));
    public static final SoundEntry CONTRAPTION_ASSEMBLE =
        create("contraption_assemble", SoundCategory.BLOCKS, layer(0.5F, 0.5F), layer(0.045F, 0.74F));
    public static final SoundEntry CONTRAPTION_DISASSEMBLE =
        create("contraption_disassemble", SoundCategory.BLOCKS, layer(0.35F, 0.75F));
    public static final SoundEntry WRENCH_ROTATE = create("wrench_rotate", SoundCategory.BLOCKS, layer(0.25F, 1.25F));
    public static final SoundEntry WRENCH_REMOVE =
        create("wrench_remove", SoundCategory.BLOCKS, layer(0.25F, 0.75F), layer(0.25F, 0.75F));
    public static final SoundEntry PACKAGE_POP =
        create("package_pop", SoundCategory.BLOCKS, layer(0.75F, 1), layer(0.25F, 1.15F));
    public static final SoundEntry CRAFTER_CLICK =
        create("crafter_click", SoundCategory.BLOCKS, layer(0.25F, 1), layer(0.125F, 1));
    public static final SoundEntry CRAFTER_CRAFT = create("crafter_craft", SoundCategory.BLOCKS, layer(0.125F, 0.75F));
    public static final SoundEntry COPPER_ARMOR_EQUIP = create("copper_armor_equip", SoundCategory.PLAYERS);
    public static final SoundEntry SANDING_SHORT = create("sanding_short", SoundCategory.BLOCKS);
    public static final SoundEntry SANDING_LONG = create("sanding_long", SoundCategory.BLOCKS);
    public static final SoundEntry CONTROLLER_CLICK = create("controller_click", SoundCategory.BLOCKS, layer(0.35F, 1));
    public static final SoundEntry CONTROLLER_PUT = create("controller_put", SoundCategory.BLOCKS);
    public static final SoundEntry CONTROLLER_TAKE = create("controller_take", SoundCategory.BLOCKS);
    public static final SoundEntry SAW_ACTIVATE_WOOD =
        create("saw_activate_wood", SoundCategory.BLOCKS, layer(0.75F, 1.5F));
    public static final SoundEntry SAW_ACTIVATE_STONE =
        create("saw_activate_stone", SoundCategory.BLOCKS, layer(0.125F, 1.25F));
    public static final SoundEntry BLAZE_MUNCH = create("blaze_munch", SoundCategory.BLOCKS, layer(0.5F, 1));
    public static final SoundEntry ITEM_HATCH =
        create("item_hatch", SoundCategory.BLOCKS, layer(0.25F, 1.4F), layer(0.75F, 1.15F));
    public static final SoundEntry CRUSHING_1 = create("crushing_1", SoundCategory.BLOCKS);
    public static final SoundEntry CRUSHING_2 = create("crushing_2", SoundCategory.BLOCKS);
    public static final SoundEntry CRUSHING_3 = create("crushing_3", SoundCategory.BLOCKS);
    public static final SoundEntry PECULIAR_BELL_USE = create("peculiar_bell_use", SoundCategory.BLOCKS);
    public static final SoundEntry DESK_BELL_USE = create("desk_bell", SoundCategory.BLOCKS);
    public static final SoundEntry WHISTLE_HIGH = create("whistle_high", SoundCategory.RECORDS);
    public static final SoundEntry WHISTLE_MEDIUM = create("whistle", SoundCategory.RECORDS);
    public static final SoundEntry WHISTLE_LOW = create("whistle_low", SoundCategory.RECORDS);
    public static final SoundEntry STEAM = create("steam", SoundCategory.NEUTRAL);
    public static final SoundEntry TRAIN = create("train", SoundCategory.NEUTRAL);
    public static final SoundEntry TRAIN2 = create("train2", SoundCategory.NEUTRAL);
    public static final SoundEntry TRAIN3 = create("train3", SoundCategory.NEUTRAL);
    public static final SoundEntry WHISTLE_TRAIN = create("whistle_train", SoundCategory.RECORDS);
    public static final SoundEntry WHISTLE_TRAIN_LOW = create("whistle_train_low", SoundCategory.RECORDS);
    public static final SoundEntry WHISTLE_TRAIN_MANUAL = create("whistle_train_manual", SoundCategory.NEUTRAL);
    public static final SoundEntry WHISTLE_TRAIN_MANUAL_LOW = create("whistle_train_manual_low", SoundCategory.NEUTRAL);
    public static final SoundEntry WHISTLE_TRAIN_MANUAL_END = create("whistle_train_manual_end", SoundCategory.NEUTRAL);
    public static final SoundEntry WHISTLE_TRAIN_MANUAL_LOW_END =
        create("whistle_train_manual_low_end", SoundCategory.NEUTRAL);
    public static final SoundEntry WHISTLE_CHIFF = create("chiff", SoundCategory.RECORDS);
    public static final SoundEntry HAUNTED_BELL_CONVERT = create("haunted_bell_convert", SoundCategory.BLOCKS);
    public static final SoundEntry HAUNTED_BELL_USE = create("haunted_bell_use", SoundCategory.BLOCKS);
    public static final SoundEntry STOCK_TICKER_REQUEST = create("stock_ticker_request", SoundCategory.BLOCKS);
    public static final SoundEntry STOCK_TICKER_TRADE = create("stock_ticker_trade", SoundCategory.BLOCKS);
    public static final SoundEntry CLIPBOARD_CHECKMARK = create("clipboard_check", SoundCategory.BLOCKS);
    public static final SoundEntry CLIPBOARD_ERASE = create("clipboard_erase", SoundCategory.BLOCKS);

    private AllSoundEvents() {}

    static void register(IForgeRegistry<SoundEvent> registry) {
        EVENTS.forEach(registry::register);
    }

    private static Layer layer(float volume, float pitch) {
        return new Layer(volume, pitch);
    }

    /** A sound with no layers named has one, played as it is. */
    private static SoundEntry create(String name, SoundCategory category, Layer... layers) {
        List<SoundEvent> events = new ArrayList<>();
        for (int i = 0; i < Math.max(1, layers.length); i++) {
            ResourceLocation id = new ResourceLocation("prompt", i == 0 ? name : name + "_compounded_" + i);
            SoundEvent event = new SoundEvent(id).setRegistryName(id);
            events.add(event);
            EVENTS.add(event);
        }
        return new SoundEntry(category, events, layers.length == 0 ? List.of(layer(1, 1)) : List.of(layers));
    }

    private record Layer(float volume, float pitch) {}

    /** One of Create's sounds. It plays all of its layers at once, each at its own volume and pitch. */
    public static final class SoundEntry {

        private final SoundCategory category;
        private final List<SoundEvent> events;
        private final List<Layer> layers;

        private SoundEntry(SoundCategory category, List<SoundEvent> events, List<Layer> layers) {
            this.category = category;
            this.events = events;
            this.layers = layers;
        }

        public SoundEvent getMainEvent() {
            return this.events.getFirst();
        }

        public void playOnServer(World world, BlockPos pos) {
            this.playOnServer(world, pos, 1, 1);
        }

        public void playOnServer(World world, BlockPos pos, float volume, float pitch) {
            this.play(world, null, pos, volume, pitch);
        }

        /** Everyone nearby hears it except the player, whose own client plays it for them. */
        public void play(World world, @Nullable EntityPlayer player, BlockPos pos, float volume, float pitch) {
            for (int i = 0; i < this.layers.size(); i++) {
                Layer layer = this.layers.get(i);
                world.playSound(player, pos, this.events.get(i), this.category,
                    layer.volume * volume, layer.pitch * pitch);
            }
        }

        /** Plays on this client alone. */
        public void playAt(World world, BlockPos pos, float volume, float pitch, boolean fade) {
            for (int i = 0; i < this.layers.size(); i++) {
                Layer layer = this.layers.get(i);
                world.playSound(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, this.events.get(i),
                    this.category, layer.volume * volume, layer.pitch * pitch, fade);
            }
        }
    }
}
