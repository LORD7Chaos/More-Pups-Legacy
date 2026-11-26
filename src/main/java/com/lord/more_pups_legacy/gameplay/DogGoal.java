package com.lord.more_pups_legacy.gameplay;
import com.lord.more_pups_legacy.MorePupsLegacy;
import com.lord.more_pups_legacy.entity.*;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.MathHelper;

public final class DogGoal extends EntityAIBase {
    private final EntityWolf dog;
    private net.minecraft.entity.Entity target;
    private BlockPos destination, sleepCandidate;
    private int exploreWait,digTicks;
    private int ticks;
    private boolean following;
    private int idleTimer;
    private long nextExploreCheck, nextFetchScan;
    public DogGoal(EntityWolf dog){this.dog=dog;setMutexBits(3);}
    private boolean eligible(){return dog.isTamed()&&!dog.isSitting()&&!dog.isInLove()&&dog.getAttackTarget()==null;}
    private boolean followNeeded(boolean continuing){
        if(!eligible())return false;
        if(DogData.mode(dog)!=DogMode.FOLLOW)return true;
        if (dog.getOwner() == null ||
                (dog.getOwner() instanceof EntityPlayer &&
                        ((EntityPlayer) dog.getOwner()).isSpectator())) {
            return false;
        }
        if(dog instanceof EntityPup){
            EntityPup pup=(EntityPup)dog;
            if(!pup.getCarriedBall().isEmpty()||destination!=null)return true;
            if(target!=null&&!target.isDead&&target.world==dog.world&&dog.getDistanceSq(target)<=4096)return true;
            long now=dog.world.getTotalWorldTime();
            if(now>=DogData.data(dog).getLong("FetchUntil")&&now>=nextFetchScan){
                nextFetchScan=now+10;
                for(EntityBall ball:dog.world.getEntitiesWithinAABB(EntityBall.class,dog.getEntityBoundingBox().grow(64),b->!b.isDead&&b.thrownBy(dog.getOwnerId()))){target=ball;return true;}
                for(EntityItem item:dog.world.getEntitiesWithinAABB(EntityItem.class,dog.getEntityBoundingBox().grow(64),e->!e.isDead&&e.getItem().getItem()==MorePupsLegacy.BALL&&!e.getEntityData().getBoolean("MorePupsReturned")&&(!e.getEntityData().hasUniqueId("MorePupsThrower")||dog.getOwnerId().equals(e.getEntityData().getUniqueId("MorePupsThrower"))))){target=item;return true;}
            }
            if(DogData.skill(dog,5)&&DogData.accepts(dog,dog.getHeldItemMainhand())&&dog.world.getTotalWorldTime()>=nextExploreCheck)return true;
        }
        double r=DogData.get(dog,"Follow");if(continuing&&following)r=Math.max(1,r-1);
        return dog.getDistanceSq(dog.getOwner())>r*r;
    }
    @Override public boolean shouldExecute(){return followNeeded(false);}
    @Override public boolean shouldContinueExecuting(){return followNeeded(true);}
    @Override public void startExecuting(){ticks=9;}
    @Override public void resetTask(){target=null;destination=null;sleepCandidate=null;digTicks=0;exploreWait=0;following=false;dog.getNavigator().clearPath();}
    private void move(BlockPos p,double speed){if(p!=null&&dog.world.isBlockLoaded(p))dog.getNavigator().tryMoveToXYZ(p.getX()+.5,p.getY(),p.getZ()+.5,speed);}
    @Override public void updateTask(){
        if(++ticks%10!=0)return;
        DogMode mode=DogData.mode(dog); BlockPos home=DogData.pos(dog,"Home"),bed=DogData.bed(dog);
        if(dog instanceof EntityPup&&dog.getOwner() instanceof EntityPlayer&&fetch())return;
        if(mode==DogMode.FOLLOW && dog.getOwner()!=null){
            if(dog instanceof EntityPup&&explore())return;
            double d=dog.getDistanceSq(dog.getOwner()),r=DogData.get(dog,"Follow");
            if(dog.getOwner() instanceof EntityPlayer&&((EntityPlayer)dog.getOwner()).isSpectator()){following=false;dog.getNavigator().clearPath();return;}
            double stop=Math.max(1,r-1);
            if(d>r*r)following=true;else if(d<=stop*stop)following=false;
            dog.getLookHelper().setLookPositionWithEntity(dog.getOwner(),10,30);
            if(following)dog.getNavigator().tryMoveToEntityLiving(dog.getOwner(),d>400?1.6:d>100?1.3:1);
            else dog.getNavigator().clearPath();
        } else if(mode==DogMode.GUARD){
            if(home!=null&&dog.getDistanceSqToCenter(home)>4)move(home,1);
        } else if(mode==DogMode.RETURN_TO_BED){
            if(bed!=null)move(bed.up(),1);
        } else if(mode==DogMode.RELAX){
            if(!dog.world.isDaytime() && seekBed(bed))return;
            sleepCandidate=null;
            if(home==null)home=dog.getPosition();
            if((idleTimer-=10)<=0 && dog.getNavigator().noPath()){idleTimer=10+dog.getRNG().nextInt(60);int r=DogData.get(dog,"Relax"); BlockPos p=home.add(dog.getRNG().nextInt(r*2+1)-r,0,dog.getRNG().nextInt(r*2+1)-r);move(p,dog.getRNG().nextBoolean()?.8:1);}
        }
    }
    private boolean seekBed(BlockPos bed){
        if(bed!=null && usableBed(bed)){sleepCandidate=bed;}
        else if(sleepCandidate==null||!usableBed(sleepCandidate)){
            sleepCandidate=null;
            if(ticks%100!=0)return false;
            double best=Double.MAX_VALUE;
            for(net.minecraft.tileentity.TileEntity tile:dog.world.loadedTileEntityList){
                if(!(tile instanceof com.lord.more_pups_legacy.block.DogBedTile))continue;
                BlockPos p=tile.getPos();BlockPos origin=dog.getPosition();
                if(Math.abs(p.getX()-origin.getX())>16||Math.abs(p.getZ()-origin.getZ())>16||Math.abs(p.getY()-origin.getY())>4)continue;
                double d=dog.getDistanceSqToCenter(p);
                if(d<best&&usableBed(p)){best=d;sleepCandidate=p;}
            }
        }
        if(sleepCandidate==null)return false;
        if(dog.getDistanceSqToCenter(sleepCandidate)<1.5D){
            com.lord.more_pups_legacy.block.DogBedTile tile=(com.lord.more_pups_legacy.block.DogBedTile)dog.world.getTileEntity(sleepCandidate);
            if(tile==null||!tile.available(dog.getUniqueID())){sleepCandidate=null;return false;}
            if(!tile.claimedBy(dog.getUniqueID())){
                DogData.forgetBed(dog);tile.claim(dog.getUniqueID());DogData.position(dog,"Bed",sleepCandidate);
                DogData.award(dog,"sweet_dreams","claimed_bed");
            }else if(!sleepCandidate.equals(DogData.bed(dog))){DogData.forgetBed(dog);DogData.position(dog,"Bed",sleepCandidate);}
            dog.getNavigator().clearPath();return true;
        }
        if(dog.getNavigator().noPath()&&!dog.getNavigator().tryMoveToXYZ(sleepCandidate.getX()+.5,sleepCandidate.getY()+1,sleepCandidate.getZ()+.5,1)){
            sleepCandidate=null;return false;
        }
        return true;
    }
    private boolean usableBed(BlockPos p){
        if(!dog.world.isBlockLoaded(p))return false;
        net.minecraft.tileentity.TileEntity tile=dog.world.getTileEntity(p);
        return tile instanceof com.lord.more_pups_legacy.block.DogBedTile&&((com.lord.more_pups_legacy.block.DogBedTile)tile).available(dog.getUniqueID());
    }
    private boolean explore(){
        if(!DogData.skill(dog,5)||!DogData.accepts(dog,dog.getHeldItemMainhand())||dog.getDistanceSq(dog.getOwner())>400){destination=null;digTicks=0;return false;}
        if(destination==null){long now=dog.world.getTotalWorldTime();if(now<nextExploreCheck)return false;nextExploreCheck=now+100;if(dog.getRNG().nextFloat()>=.5F)return false;BlockPos origin=dog.getPosition(),last=DogData.pos(dog,"Treasure");if(last!=null&&last.distanceSq(origin)<=2500)return false;
            for(int attempt=0;attempt<8;attempt++){double distance=8+dog.getRNG().nextInt(10),spread=(dog.getRNG().nextDouble()-.5)*8;net.minecraft.util.math.Vec3d forward=dog.getLookVec();BlockPos pos=origin.add((int)(forward.x*distance+spread),0,(int)(forward.z*distance+spread));if(!dog.world.isBlockLoaded(pos))continue;BlockPos p=dog.world.getTopSolidOrLiquidBlock(pos);if(Math.abs(p.getY()-origin.getY())>4||!dog.world.isAirBlock(p))continue;net.minecraft.block.Block ground=dog.world.getBlockState(p.down()).getBlock();if(ground!=net.minecraft.init.Blocks.DIRT&&ground!=net.minecraft.init.Blocks.GRASS&&ground!=net.minecraft.init.Blocks.SAND&&ground!=net.minecraft.init.Blocks.GRAVEL)continue;destination=p;exploreWait=0;digTicks=0;dog.playSound(((EntityPup)dog).getBreedBark(),1,1.6F);break;}
            if(destination==null)return false;
        }
        if(!dog.world.isBlockLoaded(destination)){destination=null;return false;}
        if(dog.getDistanceSqToCenter(destination)>4){if(dog.getNavigator().noPath()&&!dog.getNavigator().tryMoveToXYZ(destination.getX()+.5,destination.getY(),destination.getZ()+.5,1.2)){destination=null;return false;}return true;}
        dog.getNavigator().clearPath();dog.getLookHelper().setLookPosition(destination.getX()+.5,destination.getY()-.5,destination.getZ()+.5,30,30);
        if(digTicks==0&&dog.getOwner().getDistanceSqToCenter(destination)>12){if(++exploreWait>=10){destination=null;return false;}dog.getLookHelper().setLookPositionWithEntity(dog.getOwner(),30,30);return true;}
        dog.playSound(net.minecraft.init.SoundEvents.BLOCK_GRAVEL_HIT,.8F,1.2F);digTicks+=10;
        if(dog.world instanceof net.minecraft.world.WorldServer)((net.minecraft.world.WorldServer)dog.world).spawnParticle(net.minecraft.util.EnumParticleTypes.BLOCK_CRACK,dog.posX,dog.posY+.15,dog.posZ,12,.25,.15,.25,.05,net.minecraft.block.Block.getStateId(dog.world.getBlockState(destination.down())));
        if(digTicks>=40){DogData.position(dog,"Treasure",destination);if(dog.world instanceof net.minecraft.world.WorldServer){net.minecraft.world.WorldServer world=(net.minecraft.world.WorldServer)dog.world;net.minecraft.world.storage.loot.LootContext ctx=new net.minecraft.world.storage.loot.LootContext.Builder(world).withLootedEntity(dog).build();for(ItemStack treasure:world.getLootTableManager().getLootTableFromLocation(MorePupsLegacy.DOG_TREASURE).generateLootForPools(dog.getRNG(),ctx))dog.entityDropItem(treasure,0);}DogData.award(dog,"treasure_hunter","found_treasure");destination=null;digTicks=0;}return true;
    }
    private boolean fetch(){
        if(!(dog.getOwner() instanceof EntityPlayer)||!(dog instanceof EntityPup))return false;
        EntityPup pup=(EntityPup)dog;EntityPlayer owner=(EntityPlayer)dog.getOwner();
        if(!pup.getCarriedBall().isEmpty()){
            if(dog.getDistanceSq(owner)<6.25){ItemStack result=pup.getCarriedBall().copy();EntityItem returned=new EntityItem(dog.world,owner.posX,owner.posY,owner.posZ,result);returned.setNoPickupDelay();returned.getEntityData().setBoolean("MorePupsReturned",true);if(!dog.world.spawnEntity(returned))return true;pup.setCarriedBall(ItemStack.EMPTY);DogData.data(dog).setLong("FetchUntil",dog.world.getTotalWorldTime()+100);}
            else dog.getNavigator().tryMoveToEntityLiving(owner,1.2);return true;
        }
        if(dog.world.getTotalWorldTime()<DogData.data(dog).getLong("FetchUntil"))return false;
        if(target==null||target.isDead||target.world!=dog.world||dog.getDistanceSq(target)>4096){double best=Double.MAX_VALUE;target=null;
            for(EntityBall ball:dog.world.getEntitiesWithinAABB(EntityBall.class,dog.getEntityBoundingBox().grow(64),e->!e.isDead&&e.thrownBy(dog.getOwnerId()))){double d=dog.getDistanceSq(ball);if(d<best){best=d;target=ball;}}
            if(target==null)for(EntityItem item:dog.world.getEntitiesWithinAABB(EntityItem.class,dog.getEntityBoundingBox().grow(64),e->!e.isDead&&e.getItem().getItem()==MorePupsLegacy.BALL&&!e.getEntityData().getBoolean("MorePupsReturned")&&(!e.getEntityData().hasUniqueId("MorePupsThrower")||dog.getOwnerId().equals(e.getEntityData().getUniqueId("MorePupsThrower"))))){double d=dog.getDistanceSq(item);if(d<best){best=d;target=item;}}
        }
        if(target==null)return false;
        if(dog.getDistanceSq(target)<2.25){ItemStack stack;if(target instanceof EntityBall){stack=((EntityBall)target).getBall().copy();target.setDead();}else{ItemStack dropped=((EntityItem)target).getItem();stack=dropped.copy();dropped.shrink(1);if(dropped.isEmpty())target.setDead();}stack.setCount(1);pup.setCarriedBall(stack);DogData.adjust(dog,"Play",15);DogData.award(dog,"good_boy","fetched_ball");target=null;}
        else{dog.getNavigator().tryMoveToXYZ(target.posX,target.posY,target.posZ,1.3);dog.getLookHelper().setLookPositionWithEntity(target,10,30);}return true;
    }
}
