package com.lord.more_pups_legacy.item;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.*;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.init.Items;
import net.minecraft.world.World;
import net.minecraftforge.registries.IForgeRegistryEntry;
public class DogDyeRecipe extends IForgeRegistryEntry.Impl<IRecipe> implements IRecipe {
    private final Item item;
    public DogDyeRecipe(Item item){this.item=item;}
    @Override public boolean matches(InventoryCrafting inv,World world){return !getCraftingResult(inv).isEmpty();}
    @Override public ItemStack getCraftingResult(InventoryCrafting inv){ItemStack target=ItemStack.EMPTY;int color=-1;for(int i=0;i<inv.getSizeInventory();i++){ItemStack s=inv.getStackInSlot(i);if(s.isEmpty())continue;if(s.getItem()==item&&target.isEmpty())target=s;else if(s.getItem()==Items.DYE&&color==-1)color=EnumDyeColor.byDyeDamage(s.getMetadata()).getMetadata();else return ItemStack.EMPTY;}if(target.isEmpty()||color<0)return ItemStack.EMPTY;ItemStack out=target.copy();out.setCount(1);out.setItemDamage(color);return out;}
    @Override public boolean canFit(int width,int height){return width*height>=2;}
    @Override public ItemStack getRecipeOutput(){return ItemStack.EMPTY;}
    @Override public boolean isDynamic(){return true;}
    @Override public net.minecraft.util.NonNullList<ItemStack> getRemainingItems(InventoryCrafting inv){return net.minecraftforge.common.ForgeHooks.defaultRecipeGetRemainingItems(inv);}
}
