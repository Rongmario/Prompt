/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.asset;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.cleanroommc.assetmover.api.AssetMoverAPI;
import com.cleanroommc.assetmover.api.AssetRequest;
import com.cleanroommc.assetmover.api.MoveAssetEvent;

import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Pulls Create's assets from Create's own published jar on first launch.
 *
 * <p>Create's assets are All Rights Reserved, so Prompt ships none of them. The source is the jar
 * on Create's Maven rather than a CurseForge file, because the coordinate is stable and the
 * checksum is published. See {@code docs/research/09-assets.md}.
 *
 * <p>Paths keep their namespace, which is why Prompt registers its content under {@code create}.
 * The manifest grows with each content stage rather than listing all 5016 files up front, so an
 * unported block never drags its textures along. Regenerate candidates with
 * {@code tools/asset-manifest.sh}.
 */
public final class PromptAssets {

    public static final String MAVEN = "https://maven.createmod.net";

    public static final String COORDINATE = "com.simibubi.create:create-1.21.1:6.0.11-319";

    public static final String SHA256 = "448747263bd2c4916344916ac73d6ab015e4d9212982b51141471f67ccf5301e";

    private static final List<String> VERBATIM = new ArrayList<>();
    private static final Map<String, String> RENAMED = new LinkedHashMap<>();

    static {
        shaft();
    }

    private PromptAssets() {}

    /**
     * Subscribed to the concrete client event, not to {@link MoveAssetEvent} itself. Forge refuses
     * to register a listener for an abstract event class. Only the client needs these, since they
     * are models and textures.
     */
    @SubscribeEvent
    public static void onMoveAssets(MoveAssetEvent.Client event) {
        AssetMoverAPI assetMover = event.getAssetMover();
        source(assetMover).move(VERBATIM);
        // A second request, because moving and renaming the same file in one request would collide
        // on the source path. The jar is downloaded once either way.
        RENAMED.forEach((from, to) -> source(assetMover).moveAs(from, to));
    }

    private static AssetRequest source(AssetMoverAPI assetMover) {
        return assetMover.fromMaven(MAVEN, COORDINATE).verify("SHA-256", SHA256);
    }

    /**
     * A block model, placed twice.
     *
     * <p>1.12.2 reads a blockstate variant's {@code model} as relative to {@code models/block/},
     * so Create's {@code "create:block/shaft"} resolves to {@code models/block/block/shaft.json}.
     * A model's own {@code parent} is relative to {@code models/}, so the same name also has to
     * exist at {@code models/block/shaft.json}, which is where the item model points. Copying it
     * to both is the price of using Create's blockstate files unchanged.
     */
    private static void blockModel(String name) {
        String path = "assets/create/models/block/" + name + ".json";
        VERBATIM.add(path);
        RENAMED.put(path, "assets/create/models/block/block/" + name + ".json");
    }

    private static void itemModel(String name) {
        VERBATIM.add("assets/create/models/item/" + name + ".json");
    }

    private static void blockState(String name) {
        VERBATIM.add("assets/create/blockstates/" + name + ".json");
    }

    private static void blockTexture(String name) {
        VERBATIM.add("assets/create/textures/block/" + name + ".png");
    }

    private static void shaft() {
        blockState("shaft");
        blockModel("shaft");
        itemModel("shaft");
        blockTexture("axis");
        blockTexture("axis_top");
    }
}
