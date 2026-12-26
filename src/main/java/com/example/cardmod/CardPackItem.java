package com.example.cardmod;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class CardPackItem extends Item {
    public CardPackItem() {
        super(new Item.Properties().stacksTo(16));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack pack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            ItemStack card = roll(level.getRandom());
            if (card.isEmpty()) return InteractionResultHolder.fail(pack);
            Component name = card.getHoverName();
            ItemStack shown = card.copy();
            if (!player.getAbilities().instabuild) pack.shrink(1);
            if (!player.getInventory().add(card)) player.drop(card, false);
            player.getCooldowns().addCooldown(this, 60);
            sp.displayClientMessage(Component.translatable("message.cardmod.draw", name), true);
            level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 1.4F);
            Network.sendDraw(sp, shown);
        }
        return InteractionResultHolder.sidedSuccess(pack, level.isClientSide);
    }

    private static ItemStack roll(RandomSource random) {
        long total = 0;
        for (CardType t : CardType.values()) total += ModConfigs.WEIGHTS.get(t).get();
        for (CustomCard c : Cards.all().values()) total += c.weight;
        if (total <= 0) return ItemStack.EMPTY;
        long r = (long) (random.nextDouble() * total);
        for (CardType t : CardType.values()) {
            r -= ModConfigs.WEIGHTS.get(t).get();
            if (r < 0) return new ItemStack(ModRegistry.CARDS.get(t).get());
        }
        for (CustomCard c : Cards.all().values()) {
            r -= c.weight;
            if (r < 0) return CustomCardItem.create(c.id);
        }
        return ItemStack.EMPTY;
    }
}
