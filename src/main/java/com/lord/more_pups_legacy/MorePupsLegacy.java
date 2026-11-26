package com.lord.more_pups_legacy;

import com.lord.more_pups_legacy.entity.*;
import com.lord.more_pups_legacy.item.*;
import net.minecraft.item.Item;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(modid = Tags.MOD_ID, name = Tags.MOD_NAME, version = Tags.VERSION)
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public class MorePupsLegacy {
    public static final net.minecraft.creativetab.CreativeTabs TAB=new net.minecraft.creativetab.CreativeTabs("more_pups_legacy") {
        @Override public net.minecraft.item.ItemStack createIcon(){return new net.minecraft.item.ItemStack(DOG_TREAT);}
        @Override public void displayAllRelevantItems(net.minecraft.util.NonNullList<net.minecraft.item.ItemStack> items){
            super.displayAllRelevantItems(items);
            for(String breed:new String[]{"dachshund","pug","labrador"}){
                net.minecraft.item.ItemStack egg=new net.minecraft.item.ItemStack(net.minecraft.init.Items.SPAWN_EGG);
                net.minecraft.nbt.NBTTagCompound entity=new net.minecraft.nbt.NBTTagCompound();entity.setString("id",Tags.MOD_ID+":"+breed);
                net.minecraft.nbt.NBTTagCompound tag=new net.minecraft.nbt.NBTTagCompound();tag.setTag("EntityTag",entity);egg.setTagCompound(tag);items.add(egg);
            }
        }
    };
    public static final Item DOG_WHISTLE = new DogWhistleItem().setRegistryName(Tags.MOD_ID, "dog_whistle").setTranslationKey(Tags.MOD_ID + ".dog_whistle").setCreativeTab(TAB).setMaxStackSize(1);
    public static final Item DOG_TREAT = new DogTreatItem().setRegistryName(Tags.MOD_ID, "dog_treat").setTranslationKey(Tags.MOD_ID + ".dog_treat").setCreativeTab(TAB);

    public static final Item BALL = new com.lord.more_pups_legacy.item.BallItem().setRegistryName(Tags.MOD_ID, "ball").setTranslationKey(Tags.MOD_ID + ".ball").setCreativeTab(TAB);
    public static final net.minecraft.block.Block DOG_BED = new com.lord.more_pups_legacy.block.DogBedBlock().setRegistryName(Tags.MOD_ID, "dog_bed").setTranslationKey(Tags.MOD_ID + ".dog_bed").setCreativeTab(TAB);
    public static final Item DOG_BED_ITEM = new BedItem(DOG_BED).setRegistryName(DOG_BED.getRegistryName());
    public static final ResourceLocation DOG_TREASURE = new ResourceLocation(Tags.MOD_ID,"gameplay/dog_treasure");
    public static final Logger LOGGER = LogManager.getLogger(Tags.MOD_NAME);

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new com.lord.more_pups_legacy.command.CommandPupXp());
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        com.lord.more_pups_legacy.network.DogNetwork.init();
        net.minecraft.world.storage.loot.LootTableList.register(DOG_TREASURE);
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity(com.lord.more_pups_legacy.block.DogBedTile.class, new ResourceLocation(Tags.MOD_ID,"dog_bed"));
        EntityRegistry.registerModEntity(new ResourceLocation(Tags.MOD_ID, "dachshund"), EntityDachshund.class, Tags.MOD_ID + ".dachshund", 0, this, 64, 3, true, 0x9B693D, 0x392A23);
        EntityRegistry.registerModEntity(new ResourceLocation(Tags.MOD_ID, "pug"), EntityPug.class, Tags.MOD_ID + ".pug", 1, this, 64, 3, true, 0xC9A274, 0x302922);
        EntityRegistry.registerModEntity(new ResourceLocation(Tags.MOD_ID, "labrador"), EntityLabrador.class, Tags.MOD_ID + ".labrador", 2, this, 64, 3, true, 0xD2AF6A, 0x62452B);
        EntityRegistry.registerModEntity(new ResourceLocation(Tags.MOD_ID,"ball"),EntityBall.class,Tags.MOD_ID+".ball",3,this,64,1,true);
        if (event.getSide().isClient()) registerClientRenderers();
    }

    @SideOnly(Side.CLIENT)
    private void registerClientRenderers() {
        com.lord.more_pups_legacy.network.DogNetwork.setClientView((whistle,data)->net.minecraft.client.Minecraft.getMinecraft().addScheduledTask(()->com.lord.more_pups_legacy.client.DogScreens.show(whistle,data)));
        net.minecraftforge.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(EntityBall.class,com.lord.more_pups_legacy.client.BallRenderer::new);
        net.minecraftforge.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(EntityDachshund.class, com.lord.more_pups_legacy.client.PupRenderer::new);
        net.minecraftforge.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(EntityPug.class, com.lord.more_pups_legacy.client.PupRenderer::new);
        net.minecraftforge.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(EntityLabrador.class, com.lord.more_pups_legacy.client.PupRenderer::new);
    }

    @SubscribeEvent
    public static void registerBlocks(RegistryEvent.Register<net.minecraft.block.Block> event) {
        event.getRegistry().register(DOG_BED);
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        event.getRegistry().registerAll(DOG_WHISTLE, DOG_TREAT, BALL, DOG_BED_ITEM);
    }

    @SubscribeEvent
    @SideOnly(Side.CLIENT)
    public static void registerItemModels(ModelRegistryEvent event) {
        ModelLoader.setCustomModelResourceLocation(DOG_WHISTLE, 0, new ModelResourceLocation(DOG_WHISTLE.getRegistryName(), "inventory"));
        ModelLoader.setCustomModelResourceLocation(DOG_TREAT, 0, new ModelResourceLocation(DOG_TREAT.getRegistryName(), "inventory"));
        for(int i=0;i<16;i++) {
            ModelLoader.setCustomModelResourceLocation(BALL,i,new ModelResourceLocation(BALL.getRegistryName(),"inventory"));
            ModelLoader.setCustomModelResourceLocation(DOG_BED_ITEM,i,new ModelResourceLocation(DOG_BED.getRegistryName(),"inventory"));
        }
    }

    @SubscribeEvent public static void registerRecipes(RegistryEvent.Register<net.minecraft.item.crafting.IRecipe> e) {
        e.getRegistry().register(new DogDyeRecipe(BALL).setRegistryName(Tags.MOD_ID,"ball_dye"));
        e.getRegistry().register(new DogDyeRecipe(DOG_BED_ITEM).setRegistryName(Tags.MOD_ID,"bed_dye"));
    }
    @SubscribeEvent @SideOnly(Side.CLIENT)
    public static void colors(net.minecraftforge.client.event.ColorHandlerEvent.Item e) {
        e.getItemColors().registerItemColorHandler((stack,index)->index==1?net.minecraft.item.EnumDyeColor.byMetadata(stack.getMetadata()).getColorValue():0xFFFFFF,BALL);
        e.getItemColors().registerItemColorHandler((stack,index)->index==0?net.minecraft.item.EnumDyeColor.byMetadata(stack.getMetadata()).getColorValue():0xFFFFFF,DOG_BED_ITEM);
    }
    @SubscribeEvent @SideOnly(Side.CLIENT)
    public static void colors(net.minecraftforge.client.event.ColorHandlerEvent.Block e) {
        e.getBlockColors().registerBlockColorHandler((state,world,pos,index)->index==0?state.getValue(com.lord.more_pups_legacy.block.DogBedBlock.COLOR).getColorValue():0xFFFFFF,DOG_BED);
    }
    @SubscribeEvent
    public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
        for (String breed : new String[]{"dachshund", "pug", "labrador"}) {
            for (String action : new String[]{"bark", "hurt", "death"}) {
                ResourceLocation id = new ResourceLocation(Tags.MOD_ID, breed + "_" + action);
                event.getRegistry().register(new SoundEvent(id).setRegistryName(id));
            }
        }
    }
}
