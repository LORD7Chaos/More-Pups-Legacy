package com.lord.more_pups_legacy.client.model;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.lord.more_pups_legacy.MorePupsLegacy;
import com.lord.more_pups_legacy.Tags;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.client.resources.IResource;
import net.minecraft.util.ResourceLocation;

import java.io.InputStreamReader;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

public final class PupModels {
    private static final Map<String, BedrockModel> CACHE = new HashMap<String, BedrockModel>();
    private static boolean listenerRegistered;

    private PupModels() { }

    public static BedrockModel get(String breed, boolean baby) {
        if (!listenerRegistered) {
            listenerRegistered = true;
            ((IReloadableResourceManager) Minecraft.getMinecraft().getResourceManager())
                .registerReloadListener(manager -> CACHE.clear());
        }
        String key = breed + (baby ? "_baby" : "");
        BedrockModel model = CACHE.get(key);
        if (model == null) {
            model = load(key);
            CACHE.put(key, model);
        }
        return model;
    }

    private static BedrockModel load(String key) {
        try {
            JsonObject geo = read("geckolib/models/entity/" + key + ".geo.json");
            JsonObject anim = read("geckolib/animations/entity/" + key + ".animation.json");
            return new BedrockModel(geo, BedrockAnimations.parse(anim));
        } catch (Exception e) {
            MorePupsLegacy.LOGGER.error("Failed to load pup model '" + key + "'", e);
            return new BedrockModel();
        }
    }

    private static JsonObject read(String path) throws Exception {
        IResource resource = Minecraft.getMinecraft().getResourceManager()
            .getResource(new ResourceLocation(Tags.MOD_ID, path));
        try (Reader reader = new InputStreamReader(resource.getInputStream(), "UTF-8")) {
            return new JsonParser().parse(reader).getAsJsonObject();
        } finally {
            resource.close();
        }
    }
}
