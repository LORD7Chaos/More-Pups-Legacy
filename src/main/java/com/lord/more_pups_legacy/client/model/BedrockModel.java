package com.lord.more_pups_legacy.client.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.lord.more_pups_legacy.entity.EntityPup;
import com.lord.more_pups_legacy.entity.PupAnimState;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BedrockModel extends ModelBase {
    private static final float DEG = (float) (Math.PI / 180.0D);

    private final List<Bone> roots = new ArrayList<Bone>();
    private final Map<String, Bone> bones = new HashMap<String, Bone>();
    private final BedrockAnimations animations;
    private final float[] tmp = new float[3];

    public BedrockModel() {
        this.animations = new BedrockAnimations();
    }

    public BedrockModel(JsonObject root, BedrockAnimations animations) {
        this.animations = animations;
        JsonObject geo = root.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
        JsonObject desc = geo.getAsJsonObject("description");
        float texW = desc.get("texture_width").getAsFloat();
        float texH = desc.get("texture_height").getAsFloat();
        this.textureWidth = (int) texW;
        this.textureHeight = (int) texH;

        List<Bone> ordered = new ArrayList<Bone>();
        Map<String, String> parentOf = new HashMap<String, String>();
        for (JsonElement el : geo.getAsJsonArray("bones")) {
            JsonObject b = el.getAsJsonObject();
            float[] pivot = b.has("pivot") ? floats(b.get("pivot")) : new float[3];
            float[] rot = b.has("rotation") ? floats(b.get("rotation")) : new float[3];
            Bone bone = new Bone(b.get("name").getAsString(), pivot, rot);
            if (b.has("cubes")) {
                for (JsonElement c : b.getAsJsonArray("cubes")) bone.addCube(c.getAsJsonObject(), texW, texH);
            }
            bones.put(bone.name, bone);
            ordered.add(bone);
            if (b.has("parent")) parentOf.put(bone.name, b.get("parent").getAsString());
        }
        for (Bone bone : ordered) {
            Bone parent = parentOf.containsKey(bone.name) ? bones.get(parentOf.get(bone.name)) : null;
            if (parent == null) {
                bone.offX = bone.pivX; bone.offY = bone.pivY; bone.offZ = bone.pivZ;
                roots.add(bone);
            } else {
                bone.offX = bone.pivX - parent.pivX;
                bone.offY = bone.pivY - parent.pivY;
                bone.offZ = bone.pivZ - parent.pivZ;
                parent.children.add(bone);
            }
        }
    }

    private static float[] floats(JsonElement e) {
        JsonArray a = e.getAsJsonArray();
        float[] r = new float[a.size()];
        for (int i = 0; i < r.length; i++) r[i] = a.get(i).getAsFloat();
        return r;
    }


    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                       float netHeadYaw, float headPitch, float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        for (Bone bone : roots) bone.render(scale);
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
                                  float headPitch, float scaleFactor, Entity entity) {
        for (Bone bone : bones.values()) bone.clearPose();
        float headWeight = 1.0F;
        if (entity instanceof EntityPup) {
            EntityPup pup = (EntityPup) entity;
            PupAnimState s = pup.getAnimState();
            float pt = MathHelper.clamp(ageInTicks - pup.ticksExisted,0F,1F); 
            float sleepW = s.sleep.weight(pt);
            float sitW = s.sit.weight(pt) * (1.0F - sleepW);
            apply("walk", s.walk.time(pt), s.walk.weight(pt) * (1.0F - sleepW) * (1.0F - sitW));
            apply("sit", s.sit.time(pt), sitW);
            apply("sleep", s.sleep.time(pt), sleepW);
            apply("head_tilt", s.tilt.time(pt), s.tilt.weight(pt) * (1.0F - sleepW));
            apply("head_neutral", 0F, (1F-s.tilt.weight(pt))*(1F-sleepW));
            headWeight = 1.0F - sleepW;
        }
        Bone head = bones.get("head");
        if (head != null) {
            head.animRotY += MathHelper.clamp(netHeadYaw, -60.0F, 60.0F) * DEG * headWeight;
            head.animRotX += MathHelper.clamp(headPitch, -45.0F, 45.0F) * DEG * headWeight;
        }
    }

    public void renderMouthItem(EntityPup pup,float scale) {
        net.minecraft.item.ItemStack item=pup.getCarriedBall().isEmpty()?pup.getHeldItemMainhand():pup.getCarriedBall(); if(item.isEmpty())return;
        boolean middle=item.getItem()==com.lord.more_pups_legacy.MorePupsLegacy.BALL||item.getItem()==net.minecraft.init.Items.MAP||item.getItem()==net.minecraft.init.Items.FILLED_MAP;
        String bone=middle||!bones.containsKey("mouth2")?"mouth":"mouth2";
        for(Bone root:roots) if(root.renderItemAt(bone,scale,pup,item))break;
    }
    private void apply(String name, float seconds, float weight) {
        BedrockAnimations.Animation anim = animations.get(name);
        if (anim == null || weight <= 0.0F) return;
        float t = anim.wrap(seconds);
        for (Map.Entry<String, BedrockAnimations.BoneTracks> e : anim.bones.entrySet()) {
            Bone bone = bones.get(e.getKey());
            if (bone == null) continue;
            BedrockAnimations.BoneTracks tr = e.getValue();
            if (tr.rotation != null) {
                tr.rotation.sample(t, tmp);
                bone.animRotX += tmp[0] * DEG * weight;
                bone.animRotY += tmp[1] * DEG * weight;
                bone.animRotZ += tmp[2] * DEG * weight;
            }
            if (tr.position != null) {
                tr.position.sample(t, tmp);
                bone.animPosX += tmp[0] * weight;
                bone.animPosY += -tmp[1] * weight; 
                bone.animPosZ += tmp[2] * weight;
            }
            if (tr.scale != null) {
                tr.scale.sample(t,tmp);
                bone.animScaleX *= 1F+(tmp[0]-1F)*weight;
                bone.animScaleY *= 1F+(tmp[1]-1F)*weight;
                bone.animScaleZ *= 1F+(tmp[2]-1F)*weight;
            }
        }
    }


    private static final class Quad {
        final float[] x = new float[4], y = new float[4], z = new float[4], u = new float[4], v = new float[4];
        float nx, ny = 1.0F, nz;
    }

    private static final class Bone {
        final String name;
        final float pivX, pivY, pivZ;           
        final float restX, restY, restZ;        
        float offX, offY, offZ;                 
        final List<Quad> quads = new ArrayList<Quad>();
        final List<Bone> children = new ArrayList<Bone>();
        float animRotX, animRotY, animRotZ, animPosX, animPosY, animPosZ;
        float animScaleX=1F,animScaleY=1F,animScaleZ=1F;

        Bone(String name, float[] pivot, float[] rotDeg) {
            this.name = name;
            this.pivX = pivot[0];
            this.pivY = 24.0F - pivot[1];
            this.pivZ = pivot[2];
            this.restX = rotDeg[0] * DEG;
            this.restY = rotDeg[1] * DEG;
            this.restZ = rotDeg[2] * DEG;
            this.bedrockPivX = pivot[0];
            this.bedrockPivY = pivot[1];
            this.bedrockPivZ = pivot[2];
        }

        final float bedrockPivX, bedrockPivY, bedrockPivZ;

        void clearPose() {
            animRotX = animRotY = animRotZ = 0.0F;
            animPosX = animPosY = animPosZ = 0.0F;
            animScaleX=animScaleY=animScaleZ=1F;
        }

        void addCube(JsonObject c, float texW, float texH) {
            float[] origin = floats(c.get("origin"));
            float[] size = floats(c.get("size"));
            float sx = size[0], sy = size[1], sz = size[2];
            if (sx == 0.0F && sy == 0.0F && sz == 0.0F) return; 
            float inflate = c.has("inflate") ? c.get("inflate").getAsFloat() : 0.0F;

            float x1 = origin[0] - bedrockPivX - inflate;
            float x2 = origin[0] - bedrockPivX + sx + inflate;
            float y1 = bedrockPivY - origin[1] - sy - inflate;
            float y2 = bedrockPivY - origin[1] + inflate;
            float z1 = origin[2] - bedrockPivZ - inflate;
            float z2 = origin[2] - bedrockPivZ + sz + inflate;
            float[][] V = {
                {x1, y1, z1}, {x2, y1, z1}, {x2, y2, z1}, {x1, y2, z1},
                {x1, y1, z2}, {x2, y1, z2}, {x2, y2, z2}, {x1, y2, z2}};

            Map<String, float[]> uv = new HashMap<String, float[]>();
            JsonElement uvEl = c.get("uv");
            if (uvEl.isJsonArray()) {
                float[] t = floats(uvEl);
                float u = t[0], v = t[1];
                float tx = (float) Math.floor(sx);
                float ty = (float) Math.floor(sy);
                float tz = (float) Math.floor(sz);
                uv.put("west", new float[]{u + tz + tx, v + tz, tz, ty});
                uv.put("east", new float[]{u, v + tz, tz, ty});
                uv.put("up", new float[]{u + tz, v, tx, tz});
                uv.put("down", new float[]{u + tz + tx, v + tz, tx, -tz});
                uv.put("north", new float[]{u + tz, v + tz, tx, ty});
                uv.put("south", new float[]{u + tz + tx + tz, v + tz, tx, ty});
            } else {
                for (Map.Entry<String, JsonElement> f : uvEl.getAsJsonObject().entrySet()) {
                    JsonObject fo = f.getValue().getAsJsonObject();
                    float[] p = floats(fo.get("uv"));
                    float[] s = floats(fo.get("uv_size"));
                    uv.put(f.getKey(), new float[]{p[0], p[1], s[0], s[1]});
                }
            }

            boolean rotated = false;
            float[] cr = null;
            float pcx = 0, pcy = 0, pcz = 0;
            if (c.has("rotation")) {
                cr = floats(c.get("rotation"));
                rotated = cr[0] != 0.0F || cr[1] != 0.0F || cr[2] != 0.0F;
                float[] cp = c.has("pivot") ? floats(c.get("pivot")) : new float[]{origin[0], origin[1], origin[2]};
                pcx = cp[0] - bedrockPivX;
                pcy = -(cp[1] - bedrockPivY);
                pcz = cp[2] - bedrockPivZ;
            }

            String[] names = {"west", "east", "up", "down", "north", "south"};
            int[][] idx = {{5, 1, 2, 6}, {0, 4, 7, 3}, {5, 4, 0, 1}, {2, 3, 7, 6}, {1, 0, 3, 2}, {4, 5, 6, 7}};
            for (int f = 0; f < 6; f++) {
                float[] r = uv.get(names[f]);
                if (r == null) continue;
                if (sx == 0.0F && f > 1) continue;
                if (sy == 0.0F && f != 2 && f != 3) continue;
                if (sz == 0.0F && f < 4) continue;
                Quad q = new Quad();
                float u1 = r[0], v1 = r[1], u2 = r[0] + r[2], v2 = r[1] + r[3];
                float[] us = {u2, u1, u1, u2};
                float[] vs = {v1, v1, v2, v2};
                for (int k = 0; k < 4; k++) {
                    float[] p = {V[idx[f][k]][0], V[idx[f][k]][1], V[idx[f][k]][2]};
                    if (rotated) {
                        p[0] -= pcx; p[1] -= pcy; p[2] -= pcz;
                        rotate(p, cr[0] * DEG, cr[1] * DEG, cr[2] * DEG);
                        p[0] += pcx; p[1] += pcy; p[2] += pcz;
                    }
                    q.x[k] = p[0]; q.y[k] = p[1]; q.z[k] = p[2];
                    q.u[k] = us[k] / texW;
                    q.v[k] = vs[k] / texH;
                }
                float ax = q.x[2] - q.x[1], ay = q.y[2] - q.y[1], az = q.z[2] - q.z[1];
                float bx = q.x[0] - q.x[1], by = q.y[0] - q.y[1], bz = q.z[0] - q.z[1];
                float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
                float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                if (len > 1.0E-6F) { q.nx = nx / len; q.ny = ny / len; q.nz = nz / len; }
                quads.add(q);
            }
        }

        static void rotate(float[] p, float rx, float ry, float rz) {
            float c = (float) Math.cos(rx), s = (float) Math.sin(rx);
            float y = p[1] * c - p[2] * s, z = p[1] * s + p[2] * c;
            p[1] = y; p[2] = z;
            c = (float) Math.cos(ry); s = (float) Math.sin(ry);
            float x = p[0] * c + p[2] * s;
            z = -p[0] * s + p[2] * c;
            p[0] = x; p[2] = z;
            c = (float) Math.cos(rz); s = (float) Math.sin(rz);
            x = p[0] * c - p[1] * s;
            y = p[0] * s + p[1] * c;
            p[0] = x; p[1] = y;
        }

        boolean renderItemAt(String target,float scale,EntityPup pup,net.minecraft.item.ItemStack item) {
            GlStateManager.pushMatrix();
            GlStateManager.translate((offX+animPosX)*scale,(offY+animPosY)*scale,(offZ+animPosZ)*scale);
            GlStateManager.rotate((restZ+animRotZ)/DEG,0,0,1);
            GlStateManager.rotate((restY+animRotY)/DEG,0,1,0);
            GlStateManager.rotate((restX+animRotX)/DEG,1,0,0);
            GlStateManager.scale(animScaleX,animScaleY,animScaleZ);
            boolean found=name.equals(target);
            if(found){net.minecraft.client.Minecraft.getMinecraft().getItemRenderer().renderItem(pup,item,net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType.GROUND);}
            else for(Bone child:children)if(child.renderItemAt(target,scale,pup,item)){found=true;break;}
            GlStateManager.popMatrix();return found;
        }
        void render(float scale) {
            GlStateManager.pushMatrix();
            GlStateManager.translate((offX + animPosX) * scale, (offY + animPosY) * scale, (offZ + animPosZ) * scale);
            float rz = restZ + animRotZ, ry = restY + animRotY, rx = restX + animRotX;
            if (rz != 0.0F) GlStateManager.rotate(rz * (180.0F / (float) Math.PI), 0.0F, 0.0F, 1.0F);
            if (ry != 0.0F) GlStateManager.rotate(ry * (180.0F / (float) Math.PI), 0.0F, 1.0F, 0.0F);
            if (rx != 0.0F) GlStateManager.rotate(rx * (180.0F / (float) Math.PI), 1.0F, 0.0F, 0.0F);
            GlStateManager.scale(animScaleX,animScaleY,animScaleZ);
            if (!quads.isEmpty()) {
                Tessellator tessellator = Tessellator.getInstance();
                BufferBuilder buffer = tessellator.getBuffer();
                buffer.begin(7, DefaultVertexFormats.OLDMODEL_POSITION_TEX_NORMAL);
                for (Quad q : quads) {
                    for (int k = 0; k < 4; k++) {
                        buffer.pos(q.x[k] * scale, q.y[k] * scale, q.z[k] * scale)
                              .tex(q.u[k], q.v[k])
                              .normal(q.nx, q.ny, q.nz)
                              .endVertex();
                    }
                }
                tessellator.draw();
            }
            for (Bone child : children) child.render(scale);
            GlStateManager.popMatrix();
        }
    }
}
