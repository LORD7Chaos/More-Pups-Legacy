package com.lord.more_pups_legacy.gameplay;
import com.lord.more_pups_legacy.entity.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.*;
import net.minecraft.util.math.*;
import net.minecraft.village.Village;
import net.minecraft.world.*;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import java.util.*;
@Mod.EventBusSubscriber(modid="more_pups_legacy")
public class VillageDogs extends WorldSavedData {
    private static final String KEY="more_pups_legacy_villages";
    private final Set<Long> populated=new HashSet<>();
    public VillageDogs(){super(KEY);}public VillageDogs(String name){super(name);}
    @Override public void readFromNBT(NBTTagCompound tag){populated.clear();NBTTagList list=tag.getTagList("Cells",4);for(int i=0;i<list.tagCount();i++)populated.add(((NBTTagLong)list.get(i)).getLong());}
    @Override public NBTTagCompound writeToNBT(NBTTagCompound tag){NBTTagList list=new NBTTagList();for(long key:populated)list.appendTag(new NBTTagLong(key));tag.setTag("Cells",list);return tag;}
    @SubscribeEvent public static void tick(TickEvent.WorldTickEvent e){if(e.phase!=TickEvent.Phase.END||e.world.isRemote||e.world.provider.getDimension()!=0||e.world.getTotalWorldTime()%600!=0)return;World w=e.world;VillageDogs data=(VillageDogs)w.getPerWorldStorage().getOrLoadData(VillageDogs.class,KEY);if(data==null){data=new VillageDogs();w.getPerWorldStorage().setData(KEY,data);}for(EntityPlayer p:w.playerEntities){Village v=w.getVillageCollection().getNearestVillage(p.getPosition(),96);if(v==null)continue;BlockPos c=v.getCenter();int x=c.getX()>>7,z=c.getZ()>>7,hash=x*31+z*17;long cell=((long)x<<32)|(z&0xffffffffL);if(data.populated.contains(cell))continue;if(Math.floorMod(hash,4)!=0){data.populated.add(cell);data.markDirty();continue;}int nearby=w.getEntitiesWithinAABB(EntityPup.class,new AxisAlignedBB(c).grow(128)).size();if(nearby>=4)continue;boolean spawned=false;for(int i=0;i<Math.min(2,4-nearby);i++){for(int attempt=0;attempt<12;attempt++){BlockPos q=w.getTopSolidOrLiquidBlock(c.add(w.rand.nextInt(17)-8,0,w.rand.nextInt(17)-8));if(!w.isBlockLoaded(q)||!w.getBlockState(q.down()).isTopSolid()||!w.isAirBlock(q)||!w.isAirBlock(q.up()))continue;EntityPup dog;switch(Math.floorMod(hash/4,3)){case 0:dog=new EntityDachshund(w);break;case 1:dog=new EntityPug(w);break;default:dog=new EntityLabrador(w);}dog.setLocationAndAngles(q.getX()+.5,q.getY(),q.getZ()+.5,w.rand.nextFloat()*360,0);if(w.checkNoEntityCollision(dog.getEntityBoundingBox())&&w.spawnEntity(dog)){spawned=true;break;}}}if(spawned){data.populated.add(cell);data.markDirty();}}}
}
