package com.lord.more_pups_legacy.client;

import com.lord.more_pups_legacy.gameplay.DogData;
import com.lord.more_pups_legacy.network.DogNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod.EventBusSubscriber(modid="more_pups_legacy",value=Side.CLIENT)
public final class DogClientEvents {
    @SubscribeEvent(priority=EventPriority.HIGHEST) public static void mouse(MouseEvent event){
        Minecraft mc=Minecraft.getMinecraft();
        if(mc.player==null||mc.world==null||mc.currentScreen!=null||!mc.inGameHasFocus||!event.isButtonstate()||event.getButton()<0||event.getButton()-100!=mc.gameSettings.keyBindUseItem.getKeyCode()||!GuiScreen.isCtrlKeyDown())return;
        RayTraceResult hit=mc.objectMouseOver;
        if(hit==null||!(hit.entityHit instanceof EntityWolf))return;
        EntityWolf wolf=(EntityWolf)hit.entityHit;
        if(!DogData.owns(wolf,mc.player)||wolf.getDistanceSq(mc.player)>=25D)return;
        NBTTagCompound tag=new NBTTagCompound();tag.setInteger("Id",wolf.getEntityId());tag.setUniqueId("UUID",wolf.getUniqueID());
        KeyBinding.setKeyBindState(mc.gameSettings.keyBindUseItem.getKeyCode(),false);
        event.setCanceled(true);
        DogNetwork.CHANNEL.sendToServer(new DogNetwork.Action(tag,7,0));
    }
}
