package com.milk.anvilplus.client;

import com.milk.anvilplus.AnvilPlus;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSourceType;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceMetadata;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterSpriteSourceTypesEvent;

import java.io.IOException;

/** Composite the mineral veins once at atlas load. No extra geometry or coplanar faces. */
@EventBusSubscriber(modid = AnvilPlus.MODID, value = Dist.CLIENT)
public final class ThermalRockSprites implements SpriteSource {
    private static final SpriteSourceType TYPE = new SpriteSourceType(MapCodec.unit(new ThermalRockSprites()));

    @SubscribeEvent
    public static void register(RegisterSpriteSourceTypesEvent event) {
        event.register(ResourceLocation.fromNamespaceAndPath(AnvilPlus.MODID, "thermal_rock"), TYPE);
    }

    @Override public SpriteSourceType type() { return TYPE; }

    @Override public void run(ResourceManager manager, Output output) {
        for (String name : new String[]{"frosted_deepslate", "frosted_deepslate_top",
                "scorching_deepslate", "scorching_deepslate_top", "frosted_deepslate_rim", "scorching_deepslate_rim"}) {
            var base = ResourceLocation.withDefaultNamespace(name.endsWith("_top")
                    ? "textures/block/deepslate_top.png" : "textures/block/deepslate.png");
            var id = ResourceLocation.fromNamespaceAndPath(AnvilPlus.MODID, "block/" + name);
            var mask = id.withPath("textures/veins/" + name + ".png");
            var fallback = manager.getResource(TEXTURE_ID_CONVERTER.idToFile(id));
            var overlay = manager.getResource(mask);
            if (fallback.isEmpty() || overlay.isEmpty()
                    || !fallback.get().sourcePackId().equals(overlay.get().sourcePackId()))
                continue;
            output.add(id, loader -> {
                try (var in = manager.open(base); var layer = manager.open(mask);
                     var rock = NativeImage.read(in); var veins = NativeImage.read(layer)) {
                    int size = rock.getWidth();
                    if (rock.getHeight() != size) throw new IOException("Animated deepslate");
                    var pixels = new NativeImage(size,size,false);
                    for (int y=0; y<size; y++) for (int x=0; x<size; x++) {
                        int pixel = veins.getPixelRGBA(x*veins.getWidth()/size, y*veins.getHeight()/size);
                        pixels.setPixelRGBA(x,y,(pixel >>> 24) == 0 ? rock.getPixelRGBA(x,y) : pixel);
                    }
                    return new SpriteContents(id, new FrameSize(size,size), pixels, ResourceMetadata.EMPTY);
                } catch (IOException ex) {
                    AnvilPlus.LOGGER.warn("Using fallback texture for {}", id, ex);
                    return loader.loadSprite(id, fallback.get());
                }
            });
        }
    }
}
