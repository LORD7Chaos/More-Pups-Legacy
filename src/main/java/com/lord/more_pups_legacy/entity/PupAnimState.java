package com.lord.more_pups_legacy.entity;

import com.lord.more_pups_legacy.MorePupsLegacy;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

public class PupAnimState {
    private static final float SECONDS_PER_TICK = 1.0F / 20.0F;

    public final Channel walk = new Channel();
    public final Channel sit = new Channel();
    public final Channel sleep = new Channel();
    public final Channel tilt = new Channel();
    private boolean tiltWanted;

    public void tick(EntityPup pup) {
        boolean sleeping = pup.isPupSleeping();
        boolean sitting = pup.isSitting() && !sleeping;
        double dx=pup.posX-pup.prevPosX,dz=pup.posZ-pup.prevPosZ;
        boolean moving = !sitting && !sleeping && dx*dx+dz*dz>0.0025D;

        if (pup.ticksExisted == 1 || pup.ticksExisted % 5 == 0) {
            tiltWanted = false;
            if (!sleeping) {
                EntityPlayer player = pup.world.getClosestPlayerToEntity(pup, 6.0D);
                if (player != null) {
                    ItemStack held = player.getHeldItemMainhand();
                    tiltWanted = !held.isEmpty()
                        && (held.getItem() == MorePupsLegacy.DOG_TREAT || pup.isBreedingItem(held));
                }
            }
        }

        walk.tick(moving, 5.0F);
        sit.tick(sitting, 0.0F);
        sleep.tick(sleeping, 0.0F);
        tilt.tick(tiltWanted && !sleeping, 5.0F);
    }

    public static final class Channel {
        private float time, prevTime, weight, prevWeight;

        void tick(boolean active, float blendTicks) {
            prevTime = time;
            prevWeight = weight;
            float step = 1.0F / Math.max(1.0F, blendTicks);
            if (active) {
                if(prevWeight<=0F){time=0F;prevTime=0F;}
                weight = Math.min(1.0F, weight + step);
                if (prevWeight > 0F) time += SECONDS_PER_TICK;
            } else {
                weight = Math.max(0.0F, weight - step);
                if (weight <= 0.0F && (prevWeight <= 0.0F || blendTicks == 0.0F)) { time = 0.0F; prevTime = 0.0F; }
            }
            if(blendTicks==0.0F)prevWeight=weight;
        }

        public float time(float partialTicks) { return prevTime + (time - prevTime) * partialTicks; }
        public float weight(float partialTicks) { return prevWeight + (weight - prevWeight) * partialTicks; }
    }
}
