/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.logistics.filter.FilterContainer;
import zone.rong.prompt.content.logistics.filter.FilterItem;
import zone.rong.prompt.content.logistics.filter.FilterScreenPacket.Option;
import zone.rong.prompt.foundation.gui.AllGuiTextures;
import zone.rong.prompt.foundation.gui.AllIcons;
import zone.rong.prompt.foundation.gui.widget.IconButton;

/** The list filter, with its deny and data switches. */
@SideOnly(Side.CLIENT)
public class FilterScreen extends AbstractFilterScreen<FilterContainer> {

    private IconButton deny;

    private IconButton allow;

    private IconButton respect;

    private IconButton ignore;

    public FilterScreen(FilterContainer menu) {
        super(menu, AllGuiTextures.FILTER);
    }

    @Override
    public void initGui() {
        this.setWindowOffset(-11, 5);
        super.initGui();
        this.deny = this.option(18, AllIcons.I_BLACKLIST, Option.DENY);
        this.allow = this.option(36, AllIcons.I_WHITELIST, Option.ALLOW);
        this.respect = this.option(60, AllIcons.I_RESPECT_NBT, Option.RESPECT_DATA);
        this.ignore = this.option(78, AllIcons.I_IGNORE_NBT, Option.IGNORE_DATA);
        this.refresh();
    }

    private IconButton option(int x, AllIcons icon, Option option) {
        IconButton button = new IconButton(this.guiLeft + x, this.guiTop + 75, icon);
        button.withCallback(() -> {
            this.send(option);
            this.refresh();
        });
        this.buttonList.add(button);
        return button;
    }

    private void refresh() {
        ItemStack filter = this.menu.filter();
        boolean denied = FilterItem.isBlacklist(filter);
        boolean respected = FilterItem.respectsNbt(filter);
        this.describe(this.deny, denied, "gui.filter.deny_list");
        this.describe(this.allow, !denied, "gui.filter.allow_list");
        this.describe(this.respect, respected, "gui.filter.respect_data");
        this.describe(this.ignore, !respected, "gui.filter.ignore_data");
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        this.refresh();
    }

    @Override
    protected int titleColor() {
        return 0x303030;
    }
}
