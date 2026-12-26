package com.example.cardmod;

import net.minecraft.ChatFormatting;
import java.util.Locale;

/** เพิ่มการ์ดใหม่: เพิ่มบรรทัดที่นี่ + model, texture, lang และใส่ผลใน CardEffects */
public enum CardType {
    RUNNER(60, ChatFormatting.WHITE, 0xFFCCCCCC),
    BERSERKER(25, ChatFormatting.AQUA, 0xFF3FA9F5),
    VAMPIRE(12, ChatFormatting.LIGHT_PURPLE, 0xFFB04CE0),
    PHOENIX(3, ChatFormatting.GOLD, 0xFFFFB000);

    public final int defaultWeight;
    public final ChatFormatting format;
    public final int color;

    CardType(int defaultWeight, ChatFormatting format, int color) {
        this.defaultWeight = defaultWeight;
        this.format = format;
        this.color = color;
    }

    public String id() { return "card_" + name().toLowerCase(Locale.ROOT); }
}
