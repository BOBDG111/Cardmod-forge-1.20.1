package com.example.cardmod;

import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** สมุด 1 + วัสดุ 4 ชิ้น = สมุดระดับถัดไป โดยการ์ดข้างในไม่หาย */
public class BookUpgradeRecipe extends CustomRecipe {
    public BookUpgradeRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    private static ItemStack result(CraftingContainer grid) {
        ItemStack book = ItemStack.EMPTY;
        Item material = null;
        int count = 0;
        for (int i = 0; i < grid.getContainerSize(); i++) {
            ItemStack s = grid.getItem(i);
            if (s.isEmpty()) continue;
            if (s.getItem() instanceof CardBookItem) {
                if (!book.isEmpty()) return ItemStack.EMPTY;
                book = s;
            } else {
                if (material != null && !s.is(material)) return ItemStack.EMPTY;
                material = s.getItem();
                count++;
            }
        }
        if (book.isEmpty() || count != 4) return ItemStack.EMPTY;
        Item next = null;
        if (book.is(ModRegistry.BOOK_LEATHER.get()) && material == Items.IRON_INGOT) next = ModRegistry.BOOK_IRON.get();
        else if (book.is(ModRegistry.BOOK_IRON.get()) && material == Items.GOLD_INGOT) next = ModRegistry.BOOK_GOLD.get();
        else if (book.is(ModRegistry.BOOK_GOLD.get()) && material == Items.DIAMOND) next = ModRegistry.BOOK_DRAGON.get();
        if (next == null) return ItemStack.EMPTY;
        ItemStack out = new ItemStack(next);
        if (book.hasTag()) out.setTag(book.getTag().copy());
        return out;
    }

    @Override
    public boolean matches(CraftingContainer grid, Level level) { return !result(grid).isEmpty(); }

    @Override
    public ItemStack assemble(CraftingContainer grid, RegistryAccess access) { return result(grid); }

    @Override
    public boolean canCraftInDimensions(int width, int height) { return width * height >= 5; }

    @Override
    public RecipeSerializer<?> getSerializer() { return ModRegistry.UPGRADE.get(); }
}
