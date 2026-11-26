package com.lord.more_pups_legacy.gameplay;

import com.lord.more_pups_legacy.MorePupsLegacy;
import com.lord.more_pups_legacy.entity.*;
import net.minecraft.entity.*;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.entity.ai.attributes.*;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.*;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.WorldServer;
import java.util.UUID;

public final class DogData {
    public static final String[] SKILLS = {"Vitality", "Agility", "Resilience", "Fighter", "Miner", "Explorer"};
    public static final String[] DISTANCE_KEYS = {"Follow", "Guard", "Relax"};
    public static int maxDistance(int index) { return index == 0 ? 12 : 32; }
    public static int skillParent(int index) { return index == 0 ? -1 : Math.min(index - 1, 2); }
    public static boolean skillVisible(int mask, int index) {
        int parent = skillParent(index);
        return parent < 0 || (mask & (1 << index)) != 0 || (mask & (1 << parent)) != 0;
    }
    public static boolean canBuySkill(int mask, int points, int index) {
        return index >= 0 && index < SKILLS.length && points > 0
            && (mask & (1 << index)) == 0 && skillVisible(mask, index);
    }
    public static void setDistance(EntityWolf dog, int index, int value) {
        set(dog, DISTANCE_KEYS[index], MathHelper.clamp(value, 2, maxDistance(index)));
    }
    public static String nameKey(EntityWolf dog) {
        if (dog.hasCustomName()) return "";
        String name = EntityList.getEntityString(dog);
        return "entity." + (name == null ? "generic" : name) + ".name";
    }
    public static net.minecraft.util.text.ITextComponent displayName(EntityWolf dog) {
        String key = nameKey(dog);
        return key.isEmpty() ? new net.minecraft.util.text.TextComponentString(dog.getCustomNameTag())
            : new net.minecraft.util.text.TextComponentTranslation(key);
    }
    public static NBTTagCompound data(EntityWolf dog) {
        NBTTagCompound root = dog.getEntityData();
        if(!root.hasKey("MorePups",10))root.setTag("MorePups",new NBTTagCompound());
        NBTTagCompound d=root.getCompoundTag("MorePups");
        if(!d.hasKey("Food",99))d.setInteger("Food",100);
        if(!d.hasKey("Play",99))d.setInteger("Play",100);
        if(!d.hasKey("Sleep",99))d.setInteger("Sleep",100);
        if(!d.hasKey("Level",99)||d.getInteger("Level")<1)d.setInteger("Level",1);
        if(!d.hasKey("Follow",99))d.setInteger("Follow",3);
        if(!d.hasKey("Guard",99))d.setInteger("Guard",8);
        if(!d.hasKey("Relax",99))d.setInteger("Relax",16);
        return d;
    }
    public static boolean owns(EntityWolf dog, EntityPlayer player) { return dog.isTamed() && player.getUniqueID().equals(dog.getOwnerId()); }
    public static int get(EntityWolf dog,String key) { return data(dog).getInteger(key); }
    public static void set(EntityWolf dog,String key,int value) { data(dog).setInteger(key,value); }
    public static void adjust(EntityWolf dog,String key,int delta) { set(dog,key,MathHelper.clamp(get(dog,key)+delta,0,100)); }
    public static int happiness(EntityWolf dog) { return (get(dog,"Food")*50+get(dog,"Play")*30+get(dog,"Sleep")*20)/100; }
    public static int mask(EntityWolf dog) { return get(dog,"Skills"); }
    public static boolean skill(EntityWolf dog,int i) { return (mask(dog)&(1<<i))!=0; }
    public static int branch(EntityWolf dog) { for(int i=3;i<6;i++) if(skill(dog,i)) return i; return -1; }
    public static boolean accepts(EntityWolf dog,ItemStack stack) { int b=branch(dog); return b==3 && stack.getItem() instanceof ItemSword || b==4 && stack.getItem() instanceof ItemPickaxe || b==5 && (stack.getItem()==net.minecraft.init.Items.MAP || stack.getItem()==net.minecraft.init.Items.FILLED_MAP); }
    public static void xp(EntityWolf dog,int base) {
        if(dog.world.isRemote || base<=0 || !dog.isTamed()) return;
        long xp=(long)get(dog,"XP")+Math.max(1L,Math.round(base*(0.5D+happiness(dog)/100D)));
        int level=Math.max(1,get(dog,"Level")), points=get(dog,"Points");
        while(xp>=level*100L && level<100000) { xp-=level*100L; level++; points++; }
        if(level!=get(dog,"Level")) { particles(dog,EnumParticleTypes.VILLAGER_HAPPY,20); dog.playSound(SoundEvents.ENTITY_PLAYER_LEVELUP,0.5F,1.4F); }
        set(dog,"Level",level); set(dog,"XP",(int)Math.min(xp,level*100L-1)); set(dog,"Points",points);
        if(level>=10) award(dog,"top_dog","reached_level_ten");
    }
    public static boolean buy(EntityWolf dog,int i) {
        if(!canBuySkill(mask(dog),get(dog,"Points"),i)) return false;
        int m=mask(dog); boolean switching=i>=3 && (m&56)!=0;
        if(switching) { if(dog instanceof EntityPup)dropHeld(dog); m &= 7; }
        set(dog,"Skills",m|(1<<i)); set(dog,"Points",switching?0:get(dog,"Points")-1); apply(dog);
        if(i>=3) award(dog,"find_your_calling","chose_class"); return true;
    }
    public static void apply(EntityWolf dog) {
        float ratio=dog.getHealth()/Math.max(1F,dog.getMaxHealth());
        modifier(dog,SharedMonsterAttributes.MAX_HEALTH,0,0.10,1);
        modifier(dog,SharedMonsterAttributes.MOVEMENT_SPEED,1,0.05,1);
        modifier(dog,SharedMonsterAttributes.ARMOR,2,0.05,1);
        modifier(dog,SharedMonsterAttributes.ATTACK_DAMAGE,3,0.05,1);
        dog.setHealth(Math.min(dog.getMaxHealth(),dog.getMaxHealth()*ratio));
    }
    private static void modifier(EntityWolf dog,IAttribute attr,int i,double amount,int op) {
        IAttributeInstance a=dog.getEntityAttribute(attr); if(a==null)return;
        UUID id=UUID.nameUUIDFromBytes(("more_pups_legacy:skill_"+i).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        AttributeModifier old=a.getModifier(id); if(old!=null)a.removeModifier(old);
        if(skill(dog,i))a.applyModifier(new AttributeModifier(id,"More Pups "+SKILLS[i],amount,op).setSaved(true));
    }
    public static DogMode mode(EntityWolf dog) { return DogMode.values()[MathHelper.clamp(get(dog,"Mode"),0,DogMode.values().length-1)]; }
    public static BlockPos pos(EntityWolf dog,String key) { NBTTagCompound d=data(dog); return d.hasKey(key,4)?BlockPos.fromLong(d.getLong(key)):null; }
    public static BlockPos bed(EntityWolf dog) { return data(dog).hasKey("BedDimension")&&get(dog,"BedDimension")!=dog.dimension?null:pos(dog,"Bed"); }
    public static void position(EntityWolf dog,String key,BlockPos pos) { if(pos==null){data(dog).removeTag(key);if(key.equals("Bed"))data(dog).removeTag("BedDimension");}else{data(dog).setLong(key,pos.toLong());if(key.equals("Bed"))set(dog,"BedDimension",dog.dimension);} }
    public static void mode(EntityWolf dog,DogMode mode) {
        if(mode==DogMode.RETURN_TO_BED){
            BlockPos p=bed(dog);
            if(p==null)mode=DogMode.FOLLOW;
            else if(dog.getDistanceSqToCenter(p)>1024D&&dog.world instanceof WorldServer){
                WorldServer world=(WorldServer)dog.world;
                if(!world.isBlockLoaded(p)&&world.isChunkGeneratedAt(p.getX()>>4,p.getZ()>>4))world.getChunkProvider().provideChunk(p.getX()>>4,p.getZ()>>4);
                if(world.isBlockLoaded(p)){
                    net.minecraft.tileentity.TileEntity tile=world.getTileEntity(p);
                    if(tile instanceof com.lord.more_pups_legacy.block.DogBedTile&&((com.lord.more_pups_legacy.block.DogBedTile)tile).claimedBy(dog.getUniqueID())){
                        dog.attemptTeleport(p.getX()+.5,p.getY()+1,p.getZ()+.5);
                    }
                }
            }
        }
        set(dog,"Mode",mode.ordinal()); position(dog,"Home",mode==DogMode.RETURN_TO_BED?bed(dog):dog.getPosition());
        data(dog).setBoolean("Sleeping",false);
        refreshHome(dog);
        dog.getAISit().setSitting(false); dog.setSitting(false); dog.getNavigator().clearPath(); dog.setAttackTarget(null);
        if(dog instanceof EntityPup){((EntityPup)dog).syncMode();((EntityPup)dog).setPupSleeping(false);}
    }
    public static void refreshHome(EntityWolf dog){
        DogMode mode=mode(dog);BlockPos home=pos(dog,"Home");
        if(mode==DogMode.FOLLOW||home==null)dog.detachHome();
        else dog.setHomePosAndDistance(home,get(dog,mode==DogMode.GUARD?"Guard":"Relax"));
    }
    public static void forgetBed(EntityWolf dog) {
        BlockPos p=pos(dog,"Bed");
        if(p!=null && dog.world instanceof WorldServer){
            int dimension=data(dog).hasKey("BedDimension")?get(dog,"BedDimension"):dog.dimension;
            WorldServer bedWorld=dimension==dog.dimension?(WorldServer)dog.world:net.minecraftforge.common.DimensionManager.getWorld(dimension);
            if(bedWorld!=null){
                if(bedWorld.isBlockLoaded(p)){
                    net.minecraft.tileentity.TileEntity tile=bedWorld.getTileEntity(p);
                    if(tile instanceof com.lord.more_pups_legacy.block.DogBedTile)((com.lord.more_pups_legacy.block.DogBedTile)tile).release(dog.getUniqueID());
                }else DogTracking.get(bedWorld).deferRelease(p,dog.getUniqueID());
            }else{
                WorldServer overworld=net.minecraftforge.common.DimensionManager.getWorld(0);
                if(overworld!=null)DogTracking.get(overworld).deferForeignRelease(dimension,p,dog.getUniqueID());
            }
        }
        position(dog,"Bed",null); if(mode(dog)==DogMode.RETURN_TO_BED)mode(dog,DogMode.FOLLOW);
        if(data(dog).getBoolean("Sleeping")){data(dog).setBoolean("Sleeping",false);dog.getAISit().setSitting(false);dog.setSitting(false);if(dog instanceof EntityPup)((EntityPup)dog).setPupSleeping(false);}
        if(dog.world instanceof WorldServer&&dog.isEntityAlive()&&dog.isTamed())DogTracking.get((WorldServer)dog.world).update(dog);
    }
    public static void pet(EntityWolf dog) {
        long now=dog.world.getTotalWorldTime(); NBTTagCompound d=data(dog);
        if(d.hasKey("Pet") && now-d.getLong("Pet")<100)return;
        d.setLong("Pet",now); if(dog instanceof EntityPup)dog.world.setEntityState(dog,(byte)80); adjust(dog,"Play",3); particles(dog,EnumParticleTypes.HEART,3); dog.playSound(dog instanceof EntityPup?((EntityPup)dog).getBreedBark():SoundEvents.ENTITY_WOLF_AMBIENT,0.6F,1.2F);
    }
    public static void particles(EntityWolf dog,EnumParticleTypes type,int count) { if(dog.world instanceof WorldServer)((WorldServer)dog.world).spawnParticle(type,dog.posX,dog.posY+dog.height,dog.posZ,count,.3,.3,.3,0); }
    public static void dropHeld(EntityWolf dog) { ItemStack held=dog.getHeldItemMainhand(); if(!held.isEmpty()) { dog.entityDropItem(held.copy(),0); dog.setItemStackToSlot(EntityEquipmentSlot.MAINHAND,ItemStack.EMPTY); } }
    public static void award(EntityWolf dog,String id,String criterion) { if(dog.getOwner() instanceof EntityPlayerMP)award((EntityPlayerMP)dog.getOwner(),id,criterion); }
    public static void award(EntityPlayerMP player,String id,String criterion) { net.minecraft.advancements.Advancement a=player.getServerWorld().getAdvancementManager().getAdvancement(new ResourceLocation("more_pups_legacy",id)); if(a!=null)player.getAdvancements().grantCriterion(a,criterion); }
}
