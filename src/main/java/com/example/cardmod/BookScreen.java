package com.example.cardmod;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public class BookScreen extends AbstractContainerScreen<BookMenu> {
    private static final int GOLD = 0xFFD4AF37;
    private static final int DARK = 0xF0231A2E;
    private static final int SLOT = 0xFF120D18;

    public BookScreen(BookMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(label(), b -> {
            ModConfigs.ANIMATION.set(!ModConfigs.ANIMATION.get());
            ModConfigs.ANIMATION.save();
            b.setMessage(label());
        }).bounds(leftPos + imageWidth - 90, topPos - 22, 90, 20).build());
    }

    private static Component label() {
        return Component.translatable(ModConfigs.ANIMATION.get() ? "gui.cardmod.anim_on" : "gui.cardmod.anim_off");
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, GOLD);
        g.fill(x + 2, y + 2, x + imageWidth - 2, y + imageHeight - 2, DARK);
        g.renderOutline(x + 4, y + 4, imageWidth - 8, imageHeight - 8, 0x80D4AF37);
        for (Slot s : menu.slots) {
            int sx = x + s.x, sy = y + s.y;
            int border = 0xFF6B5A3A;
            if (s.index < menu.size) {
                CustomCard custom = CustomCardItem.data(s.getItem());
                border = s.getItem().getItem() instanceof CardItem c ? c.type.color
                        : custom != null ? custom.rarityType().color : GOLD;
            }
            g.fill(sx - 1, sy - 1, sx + 17, sy + 17, border);
            g.fill(sx, sy, sx + 16, sy + 16, SLOT);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 8, 8, GOLD);
        g.drawString(font, playerInventoryTitle, 8, 73, 0xFFCFC3A5);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
    }
}
