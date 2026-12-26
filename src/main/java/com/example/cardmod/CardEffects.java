package com.example.cardmod;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import java.util.EnumSet;
import java.util.UUID;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.nio.charset.StandardCharsets;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.registries.ForgeRegistries;

public class CardEffects {
    private static final UUID SPEED = UUID.fromString("7a1c0c1e-1111-4a5b-9c1d-000000000001");
    private static final UUID DAMAGE = UUID.fromString("7a1c0c1e-1111-4a5b-9c1d-000000000002");
    private static final UUID ARMOR = UUID.fromString("7a1c0c1e-1111-4a5b-9c1d-000000000003");
    private static final UUID HEALTH = UUID.fromString("7a1c0c1e-1111-4a5b-9c1d-000000000004");
    private static final String PHOENIX_TIME = "cardmod_phoenix_ready";

    /** ใช้สมุดเล่มแรกที่เจอในตัวผู้เล่น */
    private static EnumSet<CardType> active(Player player) {
        EnumSet<CardType> set = EnumSet.noneOf(CardType.class);
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.getItem() instanceof CardBookItem) {
                for (ItemStack card : CardBookItem.load(stack)) {
                    if (card.getItem() instanceof CardItem c) set.add(c.type);
                }
                break;
            }
        }
        return set;
    }

    @SubscribeEvent
    public void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 10 != 0) return;
        EnumSet<CardType> cards = active(p);

        modifier(p, Attributes.MOVEMENT_SPEED, SPEED, cards.contains(CardType.RUNNER), 0.2, AttributeModifier.Operation.MULTIPLY_TOTAL);
        modifier(p, Attributes.ATTACK_DAMAGE, DAMAGE, cards.contains(CardType.BERSERKER), 0.3, AttributeModifier.Operation.MULTIPLY_TOTAL);
        modifier(p, Attributes.ARMOR, ARMOR, cards.contains(CardType.BERSERKER), -0.3, AttributeModifier.Operation.MULTIPLY_TOTAL);
        modifier(p, Attributes.MAX_HEALTH, HEALTH, cards.contains(CardType.PHOENIX), -4.0, AttributeModifier.Operation.ADDITION);
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());

        custom(p);
        if (cards.contains(CardType.RUNNER)) p.causeFoodExhaustion(0.2F);
        if (cards.contains(CardType.VAMPIRE) && p.level().isDay() && !p.level().isRaining()
                && p.level().canSeeSky(p.blockPosition())) {
            p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0, true, false, true));
        }
    }

    /** ผลของการ์ดที่สร้างเอง */
    private static void custom(ServerPlayer p) {
        Map<UUID, CustomCard.Power> wanted = new HashMap<>();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack stack = p.getInventory().getItem(i);
            if (!(stack.getItem() instanceof CardBookItem)) continue;
            for (ItemStack item : CardBookItem.load(stack)) {
                CustomCard card = CustomCardItem.data(item);
                if (card == null) continue;
                for (int n = 0; n < card.powers.size(); n++)
                    wanted.put(UUID.nameUUIDFromBytes((card.id + ":" + n).getBytes(StandardCharsets.UTF_8)), card.powers.get(n));
            }
            break;
        }

        // ลบของเก่าที่ไม่ใช้แล้วหรือค่าเปลี่ยน
        for (Attribute attr : ForgeRegistries.ATTRIBUTES.getValues()) {
            AttributeInstance inst = p.getAttribute(attr);
            if (inst == null) continue;
            String key = String.valueOf(ForgeRegistries.ATTRIBUTES.getKey(attr));
            for (AttributeModifier m : new ArrayList<>(inst.getModifiers())) {
                if (!m.getName().equals("cardmod_custom")) continue;
                CustomCard.Power w = wanted.get(m.getId());
                if (w == null || w.effect || !w.id.equals(key) || m.getAmount() != value(w) || m.getOperation() != operation(w))
                    inst.removeModifier(m.getId());
            }
        }

        wanted.forEach((uuid, power) -> {
            ResourceLocation key = ResourceLocation.tryParse(power.id);
            if (key == null) return;
            if (power.effect) {
                MobEffect effect = ForgeRegistries.MOB_EFFECTS.getValue(key);
                if (effect == null) return;
                int time = effect == MobEffects.NIGHT_VISION ? 260 : 40;
                p.addEffect(new MobEffectInstance(effect, time, (int) power.amount - 1, true, false, true));
            } else {
                Attribute attr = ForgeRegistries.ATTRIBUTES.getValue(key);
                AttributeInstance inst = attr == null ? null : p.getAttribute(attr);
                if (inst != null && inst.getModifier(uuid) == null)
                    inst.addTransientModifier(new AttributeModifier(uuid, "cardmod_custom", value(power), operation(power)));
            }
        });
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    private static double value(CustomCard.Power p) { return p.percent ? p.amount / 100 : p.amount; }

    private static AttributeModifier.Operation operation(CustomCard.Power p) {
        return p.percent ? AttributeModifier.Operation.MULTIPLY_TOTAL : AttributeModifier.Operation.ADDITION;
    }

    private static void modifier(Player p, Attribute attr, UUID id, boolean on, double amount, AttributeModifier.Operation op) {
        AttributeInstance inst = p.getAttribute(attr);
        if (inst == null) return;
        if (!on) inst.removeModifier(id);
        else if (inst.getModifier(id) == null) inst.addTransientModifier(new AttributeModifier(id, "cardmod", amount, op));
    }

    @SubscribeEvent
    public void onDamage(LivingDamageEvent e) {
        if (e.getSource().getEntity() instanceof ServerPlayer p && e.getEntity() != p && active(p).contains(CardType.VAMPIRE)) {
            p.heal(Math.min(e.getAmount(), e.getEntity().getHealth()) * 0.2F);
        }
    }

    @SubscribeEvent
    public void onDeath(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !active(p).contains(CardType.PHOENIX)) return;
        long now = p.level().getGameTime();
        if (now < p.getPersistentData().getLong(PHOENIX_TIME)) return;
        p.getPersistentData().putLong(PHOENIX_TIME, now + 20 * 300);
        e.setCanceled(true);
        p.setHealth(p.getMaxHealth() / 2);
        p.clearFire();
        p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200));
        p.level().playSound(null, p.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
    }
}
