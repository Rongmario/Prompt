/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.Prompt;

/** The sixteen pixel icons, declared in the order their sheet lays them out. */
@SideOnly(Side.CLIENT)
public final class AllIcons implements ScreenElement {

    public static final ResourceLocation ICON_ATLAS =
        new ResourceLocation(Prompt.ID, "textures/gui/icons.png");

    public static final int ICON_ATLAS_SIZE = 256;

    public static final int ICON_SIZE = 16;

    private static int x = 0;

    private static int y = -1;

    public static final AllIcons I_ADD = newRow();
    public static final AllIcons I_TRASH = next();
    public static final AllIcons I_3x3 = next();
    public static final AllIcons I_TARGET = next();
    public static final AllIcons I_PRIORITY_VERY_LOW = next();
    public static final AllIcons I_PRIORITY_LOW = next();
    public static final AllIcons I_PRIORITY_HIGH = next();
    public static final AllIcons I_PRIORITY_VERY_HIGH = next();
    public static final AllIcons I_BLACKLIST = next();
    public static final AllIcons I_WHITELIST = next();
    public static final AllIcons I_WHITELIST_OR = next();
    public static final AllIcons I_WHITELIST_AND = next();
    public static final AllIcons I_WHITELIST_NOT = next();
    public static final AllIcons I_RESPECT_NBT = next();
    public static final AllIcons I_IGNORE_NBT = next();

    public static final AllIcons I_CONFIRM = newRow();
    public static final AllIcons I_NONE = next();
    public static final AllIcons I_OPEN_FOLDER = next();
    public static final AllIcons I_REFRESH = next();
    public static final AllIcons I_ACTIVE = next();
    public static final AllIcons I_PASSIVE = next();
    public static final AllIcons I_ROTATE_PLACE = next();
    public static final AllIcons I_ROTATE_PLACE_RETURNED = next();
    public static final AllIcons I_ROTATE_NEVER_PLACE = next();
    public static final AllIcons I_MOVE_PLACE = next();
    public static final AllIcons I_MOVE_PLACE_RETURNED = next();
    public static final AllIcons I_MOVE_NEVER_PLACE = next();
    public static final AllIcons I_CART_ROTATE = next();
    public static final AllIcons I_CART_ROTATE_PAUSED = next();
    public static final AllIcons I_CART_ROTATE_LOCKED = next();

    public static final AllIcons I_DONT_REPLACE = newRow();
    public static final AllIcons I_REPLACE_SOLID = next();
    public static final AllIcons I_REPLACE_ANY = next();
    public static final AllIcons I_REPLACE_EMPTY = next();
    public static final AllIcons I_CENTERED = next();
    public static final AllIcons I_ATTACHED = next();
    public static final AllIcons I_INSERTED = next();
    public static final AllIcons I_FILL = next();
    public static final AllIcons I_PLACE = next();
    public static final AllIcons I_REPLACE = next();
    public static final AllIcons I_CLEAR = next();
    public static final AllIcons I_OVERLAY = next();
    public static final AllIcons I_FLATTEN = next();
    public static final AllIcons I_LMB = next();
    public static final AllIcons I_SCROLL = next();
    public static final AllIcons I_RMB = next();

    public static final AllIcons I_TOOL_DEPLOY = newRow();
    public static final AllIcons I_SKIP_MISSING = next();
    public static final AllIcons I_SKIP_BLOCK_ENTITIES = next();
    public static final AllIcons I_DICE = next();
    public static final AllIcons I_TUNNEL_SPLIT = next();
    public static final AllIcons I_TUNNEL_FORCED_SPLIT = next();
    public static final AllIcons I_TUNNEL_ROUND_ROBIN = next();
    public static final AllIcons I_TUNNEL_FORCED_ROUND_ROBIN = next();
    public static final AllIcons I_TUNNEL_PREFER_NEAREST = next();
    public static final AllIcons I_TUNNEL_RANDOMIZE = next();
    public static final AllIcons I_TUNNEL_SYNCHRONIZE = next();
    public static final AllIcons I_TOOLBOX = next();
    public static final AllIcons I_VIEW_SCHEDULE = next();

