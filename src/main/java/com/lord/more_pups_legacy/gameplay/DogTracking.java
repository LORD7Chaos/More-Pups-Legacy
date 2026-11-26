package com.lord.more_pups_legacy.gameplay;
import com.lord.more_pups_legacy.network.DogNetwork;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.*;
import net.minecraft.util.math.*;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.WorldSavedData;
import java.util.*;

public class DogTracking extends WorldSavedData {
    private static final String KEY="more_pups_legacy_dogs";
    private final Map<UUID,NBTTagCompound> records=new LinkedHashMap<>();
    private final Map<Long,UUID> releases=new HashMap<>();
    private final Map<String,UUID> foreignReleases=new HashMap<>();
    public DogTracking(){super(KEY);}public DogTracking(String name){super(name);}
    public static DogTracking get(WorldServer world){DogTracking d=(DogTracking)world.getPerWorldStorage().getOrLoadData(DogTracking.class,KEY);if(d==null){d=new DogTracking();world.getPerWorldStorage().setData(KEY,d);}return d;}
    @Override public void readFromNBT(NBTTagCompound tag){records.clear();releases.clear();foreignReleases.clear();NBTTagList foreign=tag.getTagList("ForeignBedReleases",10);for(int i=0;i<foreign.tagCount();i++){NBTTagCompound n=foreign.getCompoundTagAt(i);if(n.hasUniqueId("Dog"))foreignReleases.put(n.getString("Key"),n.getUniqueId("Dog"));}NBTTagList pending=tag.getTagList("BedReleases",10);for(int i=0;i<pending.tagCount();i++){NBTTagCompound n=pending.getCompoundTagAt(i);if(n.hasUniqueId("Dog"))releases.put(n.getLong("Pos"),n.getUniqueId("Dog"));}NBTTagList list=tag.getTagList("Dogs",10);for(int i=0;i<list.tagCount();i++){NBTTagCompound n=list.getCompoundTagAt(i);if(n.hasUniqueId("UUID")&&n.hasUniqueId("Owner"))records.put(n.getUniqueId("UUID"),n);}}
    @Override public NBTTagCompound writeToNBT(NBTTagCompound tag){NBTTagList list=new NBTTagList();for(NBTTagCompound n:records.values())list.appendTag(n.copy());tag.setTag("Dogs",list);NBTTagList pending=new NBTTagList();for(Map.Entry<Long,UUID> e:releases.entrySet()){NBTTagCompound n=new NBTTagCompound();n.setLong("Pos",e.getKey());n.setUniqueId("Dog",e.getValue());pending.appendTag(n);}tag.setTag("BedReleases",pending);NBTTagList foreign=new NBTTagList();for(Map.Entry<String,UUID> e:foreignReleases.entrySet()){NBTTagCompound n=new NBTTagCompound();n.setString("Key",e.getKey());n.setUniqueId("Dog",e.getValue());foreign.appendTag(n);}tag.setTag("ForeignBedReleases",foreign);return tag;}
    public void update(EntityWolf dog){if(!dog.isTamed()||dog.getOwnerId()==null)return;NBTTagCompound n=DogNetwork.snapshot(dog);n.setUniqueId("Owner",dog.getOwnerId());n.setLong("LastPos",dog.getPosition().toLong());records.put(dog.getUniqueID(),n);markDirty();}
    public void refresh(EntityWolf dog){
        NBTTagCompound record=records.get(dog.getUniqueID());
        BlockPos old=record==null?null:BlockPos.fromLong(record.getLong("LastPos"));
        if(old==null||dog.ticksExisted%100==0||(old.getX()>>4)!=(dog.getPosition().getX()>>4)||(old.getZ()>>4)!=(dog.getPosition().getZ()>>4))update(dog);
    }
    public void deferRelease(BlockPos pos,UUID dog){releases.put(pos.toLong(),dog);markDirty();}
    public UUID takeRelease(BlockPos pos){UUID id=releases.remove(pos.toLong());if(id!=null)markDirty();return id;}
    public void deferForeignRelease(int dimension,BlockPos pos,UUID dog){foreignReleases.put(dimension+":"+pos.toLong(),dog);markDirty();}
    public UUID takeForeignRelease(int dimension,BlockPos pos){UUID id=foreignReleases.remove(dimension+":"+pos.toLong());if(id!=null)markDirty();return id;}
    public void remove(UUID dog){if(records.remove(dog)!=null)markDirty();}
    public NBTTagList list(EntityPlayerMP player){NBTTagList list=new NBTTagList();WorldServer world=player.getServerWorld();for(NBTTagCompound n:records.values()){if(!player.getUniqueID().equals(n.getUniqueId("Owner")))continue;NBTTagCompound copy=n.copy();Entity live=world.getEntityFromUuid(n.getUniqueId("UUID"));if(live!=null&&(!(live instanceof EntityWolf)||!live.isEntityAlive()||!DogData.owns((EntityWolf)live,player)))continue;if(live instanceof EntityWolf&&DogData.owns((EntityWolf)live,player)){copy=DogNetwork.snapshot((EntityWolf)live);copy.setBoolean("Loaded",true);}else{copy.setInteger("Id",-1);copy.setBoolean("Loaded",false);}if(list.tagCount()>=128)break;list.appendTag(copy);}return list;}
    public EntityWolf find(EntityPlayerMP player,UUID uuid){WorldServer world=player.getServerWorld();NBTTagCompound record=records.get(uuid);Entity live=world.getEntityFromUuid(uuid);if(live==null){if(record==null||!player.getUniqueID().equals(record.getUniqueId("Owner")))return null;BlockPos pos=BlockPos.fromLong(record.getLong("LastPos"));if(!world.isChunkGeneratedAt(pos.getX()>>4,pos.getZ()>>4))return null;world.getChunkProvider().provideChunk(pos.getX()>>4,pos.getZ()>>4);live=world.getEntityFromUuid(uuid);}
        return live instanceof EntityWolf&&live.isEntityAlive()&&DogData.owns((EntityWolf)live,player)?(EntityWolf)live:null;}
}
