package com.example.cardmod;

import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;

public class CustomCardItem extends Item {
    public CustomCardItem() {
        super(new Item.Properties().stacksTo(1));
    }

    public static ItemStack create(String id) {
        ItemStack stack = new ItemStack(ModRegistry.CUSTOM_CARD.get());
        stack.getOrCreateTag().putString("CardId", id);
        return stack;
    }

    public static String id(ItemStack stack) {
        return stack.getTag() == null ? "" : stack.getTag().getString("CardId");
    }

    @Nullable
    public static CustomCard data(ItemStack stack) { return Cards.all().get(id(stack)); }

    @Override
    public Component getName(ItemStack stack) {
        CustomCard c = data(stack);
        if (c == null) return super.getName(stack);
        return Component.literal(c.name).withStyle(c.rarityType().format);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        CustomCard c = data(stack);
        if (c == null) return;
        for (CustomCard.Power p : c.powers) tip.add(describe(p));
    }

    public static Component powerName(boolean effect, String id) {
        ResourceLocation key = ResourceLocation.tryParse(id);
        if (key != null && effect && ForgeRegistries.MOB_EFFECTS.containsKey(key))
            return ForgeRegistries.MOB_EFFECTS.getValue(key).getDisplayName();
        if (key != null && !effect && ForgeRegistries.ATTRIBUTES.containsKey(key))
            return Component.translatable(ForgeRegistries.ATTRIBUTES.getValue(key).getDescriptionId());
        return Component.literal(id);
    }

    public static Component describe(CustomCard.Power p) {
        MutableComponent name = powerName(p.effect, p.id).copy();
        if (p.effect) {
            ResourceLocation key = ResourceLocation.tryParse(p.id);
            boolean bad = key != null && ForgeRegistries.MOB_EFFECTS.containsKey(key)
                    && !ForgeRegistries.MOB_EFFECTS.getValue(key).isBeneficial();
            return name.append(" " + (int) p.amount).withStyle(bad ? ChatFormatting.RED : ChatFormatting.GREEN);
        }
        String num = (p.amount > 0 ? "+" : "") + (p.amount == Math.floor(p.amount) ? String.valueOf((int) p.amount) : String.valueOf(p.amount));
        return Component.literal(num + (p.percent ? "% " : " ")).append(name)
                .withStyle(p.amount < 0 ? ChatFormatting.RED : ChatFormatting.GREEN);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private CardRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new CardRenderer();
                return renderer;
            }
        });
    }
}
