package com.lord.more_pups_legacy.entity;

import net.minecraft.world.World;

public class EntityPug extends EntityPup {
    public EntityPug(World world) { super(world); setSize(0.6F, 0.6F); setScaleForAge(isChild()); }
    @Override public String getBreed() { return "pug"; }
}
