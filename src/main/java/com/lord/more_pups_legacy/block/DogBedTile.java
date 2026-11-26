package com.lord.more_pups_legacy.block;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.nbt.NBTTagCompound;
import java.util.UUID;
public class DogBedTile extends TileEntity {
    private UUID dog;
    private void applyRelease(){if(world instanceof net.minecraft.world.WorldServer){UUID released=com.lord.more_pups_legacy.gameplay.DogTracking.get((net.minecraft.world.WorldServer)world).takeRelease(pos);if(released!=null)release(released);net.minecraft.world.WorldServer overworld=net.minecraftforge.common.DimensionManager.getWorld(0);if(overworld!=null){UUID foreign=com.lord.more_pups_legacy.gameplay.DogTracking.get(overworld).takeForeignRelease(world.provider.getDimension(),pos);if(foreign!=null)release(foreign);}}}
    @Override public void onLoad(){super.onLoad();applyRelease();}
    public boolean available(UUID id){applyRelease();return dog==null||dog.equals(id);}
    public boolean claimedBy(UUID id){applyRelease();return id.equals(dog);}
    public void claim(UUID id){dog=id;markDirty();}
    public void release(UUID id){if(id.equals(dog)){dog=null;markDirty();}}
    @Override public NBTTagCompound writeToNBT(NBTTagCompound tag){super.writeToNBT(tag);if(dog!=null)tag.setUniqueId("Dog",dog);return tag;}
    @Override public void readFromNBT(NBTTagCompound tag){super.readFromNBT(tag);dog=tag.hasUniqueId("Dog")?tag.getUniqueId("Dog"):null;}
}
