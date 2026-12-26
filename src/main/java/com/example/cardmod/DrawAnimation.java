package com.example.cardmod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = CardMod.MODID, value = Dist.CLIENT)
public class DrawAnimation {
    private static final int LENGTH = 70;
    private static final int SPIN = 45;
    private static ItemStack result;
    private static int age;

    public static void start(ItemStack card) {
        if (!ModConfigs.ANIMATION.get()) return;
        result = card;
        age = 0;
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut e) {
        result = null;
        CardRenderer.clear();
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || result == null || mc.isPaused()) return;
        if (mc.player == null || ++age > LENGTH) {
            result = null;
            return;
        }
        double a = age * 0.4;
        mc.level.addParticle(ParticleTypes.END_ROD,
                mc.player.getX() + Math.cos(a) * 1.6, mc.player.getY() + 1.0, mc.player.getZ() + Math.sin(a) * 1.6,
                0, 0.03, 0);
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || result == null || mc.player == null) return;

        float t = age + e.getPartialTick();
        Vec3 cam = e.getCamera().getPosition();
        Vec3 center = mc.player.getPosition(e.getPartialTick()).add(0, 1.3, 0);
        MultiBufferSource.BufferSource buffer = mc.renderBuffers().bufferSource();
        CardType[] types = CardType.values();

        if (t < SPIN) {
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4 + t * 0.15;
                Vec3 pos = center.add(Math.cos(a) * 1.8, 0, Math.sin(a) * 1.8);
                draw(e.getPoseStack(), buffer, new ItemStack(ModRegistry.CARDS.get(types[i % types.length]).get()), pos.subtract(cam), (float) (90 - Math.toDegrees(a)), 0.7F);
            }
        } else {
            float p = Math.min(1F, (t - SPIN) / 10F);
            Vec3 look = mc.player.getViewVector(e.getPartialTick());
            Vec3 eye = mc.player.getEyePosition(e.getPartialTick());
            Vec3 pos = center.lerp(eye.add(look.scale(1.5)), p);
            draw(e.getPoseStack(), buffer, result, pos.subtract(cam), -mc.player.getViewYRot(e.getPartialTick()) + 180F, 0.4F + 0.4F * p);
        }
        buffer.endBatch();
    }

    private static void draw(PoseStack pose, MultiBufferSource buffer, ItemStack stack, Vec3 at, float yaw, float scale) {
        Minecraft mc = Minecraft.getInstance();
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.scale(scale, scale, scale);
        mc.getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED,
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose, buffer, mc.level, 0);
        pose.popPose();
    }
}
