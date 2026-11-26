package com.lord.more_pups_legacy.block;
import com.lord.more_pups_legacy.gameplay.DogData;
import com.lord.more_pups_legacy.entity.DogMode;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.*;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
public class DogBedBlock extends Block {
    public static final PropertyEnum<EnumDyeColor> COLOR=PropertyEnum.create("color",EnumDyeColor.class);
    private static final AxisAlignedBB BOX=new AxisAlignedBB(0,0,0,1,0.375,1);
    public DogBedBlock(){super(Material.CLOTH);setHardness(.5F);setSoundType(SoundType.CLOTH);setDefaultState(blockState.getBaseState().withProperty(COLOR,EnumDyeColor.WHITE));}
    @Override protected BlockStateContainer createBlockState(){return new BlockStateContainer(this,COLOR);}
    @Override public int getMetaFromState(IBlockState state){return state.getValue(COLOR).getMetadata();}
    @Override public IBlockState getStateFromMeta(int meta){return getDefaultState().withProperty(COLOR,EnumDyeColor.byMetadata(meta));}
    @Override public int damageDropped(IBlockState state){return getMetaFromState(state);}
    @Override public boolean isOpaqueCube(IBlockState state){return false;}
    @Override public boolean isFullCube(IBlockState state){return false;}
    @Override public AxisAlignedBB getBoundingBox(IBlockState state,IBlockAccess world,BlockPos pos){return BOX;}
    @Override public AxisAlignedBB getCollisionBoundingBox(IBlockState state,IBlockAccess world,BlockPos pos){return BOX;}
    @Override public boolean hasTileEntity(IBlockState state){return true;}
    @Override public TileEntity createTileEntity(World world,IBlockState state){return new DogBedTile();}
    @Override public void getSubBlocks(net.minecraft.creativetab.CreativeTabs tab,NonNullList<ItemStack> items){for(int i=0;i<16;i++)items.add(new ItemStack(this,1,i));}
    @Override public boolean onBlockActivated(World world,BlockPos pos,IBlockState state,EntityPlayer player,EnumHand hand,EnumFacing facing,float x,float y,float z){if(!world.isRemote){TileEntity tile=world.getTileEntity(pos);if(!(tile instanceof DogBedTile))return true;DogBedTile bed=(DogBedTile)tile;EntityWolf closest=null;double best=Double.MAX_VALUE;for(EntityWolf dog:world.getEntitiesWithinAABB(EntityWolf.class,new AxisAlignedBB(pos).grow(12),d->DogData.owns(d,player)&&bed.available(d.getUniqueID()))){double dist=dog.getDistanceSqToCenter(pos);if(dist<best){best=dist;closest=dog;}}if(closest!=null){DogData.forgetBed(closest);bed.claim(closest.getUniqueID());DogData.position(closest,"Bed",pos);DogData.mode(closest,DogMode.RETURN_TO_BED);DogData.award(closest,"sweet_dreams","claimed_bed");player.sendStatusMessage(new net.minecraft.util.text.TextComponentTranslation("message.more_pups_legacy.bed.assigned",DogData.displayName(closest)),true);}else player.sendStatusMessage(new net.minecraft.util.text.TextComponentTranslation("message.more_pups_legacy.bed.no_dog"),true);}return true;}
    @Override public void breakBlock(World world,BlockPos pos,IBlockState state){if(!world.isRemote)for(EntityWolf dog:world.getEntitiesWithinAABB(EntityWolf.class,new AxisAlignedBB(pos).grow(128),d->pos.equals(DogData.bed(d))))DogData.forgetBed(dog);super.breakBlock(world,pos,state);}
}
