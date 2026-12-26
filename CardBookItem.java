package com.example.cardmod;

import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

public class CardBookItem extends Item {
    public final int slots;

    public CardBookItem(int slots) {
        super(new Item.Properties().stacksTo(1));
        this.slots = slots;
    }

    public static NonNullList<ItemStack> load(ItemStack book) {
        int size = ((CardBookItem) book.getItem()).slots;
        NonNullList<ItemStack> list = NonNullList.withSize(size, ItemStack.EMPTY);
        CompoundTag tag = book.getTag();
        if (tag != null) ContainerHelper.loadAllItems(tag, list);
        return list;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack book = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            NetworkHooks.openScreen(sp,
                    new SimpleMenuProvider((id, inv, p) -> new BookMenu(id, inv, hand), book.getHoverName()),
                    buf -> buf.writeEnum(hand));
        }
        return InteractionResultHolder.sidedSuccess(book, level.isClientSide);
    }
}
