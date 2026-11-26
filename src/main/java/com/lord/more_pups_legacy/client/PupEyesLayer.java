package com.lord.more_pups_legacy.client;

import com.lord.more_pups_legacy.entity.EntityPup;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;

public class PupEyesLayer<T extends EntityPup> implements LayerRenderer<T> {
    private final PupRenderer<T> renderer;

    public PupEyesLayer(PupRenderer<T> renderer) { this.renderer = renderer; }

    @Override
    public void doRenderLayer(T entity, float limbSwing, float limbSwingAmount, float partialTicks,
                              float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        if (!entity.isPupSleeping() || entity.isInvisible()) return;
        renderer.bindTexture(PupRenderer.texture(entity, "_eyes_closed"));
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        renderer.getMainModel().render(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        GlStateManager.disableBlend();
    }

    @Override
    public boolean shouldCombineTextures() { return true; }
}
