package com.lord.more_pups_legacy.entity;
import com.lord.more_pups_legacy.gameplay.DogData;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.network.datasync.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public abstract class EntityPup extends EntityWolf {
    private static final DataParameter<Integer> DOG_MODE=EntityDataManager.createKey(EntityPup.class,DataSerializers.VARINT);
    private static final DataParameter<Boolean> SLEEPING=EntityDataManager.createKey(EntityPup.class,DataSerializers.BOOLEAN);
    private static final DataParameter<net.minecraft.item.ItemStack> CARRIED_BALL=EntityDataManager.createKey(EntityPup.class,DataSerializers.ITEM_STACK);
    private int petTicks;
    private final PupAnimState animState=new PupAnimState();
    protected EntityPup(World world){super(world);}
    public abstract String getBreed();
    @Override protected void entityInit(){super.entityInit();dataManager.register(DOG_MODE,0);dataManager.register(SLEEPING,false);dataManager.register(CARRIED_BALL,net.minecraft.item.ItemStack.EMPTY);}
    public net.minecraft.item.ItemStack getCarriedBall(){return dataManager.get(CARRIED_BALL);}
    public void setCarriedBall(net.minecraft.item.ItemStack stack){if(!world.isRemote)dataManager.set(CARRIED_BALL,stack);}
    public boolean isPupSleeping(){return dataManager.get(SLEEPING);}
    public void setPupSleeping(boolean value){if(!world.isRemote)dataManager.set(SLEEPING,value);}
    public PupAnimState getAnimState(){return animState;}
    public DogMode getDogMode(){return world.isRemote?DogMode.values()[dataManager.get(DOG_MODE)]:DogData.mode(this);}
    public void syncMode(){if(!world.isRemote)dataManager.set(DOG_MODE,DogData.mode(this).ordinal());}
    public BlockPos getBedPosition(){BlockPos p=DogData.bed(this);return p==null?null:p.up();}
    public BlockPos getGuardPosition(){return DogData.pos(this,"Home");}
    public void assignBed(BlockPos pos){if(!world.isRemote){DogData.position(this,"Bed",pos.down());setDogMode(DogMode.RETURN_TO_BED);}}
    public void setDogMode(DogMode mode){if(!world.isRemote)DogData.mode(this,mode);}
    public void recall(){setDogMode(DogMode.FOLLOW);}
    public int getDogLevel(){return DogData.get(this,"Level");}
    public int getDogXp(){return DogData.get(this,"XP");}
    public void gainExperience(int amount){DogData.xp(this,amount);}
    @Override public void onLivingUpdate(){super.onLivingUpdate();if(world.isRemote){animState.tick(this);if(petTicks>0)petTicks--;}}
    @Override public void handleStatusUpdate(byte id){if(id==80){petTicks=10;}else super.handleStatusUpdate(id);}
    public float getPetProgress(float partial){return petTicks>0?net.minecraft.util.math.MathHelper.clamp((10-petTicks+partial)/10F,0,1):0;}
    @Override public void writeEntityToNBT(NBTTagCompound tag){super.writeEntityToNBT(tag);if(!getCarriedBall().isEmpty())tag.setTag("MorePupsCarriedBall",getCarriedBall().writeToNBT(new NBTTagCompound()));}
    @Override public void readEntityFromNBT(NBTTagCompound tag){
        super.readEntityFromNBT(tag);
        if(tag.hasKey("MorePupsCarriedBall",10))setCarriedBall(new net.minecraft.item.ItemStack(tag.getCompoundTag("MorePupsCarriedBall")));
        if(!getEntityData().hasKey("MorePups",10)){
            if(tag.hasKey("MorePupsDogLevel")){int level=Math.max(1,tag.getInteger("MorePupsDogLevel"));DogData.set(this,"Level",level);DogData.set(this,"Points",level-1);DogData.set(this,"XP",Math.max(0,tag.getInteger("MorePupsDogXp")));}
            try{DogData.set(this,"Mode",DogMode.valueOf(tag.getString("MorePupsMode")).ordinal());}catch(IllegalArgumentException ignored){}
            if(tag.hasKey("MorePupsBed",4))DogData.position(this,"Bed",BlockPos.fromLong(tag.getLong("MorePupsBed")).down());
            if(tag.hasKey("MorePupsGuard",4))DogData.position(this,"Home",BlockPos.fromLong(tag.getLong("MorePupsGuard")));
        }
        syncMode();
    }
    @Override public EntityWolf createChild(EntityAgeable mate) {
        EntityPup child;
        if (mate instanceof EntityPup && rand.nextBoolean()) child = ((EntityPup)mate).newPup();
        else child = newPup();
        if (isTamed()) { child.setOwnerId(getOwnerId()); child.setTamed(true); }
        return child;
    }
    private EntityPup newPup() {
        switch (getBreed()) {
            case "pug": return new EntityPug(world);
            case "labrador": return new EntityLabrador(world);
            default: return new EntityDachshund(world);
        }
    }
    @Override public int getTalkInterval() { return 400; }
    public SoundEvent getBreedBark() { return getAmbientSound(); }
    @Override protected SoundEvent getAmbientSound() { return sound("bark", super.getAmbientSound()); }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return sound("hurt", super.getHurtSound(source)); }
    @Override protected SoundEvent getDeathSound() { return sound("death", super.getDeathSound()); }
    private SoundEvent sound(String kind, SoundEvent fallback) {
        SoundEvent event = SoundEvent.REGISTRY.getObject(new ResourceLocation("more_pups_legacy",getBreed()+"_"+kind));
        return event == null ? fallback : event;
    }
}
