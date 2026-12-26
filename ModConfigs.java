package com.example.cardmod;

import net.minecraftforge.common.ForgeConfigSpec;
import java.util.EnumMap;
import java.util.Locale;

public class ModConfigs {
    public static final ForgeConfigSpec COMMON;
    public static final ForgeConfigSpec CLIENT;
    public static final EnumMap<CardType, ForgeConfigSpec.IntValue> WEIGHTS = new EnumMap<>(CardType.class);
    public static final ForgeConfigSpec.BooleanValue ANIMATION;

    static {
        ForgeConfigSpec.Builder common = new ForgeConfigSpec.Builder();
        common.comment("Draw weight: chance = weight / total weight. 0 = never").push("weights");
        for (CardType t : CardType.values()) {
            WEIGHTS.put(t, common.defineInRange(t.name().toLowerCase(Locale.ROOT), t.defaultWeight, 0, 100000));
        }
        common.pop();
        COMMON = common.build();

        ForgeConfigSpec.Builder client = new ForgeConfigSpec.Builder();
        ANIMATION = client.define("showDrawAnimation", true);
        CLIENT = client.build();
    }
}
