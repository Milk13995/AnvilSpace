package com.milk.anvilplus.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.milk.anvilplus.ResourcePlanet;
import dev.dubhe.anvilcraft.block.entity.celestial.SpecialCelestialBodyData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = SpecialCelestialBodyData.class, remap = false)
abstract class ResourceScaleMixin {
    // The renderer and the gravity controller share this scale. Keep size() and the save identity intact.
    @ModifyReturnValue(method = "bodyScale", at = @At("RETURN"))
    private float anvilPlus$compactResource(float scale) {
        return ResourcePlanet.matches((SpecialCelestialBodyData) (Object) this) ? scale * 0.75f : scale;
    }
}
