package com.example.cardmod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import java.util.ArrayList;
import java.util.List;

public class CustomCard {
    public static final int W = 24, H = 32, MAX_POWERS = 6;

    public static class Power {
        public boolean effect;   // true = เอฟเฟกต์, false = attribute
        public String id = "";
        public double amount = 1; // เอฟเฟกต์ = เลเวล
        public boolean percent;

        public Power copy() {
            Power p = new Power();
            p.effect = effect; p.id = id; p.amount = amount; p.percent = percent;
            return p;
        }
    }

    public String id = "";
    public String name = "";
    public int rarity = 0;
    public int weight = 10;
    public final List<Power> powers = new ArrayList<>();
    public int[] pixels = new int[W * H];

    public CardType rarityType() { return CardType.values()[Math.floorMod(rarity, CardType.values().length)]; }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id);
        tag.putString("name", name);
        tag.putInt("rarity", rarity);
        tag.putInt("weight", weight);
        tag.putIntArray("pixels", pixels);
        ListTag list = new ListTag();
        for (Power p : powers) {
            CompoundTag t = new CompoundTag();
            t.putBoolean("effect", p.effect);
            t.putString("id", p.id);
            t.putDouble("amount", p.amount);
            t.putBoolean("percent", p.percent);
            list.add(t);
        }
        tag.put("powers", list);
        return tag;
    }

    public static CustomCard load(CompoundTag tag) {
        CustomCard c = new CustomCard();
        c.id = tag.getString("id");
        c.name = tag.getString("name");
        c.rarity = tag.getInt("rarity");
        c.weight = tag.getInt("weight");
        int[] px = tag.getIntArray("pixels");
        if (px.length == W * H) c.pixels = px.clone();
        ListTag list = tag.getList("powers", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size() && i < MAX_POWERS; i++) {
            CompoundTag t = list.getCompound(i);
            Power p = new Power();
            p.effect = t.getBoolean("effect");
            p.id = t.getString("id");
            p.amount = t.getDouble("amount");
            p.percent = t.getBoolean("percent");
            c.powers.add(p);
        }
        return c;
    }
}
