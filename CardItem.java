package com.example.cardmod;

import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import java.util.List;
import javax.annotation.Nullable;

public class CardItem extends Item {
    public final CardType type;

    public CardItem(CardType type) {
        super(new Item.Properties().stacksTo(1));
        this.type = type;
    }

    @Override
    public Component getName(ItemStack stack) {
        return super.getName(stack).copy().withStyle(type.format);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("card.cardmod." + type.id() + ".buff").withStyle(ChatFormatting.GREEN));
        tip.add(Component.translatable("card.cardmod." + type.id() + ".debuff").withStyle(ChatFormatting.RED));
    }
}
