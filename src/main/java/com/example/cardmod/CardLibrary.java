package com.example.cardmod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.LinkedHashMap;
import java.util.Map;

/** บันทึกการ์ดไว้กับโลก */
public class CardLibrary extends SavedData {
    public final Map<String, CustomCard> cards = new LinkedHashMap<>();

    public static CardLibrary get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(CardLibrary::load, CardLibrary::new, "cardmod_cards");
    }

    private static CardLibrary load(CompoundTag tag) {
        CardLibrary lib = new CardLibrary();
        lib.cards.putAll(Cards.read(tag));
        return lib;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.merge(Cards.write(cards));
        return tag;
    }
}
