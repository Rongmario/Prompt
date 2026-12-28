/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.advancement;

import java.util.Locale;
import javax.annotation.Nullable;

import net.minecraft.advancements.Advancement;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ResourceLocation;
import zone.rong.prompt.Prompt;

/**
 * Create's advancements that code awards. The others are earned by holding an item, which their
 * files say by themselves.
 */
public enum AllAdvancements {

    ANDESITE_CASING, PRESS("mechanical_press"), ENCASED_FAN, FAN_PROCESSING, SAW_PROCESSING, COMPACTING,
    BELT, FUNNEL, CHUTE, MIXER("mechanical_mixer"), WATER_WHEEL, WINDMILL, COGS("shifting_gears"), MILLSTONE,
    SUPER_GLUE, CONTRAPTION_ACTORS, PSI("portable_storage_interface"), STRESSOMETER, CUCKOO_CLOCK,
    WINDMILL_MAXED, EJECTOR_MAXED, PULLEY_MAXED, CART_PICKUP, ANVIL_PLOUGH, LAVA_WHEEL("lava_wheel_00000"),
    HAND_CRANK("hand_crank_000"), FUNNEL_KISS("belt_funnel_kiss"), STRESSOMETER_MAXED, PACKAGER,
    STOCK_TICKER, FROGPORT, TABLE_CLOTH_SHOP, FACTORY_GAUGE, CARDBOARD_ARMOR, PACKAGE_CHUTE_THROW,
    COPPER_CASING, SPOUT, DRAIN, STEAM_ENGINE, STEAM_WHISTLE, BACKTANK, DIVING_SUIT,
    PUMP("mechanical_pump_0"), GLASS_PIPE, WATER_SUPPLY, HOSE_PULLEY, HOSE_PULLEY_LAVA, STEAM_ENGINE_MAXED,
    FOODS, DIVING_SUIT_LAVA, CHAINED_DRAIN, CROSS_STREAMS, PIPE_ORGAN, BRASS_CASING, DEPLOYER,
    SPEED_CONTROLLER, MECHANICAL_ARM, CRAFTER("mechanical_crafter"), CRUSHING_WHEEL, HAUNTED_BELL,
    CLOCKWORK_BEARING, DISPLAY_LINK, POTATO_CANNON, EXTENDO_GRIP, LINKED_CONTROLLER, ARM_BLAZE_BURNER,
    CRUSHER_MAXED("crusher_maxed_0000"), ARM_MANY_TARGETS, POTATO_CANNON_COLLIDE, SELF_DEPLOYING, FIST_BUMP,
    CRAFTER_LAZY("crafter_lazy_000"), EXTENDO_GRIP_DUAL, MUSICAL_ARM, TRAIN_CASING("train_casing_00"), TRAIN,
    CONDUCTOR, SIGNAL("track_signal"), DISPLAY_BOARD("display_board_0"), TRAIN_WHISTLE, TRAIN_PORTAL,
    TRACK_CRAFTING("track_crafting_factory"), LONG_TRAIN, LONG_TRAVEL, TRAIN_ROADKILL, RED_SIGNAL,
    TRAIN_CRASH, TRAIN_CRASH_BACKWARDS;

    private final ResourceLocation id;

    AllAdvancements() {
        this.id = new ResourceLocation(Prompt.ID, this.name().toLowerCase(Locale.ROOT));
    }

    AllAdvancements(String path) {
        this.id = new ResourceLocation(Prompt.ID, path);
    }

    public ResourceLocation id() {
        return this.id;
    }

    /** Does nothing on a client, or for a fake player, whom Forge grants no advancement. */
    public void awardTo(@Nullable EntityPlayer player) {
        if (player instanceof EntityPlayerMP server) {
            Advancement advancement = server.server.getAdvancementManager().getAdvancement(this.id);
            if (advancement != null) {
                server.getAdvancements().grantCriterion(advancement, "0");
            }
        }
    }

    public boolean isAlreadyAwardedTo(EntityPlayer player) {
        if (!(player instanceof EntityPlayerMP server)) {
            return true;
        }
        Advancement advancement = server.server.getAdvancementManager().getAdvancement(this.id);
        return advancement == null || server.getAdvancements().getProgress(advancement).isDone();
    }
}
