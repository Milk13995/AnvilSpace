package com.milk.anvilplus.client;

import com.milk.anvilplus.AnvilPlus;
import com.milk.anvilplus.PlanetAtmosphere;
import com.milk.anvilplus.ResourcePlanet;
import dev.dubhe.anvilcraft.block.entity.celestial.SpecialCelestialBodyData;
import dev.dubhe.anvilcraft.client.renderer.blockentity.celestial.CelestialBodyTextureBakery;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;

import java.util.function.IntBinaryOperator;

final class PlanetTint {
    private static PlanetAtmosphere last;
    private static Vec3 cached;

    static void reset() { last = null; }

    // Both the fog and the sky use this color. Sample only once per arrival or resource reload.
    static Vec3 horizon(PlanetAtmosphere sky) {
        if (last == sky) return cached;
        last = sky;
        cached = Vec3.fromRGB24(sky.horizon());
        try {
            Vec3 color = sample(sky);
            if (color != null) {
                double peak = Math.max(color.x, Math.max(color.y, color.z));
                double brightness = sky.density() == 0 ? 0.18 : 0.96;
                cached = color.scale(0.75 / Math.max(0.35, peak)).add(0.10, 0.10, 0.10)
                        .scale(brightness).lerp(cached, 0.12);
            }
        } catch (RuntimeException error) {
            AnvilPlus.LOGGER.warn("Using fallback sky color for {}", sky.dimension(), error);
        }
        return cached;
    }

    private static Vec3 sample(PlanetAtmosphere sky) {
        var body = PlanetAtmosphere.body(sky);
        if (body == null) return null;
        var mc = Minecraft.getInstance();
        if (body instanceof SpecialCelestialBodyData special && ResourcePlanet.matches(special)) {
            var planet = ResourcePlanet.restore(special);
            if (planet == null) return null;
            var state = planet.material();
            TextureAtlasSprite sprite;
            int tint;
            if (planet.ocean()) {
                var fluid = IClientFluidTypeExtensions.of(state.getFluidState().getType());
                var texture = fluid.getStillTexture();
                if (texture == null) return null;
                sprite = mc.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture);
                tint = fluid.getTintColor();
            } else {
                sprite = mc.getBlockRenderer().getBlockModel(state).getParticleIcon();
                tint = mc.getBlockColors().getColor(state, null, null, 0);
            }
            return average(sprite.contents().width(), sprite.contents().height(),
                    (x, y) -> sprite.getPixelRGBA(0, x, y), tint);
        }
        var texture = CelestialBodyTextureBakery.getOrBakeBody(body);
        if (texture == null || !(mc.getTextureManager().getTexture(texture) instanceof DynamicTexture dynamic)) return null;
        var pixels = dynamic.getPixels();
        return pixels == null ? null : average(pixels.getWidth(), pixels.getHeight(), pixels::getPixelRGBA, -1);
    }

    // NativeImage and atlas sprites expose ABGR pixels. Prefer colored pixels over white highlights.
    private static Vec3 average(int width, int height, IntBinaryOperator pixel, int tint) {
        double red = 0, green = 0, blue = 0, total = 0;
        int step = Math.max(1, Math.max(width, height) / 64);
        for (int y = 0; y < height; y += step) for (int x = 0; x < width; x += step) {
            int p = pixel.applyAsInt(x, y);
            double r = (p & 255) * (tint >> 16 & 255) / 65025.0;
            double g = (p >> 8 & 255) * (tint >> 8 & 255) / 65025.0;
            double b = (p >> 16 & 255) * (tint & 255) / 65025.0;
            double chroma = Math.max(r, Math.max(g,b)) - Math.min(r, Math.min(g,b));
            double weight = (p >>> 24) * (0.18 + chroma);
            red += r * weight;
            green += g * weight;
            blue += b * weight;
            total += weight;
        }
        return total == 0 ? null : new Vec3(red / total, green / total, blue / total);
    }
}
