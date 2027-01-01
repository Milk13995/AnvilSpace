package com.milk.anvilplus.mixin;

import com.milk.anvilplus.PearlCannonItem;
import com.milk.anvilplus.client.CannonChargeRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemRenderer.class)
abstract class CannonItemRendererMixin {
    @Inject(method = "renderStatic(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/level/Level;III)V",
            at = @At("HEAD"), cancellable = true)
    private void anvilPlus$charging(LivingEntity user, ItemStack stack, ItemDisplayContext context, boolean left,
                                    PoseStack pose, MultiBufferSource buffers, Level level, int light, int overlay,
                                    int seed, CallbackInfo ci) {
        if (user == null || !(stack.getItem() instanceof PearlCannonItem) || !user.isUsingItem()
                || !user.getUseItem().is(stack.getItem())) return;
        if (!context.firstPerson() && context != ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                && context != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) return;
        if (CannonChargeRenderer.draw((ItemRenderer) (Object) this, user, stack, context, left, pose,
                buffers, level, light, overlay, seed)) ci.cancel();
    }
}
