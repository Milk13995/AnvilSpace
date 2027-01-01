package com.milk.anvilplus.mixin;

import com.milk.anvilplus.registry.ModItems;
import dev.dubhe.anvilcraft.util.AccelerateManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Run after AnvilCraft installs its RETURN hook so this early return bypasses dimension scaling.
@Mixin(value = Entity.class, priority = 1500)
abstract class GravityAmuletMixin {
    @Inject(method = "getGravity", at = @At("HEAD"), cancellable = true)
    private void anvilPlus$normalGravity(CallbackInfoReturnable<Double> cir) {
        if ((Object) this instanceof Player player && !player.isNoGravity()) {
            var gravity = player.getAttribute(Attributes.GRAVITY);
            if (gravity != null && gravity.hasModifier(ModItems.NORMAL_GRAVITY)
                    && !AccelerateManager.isControlledByRing(player)) {
                cir.setReturnValue(Attributes.GRAVITY.value().getDefaultValue());
            }
        }
    }
}
