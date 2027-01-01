package com.milk.anvilplus.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.milk.anvilplus.client.PlanetSky;
import dev.dubhe.anvilcraft.worldgen.MunSkyMath;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.List;

// Keep both the live lighting and the cached shadow projection at skyRotation(x,z)'s epoch.
@Mixin(targets = "dev.dubhe.anvilcraft.client.renderer.mun.MunSolarLighting", remap = false)
abstract class PlanetSolarMixin {
    @ModifyVariable(method = "update", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private long anvilPlus$fixedDay(long day) {
        return PlanetSky.active() ? 0L : day;
    }

    @ModifyVariable(method = "update", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private double anvilPlus$fixedFraction(double fraction) {
        return PlanetSky.active() ? 0.0 : fraction;
    }

    @ModifyExpressionValue(method = "update", at = @At(value = "INVOKE",
            target = "Ldev/dubhe/anvilcraft/worldgen/MunSkyMath;referenceSun(JD)Ldev/dubhe/anvilcraft/worldgen/MunSkyMath$Vector;"))
    private MunSkyMath.Vector anvilPlus$reference(MunSkyMath.Vector moon) {
        return PlanetSky.active() ? PlanetSky.SUN : moon;
    }

    @ModifyExpressionValue(method = "update", at = @At(value = "INVOKE",
            target = "Ldev/dubhe/anvilcraft/worldgen/MunSkyMath;solarOcclusion(JD)Ljava/util/List;"))
    private List<MunSkyMath.Vector> anvilPlus$noLunarEclipse(List<MunSkyMath.Vector> eclipse) {
        return PlanetSky.active() ? List.of() : eclipse;
    }
}
