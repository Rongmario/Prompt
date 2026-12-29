package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.Prompt;

/**
 * The mod's own menu, behind a cogwheel on the title and pause menus. Create also offers its Ponder
 * index here, and links to its community.
 */
@Mod.EventBusSubscriber(modid = Prompt.ID, value = Side.CLIENT)
public class PromptMenuScreen extends GuiScreen {

    private static final int OPEN_BUTTON = 0x5052_4F4D;

    private final GuiScreen parent;

    private PromptMenuScreen(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        this.buttonList.add(new GuiButton(0, this.width / 2 - 100, this.height / 2,
            I18n.format("prompt.menu.configure")));
        this.buttonList.add(new GuiButton(1, this.width / 2 - 100, this.height / 2 + 24,
            I18n.format("gui.done")));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        this.mc.displayGuiScreen(button.id == 0
            ? new PromptGuiFactory().createConfigGui(this) : this.parent);
    }

    @Override
    protected void keyTyped(char typed, int key) {
        if (key == 1) {
            this.mc.displayGuiScreen(this.parent);
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        this.drawCenteredString(this.fontRenderer, I18n.format("prompt.menu.title"),
            this.width / 2, this.height / 2 - 20, 0xFFFFFF);
        GlStateManager.pushMatrix();
        GlStateManager.translate(this.width / 2.0F - 32, this.height / 2.0F - 92, 0);
        GlStateManager.scale(4, 4, 1);
        drawCogwheel(0, 0);
        GlStateManager.popMatrix();
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private static void drawCogwheel(int x, int y) {
        RenderHelper.enableGUIStandardItemLighting();
        Minecraft.getMinecraft().getRenderItem()
            .renderItemAndEffectIntoGUI(new ItemStack(AllBlocks.COGWHEEL.get()), x, y);
        RenderHelper.disableStandardItemLighting();
    }

    @SubscribeEvent
    public static void onInitGui(GuiScreenEvent.InitGuiEvent.Post event) {
        // Beside Forge's button for the mods: "Mods" on the title menu, "Mod Options" when paused.
        int beside = event.getGui() instanceof GuiMainMenu ? 6
            : event.getGui() instanceof GuiIngameMenu ? 12 : -1;
        for (GuiButton button : event.getButtonList()) {
            if (button.id == beside) {
                event.getButtonList().add(new CogwheelButton(button.x - 24, button.y));
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onAction(GuiScreenEvent.ActionPerformedEvent.Pre event) {
        if (event.getButton() instanceof CogwheelButton) {
            event.setCanceled(true);
            Minecraft.getMinecraft().displayGuiScreen(new PromptMenuScreen(event.getGui()));
        }
    }

    private static final class CogwheelButton extends GuiButton {

        private CogwheelButton(int x, int y) {
            super(OPEN_BUTTON, x, y, 20, 20, "");
        }

        @Override
        public void drawButton(Minecraft mc, int mouseX, int mouseY, float partialTicks) {
            super.drawButton(mc, mouseX, mouseY, partialTicks);
            if (this.visible) {
                drawCogwheel(this.x + 2, this.y + 2);
            }
        }
    }
}
