/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.io.IOException;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockRendererDispatcher;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.equipment.wrench.RadialWrenchPacket;
import zone.rong.prompt.foundation.gui.AbstractSimiScreen;
import zone.rong.prompt.foundation.gui.AllGuiTextures;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * The ring of ways the looked-at block can be turned, held open by the rotation key. The mouse picks
 * one and the wheel changes which property is turned.
 */
@SideOnly(Side.CLIENT)
public final class RadialWrenchMenu extends AbstractSimiScreen {

    private static final int RADIUS = 70;

    private final BlockPos pos;
    private final IBlockState state;
    private final List<IProperty<?>> properties;

    private int property;
    private List<IBlockState> choices;
    private int chosen;

    private RadialWrenchMenu(BlockPos pos, IBlockState state, List<IProperty<?>> properties) {
        this.pos = pos;
        this.state = state;
        this.properties = properties;
        this.list();
    }

    /** Opens on the block looked at, if a wrench is in hand and the block can be turned. */
    public static void open() {
        Minecraft mc = Minecraft.getMinecraft();
        RayTraceResult hit = mc.objectMouseOver;
        if (mc.player == null || mc.player.isSpectator() || hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK
            || mc.player.getHeldItemMainhand().getItem() != AllItems.WRENCH.get()) {
            return;
        }
        IBlockState state = mc.world.getBlockState(hit.getBlockPos());
        Block block = state.getBlock();
        // A large wheel spans blocks that would not turn with it.
        if (block == AllBlocks.LARGE_WATER_WHEEL.get() || block == AllBlocks.WATER_WHEEL_STRUCTURAL.get()) {
            return;
        }
        List<IProperty<?>> properties = RadialWrenchPacket.ROTATIONS.stream()
            .filter(state.getPropertyKeys()::contains)
            .toList();
        if (!properties.isEmpty()) {
            mc.displayGuiScreen(new RadialWrenchMenu(hit.getBlockPos(), state, properties));
        }
    }

    private void list() {
        IProperty<?> turned = this.properties.get(this.property);
        this.choices = turned.getAllowedValues().stream().map(value -> with(turned, value)).toList();
        this.chosen = this.choices.indexOf(this.state);
    }

    private <T extends Comparable<T>> IBlockState with(IProperty<T> turned, Object value) {
        return this.state.withProperty(turned, turned.getValueClass().cast(value));
    }

    @Override
    protected void renderWindow(int mouseX, int mouseY, float partialTicks) {
        int centerX = this.width / 2;
        int centerY = this.height / 2;
        float sector = 360.0F / this.choices.size();
        double x = mouseX - centerX;
        double y = mouseY - centerY;
        if (x * x + y * y > 45 * 45) {
            double degrees = Math.toDegrees(MathHelper.atan2(x, -y));
            this.chosen = MathHelper.floor((degrees + 360 + sector / 2) % 360 / sector) % this.choices.size();
        }

        IProperty<?> turned = this.properties.get(this.property);
        for (int i = 0; i < this.choices.size(); i++) {
            double angle = Math.toRadians(i * sector);
            int left = centerX + (int) Math.round(RADIUS * Math.sin(angle));
            int top = centerY - (int) Math.round(RADIUS * Math.cos(angle));
            (i == this.chosen ? AllGuiTextures.TOOLBELT_SLOT_HIGHLIGHT : AllGuiTextures.TOOLBELT_SLOT)
                .render(left - (i == this.chosen ? 13 : 12), top - (i == this.chosen ? 13 : 12));
            this.block(this.choices.get(i), left, top);
            if (i == this.chosen) {
                this.drawCenteredString(this.fontRenderer, this.choices.get(i).getValue(turned).toString(),
                    left, top + 14, 0xFFEEEEEE);
            }
        }
        this.drawCenteredString(this.fontRenderer, I18n.format("prompt.wrench.radial.changing"), centerX, centerY - 10,
            0xFFCCCCCC);
        this.drawCenteredString(this.fontRenderer, turned.getName(), centerX, centerY + 2, 0xFFEEEEEE);
        if (this.properties.size() > 1) {
            this.drawCenteredString(this.fontRenderer, I18n.format("prompt.wrench.radial.scroll"), centerX,
                centerY + RADIUS + 30, 0xFF999999);
        }
    }

    /** The state as the player would see it from where they stand. */
    private void block(IBlockState shown, int x, int y) {
        BlockRendererDispatcher blocks = this.mc.getBlockRendererDispatcher();
        this.mc.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 100);
        GlStateManager.scale(14, -14, 14);
        GlStateManager.rotate(this.mc.player.rotationPitch, 1, 0, 0);
        GlStateManager.rotate(this.mc.player.rotationYaw + 180, 0, 1, 0);
        // The model renderer turns what it draws a quarter about the corner.
        GlStateManager.translate(-0.5F, -0.5F, -0.5F);
        GlStateManager.rotate(-90, 0, 1, 0);
        GlStateManager.enableDepth();
        RenderHelper.enableStandardItemLighting();
        blocks.getBlockModelRenderer().renderModelBrightness(blocks.getModelForState(shown), shown, 1, true);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
    }

    private void submit() {
        IBlockState picked = this.chosen < 0 ? this.state : this.choices.get(this.chosen);
        if (picked != this.state) {
            PromptNetwork.sendToServer(new RadialWrenchPacket(this.pos, picked));
        }
        this.mc.displayGuiScreen(null);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (this.mc.world.getBlockState(this.pos).getBlock() != this.state.getBlock()) {
            this.mc.displayGuiScreen(null);
        }
    }

    @Override
    public void handleKeyboardInput() throws IOException {
        if (!Keyboard.getEventKeyState() && Keyboard.getEventKey() == PromptClient.ROTATE_MENU.getKeyCode()) {
            this.submit();
            return;
        }
        super.handleKeyboardInput();
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (button == 0) {
            this.submit();
        } else if (button == 1) {
            this.mc.displayGuiScreen(null);
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = org.lwjgl.input.Mouse.getEventDWheel();
        if (wheel != 0) {
            int next = MathHelper.clamp(this.property - Integer.signum(wheel), 0, this.properties.size() - 1);
            if (next != this.property) {
                this.property = next;
                this.list();
            }
        }
    }
}
