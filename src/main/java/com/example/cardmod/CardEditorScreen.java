package com.example.cardmod;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class CardEditorScreen extends Screen {
    private static final int PW = 312, PH = 232, CELL = 5, ROWS = 8;
    private static final int GOLD = 0xFFD4AF37, TEXT = 0xFFEDE3C8, DIM = 0xFF9A8F78;
    private static final int[] PALETTE = {
            0xFF000000, 0xFF555555, 0xFFAAAAAA, 0xFFFFFFFF, 0xFF7A1020, 0xFFE0303C, 0xFFFF8214, 0xFFFFE650,
            0xFF1E6B35, 0xFF5AD05A, 0xFF10305A, 0xFF3FA9F5, 0xFF5AE1CD, 0xFF3A1250, 0xFFB04CE0, 0xFFFF8AC0,
            0xFF5A3214, 0xFF875530, 0xFFE2C8A0, 0xFFD4AF37};

    private record Hit(int x, int y, int w, int h, Runnable action) {}
    private record Entry(String id, String name) {}

    private final List<Hit> hits = new ArrayList<>();
    private final Deque<int[]> undo = new ArrayDeque<>();
    private CustomCard card = blank();
    private int tab = 0, left, top, cardScroll = 0, powerScroll = 0;
    private int tool = 0; // 0 พู่กัน, 1 ยางลบ, 2 เทสี, 3 ดูดสี
    private int color = 0xFFE0303C;
    private boolean mirror, dirty, pickEffect, painting;
    private String search = "", status = "";
    private String confirm = "";

    public CardEditorScreen() {
        super(Component.translatable("gui.cardmod.editor"));
    }

    @Override
    public boolean isPauseScreen() { return false; }

    private static CustomCard blank() {
        CustomCard c = new CustomCard();
        c.id = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        c.name = "การ์ดใหม่";
        template(c);
        return c;
    }

    /** กรอบเริ่มต้นตามระดับความหายาก */
    private static void template(CustomCard c) {
        int frame = c.rarityType().color;
        for (int y = 0; y < CustomCard.H; y++) {
            for (int x = 0; x < CustomCard.W; x++) {
                int edge = Math.min(Math.min(x, CustomCard.W - 1 - x), Math.min(y, CustomCard.H - 1 - y));
                c.pixels[y * CustomCard.W + x] = edge == 0 ? 0xFF231A2E : edge == 1 ? frame : edge == 2 ? 0xFFD4AF37 : 0xFF3A2A50;
            }
        }
    }

    @Override
    protected void init() {
        left = (width - PW) / 2;
        top = (height - PH) / 2;
        if (tab == 0) {
            EditBox name = box(124, 46, 100, card.name, 32);
            name.setResponder(s -> { if (!s.equals(card.name)) { card.name = s; dirty = true; } });
            EditBox weight = box(124, 110, 60, String.valueOf(card.weight), 6);
            weight.setFilter(s -> s.matches("[0-9]*"));
            weight.setResponder(s -> {
                int w = s.isEmpty() ? 0 : Integer.parseInt(s);
                if (w != card.weight) { card.weight = w; dirty = true; }
            });
        } else if (tab == 1) {
            EditBox find = box(8, 50, 118, search, 32);
            find.setHint(Component.translatable("gui.cardmod.search"));
            find.setResponder(s -> { search = s; powerScroll = 0; });
        } else {
            EditBox hex = box(138, 170, 52, String.format("%06X", color & 0xFFFFFF), 6);
            hex.setFilter(s -> s.matches("[0-9a-fA-F]*"));
            hex.setResponder(s -> { if (s.length() == 6) color = 0xFF000000 | Integer.parseInt(s, 16); });
        }
    }

    private EditBox box(int x, int y, int w, String value, int max) {
        EditBox b = new EditBox(font, left + x, top + y, w, 16, Component.empty());
        b.setMaxLength(max);
        b.setValue(value);
        return addRenderableWidget(b);
    }

    // ---------- วาดหน้าจอ ----------

    private static String tr(String key) { return Component.translatable("gui.cardmod." + key).getString(); }

    private void button(GuiGraphics g, int x, int y, int w, int h, String label, boolean selected, int mx, int my, Runnable action) {
        int px = left + x, py = top + y;
        boolean hover = mx >= px && mx < px + w && my >= py && my < py + h;
        g.fill(px, py, px + w, py + h, selected ? GOLD : hover ? 0xFF8A7440 : 0xFF54466A);
        g.fill(px + 1, py + 1, px + w - 1, py + h - 1, selected ? 0xFF6A5420 : 0xFF2E2240);
        g.drawCenteredString(font, font.plainSubstrByWidth(label, w - 4), px + w / 2, py + (h - 8) / 2, TEXT);
        hits.add(new Hit(px, py, w, h, action));
    }

    private void text(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(font, s, left + x, top + y, color);
    }

    private void preview(GuiGraphics g, int x, int y, int scale) {
        for (int j = 0; j < CustomCard.H; j++) {
            for (int i = 0; i < CustomCard.W; i++) {
                int c = card.pixels[j * CustomCard.W + i];
                g.fill(left + x + i * scale, top + y + j * scale, left + x + (i + 1) * scale, top + y + (j + 1) * scale,
                        (c >>> 24) == 0 ? 0xFF231A2E : c);
            }
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        hits.clear();
        renderBackground(g);
        g.fill(left, top, left + PW, top + PH, GOLD);
        g.fill(left + 2, top + 2, left + PW - 2, top + PH - 2, 0xF8231A2E);

        String[] tabs = {"tab_info", "tab_power", "tab_draw"};
        for (int i = 0; i < 3; i++) {
            int n = i;
            button(g, 8 + i * 100, 7, 96, 18, tr(tabs[i]), tab == i, mx, my, () -> { tab = n; rebuildWidgets(); });
        }

        if (tab == 0) info(g, mx, my);
        else if (tab == 1) powers(g, mx, my);
        else draw(g, mx, my);

        text(g, status.isEmpty() && dirty ? tr("unsaved") : status, 8, 197, 0xFFFFC850);
        boolean saved = Cards.all().containsKey(card.id);
        button(g, 8, 208, 96, 18, tr("save"), false, mx, my, () -> {
            Network.sendEdit(0, card);
            dirty = false;
            status = tr("saving");
        });
        if (saved) {
            button(g, 108, 208, 96, 18, tr("give"), false, mx, my, () -> {
                Network.sendEdit(2, card);
                status = tr(dirty ? "given_old" : "given");
            });
            button(g, 208, 208, 96, 18, tr(confirm.equals("delete") ? "confirm" : "delete"), false, mx, my, () -> {
                if (!confirm.equals("delete")) { confirm = "delete"; return; }
                Network.sendEdit(1, card);
                open(blank());
            });
        }
        super.render(g, mx, my, partial);
    }

    private void open(CustomCard next) {
        card = next;
        undo.clear();
        dirty = false;
        confirm = "";
        status = "";
        rebuildWidgets();
    }

    /** ถ้ายังไม่บันทึก ต้องกดซ้ำเพื่อทิ้งงาน */
    private void select(String key, CustomCard next) {
        if (dirty && !confirm.equals(key)) {
            confirm = key;
            status = tr("discard");
            return;
        }
        open(next);
    }

    private void info(GuiGraphics g, int mx, int my) {
        button(g, 8, 32, 106, 16, tr("new"), false, mx, my, () -> select("new", blank()));
        List<CustomCard> list = new ArrayList<>(Cards.all().values());
        cardScroll = Math.max(0, Math.min(cardScroll, list.size() - ROWS));
        for (int i = 0; i < ROWS && i + cardScroll < list.size(); i++) {
            CustomCard c = list.get(i + cardScroll);
            button(g, 8, 52 + i * 17, 106, 16, c.name, c.id.equals(card.id), mx, my,
                    () -> select(c.id, CustomCard.load(c.save())));
        }
        if (list.isEmpty()) text(g, tr("empty"), 10, 56, DIM);

        text(g, tr("name"), 124, 35, TEXT);
        text(g, tr("rarity"), 124, 68, TEXT);
        String[] rarity = {"Common", "Rare", "Epic", "Legendary"};
        button(g, 124, 78, 100, 16, rarity[card.rarityType().ordinal()], false, mx, my, () -> {
            card.rarity = (card.rarity + 1) % 4;
            dirty = true;
        });
        g.fill(left + 226, top + 78, left + 230, top + 94, card.rarityType().color);
        text(g, tr("weight"), 124, 99, TEXT);
        text(g, tr("weight_hint"), 124, 130, DIM);
        preview(g, 236, 36, 3);
        text(g, tr("powers") + " " + card.powers.size(), 236, 138, DIM);
    }

    private List<Entry> entries() {
        List<Entry> out = new ArrayList<>();
        String q = search.toLowerCase(Locale.ROOT);
        if (pickEffect) {
            for (MobEffect e : ForgeRegistries.MOB_EFFECTS.getValues()) {
                if (!e.isInstantenous()) add(out, q, String.valueOf(ForgeRegistries.MOB_EFFECTS.getKey(e)), e.getDisplayName().getString());
            }
        } else {
            for (Attribute a : ForgeRegistries.ATTRIBUTES.getValues()) {
                if (minecraft.player.getAttribute(a) != null)
                    add(out, q, String.valueOf(ForgeRegistries.ATTRIBUTES.getKey(a)), Component.translatable(a.getDescriptionId()).getString());
            }
        }
        out.sort((a, b) -> a.name().compareTo(b.name()));
        return out;
    }

    private static void add(List<Entry> out, String q, String id, String name) {
        if (q.isEmpty() || id.contains(q) || name.toLowerCase(Locale.ROOT).contains(q)) out.add(new Entry(id, name));
    }

    private void powers(GuiGraphics g, int mx, int my) {
        button(g, 8, 30, 58, 16, "Attribute", !pickEffect, mx, my, () -> { pickEffect = false; powerScroll = 0; });
        button(g, 68, 30, 58, 16, "Effect", pickEffect, mx, my, () -> { pickEffect = true; powerScroll = 0; });
        List<Entry> list = entries();
        powerScroll = Math.max(0, Math.min(powerScroll, list.size() - ROWS + 1));
        for (int i = 0; i < ROWS - 1 && i + powerScroll < list.size(); i++) {
            Entry e = list.get(i + powerScroll);
            button(g, 8, 70 + i * 17, 118, 16, e.name(), false, mx, my, () -> {
                if (card.powers.size() >= CustomCard.MAX_POWERS) { status = tr("full"); return; }
                CustomCard.Power p = new CustomCard.Power();
                p.effect = pickEffect;
                p.id = e.id();
                card.powers.add(p);
                dirty = true;
            });
        }

        text(g, tr("selected"), 134, 32, TEXT);
        if (card.powers.isEmpty()) text(g, tr("pick_hint"), 134, 48, DIM);
        for (int i = 0; i < card.powers.size(); i++) {
            CustomCard.Power p = card.powers.get(i);
            int y = 44 + i * 25;
            String line = CustomCardItem.describe(p).getString();
            text(g, font.plainSubstrByWidth(line, 170), 134, y, !p.effect && p.amount < 0 ? 0xFFFF7070 : 0xFF80E080);
            button(g, 134, y + 10, 20, 13, "-", false, mx, my, () -> change(p, -1));
            button(g, 156, y + 10, 20, 13, "+", false, mx, my, () -> change(p, 1));
            if (!p.effect)
                button(g, 178, y + 10, 44, 13, tr(p.percent ? "percent" : "flat"), false, mx, my, () -> {
                    p.percent = !p.percent;
                    p.amount = p.percent ? 10 : 1;
                    dirty = true;
                });
            button(g, 284, y + 10, 20, 13, "X", false, mx, my, () -> { card.powers.remove(p); dirty = true; });
        }
    }

    private void change(CustomCard.Power p, int dir) {
        double step = p.effect ? 1 : p.percent ? 5 : hasShiftDown() ? 0.1 : 1;
        double v = Math.round((p.amount + dir * step) * 10) / 10.0;
        if (p.effect) v = Math.max(1, Math.min(10, v));
        else v = Math.max(p.percent ? -90 : -1000, Math.min(1000, v));
        p.amount = v;
        dirty = true;
    }

    private void draw(GuiGraphics g, int mx, int my) {
        preview(g, 10, 31, CELL);
        for (int i = 0; i <= CustomCard.W; i += 4)
            g.fill(left + 10 + i * CELL, top + 31, left + 11 + i * CELL, top + 31 + CustomCard.H * CELL, 0x30FFFFFF);
        for (int j = 0; j <= CustomCard.H; j += 4)
            g.fill(left + 10, top + 31 + j * CELL, left + 10 + CustomCard.W * CELL, top + 32 + j * CELL, 0x30FFFFFF);

        String[] tools = {"brush", "eraser", "fill", "pick"};
        for (int i = 0; i < 4; i++) {
            int n = i;
            button(g, 138, 31 + i * 18, 52, 16, tr(tools[i]), tool == i, mx, my, () -> tool = n);
        }
        button(g, 138, 105, 52, 16, tr("mirror"), mirror, mx, my, () -> mirror = !mirror);
        button(g, 138, 123, 52, 16, tr("undo"), false, mx, my, () -> {
            if (!undo.isEmpty()) { card.pixels = undo.pop(); dirty = true; }
        });
        button(g, 138, 141, 52, 16, tr("reset"), false, mx, my, () -> { remember(); template(card); dirty = true; });

        for (int i = 0; i < PALETTE.length; i++) {
            int c = PALETTE[i];
            int x = left + 196 + (i % 4) * 14, y = top + 31 + (i / 4) * 14;
            g.fill(x, y, x + 13, y + 13, c == color ? 0xFFFFFFFF : 0xFF000000);
            g.fill(x + 2, y + 2, x + 11, y + 11, c);
            hits.add(new Hit(x, y, 13, 13, () -> { color = c; if (tool == 1 || tool == 3) tool = 0; rebuildWidgets(); }));
        }
        g.fill(left + 196, top + 106, left + 251, top + 122, color);
        text(g, "#", 130, 174, TEXT);
        preview(g, 256, 31, 2);
    }

    // ---------- เมาส์ ----------

    private void remember() {
        undo.push(card.pixels.clone());
        if (undo.size() > 30) undo.removeLast();
    }

    private int cellX(double mx) { return (int) Math.floor((mx - left - 10) / CELL); }
    private int cellY(double my) { return (int) Math.floor((my - top - 31) / CELL); }
    private static boolean inside(int x, int y) { return x >= 0 && y >= 0 && x < CustomCard.W && y < CustomCard.H; }

    private void paint(int x, int y) {
        int c = tool == 1 ? 0 : color;
        card.pixels[y * CustomCard.W + x] = c;
        if (mirror) card.pixels[y * CustomCard.W + (CustomCard.W - 1 - x)] = c;
        dirty = true;
    }

    private void flood(int x, int y, int from) {
        if (!inside(x, y) || from == color || card.pixels[y * CustomCard.W + x] != from) return;
        card.pixels[y * CustomCard.W + x] = color;
        flood(x + 1, y, from);
        flood(x - 1, y, from);
        flood(x, y + 1, from);
        flood(x, y - 1, from);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        int x = cellX(mx), y = cellY(my);
        if (tab == 2 && inside(x, y)) {
            int under = card.pixels[y * CustomCard.W + x];
            if (tool == 3) {
                if ((under >>> 24) != 0) { color = under; tool = 0; rebuildWidgets(); }
            } else {
                remember();
                if (tool == 2) { flood(x, y, under); dirty = true; }
                else { paint(x, y); painting = true; }
            }
            return true;
        }
        for (Hit h : new ArrayList<>(hits)) {
            if (mx >= h.x() && mx < h.x() + h.w() && my >= h.y() && my < h.y() + h.h()) {
                String before = confirm;
                h.action().run();
                if (confirm.equals(before)) confirm = "";
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (painting) {
            int x = cellX(mx), y = cellY(my);
            if (inside(x, y)) paint(x, y);
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        painting = false;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (tab == 0) cardScroll -= (int) Math.signum(delta);
        if (tab == 1) powerScroll -= (int) Math.signum(delta);
        return true;
    }
}
