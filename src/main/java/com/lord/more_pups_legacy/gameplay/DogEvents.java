package com.lord.more_pups_legacy.gameplay;
import com.lord.more_pups_legacy.MorePupsLegacy;
import com.lord.more_pups_legacy.entity.*;
import com.lord.more_pups_legacy.network.DogNetwork;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.*;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.*;
import net.minecraft.init.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.ItemCraftedEvent;

@Mod.EventBusSubscriber(modid="more_pups_legacy")
public final class DogEvents {
    @SubscribeEvent public static void join(EntityJoinWorldEvent e){
        if(e.getWorld().isRemote||!(e.getEntity() instanceof EntityWolf))return;
        EntityWolf dog=(EntityWolf)e.getEntity();
        for(EntityAITasks.EntityAITaskEntry task:new java.util.ArrayList<>(dog.tasks.taskEntries))if(task.action instanceof EntityAIFollowOwner||task.action instanceof DogGoal||task.action instanceof DogAttackGoal||task.action instanceof MinerGoal)dog.tasks.removeTask(task.action);
        dog.tasks.addTask(3,new DogAttackGoal(dog)); dog.tasks.addTask(6,new DogGoal(dog)); if(dog instanceof EntityPup)dog.tasks.addTask(8,new MinerGoal((EntityPup)dog)); if(dog.isTamed()){if(DogData.pos(dog,"Bed")!=null&&DogData.bed(dog)==null)DogData.forgetBed(dog);if(DogData.mode(dog)!=DogMode.FOLLOW&&DogData.pos(dog,"Home")==null)DogData.position(dog,"Home",dog.getPosition());DogData.apply(dog);DogData.refreshHome(dog);DogTracking.get((WorldServer)dog.world).update(dog);for(WorldServer other:net.minecraftforge.common.DimensionManager.getWorlds())if(other!=dog.world)DogTracking.get(other).remove(dog.getUniqueID());}
        if(dog instanceof EntityPup)((EntityPup)dog).syncMode();
    }
    @SubscribeEvent public static void unload(net.minecraftforge.event.world.ChunkEvent.Unload e){
        if(!(e.getWorld() instanceof WorldServer))return;
        DogTracking tracking=DogTracking.get((WorldServer)e.getWorld());
        for(net.minecraft.util.ClassInheritanceMultiMap<net.minecraft.entity.Entity> section:e.getChunk().getEntityLists())
            for(EntityWolf dog:section.getByClass(EntityWolf.class))if(dog.isEntityAlive()&&dog.isTamed())tracking.update(dog);
    }
    @SubscribeEvent public static void interact(PlayerInteractEvent.EntityInteract e){
        if(!(e.getTarget() instanceof EntityWolf))return;
        EntityWolf dog=(EntityWolf)e.getTarget();EntityPlayer player=e.getEntityPlayer();
        if(!DogData.owns(dog,player))return;
        ItemStack held=e.getItemStack();boolean feed=held.getItem()==MorePupsLegacy.DOG_TREAT||dog.isBreedingItem(held);
        boolean equip=!held.isEmpty()&&dog instanceof EntityPup&&DogData.accepts(dog,held)&&dog.getHeldItemMainhand().isEmpty();
        if(!held.isEmpty()&&!feed&&!equip)return;
        if(held.isEmpty()&&(!player.isSneaking()||e.getHand()!=EnumHand.MAIN_HAND))return;
        if(feed&&held.getItem()!=MorePupsLegacy.DOG_TREAT)return;
        e.setCanceled(true);e.setCancellationResult(EnumActionResult.SUCCESS);
        if(dog.world.isRemote||!(player instanceof EntityPlayerMP))return;
        if(equip){ItemStack single=held.copy();single.setCount(1);dog.setItemStackToSlot(EntityEquipmentSlot.MAINHAND,single);dog.setDropChance(EntityEquipmentSlot.MAINHAND,2F);if(!player.capabilities.isCreativeMode)held.shrink(1);return;}
        if(feed){DogData.adjust(dog,"Food",40);if(!player.capabilities.isCreativeMode)held.shrink(1);DogData.particles(dog,EnumParticleTypes.HEART,3);return;}
        if(e.getHand()!=EnumHand.MAIN_HAND)return;
        if(player.isSneaking())DogNetwork.openDog((EntityPlayerMP)player,dog);
    }
    @SubscribeEvent public static void tick(LivingEvent.LivingUpdateEvent e){
        if(!(e.getEntityLiving() instanceof EntityWolf))return;EntityWolf dog=(EntityWolf)e.getEntityLiving();
        if(dog.world.isRemote||!dog.isTamed())return;
        DogTracking.get((WorldServer)dog.world).refresh(dog);
        if(dog.ticksExisted%600==0&&dog.getOwner()!=null&&dog.getDistanceSq(dog.getOwner())<=128D*128D){DogData.adjust(dog,"Food",-1);DogData.adjust(dog,"Play",-1);if(dog.ticksExisted%2400==0)DogData.adjust(dog,"Sleep",-1);if(dog.getOwner()!=null&&dog.getDistanceSq(dog.getOwner())<256)DogData.xp(dog,1);}
        if(dog.ticksExisted%20!=0)return;
        DogMode mode=DogData.mode(dog);BlockPos bed=DogData.bed(dog),home=DogData.pos(dog,"Home");
        if(bed!=null&&dog.world.isBlockLoaded(bed)&&(!(dog.world.getTileEntity(bed) instanceof com.lord.more_pups_legacy.block.DogBedTile)||!((com.lord.more_pups_legacy.block.DogBedTile)dog.world.getTileEntity(bed)).claimedBy(dog.getUniqueID()))){DogData.forgetBed(dog);bed=null;mode=DogData.mode(dog);}
        if(mode==DogMode.RETURN_TO_BED&&bed!=null&&dog.getDistanceSqToCenter(bed)<=Math.pow(DogData.get(dog,"Relax"),2)){
            DogData.mode(dog,DogMode.RELAX);DogData.position(dog,"Home",bed);dog.setHomePosAndDistance(bed,DogData.get(dog,"Relax"));mode=DogMode.RELAX;
        }
        boolean wasSleeping=DogData.data(dog).getBoolean("Sleeping");
        boolean sleep=bed!=null&&mode==DogMode.RELAX&&!dog.world.isDaytime()&&dog.getAttackTarget()==null&&(!dog.isSitting()||wasSleeping)&&dog.getDistanceSq(bed.getX()+.5,bed.getY()+.375,bed.getZ()+.5)<1.5;
        if(sleep){dog.getNavigator().clearPath();if(!wasSleeping||dog.getDistanceSq(bed.getX()+.5,bed.getY()+.375,bed.getZ()+.5)>.01)dog.setPositionAndUpdate(bed.getX()+.5,bed.getY()+.375,bed.getZ()+.5);dog.getAISit().setSitting(true);dog.setSitting(true);DogData.adjust(dog,"Sleep",100);}
        else if(wasSleeping){dog.setSitting(false);dog.getAISit().setSitting(false);}
        DogData.data(dog).setBoolean("Sleeping",sleep);
        if(dog instanceof EntityPup)((EntityPup)dog).setPupSleeping(sleep);
        if(mode==DogMode.GUARD&&!dog.isSitting()){int r=DogData.get(dog,"Guard");if(dog.getAttackTarget()!=null&&home!=null&&dog.getAttackTarget().getDistanceSqToCenter(home)>r*r)dog.setAttackTarget(null);
            if(dog.getAttackTarget()==null){double best=Double.MAX_VALUE;EntityLivingBase nearest=null;for(EntityLivingBase mob:dog.world.getEntitiesWithinAABB(EntityLivingBase.class,dog.getEntityBoundingBox().grow(r,4,r),m->m instanceof IMob&&!(m instanceof net.minecraft.entity.monster.EntityCreeper)&&m.isEntityAlive()&&dog.canEntityBeSeen(m))){double d=dog.getDistanceSq(mob);if(d<best&&(home==null||mob.getDistanceSqToCenter(home)<=r*r)){best=d;nearest=mob;}}if(nearest!=null)dog.setAttackTarget(nearest);}}
    }
    @SubscribeEvent(priority=net.minecraftforge.fml.common.eventhandler.EventPriority.LOWEST)
    public static void damage(LivingDamageEvent e){
        if(e.getAmount()<=0 || e.getEntityLiving().world.isRemote)return;
        if(e.getSource().getTrueSource() instanceof EntityWolf){
            EntityWolf dog=(EntityWolf)e.getSource().getTrueSource();
            if(dog.isTamed()){
                DogData.xp(dog,e.getEntityLiving() instanceof IMob?2:1);
                if(dog instanceof EntityPup && !dog.getHeldItemMainhand().isEmpty() && dog.getHeldItemMainhand().isItemStackDamageable())
                    dog.getHeldItemMainhand().damageItem(1,dog);
            }
        }
    }
    @SubscribeEvent(priority=net.minecraftforge.fml.common.eventhandler.EventPriority.LOWEST) public static void death(LivingDeathEvent e){if(e.getSource().getTrueSource() instanceof EntityWolf)DogData.xp((EntityWolf)e.getSource().getTrueSource(),e.getEntityLiving() instanceof IMob?5:2);if(e.getEntityLiving() instanceof EntityWolf&&!e.getEntityLiving().world.isRemote){EntityWolf dog=(EntityWolf)e.getEntityLiving();if(dog instanceof EntityPup){EntityPup pup=(EntityPup)dog;if(!pup.getCarriedBall().isEmpty()){dog.entityDropItem(pup.getCarriedBall().copy(),0);pup.setCarriedBall(ItemStack.EMPTY);}}DogData.forgetBed(dog);DogTracking.get((WorldServer)dog.world).remove(dog.getUniqueID());}}
    @SubscribeEvent(priority=net.minecraftforge.fml.common.eventhandler.EventPriority.LOWEST) public static void tame(AnimalTameEvent e){if(e.getAnimal() instanceof EntityPup&&e.getTamer() instanceof EntityPlayerMP){EntityPup dog=(EntityPup)e.getAnimal();EntityPlayerMP p=(EntityPlayerMP)e.getTamer();DogData.award(p,"mans_best_friend","tamed_dog");DogData.award(p,"gotta_tame_em_all","tamed_"+dog.getBreed());}}
    @SubscribeEvent public static void crafted(ItemCraftedEvent e){if(!(e.player instanceof EntityPlayerMP))return;String id=e.crafting.getItem()==MorePupsLegacy.BALL?"very_fetching":e.crafting.getItem()==MorePupsLegacy.DOG_BED_ITEM?"the_lazy_brown_dog":e.crafting.getItem()==MorePupsLegacy.DOG_WHISTLE?"demand_some_attention":null;if(id!=null)DogData.award((EntityPlayerMP)e.player,id,e.crafting.getItem()==MorePupsLegacy.BALL?"crafted_ball":e.crafting.getItem()==MorePupsLegacy.DOG_BED_ITEM?"crafted_bed":"crafted_whistle");}
}
