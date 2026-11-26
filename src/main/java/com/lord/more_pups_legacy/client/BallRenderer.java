package com.lord.more_pups_legacy.client;
import com.lord.more_pups_legacy.MorePupsLegacy;
import com.lord.more_pups_legacy.entity.EntityBall;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.item.ItemStack;
public class BallRenderer extends RenderSnowball<EntityBall>{
    public BallRenderer(RenderManager manager){super(manager,MorePupsLegacy.BALL,Minecraft.getMinecraft().getRenderItem());}
    @Override public ItemStack getStackToRender(EntityBall ball){return ball.getBall();}
}
