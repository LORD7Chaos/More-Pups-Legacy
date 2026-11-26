package com.lord.more_pups_legacy.entity;

import net.minecraft.world.World;

public class EntityLabrador extends EntityPup {
    public EntityLabrador(World world) { super(world); setSize(0.8F, 0.85F); setScaleForAge(isChild()); }
    @Override public String getBreed() { return "labrador"; }
}
