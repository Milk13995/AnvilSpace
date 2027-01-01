package com.milk.anvilplus.client;

import com.milk.anvilplus.AnvilPlus;
import com.milk.anvilplus.CannonFlash;
import com.milk.anvilplus.PearlCannonItem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@EventBusSubscriber(modid = AnvilPlus.MODID, value = Dist.CLIENT)
public final class CannonEffects {
    private static final ResourceLocation PEARL = ResourceLocation.withDefaultNamespace("textures/item/ender_pearl.png");
    private static final ResourceLocation CHARGE_BAR = ResourceLocation.fromNamespaceAndPath(
            AnvilPlus.MODID, "textures/gui/pearl_cannon_charge.png");
    private static final int BAR_WIDTH = 81, BAR_HEIGHT = 9, ATLAS_HEIGHT = BAR_HEIGHT * 3;
    private record Arc(ClientLevel level, long tick, Vec3 from, Vec3 to) {}
    private static final List<Arc> arcs = new ArrayList<>();

    @SubscribeEvent
    public static void charge(RenderGuiEvent.Post event) {
        var mc = Minecraft.getInstance();
        var p = mc.player;
        if (mc.options.hideGui || p == null || !p.isUsingItem()
                || !(p.getUseItem().getItem() instanceof PearlCannonItem)) return;
        var g = event.getGuiGraphics();
        int x = g.guiWidth()/2 - BAR_WIDTH/2;
        int y = mc.options.getCameraType().isFirstPerson() ? g.guiHeight()/2 + 8 : Math.max(3, g.guiHeight()/2 - 43);
        float age = p.getTicksUsingItem() + event.getPartialTick().getGameTimeDeltaPartialTick(true);
        float progress = Math.min(1f, age / PearlCannonItem.CHARGE_TICKS);
        // Atlas rows: empty housing, energy strip, fully charged housing with arrows.
        boolean ready = progress >= 1f;
        g.blit(CHARGE_BAR, x, y, 0, ready ? 2 * BAR_HEIGHT : 0,
                BAR_WIDTH, BAR_HEIGHT, BAR_WIDTH, ATLAS_HEIGHT);
        if (!ready) {
            int inset = 11;
            int width = Math.round((BAR_WIDTH - 2 * inset) * progress);
            if (width > 0) g.blit(CHARGE_BAR, x + inset, y, inset, BAR_HEIGHT, width, BAR_HEIGHT, BAR_WIDTH, ATLAS_HEIGHT);
        }
        pearl(g, x + BAR_WIDTH / 2, y + BAR_HEIGHT + 8, age, progress);
    }

    private static void pearl(GuiGraphics g, int x, int y, float age, float progress) {
        if (progress < 1) {
            double phase = Math.PI * (1.5 * progress + 3.5 * progress * progress);
            x += (int) Math.round(26 * Math.sin(phase) * Math.min(1, (1 - progress) * 5));
        } else {
            x += (int) Math.round(Math.sin(age * 2.3));
            y += (int) Math.round(Math.cos(age * 1.73) * 0.65);
            int pulse = (int) (20 + 12 * Math.cos(age * 0.6));
            for (int radius = 9; radius >= 5; radius--) {
                int color = radius == 5 ? 0xffc9ffff : (pulse + (9 - radius) * 15) << 24 | 0x24ffdf;
                int corner = radius / 2;
                g.fill(x - radius, y - corner, x + radius + 1, y + corner + 1, color);
                for (int i = 1; i <= radius - corner; i++) {
                    int w = radius - i;
                    g.fill(x - w, y - corner - i, x + w + 1, y - corner - i + 1, color);
                    g.fill(x - w, y + corner + i, x + w + 1, y + corner + i + 1, color);
                }
            }
            g.flush();
        }
        g.blit(PEARL, x - 5, y - 5, 11, 11, 0f, 0f, 16, 16, 16, 16);
    }

