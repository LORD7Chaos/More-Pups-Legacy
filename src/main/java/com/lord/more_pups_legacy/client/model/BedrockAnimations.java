package com.lord.more_pups_legacy.client.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

public final class BedrockAnimations {
    private final Map<String, Animation> animations = new HashMap<String, Animation>();

    public Animation get(String name) { return animations.get(name); }

    public static BedrockAnimations parse(JsonObject root) {
        BedrockAnimations result = new BedrockAnimations();
        if (root == null || !root.has("animations")) return result;
        for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("animations").entrySet()) {
            result.animations.put(e.getKey(), new Animation(e.getValue().getAsJsonObject()));
        }
        return result;
    }

    public static final class Animation {
        public final boolean loop;
        public final float length;
        public final Map<String, BoneTracks> bones = new LinkedHashMap<String, BoneTracks>();

        Animation(JsonObject o) {
            JsonElement l = o.get("loop");
            this.loop = l != null && l.isJsonPrimitive() && l.getAsJsonPrimitive().isBoolean() && l.getAsBoolean();
            this.length = o.has("animation_length") ? o.get("animation_length").getAsFloat() : 0.0F;
            if (o.has("bones")) {
                for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("bones").entrySet()) {
                    bones.put(e.getKey(), new BoneTracks(e.getValue().getAsJsonObject()));
                }
            }
        }

        public float wrap(float seconds) {
            return loop && length > 0.0F ? seconds % length : seconds;
        }
    }

    public static final class BoneTracks {
        public final Track rotation;
        public final Track position;
        public final Track scale;

        BoneTracks(JsonObject o) {
            rotation = o.has("rotation") ? new Track(o.get("rotation"),0F) : null;
            position = o.has("position") ? new Track(o.get("position"),0F) : null;
            scale = o.has("scale") ? new Track(o.get("scale"),1F) : null;
        }
    }

    public static final class Track {
        private final float[] times;
        private final float[][] values, before;
        private final String[] easing;

        Track(JsonElement el,float fallback) {
            TreeMap<Float, JsonElement> keys = new TreeMap<Float, JsonElement>();
            if (el.isJsonArray() || el.isJsonPrimitive()) {
                keys.put(0.0F, el);
            } else if (el.isJsonObject() && (el.getAsJsonObject().has("vector")||el.getAsJsonObject().has("post")||el.getAsJsonObject().has("pre"))) {
                keys.put(0.0F, el);
            } else if (el.isJsonObject()) {
                for (Map.Entry<String, JsonElement> e : el.getAsJsonObject().entrySet()) {
                    try { keys.put(Float.parseFloat(e.getKey()), e.getValue()); } catch (NumberFormatException ignored) { }
                }
            }
            int n = Math.max(1, keys.size());
            times = new float[n];
            values = new float[n][3];
            before = new float[n][3];
            for(int k=0;k<n;k++){java.util.Arrays.fill(values[k],fallback);java.util.Arrays.fill(before[k],fallback);}
            easing = new String[n];
            int i = 0;
            for (Map.Entry<Float, JsonElement> e : keys.entrySet()) {
                times[i] = e.getKey();
                JsonElement v = e.getValue();
                if (v.isJsonObject()) {
                    JsonObject o = v.getAsJsonObject();
                    if (o.has("easing")) easing[i] = o.get("easing").getAsString();
                    JsonElement vec = o.has("vector") ? o.get("vector") : o.get("post");
                    readVector(vec!=null?vec:o.get("pre"), values[i]);
                    System.arraycopy(values[i],0,before[i],0,3);
                    if(o.has("pre"))readVector(o.get("pre"),before[i]);
                } else {
                    readVector(v, values[i]);
                    System.arraycopy(values[i],0,before[i],0,3);
                }
                i++;
            }
        }

        private static void readVector(JsonElement e, float[] out) {
            if(e==null)return;
            if(e.isJsonObject()){readVector(e.getAsJsonObject().get("vector"),out);return;}
            if(e.isJsonPrimitive()){try{java.util.Arrays.fill(out,e.getAsFloat());}catch(RuntimeException ignored){}return;}
            if(!e.isJsonArray())return;
            JsonArray a = e.getAsJsonArray();
            for (int i = 0; i < 3 && i < a.size(); i++) {
                JsonElement c = a.get(i);
                try { out[i] = c.getAsFloat(); } catch (RuntimeException ex) { out[i] = 0.0F; }
            }
        }

        public void sample(float t, float[] out) {
            int n = times.length;
            if (n == 1 || t <= times[0]) { System.arraycopy(values[0], 0, out, 0, 3); return; }
            for (int i = 1; i < n; i++) {
                if (t < times[i]) {
                    float span = times[i] - times[i - 1];
                    float f = span > 0.0F ? (t - times[i - 1]) / span : 1.0F;
                    f = ease(easing[i], f);
                    for (int k = 0; k < 3; k++) out[k] = values[i - 1][k] + (before[i][k] - values[i - 1][k]) * f;
                    return;
                }
            }
            System.arraycopy(values[n - 1], 0, out, 0, 3);
        }
    }

    static float ease(String name, float t) {
        if (name == null) return t;
        switch (name) {
            case "step": return t < 1.0F ? 0.0F : 1.0F;
            case "easeInBack": return t*t*((1.70158F+1F)*t-1.70158F);
            case "easeOutBack": {float u=t-1F;return 1F+u*u*((1.70158F+1F)*u+1.70158F);}
            case "easeInOutBack": {float c=1.70158F*1.525F;float u=2F*t;return t<.5F?u*u*((c+1F)*u-c)/2F:((u-2F)*(u-2F)*((c+1F)*(u-2F)+c)+2F)/2F;}
            case "easeInQuad": return t * t;
            case "easeOutQuad": return 1.0F - (1.0F - t) * (1.0F - t);
            case "easeInOutQuad": return t < 0.5F ? 2.0F * t * t : 1.0F - (float) Math.pow(-2.0F * t + 2.0F, 2) / 2.0F;
            case "easeInCubic": return t * t * t;
            case "easeOutCubic": return 1.0F - (float) Math.pow(1.0F - t, 3);
            case "easeInOutCubic": return t < 0.5F ? 4.0F * t * t * t : 1.0F - (float) Math.pow(-2.0F * t + 2.0F, 3) / 2.0F;
            case "easeInSine": return 1.0F - (float) Math.cos(t * Math.PI / 2.0D);
            case "easeOutSine": return (float) Math.sin(t * Math.PI / 2.0D);
            case "easeInOutSine": return -((float) Math.cos(Math.PI * t) - 1.0F) / 2.0F;
            default: return t; 
        }
    }
}
