package com.example.cardmod;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import java.util.EnumMap;

public class ModRegistry {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, CardMod.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, CardMod.MODID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPES = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, CardMod.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CardMod.MODID);

    public static final EnumMap<CardType, RegistryObject<Item>> CARDS = new EnumMap<>(CardType.class);
    static {
        for (CardType t : CardType.values()) CARDS.put(t, ITEMS.register(t.id(), () -> new CardItem(t)));
    }

    public static final RegistryObject<Item> CUSTOM_CARD = ITEMS.register("custom_card", CustomCardItem::new);
    public static final RegistryObject<Item> PACK = ITEMS.register("card_pack", CardPackItem::new);
    public static final RegistryObject<Item> BOOK_LEATHER = ITEMS.register("book_leather", () -> new CardBookItem(3));
    public static final RegistryObject<Item> BOOK_IRON = ITEMS.register("book_iron", () -> new CardBookItem(5));
    public static final RegistryObject<Item> BOOK_GOLD = ITEMS.register("book_gold", () -> new CardBookItem(7));
    public static final RegistryObject<Item> BOOK_DRAGON = ITEMS.register("book_dragon", () -> new CardBookItem(10));

    public static final RegistryObject<MenuType<BookMenu>> BOOK_MENU = MENUS.register("card_book",
            () -> IForgeMenuType.create((id, inv, buf) -> new BookMenu(id, inv, buf.readEnum(InteractionHand.class))));

    public static final RegistryObject<RecipeSerializer<BookUpgradeRecipe>> UPGRADE = RECIPES.register("book_upgrade",
            () -> new SimpleCraftingRecipeSerializer<>(BookUpgradeRecipe::new));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.cardmod"))
            .icon(() -> new ItemStack(PACK.get()))
            .displayItems((params, out) -> ITEMS.getEntries().forEach(i -> {
                if (i != CUSTOM_CARD) out.accept(i.get());
            }))
            .build());
}
