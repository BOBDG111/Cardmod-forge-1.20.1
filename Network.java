package com.example.cardmod;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import java.util.Optional;

public class Network {
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(CardMod.MODID, "main"), () -> "1", "1"::equals, "1"::equals);

    public record Draw(CardType type) {}

    public static void register() {
        CHANNEL.registerMessage(0, Draw.class,
                (msg, buf) -> buf.writeEnum(msg.type()),
                buf -> new Draw(buf.readEnum(CardType.class)),
                (msg, ctx) -> {
                    ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                            () -> () -> DrawAnimation.start(msg.type())));
                    ctx.get().setPacketHandled(true);
                },
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void sendDraw(ServerPlayer player, CardType type) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Draw(type));
    }
}
