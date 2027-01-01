package com.milk.anvilplus.integration.jei.mixin;

import com.milk.anvilplus.AnvilPlus;
import com.milk.anvilplus.OreAnvils;
import com.milk.anvilplus.OreCrushRecipe;
import com.milk.anvilplus.registry.WorkshopAnvil;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.LinkedHashSet;

@Pseudo
@Mixin(targets = "dev.dubhe.anvilcraft.integration.jei.category.anvil.AbstractProgressCategory", remap = false)
abstract class OreSlotsMixin {
    // AnvilCraft creates one independent output per stack. Add one cycling slot for our exclusive roll.
    @Inject(method = "setRecipe(Lmezz/jei/api/gui/builder/IRecipeLayoutBuilder;Lnet/minecraft/world/item/crafting/RecipeHolder;Lmezz/jei/api/recipe/IFocusGroup;)V", at = @At("TAIL"))
    private void anvilPlus$randomOutput(IRecipeLayoutBuilder builder, RecipeHolder<?> holder,
                                         IFocusGroup focuses, CallbackInfo ci) {
        if (!(holder.value() instanceof OreCrushRecipe recipe)) return;
        dev.dubhe.anvilcraft.integration.jei.util.JeiBlockIngredientUtil.addSlot(builder,
                RecipeIngredientRole.CATALYST, "ore_anvil", 72, 5, 18, 31, recipe.anvil().block.get());
        var slot = builder.addOutputSlot(125, 22).setStandardSlotBackground();
        var outputs = new LinkedHashSet<Item>(OreAnvils.SURFACE);
        if (recipe.anvil() == WorkshopAnvil.REDSTONE_VEIN) {
            outputs.addAll(OreAnvils.readPool().raw());
            var examples = TagKey.create(Registries.ITEM,
                    ResourceLocation.fromNamespaceAndPath(AnvilPlus.MODID, "deep_ore_previews"));
            for (var entry : BuiltInRegistries.ITEM.getTagOrEmpty(examples)) {
                Item item = entry.value();
                if (item == Items.REDSTONE || !(item instanceof BlockItem)) outputs.add(item);
            }
        }
        for (Item item : outputs) slot.addItemStack(item.getDefaultInstance());
    }
}
