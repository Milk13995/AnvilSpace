package com.milk.anvilplus.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.milk.anvilplus.client.PlanetSky;
import dev.dubhe.anvilcraft.client.renderer.OverworldLikeOrbitalSkyRenderer;
import dev.dubhe.anvilcraft.worldgen.OverworldLikeOrbitMath.RingPose;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = OverworldLikeOrbitalSkyRenderer.class, remap = false)
abstract class PlanetOrbitalRingMixin {
    private static final int SPIN_MULTIPLIER = 4;

    // Use the native void-planet branch only in this sky pass, never in travel or world state.
    @ModifyExpressionValue(method = "render", at = @At(value = "FIELD",
            target = "Ldev/dubhe/anvilcraft/block/entity/celestial/CelestialTravelManager;VOID_PLANET_LEVEL:Lnet/minecraft/resources/ResourceKey;"))
    private static ResourceKey<Level> anvilPlus$ringDimension(ResourceKey<Level> original) {
        var level = Minecraft.getInstance().level;
        return level != null && level.effects() instanceof PlanetSky ? level.dimension() : original;
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Ldev/dubhe/anvilcraft/worldgen/OverworldLikeOrbitMath;ringPose(IJFJJ)"
                    + "Ldev/dubhe/anvilcraft/worldgen/OverworldLikeOrbitMath$RingPose;"))
    private static RingPose anvilPlus$spin(int ring, long time, float partial, long epoch, long seed,
                                          Operation<RingPose> original) {
        if (PlanetSky.active()) {
            // Keep whole ticks separate so long-running worlds retain smooth sub-tick motion.
            float fraction = partial * SPIN_MULTIPLIER;
            int extraTicks = (int) Math.floor(fraction);
            time = epoch + (time - epoch) * SPIN_MULTIPLIER + extraTicks;
            partial = fraction - extraTicks;
        }
        return original.call(ring, time, partial, epoch, seed);
    }
}
