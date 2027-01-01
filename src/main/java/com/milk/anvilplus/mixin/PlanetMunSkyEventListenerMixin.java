package com.milk.anvilplus.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.milk.anvilplus.client.PlanetSky;
import dev.dubhe.anvilcraft.client.renderer.mun.MunSkyEventListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = MunSkyEventListener.class, remap = false)
abstract class PlanetMunSkyEventListenerMixin {
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE",
            target = "Ldev/dubhe/anvilcraft/client/renderer/mun/MunClientSky;isMun()Z"))
    private static boolean anvilPlus$includePlanets(boolean moon) {
        return moon || PlanetSky.active();
    }
}
