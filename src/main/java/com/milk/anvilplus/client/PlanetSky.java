package com.milk.anvilplus.client;

import com.milk.anvilplus.AnvilPlus;
import com.milk.anvilplus.PlanetTravel;
import com.milk.anvilplus.PlanetAtmosphere;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.util.Mth;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;
import dev.dubhe.anvilcraft.worldgen.MunSkyMath;
import dev.dubhe.anvilcraft.client.renderer.mun.MunSurfaceRenderer;
import org.joml.Vector3f;

import java.io.IOException;

@EventBusSubscriber(modid = AnvilPlus.MODID, value = Dist.CLIENT)
public final class PlanetSky extends DimensionSpecialEffects {
    private static ShaderInstance ring;
    public static final MunSkyMath.Vector SUN = new MunSkyMath.Vector(0.52, 0.23, 1.0)
            .scale(1 / Math.sqrt(0.52 * 0.52 + 0.23 * 0.23 + 1));

    public static boolean active() {
        var level = Minecraft.getInstance().level;
        return level != null && level.effects() instanceof PlanetSky;
    }

    @SubscribeEvent
    public static void unload(net.neoforged.neoforge.event.level.LevelEvent.Unload event) {
        if (event.getLevel() instanceof ClientLevel level && level.effects() instanceof PlanetSky)
            MunSurfaceRenderer.clear();
    }

    private PlanetSky() {
        super(Float.NaN, false, SkyType.NORMAL, false, false);
    }

    @SubscribeEvent
    public static void effects(RegisterDimensionSpecialEffectsEvent event) {
        event.register(PlanetTravel.PLANET.location(), new PlanetSky());
    }

    @SubscribeEvent
    public static void shaders(RegisterShadersEvent event) {
        PlanetTint.reset();
        ring = null;
        try {
            var id = ResourceLocation.fromNamespaceAndPath(AnvilPlus.MODID, "orbital_ring");
            event.registerShader(new ShaderInstance(event.getResourceProvider(), id, DefaultVertexFormat.POSITION),
                    shader -> ring = shader);
        } catch (IOException | RuntimeException error) {
            AnvilPlus.LOGGER.error("Cannot load orbital ring, using the vanilla sky", error);
        }
    }

    @Override public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
        var level = Minecraft.getInstance().level;
        if (level == null) return color;
        return PlanetTint.horizon(PlanetAtmosphere.current(level.dimension().location()));
    }

    @Override public boolean isFoggyAt(int x, int z) { return false; }

    private static PlanetAtmosphere visibleAir(Camera camera) {
        var level = Minecraft.getInstance().level;
        if (level == null || !(level.effects() instanceof PlanetSky)
                || camera.getFluidInCamera() != FogType.NONE) return null;
        if (camera.getEntity() instanceof LivingEntity living
                && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS))) return null;
        var air = PlanetAtmosphere.current(level.dimension().location());
        return air.density() > 0 ? air : null;
    }

    @SubscribeEvent
    public static void terrainFog(ViewportEvent.RenderFog event) {
        if (event.getMode() != FogRenderer.FogMode.FOG_TERRAIN || event.getType() != FogType.NONE) return;
        var air = visibleAir(event.getCamera());
        if (air == null) return;
        float limit = event.getFarPlaneDistance();
        if (limit <= 0) return;
        float density = air.density();
        float start, end;
        // The sky shader reserves densities above one for the gas giant's lower cloud deck.
        if (density > 1) {
            float gas = Mth.clamp((density - 1.32f) / 0.30f, 0, 1);
            end = Math.min(limit, Mth.lerp(gas, 46f, 24f));
            start = Math.min(end * 0.2f, Mth.lerp(gas, 6f, 2f));
        } else {
            float thickness = Mth.clamp((density - 0.2f) / 0.8f, 0, 1);
            float clear = 1 - thickness;
            end = Math.min(limit, 58 + 310 * clear * clear);
            start = end * (0.11f + 0.74f * clear * clear);
        }
        event.setNearPlaneDistance(start);
        event.setFarPlaneDistance(end);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void fogColor(ViewportEvent.ComputeFogColor event) {
        var air = visibleAir(event.getCamera());
        if (air == null) return;
        var horizon = PlanetTint.horizon(air);
        float weight = Math.min(0.96f, 0.32f + 0.48f * air.density());
        event.setRed(Mth.lerp(weight, event.getRed(), (float) horizon.x));
        event.setGreen(Mth.lerp(weight, event.getGreen(), (float) horizon.y));
        event.setBlue(Mth.lerp(weight, event.getBlue(), (float) horizon.z));
    }

    @Override
    public void adjustLightmapColors(ClientLevel level, float partial, float darken, float flicker,
                                     float skyLight, int block, int sky, Vector3f color) {
        // Mun samples the bottom lightmap row as block light. Full white there
        // saturates every surface before the renderer can apply direct sunlight.
        if (MunSurfaceRenderer.usesTerrainShader()) {
            float emission = Mth.clamp(block * flicker / 15.0f, 0, 1);
            float ambient = 0.28f + sky / 15.0f * 0.22f;
            color.set(Mth.lerp(emission, ambient, 1.0f),
                    Mth.lerp(emission, ambient, 0.92f), Mth.lerp(emission, ambient, 0.80f));
        } else {
            color.set(1.0f);
        }
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partial, Matrix4f view, Camera camera,
                             Matrix4f projection, boolean foggy, Runnable setupFog) {
        if (ring == null) return false;
        if (foggy || camera.getFluidInCamera() != FogType.NONE) return true;
        if (camera.getEntity() instanceof LivingEntity living
                && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS))) return true;
        setupFog.run();
        var air = PlanetAtmosphere.current(level.dimension().location());
        Vec3 horizon = PlanetTint.horizon(air);
        ring.safeGetUniform("Horizon").set((float) horizon.x, (float) horizon.y, (float) horizon.z);
        ring.safeGetUniform("Theme").set((float) PlanetAtmosphere.theme(level.dimension().location()));
        ring.safeGetUniform("Climate").set(air.density(), air.clouds(), air.wind(), air.phase());
        // The sky is at infinity. Unproject directions in camera space, then rotate into world space.
        var rays = new Matrix4f().rotation(camera.rotation()).mul(new Matrix4f(projection).invert());
        ring.safeGetUniform("RayMatrix").set(rays);
        // Use the same observer coordinates as the solar lighting pass.
        Vec3 observer = camera.getEntity() == null ? camera.getPosition() : camera.getEntity().getPosition(partial);
        var sun = MunSkyMath.skyRotation(observer.x, observer.z).apply(SUN);
        ring.safeGetUniform("SunDirection").set((float) sun.x(), (float) sun.y(), (float) sun.z());
        // Clouds and atmospheric effects keep their own clock, independent of ring speed.
        ring.safeGetUniform("Orbit").set((Math.floorMod(ticks, 2400) + partial) / 2400.0f);
        var previous = RenderSystem.getShader();
        RenderSystem.depthMask(false);
        try {
            RenderSystem.setShader(() -> ring);
            var mesh = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION);
            mesh.addVertex(-1, -1, 0);
            mesh.addVertex(3, -1, 0);
            mesh.addVertex(-1, 3, 0);
            BufferUploader.drawWithShader(mesh.buildOrThrow());
        } finally {
            RenderSystem.depthMask(true);
            RenderSystem.setShader(() -> previous);
        }
        return true;
    }
}