    public static void fire(CannonFlash flash) {
        var level = Minecraft.getInstance().level;
        var eye = new Vec3(flash.x(),flash.y(),flash.z());
        var ray = new Vec3(flash.ray());
        if (level == null || ray.lengthSqr() < 1) return;
        var dir = ray.normalize();
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        var shooter = level.getEntity(flash.shooter());
        Vec3 muzzle;
        if (shooter != null && camera.getEntity() == shooter && !camera.isDetached()) {
            // The cross product with world up is undefined for vertical launches.
            muzzle = camera.getPosition().add(new Vec3(camera.getLookVector()).scale(1.2))
                    .add(new Vec3(camera.getLeftVector()).scale(-0.18 * flash.side()))
                    .add(new Vec3(camera.getUpVector()).scale(-0.145));
        } else {
            var right = Vec3.directionFromRotation(0, shooter == null ? 0 : shooter.getYRot()).cross(new Vec3(0,1,0));
            muzzle = eye.add(dir.scale(0.85)).add(right.scale(0.25*flash.side())).add(0,-0.16,0);
        }
        arcs.add(new Arc(level,level.getGameTime(),muzzle,eye.add(ray)));
    }

    @SubscribeEvent
    public static void expire(ClientTickEvent.Post event) {
        var level = Minecraft.getInstance().level;
        arcs.removeIf(a -> a.level != level || level.getGameTime() - a.tick >= 6);
    }

    @SubscribeEvent
    public static void lightning(RenderLevelStageEvent event) {
        if (arcs.isEmpty() || event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        var mc = Minecraft.getInstance();
        var source = mc.renderBuffers().bufferSource();
        var vertices = source.getBuffer(RenderType.lightning());
        var camera = event.getCamera().getPosition();
        var matrix = event.getPoseStack().last().pose();
        for (Arc arc : arcs) {
            if (arc.level != mc.level) continue;
            long age = arc.level.getGameTime() - arc.tick;
            var rng = new Random(arc.from.hashCode() * 31L + age);
            Vec3 start = arc.from.subtract(camera), end = arc.to.subtract(camera);
            Vec3 last = start;
            float power = 1 - age / 6f;
            for (int i=1;i<=22;i++) {
                double t = i/22.0;
                double envelope = Math.sin(t*Math.PI);
                Vec3 next = start.lerp(end,t).add(jitter(rng, Math.sqrt(envelope)*0.53));
                segment(vertices,matrix,last,next,0.012f+0.017f*(float)envelope,power);
                if (i%4 == 0 && next.lengthSqr() > 9) {
                    Vec3 branch = next;
                    Vec3 delta = jitter(rng,0.42);
                    for (int j=0;j<4;j++) {
                        Vec3 tip = branch.add(delta).add(jitter(rng,0.19));
                        segment(vertices,matrix,branch,tip,0.014f,power*(4-j)/5);
                        branch = tip;
                    }
                }
                last = next;
            }
        }
        source.endBatch(RenderType.lightning());
    }

    private static Vec3 jitter(Random r, double size) {
        return new Vec3(r.nextDouble()*2-1,r.nextDouble()*2-1,r.nextDouble()*2-1).scale(size);
    }

    private static void segment(VertexConsumer v, Matrix4f matrix, Vec3 a, Vec3 b, float width, float power) {
        Vec3 edge = a.cross(b).normalize().scale(width);
        ribbon(v,matrix,a,b,edge.scale(3.5),0x1761cd,power*0.42f);
        ribbon(v,matrix,a,b,edge.scale(1.8),0x22dce9,power*0.68f);
        ribbon(v,matrix,a,b,edge,0xecffff,power);
    }

    static void ribbon(VertexConsumer v, Matrix4f matrix, Vec3 a, Vec3 b, Vec3 edge, int rgb, float alpha) {
        int color = ((int)(255*alpha)<<24) | rgb;
        for (Vec3 pos : new Vec3[]{a.add(edge), b.add(edge), b.subtract(edge), a.subtract(edge)})
            v.addVertex(matrix,(float)pos.x,(float)pos.y,(float)pos.z).setColor(color);
    }
}
