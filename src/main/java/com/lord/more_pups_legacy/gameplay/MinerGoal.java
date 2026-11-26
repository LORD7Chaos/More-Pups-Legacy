package com.lord.more_pups_legacy.gameplay;

import com.lord.more_pups_legacy.entity.EntityPup;
import net.minecraft.block.Block;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;

public final class MinerGoal extends EntityAIBase {
    private final EntityPup dog;
    private int cooldown, staleCount;
    private BlockPos lastBarkedAt;
    public MinerGoal(EntityPup dog) { this.dog=dog; setMutexBits(0); }
    @Override public boolean shouldExecute() {
        return dog.isTamed() && DogData.skill(dog,4) && DogData.accepts(dog,dog.getHeldItemMainhand());
    }
    @Override public boolean shouldContinueExecuting() { return shouldExecute(); }
    @Override public void resetTask() { cooldown=0; staleCount=0; lastBarkedAt=null; }
    @Override public void updateTask() {
        if (--cooldown>0) return;
        cooldown=100+dog.getRNG().nextInt(200);
        BlockPos origin=dog.getPosition(), found=null;
        double best=Double.MAX_VALUE;
        for (BlockPos candidate:BlockPos.getAllInBox(origin.add(-5,-5,-5),origin.add(5,5,5))) {
            if (!dog.world.isBlockLoaded(candidate)) continue;
            double distance=origin.distanceSq(candidate);
            if (distance>=best || !detectable(dog.getHeldItemMainhand(),dog.world.getBlockState(candidate).getBlock())) continue;
            best=distance; found=candidate.toImmutable();
        }
        if (found==null) return;
        if (found.equals(lastBarkedAt) && ++staleCount<4) return;
        staleCount=0; lastBarkedAt=found;
        dog.getLookHelper().setLookPosition(found.getX()+.5,found.getY()+.5,found.getZ()+.5,30F,30F);
        dog.playSound(dog.getBreedBark(),1F,1.5F);
        DogData.particles(dog,EnumParticleTypes.VILLAGER_HAPPY,5);
        DogData.award(dog,"sniffed_it_out","detected_ore");
    }
    private static boolean detectable(ItemStack pick,Block block) {
        Item item=pick.getItem();
        if(item==Items.WOODEN_PICKAXE)return block==Blocks.COAL_ORE;
        if(item==Items.STONE_PICKAXE)return block==Blocks.IRON_ORE;
        if(item==Items.IRON_PICKAXE)return block==Blocks.DIAMOND_ORE;
        if(item==Items.GOLDEN_PICKAXE)return block==Blocks.LAPIS_ORE||block==Blocks.REDSTONE_ORE||block==Blocks.LIT_REDSTONE_ORE;
        if(item==Items.DIAMOND_PICKAXE)return block==Blocks.EMERALD_ORE;
        for(int id:net.minecraftforge.oredict.OreDictionary.getOreIDs(new ItemStack(block)))
            if(net.minecraftforge.oredict.OreDictionary.getOreName(id).startsWith("ore"))return true;
        return block instanceof net.minecraft.block.BlockOre;
    }
}
