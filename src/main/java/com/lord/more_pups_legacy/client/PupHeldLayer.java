package com.lord.more_pups_legacy.client;
import com.lord.more_pups_legacy.entity.EntityPup;
import com.lord.more_pups_legacy.client.model.BedrockModel;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
public class PupHeldLayer<T extends EntityPup> implements LayerRenderer<T>{
    private final PupRenderer<T> renderer;public PupHeldLayer(PupRenderer<T> renderer){this.renderer=renderer;}
    @Override public void doRenderLayer(T dog,float swing,float amount,float partial,float age,float yaw,float pitch,float scale){if(!dog.isInvisible()&&renderer.getMainModel() instanceof BedrockModel){BedrockModel model=(BedrockModel)renderer.getMainModel();model.setRotationAngles(swing,amount,age,yaw,pitch,scale,dog);model.renderMouthItem(dog,scale);}}
    @Override public boolean shouldCombineTextures(){return false;}
}
