package com.lord.more_pups_legacy.gameplay;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.util.EnumHand;

public final class DogAttackGoal extends EntityAIBase {
    private final EntityWolf dog;
    private int cooldown, pathTimer;
    public DogAttackGoal(EntityWolf dog){this.dog=dog;setMutexBits(3);}
    @Override public boolean shouldExecute(){EntityLivingBase target=dog.getAttackTarget();return dog.isTamed()&&!dog.isSitting()&&target!=null&&target.isEntityAlive();}
    @Override public boolean shouldContinueExecuting(){return shouldExecute();}
    @Override public void startExecuting(){pathTimer=0;}
    @Override public void resetTask(){dog.getNavigator().clearPath();}
    @Override public void updateTask(){
        EntityLivingBase target=dog.getAttackTarget();if(target==null)return;
        dog.getLookHelper().setLookPositionWithEntity(target,30F,30F);
        if(--pathTimer<=0){pathTimer=10;dog.getNavigator().tryMoveToEntityLiving(target,1.2D);}
        if(cooldown>0)cooldown--;
        double reach=dog.width+target.width+1.5D;
        if(cooldown==0&&dog.getDistanceSq(target)<=reach*reach&&dog.canEntityBeSeen(target)){
            cooldown=15;dog.swingArm(EnumHand.MAIN_HAND);dog.attackEntityAsMob(target);
        }
    }
}
