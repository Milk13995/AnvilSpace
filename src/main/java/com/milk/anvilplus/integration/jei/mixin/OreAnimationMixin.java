package com.milk.anvilplus.integration.jei.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.milk.anvilplus.OreCrushRecipe;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.dubhe.anvilcraft.integration.jei.category.anvil.ItemCrushCategory", remap = false)
abstract class OreAnimationMixin {
    private static final String DRAW = "draw(Lnet/minecraft/world/item/crafting/RecipeHolder;Lmezz/jei/api/gui/ingredient/IRecipeSlotsView;Lnet/minecraft/client/gui/GuiGraphics;DD)V";

    @ModifyExpressionValue(method = DRAW, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/world/level/block/Block;defaultBlockState()Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState anvilPlus$tool(BlockState original, @Local(argsOnly = true) RecipeHolder<?> holder) {
        return holder.value() instanceof OreCrushRecipe recipe ? recipe.anvil().block.get().defaultBlockState() : original;
    }

    @Inject(method = DRAW, at = @At("TAIL"))
    private void anvilPlus$label(RecipeHolder<?> holder, IRecipeSlotsView slots, GuiGraphics gui,
                                 double x, double y, CallbackInfo ci) {
        if (!(holder.value() instanceof OreCrushRecipe recipe)) return;
        var text = Component.empty().append(recipe.anvil().block.get().getName()).append(" · ")
                .append(Component.translatable("jei.anvil_plus.random_one"));
        var font = Minecraft.getInstance().font;
        gui.drawString(font, text, 81 - font.width(text) / 2, 54, 0xff474747, false);
    }
}
