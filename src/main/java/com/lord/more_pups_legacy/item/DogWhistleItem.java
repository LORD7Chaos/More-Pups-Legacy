package com.lord.more_pups_legacy.item;
import com.lord.more_pups_legacy.gameplay.DogData;
import com.lord.more_pups_legacy.network.DogNetwork;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.*;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.world.World;
public class DogWhistleItem extends Item {
    @Override public ActionResult<ItemStack> onItemRightClick(World world,EntityPlayer player,EnumHand hand){ItemStack stack=player.getHeldItem(hand);if(!world.isRemote&&player instanceof EntityPlayerMP){EntityPlayerMP p=(EntityPlayerMP)player;if(player.isSneaking()){for(EntityWolf dog:world.getEntitiesWithinAABB(EntityWolf.class,player.getEntityBoundingBox().grow(128),d->DogData.owns(d,player)))DogNetwork.recall(p,dog);player.getCooldownTracker().setCooldown(this,20);}else DogNetwork.openWhistle(p);}return new ActionResult<>(EnumActionResult.SUCCESS,stack);}
}
