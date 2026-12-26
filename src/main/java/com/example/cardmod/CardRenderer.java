package com.example.cardmod;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/** วาดการ์ด 3D โดยใช้รูปที่ผู้เล่นวาดเป็นหน้าการ์ด */
public class CardRenderer extends BlockEntityWithoutLevelRenderer {
    private static final Map<String, ResourceLocation> CACHE = new HashMap<>();

    public CardRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    public static void clear() {
        CACHE.values().forEach(Minecraft.getInstance().getTextureManager()::release);
        CACHE.clear();
    }

    private static ResourceLocation base(CardType type) {
        return new ResourceLocation(CardMod.MODID, "textures/item/" + type.id() + ".png");
    }

    private static ResourceLocation texture(CustomCard card) {
        return CACHE.computeIfAbsent(card.id, id -> {
            try (InputStream in = Minecraft.getInstance().getResourceManager().open(base(card.rarityType()))) {
                NativeImage image = NativeImage.read(in);
                for (int y = 0; y < CustomCard.H; y++) {
                    for (int x = 0; x < CustomCard.W; x++) {
                        int c = card.pixels[y * CustomCard.W + x];
                        if ((c >>> 24) == 0) c = 0xFF231A2E;
                        // NativeImage ใช้ลำดับสี ABGR
                        image.setPixelRGBA(x, y, (c & 0xFF00FF00) | ((c & 0xFF) << 16) | ((c >> 16) & 0xFF));
                    }
                }
                return Minecraft.getInstance().getTextureManager().register("cardmod_" + id, new DynamicTexture(image));
            } catch (Exception e) {
                return base(card.rarityType());
            }
        });
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        CustomCard card = CustomCardItem.data(stack);
        ResourceLocation tex = card == null ? base(CardType.RUNNER) : texture(card);
        VertexConsumer v = buffers.getBuffer(RenderType.entityCutout(tex));
        float[] edge = {48, 0, 56, 8};
        box(pose, v, 2, 0, 7.6F, 14, 16, 8.4F, new float[]{0, 0, 24, 32}, new float[]{24, 0, 48, 32}, edge, light, overlay);
        pose.pushPose();
        pose.translate(0.5F, 15.4F / 16F, 0.5F);
        pose.mulPose(Axis.ZP.rotationDegrees(45));
        float[] gem = {56, 0, 64, 8};
        box(pose, v, -0.8F, -0.8F, -0.8F, 0.8F, 0.8F, 0.8F, gem, gem, gem, light, overlay);
        pose.popPose();
    }

    private static void box(PoseStack pose, VertexConsumer v, float x0, float y0, float z0, float x1, float y1, float z1,
                            float[] front, float[] back, float[] side, int light, int overlay) {
        x0 /= 16; y0 /= 16; z0 /= 16; x1 /= 16; y1 /= 16; z1 /= 16;
        quad(pose, v, front, 0, 0, 1, light, overlay, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1);
        quad(pose, v, back, 0, 0, -1, light, overlay, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0);
        quad(pose, v, side, 1, 0, 0, light, overlay, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0);
        quad(pose, v, side, -1, 0, 0, light, overlay, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1);
        quad(pose, v, side, 0, 1, 0, light, overlay, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        quad(pose, v, side, 0, -1, 0, light, overlay, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1);
    }

    // มุม: ซ้ายบน, ซ้ายล่าง, ขวาล่าง, ขวาบน
    private static void quad(PoseStack pose, VertexConsumer v, float[] uv, float nx, float ny, float nz,
                             int light, int overlay, float... p) {
        float[] u = {uv[0], uv[0], uv[2], uv[2]};
        float[] t = {uv[1], uv[3], uv[3], uv[1]};
        for (int i = 0; i < 4; i++) {
            v.vertex(pose.last().pose(), p[i * 3], p[i * 3 + 1], p[i * 3 + 2]).color(255, 255, 255, 255)
                    .uv(u[i] / 64F, t[i] / 64F).overlayCoords(overlay).uv2(light)
                    .normal(pose.last().normal(), nx, ny, nz).endVertex();
        }
    }
}
