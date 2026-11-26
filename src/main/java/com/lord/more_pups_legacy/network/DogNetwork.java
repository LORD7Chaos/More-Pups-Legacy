package com.lord.more_pups_legacy.network;
import com.lord.more_pups_legacy.gameplay.DogData;
import com.lord.more_pups_legacy.entity.DogMode;
import com.lord.more_pups_legacy.MorePupsLegacy;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.*;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.*;
import net.minecraftforge.fml.relauncher.Side;

public final class DogNetwork {
    private static java.util.function.BiConsumer<Boolean,NBTTagCompound> clientView=(whistle,data)->{};
    public static void setClientView(java.util.function.BiConsumer<Boolean,NBTTagCompound> handler){clientView=handler;}
    public static final SimpleNetworkWrapper CHANNEL=NetworkRegistry.INSTANCE.newSimpleChannel("more_pups_legacy");
    public static void init(){CHANNEL.registerMessage(ActionHandler.class,Action.class,0,Side.SERVER);CHANNEL.registerMessage(ViewHandler.class,View.class,1,Side.CLIENT);}
    public static NBTTagCompound snapshot(EntityWolf dog){NBTTagCompound d=DogData.data(dog).copy();d.setInteger("Id",dog.getEntityId());d.setUniqueId("UUID",dog.getUniqueID());d.setString("Name",dog.getName());d.setString("NameKey",DogData.nameKey(dog));d.setFloat("HP",dog.getHealth());d.setFloat("MaxHP",dog.getMaxHealth());d.setInteger("Happiness",DogData.happiness(dog));d.setBoolean("Held",dog instanceof com.lord.more_pups_legacy.entity.EntityPup&&!dog.getHeldItemMainhand().isEmpty());d.setString("Breed",dog instanceof com.lord.more_pups_legacy.entity.EntityPup?((com.lord.more_pups_legacy.entity.EntityPup)dog).getBreed():"wolf");d.setBoolean("Baby",dog.isChild());d.setInteger("Collar",dog.getCollarColor().getMetadata());return d;}
    public static void openDog(EntityPlayerMP player,EntityWolf dog){if(DogData.owns(dog,player)&&dog.getDistanceSq(player)<=64)CHANNEL.sendTo(new View(false,snapshot(dog)),player);}
    public static void openWhistle(EntityPlayerMP player){sendWhistle(player,false);}
    private static void sendWhistle(EntityPlayerMP player,boolean updateOnly){
        com.lord.more_pups_legacy.gameplay.DogTracking tracking=com.lord.more_pups_legacy.gameplay.DogTracking.get(player.getServerWorld());
        for(EntityWolf dog:player.world.getEntitiesWithinAABB(EntityWolf.class,player.getEntityBoundingBox().grow(128),d->DogData.owns(d,player)))tracking.update(dog);
        NBTTagCompound root=new NBTTagCompound();root.setTag("Dogs",tracking.list(player));root.setBoolean("UpdateOnly",updateOnly);CHANNEL.sendTo(new View(true,root),player);
    }
    public static void recall(EntityPlayerMP player,EntityWolf dog){
        if(!DogData.owns(dog,player)||!dog.isEntityAlive()||dog.world!=player.world)return;
        DogData.mode(dog,DogMode.FOLLOW);
        boolean arrived=dog.getDistanceSq(player)<=1024;
        if(dog.getDistanceSq(player)>1024){
            net.minecraft.util.math.BlockPos origin=player.getPosition();
            for(int attempt=0;attempt<36;attempt++){
                double angle=attempt*2.399963;double radius=attempt<18?30:4+(attempt%5);
                net.minecraft.util.math.BlockPos p=origin.add((int)(Math.cos(angle)*radius),0,(int)(Math.sin(angle)*radius));
                if(!player.world.isBlockLoaded(p))continue;
                if(attempt<18&&player.world.canSeeSky(origin))p=player.world.getTopSolidOrLiquidBlock(p);
                for(int dy=-2;dy<=2;dy++){net.minecraft.util.math.BlockPos q=p.add(0,dy,0);
                    if(!player.world.getBlockState(q.down()).isTopSolid()||!player.world.isAirBlock(q)||!player.world.isAirBlock(q.up()))continue;
                    if(dog.attemptTeleport(q.getX()+.5,q.getY(),q.getZ()+.5)){arrived=true;attempt=36;break;}
                }
            }
        }
        com.lord.more_pups_legacy.gameplay.DogTracking.get(player.getServerWorld()).update(dog);
        if(arrived){DogData.award(dog,"here_boy","summoned_dog");player.sendStatusMessage(new net.minecraft.util.text.TextComponentTranslation("message.more_pups_legacy.whistle.called",DogData.displayName(dog)),true);}
        else player.sendStatusMessage(new net.minecraft.util.text.TextComponentTranslation("message.more_pups_legacy.whistle.no_spot",DogData.displayName(dog)),true);
    }
    public static class Action implements IMessage {
        int id,action,value;long most,least;
        public Action(){} public Action(NBTTagCompound dog,int action,int value){id=dog.getInteger("Id");java.util.UUID uuid=dog.getUniqueId("UUID");most=uuid.getMostSignificantBits();least=uuid.getLeastSignificantBits();this.action=action;this.value=value;}
        public void toBytes(ByteBuf b){b.writeInt(id);b.writeLong(most);b.writeLong(least);b.writeInt(action);b.writeInt(value);}public void fromBytes(ByteBuf b){id=b.readInt();most=b.readLong();least=b.readLong();action=b.readInt();value=b.readInt();}
    }
    public static class ActionHandler implements IMessageHandler<Action,IMessage>{public IMessage onMessage(Action m,MessageContext ctx){EntityPlayerMP p=ctx.getServerHandler().player;p.getServerWorld().addScheduledTask(()->{
        java.util.UUID uuid=new java.util.UUID(m.most,m.least);
        if(m.action==8){
            if(p.getCooldownTracker().hasCooldown(MorePupsLegacy.DOG_WHISTLE)||(p.getHeldItemMainhand().getItem()!=MorePupsLegacy.DOG_WHISTLE&&p.getHeldItemOffhand().getItem()!=MorePupsLegacy.DOG_WHISTLE))return;
            p.getCooldownTracker().setCooldown(MorePupsLegacy.DOG_WHISTLE,20);
            EntityWolf found=com.lord.more_pups_legacy.gameplay.DogTracking.get(p.getServerWorld()).find(p,uuid);
            if(found!=null)recall(p,found);else p.sendStatusMessage(new net.minecraft.util.text.TextComponentTranslation("message.more_pups_legacy.whistle.not_found"),true);
            sendWhistle(p,true);return;
        }
        Entity ent=p.world.getEntityByID(m.id);if(!(ent instanceof EntityWolf)||!ent.getUniqueID().equals(uuid))return;EntityWolf dog=(EntityWolf)ent;
        if(!dog.isEntityAlive()||!DogData.owns(dog,p))return;
        if(dog.getDistanceSq(p)>64)return;
        if(m.action!=9){long now=p.world.getTotalWorldTime();NBTTagCompound state=dog.getEntityData();if(state.hasKey("MorePupsLastAction",4)&&now-state.getLong("MorePupsLastAction")<2&&now>=state.getLong("MorePupsLastAction"))return;state.setLong("MorePupsLastAction",now);}
        switch(m.action){case 0:if(m.value>=0&&m.value<DogMode.values().length)DogData.mode(dog,DogMode.values()[m.value]);break;case 1:case 2:case 3:DogData.setDistance(dog,m.action-1,m.value);if(m.action!=1)DogData.refreshHome(dog);break;case 4:DogData.buy(dog,m.value);break;case 5:DogData.forgetBed(dog);break;case 6:if(dog instanceof com.lord.more_pups_legacy.entity.EntityPup)DogData.dropHeld(dog);break;case 7:if(dog.getDistanceSq(p)<25)DogData.pet(dog);break;case 9:break;case 10:DogData.setDistance(dog,0,(m.value>>2)&15);DogData.setDistance(dog,1,(m.value>>6)&63);DogData.setDistance(dog,2,(m.value>>12)&63);DogMode newMode=DogMode.values()[m.value&3];if(newMode!=DogData.mode(dog))DogData.mode(dog,newMode);else DogData.refreshHome(dog);break;default:return;}
        NBTTagCompound fresh=snapshot(dog);fresh.setBoolean("UpdateOnly",true);CHANNEL.sendTo(new View(false,fresh),p);
    });return null;}}
    public static class View implements IMessage {boolean whistle;NBTTagCompound data;public View(){}View(boolean whistle,NBTTagCompound data){this.whistle=whistle;this.data=data;}public void toBytes(ByteBuf b){b.writeBoolean(whistle);ByteBufUtils.writeTag(b,data);}public void fromBytes(ByteBuf b){whistle=b.readBoolean();data=ByteBufUtils.readTag(b);}}
    public static class ViewHandler implements IMessageHandler<View,IMessage>{public IMessage onMessage(View m,MessageContext ctx){clientView.accept(m.whistle,m.data);return null;}}
}
