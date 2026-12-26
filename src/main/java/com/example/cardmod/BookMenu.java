package com.example.cardmod;

import net.minecraft.core.NonNullList;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class BookMenu extends AbstractContainerMenu {
    public final int size;
    private final InteractionHand hand;
    private final ItemStack book;
    private final int lockedSlot; // ช่องใน inventory ที่ถือสมุดอยู่
    private final SimpleContainer cards;

    public BookMenu(int id, Inventory inv, InteractionHand hand) {
        super(ModRegistry.BOOK_MENU.get(), id);
        this.hand = hand;
        this.book = inv.player.getItemInHand(hand);
        this.size = book.getItem() instanceof CardBookItem b ? b.slots : 0;
        this.lockedSlot = hand == InteractionHand.MAIN_HAND ? inv.selected : 40;
        this.cards = new SimpleContainer(size);
        if (size > 0) {
            NonNullList<ItemStack> saved = CardBookItem.load(book);
            for (int i = 0; i < size; i++) cards.setItem(i, saved.get(i));
        }
        cards.addListener(c -> save());

        int perRow = size <= 5 ? size : (size + 1) / 2;
        for (int i = 0; i < size; i++) {
            int row = i / perRow;
            int inRow = Math.min(perRow, size - row * perRow);
            int x = 88 - inRow * 11 + (i % perRow) * 22 + 3;
            int y = (size <= 5 ? 36 : 24) + row * 24;
            addSlot(new Slot(cards, i, x, y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    if (!(stack.getItem() instanceof CardItem || stack.getItem() instanceof CustomCardItem)) return false;
                    for (int j = 0; j < cards.getContainerSize(); j++) {
                        ItemStack other = cards.getItem(j);
                        if (other.is(stack.getItem()) && CustomCardItem.id(other).equals(CustomCardItem.id(stack))) return false;
                    }
                    return true;
                }

                @Override
                public int getMaxStackSize() { return 1; }
            });
        }
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++) addPlayerSlot(inv, c + r * 9 + 9, 8 + c * 18, 84 + r * 18);
        for (int c = 0; c < 9; c++) addPlayerSlot(inv, c, 8 + c * 18, 142);
    }

    private void addPlayerSlot(Inventory inv, int index, int x, int y) {
        addSlot(new Slot(inv, index, x, y) {
            @Override
            public boolean mayPickup(Player player) { return getContainerSlot() != lockedSlot; }
        });
    }

    private void save() {
        if (size == 0) return;
        NonNullList<ItemStack> list = NonNullList.withSize(size, ItemStack.EMPTY);
        for (int i = 0; i < size; i++) list.set(i, cards.getItem(i));
        ContainerHelper.saveAllItems(book.getOrCreateTag(), list);
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        if (type == ClickType.SWAP && button == lockedSlot) return;
        super.clicked(slot, button, type, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        boolean moved = index < size
                ? moveItemStackTo(stack, size, slots.size(), true)
                : moveItemStackTo(stack, 0, size, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return size > 0 && player.getItemInHand(hand) == book;
    }
}
