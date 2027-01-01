package com.milk.anvilplus.client;

import com.milk.anvilplus.AnvilPlus;
import com.milk.anvilplus.PearlCannonItem;
import com.milk.anvilplus.registry.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

import java.util.Random;

@EventBusSubscriber(modid = AnvilPlus.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class CannonChargeRenderer {
    // Blockbench element ranges, muzzle to stock. Each collar has 16 cuboids, each with six faces.
    private static final int[] FIRST = {16, 0, 56, 72};
    private static final float[] Z = {-13, -5, 1, 9};

    @SubscribeEvent
    public static void register(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
                return entity.isUsingItem() && entity.getUsedItemHand() == hand
                        ? HumanoidModel.ArmPose.BOW_AND_ARROW : null;
            }
        }, ModItems.PEARL_CANNON.get());
    }

    public static boolean draw(ItemRenderer renderer, LivingEntity user, ItemStack stack, ItemDisplayContext context,
                               boolean left, PoseStack pose, MultiBufferSource buffers, Level level,
                               int light, int overlay, int seed) {
        boolean main = user.getUsedItemHand() == InteractionHand.MAIN_HAND;
        var activeArm = main ? user.getMainArm() : user.getMainArm().getOpposite();
        if (left != (activeArm == HumanoidArm.LEFT)) return false;
        var model = renderer.getModel(stack, level, user, seed);
        if (model.isCustomRenderer()) return false;
        var faces = model.getQuads(null, null, RandomSource.create(42));
        // Resource packs with a different mesh use the normal item renderer.
        if (faces.size() != 93 * 6) return false;
        float age = user.getTicksUsingItem() + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
        float ramp = Math.min(age, PearlCannonItem.CHARGE_TICKS);
        float power = ramp / PearlCannonItem.CHARGE_TICKS;
        float phase = 0.07f * age + 0.65f * power * (age - ramp * 0.5f);
        pose.pushPose();
        try {
            if (context.firstPerson()) {
                float settle = Math.min(1, ramp / 5);
                pose.translate((left ? -0.06f : 0.06f) * settle, -0.13f * settle, 0);
            }
            ClientHooks.handleCameraTransforms(pose, model, context, left);
            pose.translate(-0.5f, -0.5f, -0.5f);
            var buffer = ItemRenderer.getFoilBufferDirect(buffers, model.getRenderTypes(stack, true).get(0), true, stack.hasFoil());
            renderer.renderQuadList(pose, buffer, faces.subList(32 * 6, 56 * 6), stack, light, overlay);
            renderer.renderQuadList(pose, buffer, faces.subList(88 * 6, 93 * 6), stack, light, overlay);
            float[] centers = new float[4];
            for (int ring = 0; ring < 4; ring++) {
                float offset = (float) Math.sin(phase * 1.17 - ring * 1.6) * power * 0.62f;
                centers[ring] = Z[ring] + offset;
                pose.pushPose();
                pose.translate(0.5f, 0.25f, offset / 16);
                pose.mulPose(Axis.ZP.rotation((ring % 2 == 0 ? 1 : -1) * phase));
                pose.translate(-0.5f, -0.25f, 0);
                int start = FIRST[ring] * 6;
                renderer.renderQuadList(pose, buffer, faces.subList(start, start + 96), stack, light, overlay);
                pose.popPose();
            }
            if (power > 0.08f) arcs(pose, buffers, centers, phase, power, user.getTicksUsingItem(), left);
        } finally {
            pose.popPose();
        }
        return true;
    }

    private static void arcs(PoseStack pose, MultiBufferSource buffers, float[] z, float phase, float power, int tick, boolean left) {
        var vertices = buffers.getBuffer(RenderType.lightning());
        var matrix = pose.last().pose();
        var random = new Random(317L * (tick / 2));
        for (int i = 0; i < 3; i++) {
            int count = 1 + (int) (2 * power);
            for (int j = 0; j < count; j++) {
                // Keep one discharge on the visible upper shoulder even at low charge.
                double angle = (left ? 0.78 : 2.36) + 0.57 * Math.sin(phase + i)
                        + j * Math.PI * 2 / count + (random.nextDouble() - 0.5) * 0.42;
                Vec3 normal = new Vec3(Math.cos(angle), Math.sin(angle), 0);
                Vec3 tangent = new Vec3(-normal.y, normal.x, 0);
                Vec3 last = new Vec3(0.5, 0.25, z[i] / 16).add(normal.scale(0.31));
                for (int k = 1; k <= 7; k++) {
                    double t = k / 7.0;
                    double wave = Math.sin(t * Math.PI);
                    Vec3 next = new Vec3(0.5, 0.25, (z[i] + (z[i+1] - z[i]) * t) / 16)
                            .add(normal.scale(0.31 + wave * (0.015 + random.nextDouble() * 0.08)))
                            .add(tangent.scale(wave * (random.nextDouble() - 0.5) * 0.19));
                    Vec3 edge = tangent.scale(0.003 + power * 0.004);
                    CannonEffects.ribbon(vertices, matrix, last, next, edge.scale(3.5), 0x169bff, power * 0.35f);
                    CannonEffects.ribbon(vertices, matrix, last, next, edge, 0xbbffff, power);
                    CannonEffects.ribbon(vertices, matrix, last, next, normal.scale(0.005), 0xeaffff, power);
                    last = next;
                }
            }
        }
    }
}
