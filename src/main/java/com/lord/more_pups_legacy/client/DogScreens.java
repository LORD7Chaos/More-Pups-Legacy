package com.lord.more_pups_legacy.client;

import com.lord.more_pups_legacy.network.DogNetwork;
import com.lord.more_pups_legacy.gameplay.DogData;
import com.lord.more_pups_legacy.entity.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.nbt.*;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.*;
import java.io.IOException;
import java.util.Arrays;

@SideOnly(Side.CLIENT)
public final class DogScreens {
    public static void show(boolean whistle,NBTTagCompound data){
        if(data==null)return;Minecraft mc=Minecraft.getMinecraft();
        if(whistle){if(data.getBoolean("UpdateOnly")&&!(mc.currentScreen instanceof Whistle))return;Whistle old=mc.currentScreen instanceof Whistle?(Whistle)mc.currentScreen:null;int page=old==null?0:old.page;Whistle fresh=new Whistle(data,page);if(old!=null&&old.selected>=0&&old.selected<old.dogs.tagCount()){java.util.UUID id=old.dogs.getCompoundTagAt(old.selected).getUniqueId("UUID");for(int i=0;i<fresh.dogs.tagCount();i++)if(id.equals(fresh.dogs.getCompoundTagAt(i).getUniqueId("UUID"))){fresh.selected=i;fresh.shown=preview(fresh.dogs.getCompoundTagAt(i));break;}}mc.displayGuiScreen(fresh);}
        else if(mc.currentScreen instanceof Dog && ((Dog)mc.currentScreen).dog.getInteger("Id")==data.getInteger("Id")&&((Dog)mc.currentScreen).dog.getUniqueId("UUID").equals(data.getUniqueId("UUID"))){Dog screen=(Dog)mc.currentScreen;screen.acceptSnapshot(data);}
        else if(!data.getBoolean("UpdateOnly"))mc.displayGuiScreen(new Dog(data));
    }
    private static String tr(String key,Object... args){return I18n.format("gui.more_pups_legacy."+key,args);}
    private static String dogName(NBTTagCompound dog){String key=dog.getString("NameKey");return key.isEmpty()?dog.getString("Name"):I18n.format(key);}
    private static ResourceLocation texture(String name){return new ResourceLocation("more_pups_legacy","textures/gui/"+name+".png");}
    private static EntityWolf preview(NBTTagCompound dog){Minecraft mc=Minecraft.getMinecraft();if(mc.world==null)return null;Entity ent=mc.world.getEntityByID(dog.getInteger("Id"));if(ent instanceof EntityWolf&&ent.getUniqueID().equals(dog.getUniqueId("UUID")))return (EntityWolf)ent;EntityWolf wolf;
        switch(dog.getString("Breed")){case "pug":wolf=new EntityPug(mc.world);break;case "labrador":wolf=new EntityLabrador(mc.world);break;case "dachshund":wolf=new EntityDachshund(mc.world);break;default:wolf=new EntityWolf(mc.world);}
        wolf.setTamed(true);wolf.setCollarColor(EnumDyeColor.byMetadata(dog.getInteger("Collar")));if(dog.getBoolean("Baby"))wolf.setGrowingAge(-24000);return wolf;
    }
    private static class Dog extends GuiScreen {
        NBTTagCompound dog;boolean skills;int x,y,selected;final int[] distances=new int[3];int refresh;boolean rebuildPending;
        final String[] modes={"follow","guard","relax","return_to_bed"};
        private static final String[] STAT_KEYS={"Food","Play","Sleep","Happiness","XP"};
        private static final int[] STAT_FILL={26,32,38,50,44};
        final int[] nodeX={43,43,43,15,43,71},nodeY={159,131,103,75,75,75},columns={1,3,2,0,4,5};
        private String skillKey(int i){return "skill."+DogData.SKILLS[i].toLowerCase(java.util.Locale.ROOT);}
        private String statKey(int i){return "stat."+STAT_KEYS[i].toLowerCase(java.util.Locale.ROOT);}
        private int statMax(int i){return i==4?Math.max(1,dog.getInteger("Level")*100):100;}
        Dog(NBTTagCompound dog){this.dog=dog;selected=dog.getInteger("Mode");for(int i=0;i<3;i++)distances[i]=dog.getInteger(DogData.DISTANCE_KEYS[i]);}
        void acceptSnapshot(NBTTagCompound data){
            boolean changed=dog.getBoolean("Held")!=data.getBoolean("Held")||dog.hasKey("Bed",4)!=data.hasKey("Bed",4)||dog.getInteger("BedDimension")!=data.getInteger("BedDimension");
            dog=data;
            if(changed)rebuildPending=true;
            if(rebuildPending&&!isDraggingSlider()){rebuildPending=false;initGui();}
        }
        private void send(int action,int value){DogNetwork.CHANNEL.sendToServer(new DogNetwork.Action(dog,action,value));}
        private GuiButton btn(int id,int dx,int dy,int w,String s){GuiButton b=new GuiButton(id,x+dx,y+dy,w,20,s);buttonList.add(b);return b;}
        @Override public void initGui(){buttonList.clear();x=(width-248)/2;y=(height-206)/2;
            for(int i=0;i<3;i++){int row=81+i*24;if(selected==i){buttonList.add(new DistanceSlider(10+i,x+10,y+row,98,i));}else btn(i,10,row,98,tr("mode."+modes[i]));}
            boolean bed=dog.hasKey("Bed",4)&&(!dog.hasKey("BedDimension")||mc.world!=null&&dog.getInteger("BedDimension")==mc.world.provider.getDimension());btn(3,10,153,bed?78:98,tr("mode."+modes[3])).enabled=bed&&selected!=3;
            if(bed)btn(20,92,153,16,"X");btn(23,10,179,46,I18n.format("gui.cancel"));btn(24,62,179,46,I18n.format("gui.done"));
            if(dog.getBoolean("Held"))btn(21,90,48,18,"v");
            btn(25,10,48,46,tr("pet"));
        }
        private class DistanceSlider extends GuiButton {
            final int index;boolean dragging;DistanceSlider(int id,int x,int y,int w,int index){super(id,x,y,w,20,"");this.index=index;label();}
            private void label(){displayString=tr(index==0?"distance":"radius",distances[index]);}
            private void adjust(int mouse){int max=DogData.maxDistance(index);distances[index]=2+Math.round(MathHelper.clamp((mouse-(x+4))/(float)(width-8),0F,1F)*(max-2));label();}
            @Override public boolean mousePressed(Minecraft mc,int mx,int my){if(super.mousePressed(mc,mx,my)){dragging=true;adjust(mx);return true;}return false;}
            @Override protected void mouseDragged(Minecraft mc,int mx,int my){if(visible&&dragging)adjust(mx);if(visible){int max=DogData.maxDistance(index);int knob=x+Math.round((width-8)*(distances[index]-2F)/(max-2));drawRect(knob,y+2,knob+8,y+height-2,0xffc5c5c5);}}
            @Override public void mouseReleased(int mx,int my){dragging=false;}
        }
        private void confirm(String title,String text,int action,int value){mc.displayGuiScreen(new GuiYesNo((result,id)->{mc.displayGuiScreen(this);if(result){send(action,value);if(action==5&&selected==3){selected=0;initGui();}}},title,text,0));}
        @Override protected void actionPerformed(GuiButton b)throws IOException{int id=b.id;if(id<4){selected=id;initGui();}else if(id==20)confirm(tr("forget_bed.title"),tr("forget_bed.description"),5,0);else if(id==21)send(6,0);else if(id==25)send(7,0);else if(id==23)mc.displayGuiScreen(null);else if(id==24){send(10,selected|(distances[0]<<2)|(distances[1]<<6)|(distances[2]<<12));mc.displayGuiScreen(null);}}
        private boolean over(int mx,int my,int bx,int by,int w,int h){return mx>=bx&&mx<bx+w&&my>=by&&my<by+h;}
        private boolean visibleSkill(int i){return DogData.skillVisible(dog.getInteger("Skills"),i);}
        private boolean canBuy(int i){return DogData.canBuySkill(dog.getInteger("Skills"),dog.getInteger("Points"),i);}
        @Override protected void mouseClicked(int mx,int my,int button)throws IOException{
            if(button==0){if(over(mx,my,x+226,y+10,22,23)){skills=false;return;}if(over(mx,my,x+226,y+33,22,23)){skills=true;return;}
                if(skills)for(int i=0;i<6;i++)if(canBuy(i)&&over(mx,my,x+118+nodeX[i],y+6+nodeY[i],22,22)){if(i>=3&&(dog.getInteger("Skills")&56)!=0)confirm(tr("switch_skill.title"),tr("switch_skill.description"),4,i);else send(4,i);return;}}
            super.mouseClicked(mx,my,button);
        }
        @Override public void updateScreen(){
            if(mc.player==null||mc.world==null){mc.displayGuiScreen(null);return;}
            Entity live=mc.world.getEntityByID(dog.getInteger("Id"));
            if(!(live instanceof EntityWolf)||!live.getUniqueID().equals(dog.getUniqueId("UUID"))||!live.isEntityAlive()||live.getDistanceSq(mc.player)>64){mc.displayGuiScreen(null);return;}
            if(rebuildPending&&!isDraggingSlider()){rebuildPending=false;initGui();}
            if(++refresh%60==0&&!isDraggingSlider())send(9,0);
        }
        private boolean isDraggingSlider(){for(GuiButton b:buttonList)if(b instanceof DistanceSlider&&((DistanceSlider)b).dragging)return true;return false;}
        @Override public boolean doesGuiPauseGame(){return false;}
        private void bind(String name){GlStateManager.color(1,1,1,1);mc.getTextureManager().bindTexture(texture(name));}
        @Override public void drawScreen(int mx,int my,float pt){drawDefaultBackground();bind(skills?"skill_tree":"dog_state_screen_stats");drawTexturedModalRect(x+118,y+6,0,20,111,193);
            bind("stats_tab");drawModalRectWithCustomSizedTexture(x+226,y+10,0,0,22,23,22,23);bind("skills_tab");drawModalRectWithCustomSizedTexture(x+226,y+33,0,0,22,23,22,23);
            bind("dog_state_screen");drawTexturedModalRect(x,y,0,14,118,206);
            EntityWolf live=preview(dog);if(live!=null)GuiInventory.drawEntityOnScreen(x+59,y+60,live instanceof EntityPup?45:35,x+59-mx,y+35-my,live);
            drawCenteredString(fontRenderer,fontRenderer.trimStringToWidth(dogName(dog),98),x+59,y+12,0xffffff);
            bind("dog_state_screen");drawTexturedModalRect(x+14,y+68,119,18,90,4);int hp=MathHelper.clamp((int)(90*dog.getFloat("HP")/Math.max(1F,dog.getFloat("MaxHP"))),0,90);if(hp>0)drawTexturedModalRect(x+14,y+68,119,14,hp,4);
            if(skills){int mask=dog.getInteger("Skills");drawString(fontRenderer,tr("points",dog.getInteger("Points")),x+121,y+14,0xffffff);for(int i=1;i<6;i++)if(visibleSkill(i)){int parent=DogData.skillParent(i);int ax=x+118+nodeX[parent]+11,ay=y+6+nodeY[parent],bx=x+118+nodeX[i]+11,by=y+6+nodeY[i]+22,mid=(ay+by)/2;drawRect(ax,mid,ax+1,ay+1,0xffffffff);drawRect(Math.min(ax,bx),mid,Math.max(ax,bx)+1,mid+1,0xffffffff);drawRect(bx,by,bx+1,mid+1,0xffffffff);}
                bind("skill_icons");for(int i=0;i<6;i++)if(visibleSkill(i)){int row=(mask&(1<<i))!=0?2:canBuy(i)?0:1;drawModalRectWithCustomSizedTexture(x+118+nodeX[i],y+6+nodeY[i],columns[i]*22,row*22,22,22,132,66);}}
            else{drawString(fontRenderer,tr("stats"),x+121,y+14,0xffffff);for(int i=0;i<5;i++){int val=dog.getInteger(STAT_KEYS[i]),max=statMax(i),by=y+46+i*32;drawString(fontRenderer,(i==4?tr("level",dog.getInteger("Level")):tr(statKey(i))),x+121,by-12,0xffffff);bind("dog_state_screen_stats");drawTexturedModalRect(x+121,by,120,20,102,5);int filled=MathHelper.clamp(val*102/max,0,102);if(filled>0)drawTexturedModalRect(x+121,by,120,STAT_FILL[i],filled,5);}}
            super.drawScreen(mx,my,pt);if(skills)for(int i=0;i<6;i++)if(visibleSkill(i)&&over(mx,my,x+118+nodeX[i],y+6+nodeY[i],22,22)){drawHoveringText(Arrays.asList(tr(skillKey(i)),tr(skillKey(i)+".description")),mx,my);break;}
            if(!skills){for(int i=0;i<5;i++)if(over(mx,my,x+121,y+46+i*32,102,5)){int value=dog.getInteger(STAT_KEYS[i]);String detail=value+"/"+statMax(i);if(i==3)detail+=" (x"+String.format(java.util.Locale.ROOT,"%.2f",.5+value/100D)+")";drawHoveringText(Arrays.asList(tr(statKey(i)),detail),mx,my);break;}}
            if(over(mx,my,x+14,y+68,90,4))drawHoveringText(Arrays.asList(tr("health",(int)dog.getFloat("HP"),(int)dog.getFloat("MaxHP"))),mx,my);
        }
    }
    private static class Whistle extends GuiScreen {
        final NBTTagList dogs;int page,x,y,selected=-1;boolean dragging;EntityWolf shown;
        Whistle(NBTTagCompound d,int page){dogs=d.getTagList("Dogs",10);this.page=page;}
        @Override public boolean doesGuiPauseGame(){return false;}
        private int maxScroll(){return Math.max(0,dogs.tagCount()-6);}
        @Override public void initGui(){x=(width-216)/2;y=(height-142)/2;refreshRows();}
        private void refreshRows(){buttonList.clear();page=MathHelper.clamp(page,0,maxScroll());
            for(int i=0;i<6&&i+page<dogs.tagCount();i++){int index=i+page;NBTTagCompound d=dogs.getCompoundTagAt(index);int w=index==selected?63:83;GuiButton row=new GuiButton(i,x+115,y+8+i*20,w,20,fontRenderer.trimStringToWidth(dogName(d),w-8));row.enabled=index!=selected;buttonList.add(row);}
            int row=selected-page;if(selected>=0&&row>=0&&row<6)buttonList.add(new GuiButton(12,x+180,y+8+row*20,18,20,"\u2714"));
        }
        @Override protected void actionPerformed(GuiButton b)throws IOException{if(b.id==12&&selected>=0){DogNetwork.CHANNEL.sendToServer(new DogNetwork.Action(dogs.getCompoundTagAt(selected),8,0));mc.displayGuiScreen(null);}else if(b.id<6){selected=b.id+page;shown=preview(dogs.getCompoundTagAt(selected));refreshRows();}}
        @Override public void handleMouseInput()throws IOException{super.handleMouseInput();int wheel=org.lwjgl.input.Mouse.getEventDWheel();if(wheel!=0&&maxScroll()>0){page=MathHelper.clamp(page-(wheel>0?1:-1),0,maxScroll());refreshRows();}}
        private void scrollTo(int my){page=MathHelper.clamp(Math.round((my-y-8-13.5F)/97F*maxScroll()),0,maxScroll());refreshRows();}
        @Override protected void mouseClicked(int mx,int my,int button)throws IOException{if(button==0&&maxScroll()>0&&mx>=x+199&&mx<x+205&&my>=y+8&&my<y+132){dragging=true;scrollTo(my);return;}super.mouseClicked(mx,my,button);}
        @Override protected void mouseClickMove(int mx,int my,int button,long elapsed){if(dragging){scrollTo(my);return;}super.mouseClickMove(mx,my,button,elapsed);}
        @Override protected void mouseReleased(int mx,int my,int button){dragging=false;super.mouseReleased(mx,my,button);}
        @Override public void drawScreen(int mx,int my,float pt){drawDefaultBackground();GlStateManager.color(1,1,1,1);mc.getTextureManager().bindTexture(texture("whistle_screen"));drawTexturedModalRect(x,y,0,14,216,142);drawCenteredString(fontRenderer,tr("whistle.title"),width/2,y-15,0xffffff);
            if(shown!=null){GuiInventory.drawEntityOnScreen(x+59,y+72,shown instanceof EntityPup?60:45,x+59-mx,y+39-my,shown);NBTTagCompound d=dogs.getCompoundTagAt(selected);drawString(fontRenderer,tr("stats"),x+11,y+81,0xffffff);drawString(fontRenderer,tr("level",Math.max(1,d.getInteger("Level"))),x+11,y+93,0xaaaaaa);drawString(fontRenderer,tr("happiness_percent",d.getInteger("Happiness")),x+11,y+105,0xaaaaaa);}else drawCenteredString(fontRenderer,dogs.tagCount()==0?tr("whistle.empty"):tr("whistle.select"),x+59,y+45,0xffffff);
            int offset=maxScroll()==0?0:97*page/maxScroll();mc.getTextureManager().bindTexture(new ResourceLocation("textures/gui/container/villager.png"));GlStateManager.color(1,1,1,1);drawTexturedModalRect(x+199,y+8+offset,maxScroll()==0?8:0,199,6,27);super.drawScreen(mx,my,pt);
        }
    }
}
