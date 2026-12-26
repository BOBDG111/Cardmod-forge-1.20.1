package com.example.cardmod;

import net.minecraft.client.Minecraft;

public class ClientHandlers {
    public static void sync(Network.Sync msg) {
        Cards.set(Cards.read(msg.cards()));
        CardRenderer.clear();
        if (msg.open()) Minecraft.getInstance().setScreen(new CardEditorScreen());
    }
}
