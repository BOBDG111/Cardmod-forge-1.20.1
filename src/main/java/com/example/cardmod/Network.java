package com.example.cardmod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.Optional;

public class Network {
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(CardMod.MODID, "main"), () -> "2", "2"::equals, "2"::equals);
    private static final int MAX_CARDS = 100;

    public record Draw(ItemStack card) {}
    public record Sync(CompoundTag cards, boolean open) {}
    /** action: 0 = บันทึก, 1 = ลบ, 2 = รับการ์ด (OP เท่านั้น) */
    public record Edit(int action, CompoundTag card) {}

    public static void register() {
        CHANNEL.registerMessage(0, Draw.class,
                (msg, buf) -> buf.writeItem(msg.card()),
                buf -> new Draw(buf.readItem()),
                (msg, ctx) -> {
                    ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                            () -> () -> DrawAnimation.start(msg.card())));
                    ctx.get().setPacketHandled(true);
                },
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(1, Sync.class,
                (msg, buf) -> { buf.writeNbt(msg.cards()); buf.writeBoolean(msg.open()); },
                buf -> new Sync(buf.readNbt(), buf.readBoolean()),
                (msg, ctx) -> {
                    ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                            () -> () -> ClientHandlers.sync(msg)));
                    ctx.get().setPacketHandled(true);
                },
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(2, Edit.class,
                (msg, buf) -> { buf.writeVarInt(msg.action()); buf.writeNbt(msg.card()); },
                buf -> new Edit(buf.readVarInt(), buf.readNbt()),
                (msg, ctx) -> {
                    ServerPlayer player = ctx.get().getSender();
                    ctx.get().enqueueWork(() -> handleEdit(player, msg));
                    ctx.get().setPacketHandled(true);
                },
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    private static void handleEdit(ServerPlayer player, Edit msg) {
        if (player == null || !player.hasPermissions(2) || msg.card() == null) return;
        CustomCard card = CustomCard.load(msg.card());
        if (!card.id.matches("[a-f0-9]{12}")) return;
        CardLibrary lib = CardLibrary.get(player.server);

        if (msg.action() == 2) {
            if (lib.cards.containsKey(card.id)) {
                ItemStack stack = CustomCardItem.create(card.id);
                if (!player.getInventory().add(stack)) player.drop(stack, false);
            }
            return;
        }
        if (msg.action() == 1) {
            lib.cards.remove(card.id);
        } else {
            if (!lib.cards.containsKey(card.id) && lib.cards.size() >= MAX_CARDS) return;
            card.name = card.name.length() > 32 ? card.name.substring(0, 32) : card.name;
            if (card.name.isBlank()) card.name = "Card";
            card.weight = Math.max(0, Math.min(100000, card.weight));
            card.powers.removeIf(p -> !valid(p));
            lib.cards.put(card.id, card);
        }
        lib.setDirty();
        broadcast(player.server);
        player.sendSystemMessage(Component.translatable(msg.action() == 1 ? "message.cardmod.deleted" : "message.cardmod.saved"));
    }

    private static boolean valid(CustomCard.Power p) {
        ResourceLocation key = ResourceLocation.tryParse(p.id);
        if (key == null || !Double.isFinite(p.amount)) return false;
        if (p.effect) {
            p.amount = Math.max(1, Math.min(10, Math.floor(p.amount)));
            return ForgeRegistries.MOB_EFFECTS.containsKey(key);
        }
        p.amount = Math.max(p.percent ? -90 : -1000, Math.min(1000, p.amount));
        return ForgeRegistries.ATTRIBUTES.containsKey(key);
    }

    public static void broadcast(MinecraftServer server) {
        CardLibrary lib = CardLibrary.get(server);
        Cards.set(lib.cards);
        CHANNEL.send(PacketDistributor.ALL.noArg(), new Sync(Cards.write(lib.cards), false));
    }

    public static void sendCards(ServerPlayer player, boolean open) {
        CardLibrary lib = CardLibrary.get(player.server);
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Sync(Cards.write(lib.cards), open));
    }

    public static void sendDraw(ServerPlayer player, ItemStack card) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Draw(card));
    }

    public static void sendEdit(int action, CustomCard card) {
        CHANNEL.sendToServer(new Edit(action, card.save()));
    }
}
