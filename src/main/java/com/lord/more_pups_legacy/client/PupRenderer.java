package com.lord.more_pups_legacy.client;

import com.lord.more_pups_legacy.Tags;
import com.lord.more_pups_legacy.client.model.BedrockModel;
import com.lord.more_pups_legacy.client.model.PupModels;
import com.lord.more_pups_legacy.entity.EntityPup;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;

public class PupRenderer<T extends EntityPup> extends RenderLiving<T> {
    public PupRenderer(RenderManager manager) {
        super(manager, new BedrockModel(), 0.35F);
        addLayer(new PupCollarLayer<T>(this));
        addLayer(new PupEyesLayer<T>(this));
        addLayer(new PupHeldLayer<T>(this));
    }

    @Override
    public void doRender(T entity, double x, double y, double z, float yaw, float partialTicks) {
        this.mainModel = PupModels.get(entity.getBreed(), entity.isChild());
        this.shadowSize = entity.isChild() ? 0.2F : 0.35F;
        super.doRender(entity, x, y, z, yaw, partialTicks);
    }

    @Override protected void preRenderCallback(T entity,float partialTicks){
        super.preRenderCallback(entity,partialTicks);
        float progress=entity.getPetProgress(partialTicks);float squash=(float)Math.sin(progress*Math.PI)*.15F;
        if(squash>0)net.minecraft.client.renderer.GlStateManager.scale(1+squash,1-squash,1+squash);
    }

    @Override
    protected ResourceLocation getEntityTexture(T entity) {
        return texture(entity, "");
    }

    static ResourceLocation texture(EntityPup entity, String suffix) {
        return new ResourceLocation(Tags.MOD_ID, "textures/entity/" + entity.getBreed()
            + (entity.isChild() ? "_baby" : "") + suffix + ".png");
    }
}