    public static final AllIcons I_TOOL_MOVE_XZ = newRow();
    public static final AllIcons I_TOOL_MOVE_Y = next();
    public static final AllIcons I_TOOL_ROTATE = next();
    public static final AllIcons I_TOOL_MIRROR = next();
    public static final AllIcons I_ARM_ROUND_ROBIN = next();
    public static final AllIcons I_ARM_FORCED_ROUND_ROBIN = next();
    public static final AllIcons I_ARM_PREFER_FIRST = next();
    public static final AllIcons I_ADD_INVERTED_ATTRIBUTE = next();
    public static final AllIcons I_FLIP = next();
    public static final AllIcons I_ROLLER_PAVE = next();
    public static final AllIcons I_ROLLER_FILL = next();
    public static final AllIcons I_ROLLER_WIDE_FILL = next();

    public static final AllIcons I_PLAY = newRow();
    public static final AllIcons I_PAUSE = next();
    public static final AllIcons I_STOP = next();
    public static final AllIcons I_PLACEMENT_SETTINGS = next();
    public static final AllIcons I_ROTATE_CCW = next();
    public static final AllIcons I_HOUR_HAND_FIRST = next();
    public static final AllIcons I_MINUTE_HAND_FIRST = next();
    public static final AllIcons I_HOUR_HAND_FIRST_24 = next();

    public static final AllIcons I_PATTERN_SOLID = newRow();
    public static final AllIcons I_PATTERN_CHECKERED = next();
    public static final AllIcons I_PATTERN_CHECKERED_INVERSED = next();
    public static final AllIcons I_PATTERN_CHANCE_25 = next();

    public static final AllIcons I_PATTERN_CHANCE_50 = newRow();
    public static final AllIcons I_PATTERN_CHANCE_75 = next();
    public static final AllIcons I_FOLLOW_DIAGONAL = next();
    public static final AllIcons I_FOLLOW_MATERIAL = next();
    public static final AllIcons I_CLEAR_CHECKED = next();

    public static final AllIcons I_SCHEMATIC = newRow();
    public static final AllIcons I_SEQ_REPEAT = next();
    public static final AllIcons VALUE_BOX_HOVER_6PX = next();
    public static final AllIcons VALUE_BOX_HOVER_4PX = next();
    public static final AllIcons VALUE_BOX_HOVER_8PX = next();

    public static final AllIcons I_MTD_LEFT = newRow();
    public static final AllIcons I_MTD_CLOSE = next();
    public static final AllIcons I_MTD_RIGHT = next();
    public static final AllIcons I_MTD_SCAN = next();
    public static final AllIcons I_MTD_REPLAY = next();
    public static final AllIcons I_MTD_USER_MODE = next();
    public static final AllIcons I_MTD_SLOW_MODE = next();

    public static final AllIcons I_CONFIG_UNLOCKED = newRow();
    public static final AllIcons I_CONFIG_LOCKED = next();
    public static final AllIcons I_CONFIG_DISCARD = next();
    public static final AllIcons I_CONFIG_SAVE = next();
    public static final AllIcons I_CONFIG_RESET = next();
    public static final AllIcons I_CONFIG_BACK = next();
    public static final AllIcons I_CONFIG_PREV = next();
    public static final AllIcons I_CONFIG_NEXT = next();
    public static final AllIcons I_DISABLE = next();
    public static final AllIcons I_CONFIG_OPEN = next();

    public static final AllIcons I_FX_SURFACE_OFF = newRow();
    public static final AllIcons I_FX_SURFACE_ON = next();
    public static final AllIcons I_FX_FIELD_OFF = next();
    public static final AllIcons I_FX_FIELD_ON = next();
    public static final AllIcons I_FX_BLEND = next();
    public static final AllIcons I_FX_BLEND_OFF = next();

    public static final AllIcons I_SEND_ONLY = newRow();
    public static final AllIcons I_SEND_AND_RECEIVE = next();
    public static final AllIcons I_PARTIAL_REQUESTS = next();
    public static final AllIcons I_FULL_REQUESTS = next();
    public static final AllIcons I_MOVE_GAUGE = next();

    public final int iconX;

    public final int iconY;

    private AllIcons(int x, int y) {
        this.iconX = x * ICON_SIZE;
        this.iconY = y * ICON_SIZE;
    }

    /** A cell of the sheet by position, for choices named by code that both sides load. */
    public static AllIcons at(int column, int row) {
        return new AllIcons(column, row);
    }

    private static AllIcons next() {
        return new AllIcons(++x, y);
    }

    private static AllIcons newRow() {
        x = 0;
        return new AllIcons(x, ++y);
    }

    @Override
    public void render(int x, int y) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(ICON_ATLAS);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        Gui.drawModalRectWithCustomSizedTexture(x, y, this.iconX, this.iconY, ICON_SIZE, ICON_SIZE,
            ICON_ATLAS_SIZE, ICON_ATLAS_SIZE);
    }
}
