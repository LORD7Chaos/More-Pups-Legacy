package com.lord.more_pups_legacy.item;

import net.minecraft.block.Block;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;

public class BedItem extends ItemBlock {
    public BedItem(Block block) { super(block); setHasSubtypes(true); }
    @Override public int getMetadata(int damage) { return damage; }
    @Override public String getTranslationKey(ItemStack stack) {
        int color = EnumDyeColor.byMetadata(stack.getMetadata()).getMetadata();
        return super.getTranslationKey(stack) + (color == 0 ? "" : "." + color);
    }
}
