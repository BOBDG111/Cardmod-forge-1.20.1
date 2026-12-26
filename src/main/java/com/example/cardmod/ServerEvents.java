package com.example.cardmod;

import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import java.util.Map;

public class ServerEvents {
    @SubscribeEvent
    public void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("cardmod")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("create").executes(ctx -> {
                    Network.sendCards(ctx.getSource().getPlayerOrException(), true);
                    return 1;
                })));
    }

    @SubscribeEvent
    public void started(ServerStartedEvent e) {
        Cards.set(CardLibrary.get(e.getServer()).cards);
    }

    @SubscribeEvent
    public void stopped(ServerStoppedEvent e) {
        Cards.set(Map.of());
    }

    @SubscribeEvent
    public void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) Network.sendCards(p, false);
    }
}
