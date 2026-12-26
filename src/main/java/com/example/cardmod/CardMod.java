package com.example.cardmod;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(CardMod.MODID)
public class CardMod {
    public static final String MODID = "cardmod";

    public CardMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModRegistry.ITEMS.register(bus);
        ModRegistry.MENUS.register(bus);
        ModRegistry.RECIPES.register(bus);
        ModRegistry.TABS.register(bus);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, ModConfigs.COMMON);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, ModConfigs.CLIENT);
        Network.register();
        MinecraftForge.EVENT_BUS.register(new CardEffects());
        MinecraftForge.EVENT_BUS.register(new ServerEvents());
    }
}
