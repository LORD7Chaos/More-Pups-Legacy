package com.lord.more_pups_legacy.entity;

import net.minecraft.world.World;

public class EntityDachshund extends EntityPup {
    public EntityDachshund(World world) { super(world); setSize(0.5F, 0.5F); setScaleForAge(isChild()); }
    @Override public String getBreed() { return "dachshund"; }
}
