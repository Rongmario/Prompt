/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client.visual;

import javax.annotation.Nullable;
import zone.rong.prompt.backport.render.ModelBuffer;
import java.util.ArrayList;
import java.util.List;

import dev.engine_room.flywheel.api.material.CardinalLightingMode;
import dev.engine_room.flywheel.api.material.Material;
import dev.engine_room.flywheel.api.material.Transparency;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.api.vertex.MutableVertexList;
import dev.engine_room.flywheel.lib.material.CutoutShaders;
import dev.engine_room.flywheel.lib.material.SimpleMaterial;
import dev.engine_room.flywheel.lib.model.QuadMesh;
import dev.engine_room.flywheel.lib.model.SimpleModel;
import dev.engine_room.flywheel.lib.util.RendererReloadCache;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Vector4f;
import org.joml.Vector4fc;
import zone.rong.prompt.backport.render.SuperByteBuffer;

/** Turns the geometry the renderers draw into CrankShaft models. */
@SideOnly(Side.CLIENT)
final class MeshModels {

    private static final int STRIDE = 7;
    private static final int QUAD = STRIDE * 4;

    private static final RendererReloadCache<Key, Model> CACHE = new RendererReloadCache<>(MeshModels::create);

    record Key(SuperByteBuffer model, @Nullable ModelBuffer.UvShift uvShift, ResourceLocation texture,
               boolean diffuse, boolean item) {}

    private MeshModels() {}

    static Model get(Key key) {
        return CACHE.get(key);
    }

    /** Quads that take no face shading go in their own mesh, under a material that applies none. */
    private static Model create(Key key) {
        int[] vertices = key.model().vertices();
        List<Model.ConfiguredMesh> meshes = new ArrayList<>(2);
        for (boolean shaded : new boolean[] { true, false }) {
            int count = 0;
            int[] quads = new int[vertices.length];
            for (int quad = 0; quad * QUAD < vertices.length; quad++) {
                if ((key.diffuse() && key.model().shaded(quad)) == shaded) {
                    System.arraycopy(vertices, quad * QUAD, quads, count, QUAD);
                    count += QUAD;
                }
            }
            if (count > 0) {
                if (key.uvShift() != null) {
                    shift(quads, count, key.uvShift());
                }
                meshes.add(new Model.ConfiguredMesh(material(key, shaded), new Quads(quads, count / STRIDE)));
            }
        }
        return new SimpleModel(meshes);
    }

    private static void shift(int[] quads, int count, ModelBuffer.UvShift uvShift) {
        float[] uv = new float[2];
        for (int base = 0; base < count; base += STRIDE) {
            uvShift.shift(Float.intBitsToFloat(quads[base + 4]), Float.intBitsToFloat(quads[base + 5]), uv);
            quads[base + 4] = Float.floatToRawIntBits(uv[0]);
            quads[base + 5] = Float.floatToRawIntBits(uv[1]);
        }
    }

    /** Items are lit, blended and sampled the way {@code RenderItem} draws them. */
    private static Material material(Key key, boolean shaded) {
        ResourceLocation texture = key.texture();
        CardinalLightingMode lighting = key.item() ? CardinalLightingMode.ENTITY : CardinalLightingMode.CHUNK;
        return SimpleMaterial.builder()
            .cutout(CutoutShaders.ONE_TENTH)
            .texture(texture)
            .mipmap(!key.item() && TextureMap.LOCATION_BLOCKS_TEXTURE.equals(texture))
            .transparency(key.item() ? Transparency.TRANSLUCENT : Transparency.OPAQUE)
            .cardinalLightingMode(shaded ? lighting : CardinalLightingMode.OFF)
            .ambientOcclusion(false)
            .useOverlay(false)
            .build();
    }

    private record Quads(int[] data, int vertexCount) implements QuadMesh {

        @Override
        public void write(MutableVertexList vertices) {
            for (int i = 0; i < this.vertexCount; i++) {
                int base = i * STRIDE;
                int colour = this.data[base + 3];
                int normal = this.data[base + 6];
                vertices.x(i, Float.intBitsToFloat(this.data[base]));
                vertices.y(i, Float.intBitsToFloat(this.data[base + 1]));
                vertices.z(i, Float.intBitsToFloat(this.data[base + 2]));
                vertices.r(i, (colour & 0xFF) / 255.0F);
                vertices.g(i, (colour >> 8 & 0xFF) / 255.0F);
                vertices.b(i, (colour >> 16 & 0xFF) / 255.0F);
                vertices.a(i, (colour >>> 24) / 255.0F);
                vertices.u(i, Float.intBitsToFloat(this.data[base + 4]));
                vertices.v(i, Float.intBitsToFloat(this.data[base + 5]));
                vertices.overlay(i, 0);
                vertices.light(i, 0);
                vertices.normalX(i, (byte) normal / 127.0F);
                vertices.normalY(i, (byte) (normal >> 8) / 127.0F);
                vertices.normalZ(i, (byte) (normal >> 16) / 127.0F);
            }
        }

        @Override
        public Vector4fc boundingSphere() {
            float radius = 0.0F;
            for (int base = 0; base < this.vertexCount * STRIDE; base += STRIDE) {
                float x = Float.intBitsToFloat(this.data[base]) - 0.5F;
                float y = Float.intBitsToFloat(this.data[base + 1]) - 0.5F;
                float z = Float.intBitsToFloat(this.data[base + 2]) - 0.5F;
                radius = Math.max(radius, (float) Math.sqrt(x * x + y * y + z * z));
            }
            return new Vector4f(0.5F, 0.5F, 0.5F, radius);
        }
    }
}
