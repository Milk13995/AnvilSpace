package com.milk.anvilplus.mixin;

import com.milk.anvilplus.ResourcePlanet;
import dev.dubhe.anvilcraft.client.event.LargeBlockPlacePreviewEventListener;
import dev.dubhe.anvilcraft.client.gui.screen.CelestialForgingAnvilScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CelestialForgingAnvilScreen.class, remap = false)
abstract class ResourceSearchScreenMixin {
    @Shadow private boolean missingAmplifierBlocked;

    // Use the same missing-structure message and build preview as AnvilCraft's star search.
    @Inject(method = "performSearch", at = @At(value = "FIELD", shift = At.Shift.AFTER,
            target = "Ldev/dubhe/anvilcraft/client/gui/screen/CelestialForgingAnvilScreen;missingAmplifierBlocked:Z"),
            cancellable = true)
    private void anvilPlus$previewAmplifier(CallbackInfo ci) {
        var owner = ((CelestialForgingAnvilScreen) (Object) this).getMenu().getBlockEntity();
        if (ResourcePlanet.amplified(owner) || ResourcePlanet.recipe(owner) == null) return;
        missingAmplifierBlocked = true;
        LargeBlockPlacePreviewEventListener.offerMissingAmplifierAnvil(owner.getBlockPos());
        ci.cancel();
    }
}
