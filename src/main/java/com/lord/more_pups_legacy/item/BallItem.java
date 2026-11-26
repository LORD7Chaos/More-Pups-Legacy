package com.lord.more_pups_legacy.item;
import com.lord.more_pups_legacy.entity.EntityBall;
import net.minecraft.item.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.*;
import net.minecraft.world.World;
public class BallItem extends Item {
    public BallItem(){setMaxStackSize(16);setHasSubtypes(true);}
    @Override public String getTranslationKey(ItemStack stack){int color=EnumDyeColor.byMetadata(stack.getMetadata()).getMetadata();return super.getTranslationKey(stack)+(color==0?"":"."+color);}
    @Override public void getSubItems(net.minecraft.creativetab.CreativeTabs tab,NonNullList<ItemStack> items){if(isInCreativeTab(tab))for(int i=0;i<16;i++)items.add(new ItemStack(this,1,i));}
    @Override public ActionResult<ItemStack> onItemRightClick(World world,EntityPlayer player,EnumHand hand){ItemStack stack=player.getHeldItem(hand);if(!world.isRemote&&!stack.isEmpty()){EntityBall ball=new EntityBall(world,player,stack);ball.shoot(player,player.rotationPitch,player.rotationYaw,0,1.2F,1F);if(world.spawnEntity(ball)&&!player.capabilities.isCreativeMode)stack.shrink(1);}return new ActionResult<>(EnumActionResult.SUCCESS,stack);}
}
