package com.lord.more_pups_legacy.client;

import com.lord.more_pups_legacy.entity.EntityPup;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;

public class PupCollarLayer<T extends EntityPup> implements LayerRenderer<T> {
    private final PupRenderer<T> renderer;

    public PupCollarLayer(PupRenderer<T> renderer) { this.renderer = renderer; }

    @Override
    public void doRenderLayer(T entity, float limbSwing, float limbSwingAmount, float partialTicks,
                              float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        if (!entity.isTamed() || entity.isInvisible()) return;
        renderer.bindTexture(PupRenderer.texture(entity, "_collar"));
        float[] rgb = entity.getCollarColor().getColorComponentValues();
        GlStateManager.color(rgb[0], rgb[1], rgb[2], 1.0F);
        renderer.getMainModel().render(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    @Override
    public boolean shouldCombineTextures() { return true; }
}
