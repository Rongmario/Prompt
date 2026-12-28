/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client.connected;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.Prompt;

/** A plain block texture and the sheet of its joined forms. */
@SideOnly(Side.CLIENT)
public final class CTShift {

    private final CTType type;
    private final ResourceLocation original;
    private final ResourceLocation connected;

    private TextureAtlasSprite originalSprite;
    private TextureAtlasSprite connectedSprite;

    CTShift(CTType type, String name) {
        this(type, name, name + "_connected");
    }

    CTShift(CTType type, String original, String connected) {
        this.type = type;
        this.original = new ResourceLocation(Prompt.ID, "block/" + original);
        this.connected = new ResourceLocation(Prompt.ID, "block/" + connected);
    }

    void stitch(TextureMap map) {
        map.registerSprite(this.original);
        map.registerSprite(this.connected);
    }

    void resolve(TextureMap map) {
        this.originalSprite = map.getAtlasSprite(this.original.toString());
        this.connectedSprite = map.getAtlasSprite(this.connected.toString());
    }

    public CTType type() {
        return this.type;
    }

    public TextureAtlasSprite originalSprite() {
        return this.originalSprite;
    }

    public TextureAtlasSprite connectedSprite() {
        return this.connectedSprite;
    }
}
