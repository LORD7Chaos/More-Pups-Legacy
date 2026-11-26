package com.lord.more_pups_legacy.entity;
import com.lord.more_pups_legacy.MorePupsLegacy;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.*;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import java.util.UUID;

public class EntityBall extends EntityThrowable {
    private static final DataParameter<ItemStack> BALL=EntityDataManager.createKey(EntityBall.class,DataSerializers.ITEM_STACK);
    public EntityBall(World world){super(world);}
    public EntityBall(World world,EntityLivingBase thrower,ItemStack stack){super(world,thrower);ItemStack one=stack.copy();one.setCount(1);dataManager.set(BALL,one);getEntityData().setUniqueId("MorePupsThrower",thrower.getUniqueID());}
    @Override protected void entityInit(){dataManager.register(BALL,ItemStack.EMPTY);}
    public ItemStack getBall(){ItemStack s=dataManager.get(BALL);return s.isEmpty()?new ItemStack(MorePupsLegacy.BALL):s;}
    public boolean thrownBy(UUID owner){return owner!=null&&getEntityData().hasUniqueId("MorePupsThrower")&&owner.equals(getEntityData().getUniqueId("MorePupsThrower"));}
    @Override protected void onImpact(RayTraceResult hit){if(!world.isRemote){dropBall();setDead();}}
    @Override public void onUpdate(){super.onUpdate();if(!world.isRemote&&!isDead&&ticksExisted>200){dropBall();setDead();}}
    private void dropBall(){EntityItem ball=new EntityItem(world,posX,posY,posZ,getBall().copy());ball.motionX=ball.motionY=ball.motionZ=0;ball.setPickupDelay(10);if(getEntityData().hasUniqueId("MorePupsThrower"))ball.getEntityData().setUniqueId("MorePupsThrower",getEntityData().getUniqueId("MorePupsThrower"));world.spawnEntity(ball);}
    @Override public void writeEntityToNBT(NBTTagCompound tag){super.writeEntityToNBT(tag);tag.setTag("Ball",getBall().writeToNBT(new NBTTagCompound()));}
    @Override public void readEntityFromNBT(NBTTagCompound tag){super.readEntityFromNBT(tag);dataManager.set(BALL,new ItemStack(tag.getCompoundTag("Ball")));}
}
