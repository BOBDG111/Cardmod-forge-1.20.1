package com.example.cardmod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** รายการการ์ดที่สร้างเอง (ใช้ได้ทั้งฝั่ง client และ server) */
public class Cards {
    private static volatile Map<String, CustomCard> all = Collections.emptyMap();

    public static Map<String, CustomCard> all() { return all; }

    public static void set(Map<String, CustomCard> cards) {
        all = Collections.unmodifiableMap(new LinkedHashMap<>(cards));
    }

    public static CompoundTag write(Map<String, CustomCard> cards) {
        ListTag list = new ListTag();
        for (CustomCard c : cards.values()) list.add(c.save());
        CompoundTag tag = new CompoundTag();
        tag.put("cards", list);
        return tag;
    }

    public static Map<String, CustomCard> read(CompoundTag tag) {
        Map<String, CustomCard> map = new LinkedHashMap<>();
        ListTag list = tag.getList("cards", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CustomCard c = CustomCard.load(list.getCompound(i));
            map.put(c.id, c);
        }
        return map;
    }
}
