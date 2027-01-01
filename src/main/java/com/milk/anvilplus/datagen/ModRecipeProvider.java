package com.milk.anvilplus.datagen;

import com.milk.anvilplus.registry.WorkshopAnvil;
import com.milk.anvilplus.registry.PlanetStone;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.SingleItemRecipeBuilder;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;

import java.util.concurrent.CompletableFuture;

public class ModRecipeProvider extends RecipeProvider {
    public ModRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput recipeOutput) {
        for (var stone : PlanetStone.values()) {
            var base = stone.block.get();
            for (var part : java.util.List.of(stone.slab, stone.stairs, stone.wall)) {
                var category = part == stone.wall ? RecipeCategory.DECORATIONS : RecipeCategory.BUILDING_BLOCKS;
                SingleItemRecipeBuilder.stonecutting(Ingredient.of(base), category, part.get(), part == stone.slab ? 2 : 1)
                        .unlockedBy("has_base", has(base)).save(recipeOutput, part.getId().withSuffix("_from_stonecutting"));
            }
            slab(recipeOutput, RecipeCategory.BUILDING_BLOCKS, stone.slab.get(), base);
            wall(recipeOutput, RecipeCategory.DECORATIONS, stone.wall.get(), base);
            ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, stone.stairs.get(), 4)
                    .pattern("#  ").pattern("## ").pattern("###").define('#', base)
                    .unlockedBy("has_base", has(base)).save(recipeOutput);
        }
        var brass = BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath("anvilcraft", "brass_ingot"))
                .orElseThrow(() -> new IllegalStateException("AnvilCraft brass ingot is missing"));
        var ring = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse("anvilcraft:acceleration_ring")).orElseThrow();
        var cannon = com.milk.anvilplus.registry.ModItems.PEARL_CANNON.get().getDefaultInstance();
        cannon.set(dev.dubhe.anvilcraft.init.item.ModComponents.STORED_ENERGY, 0);
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, cannon)
                .pattern("BBB")
                .pattern("RPE")
                .pattern("  G")
                .define('B', brass)
                .define('R', ring)
                .define('P', Items.ENDER_PEARL)
                .define('E', Items.ENDER_EYE)
                .define('G', Items.IRON_INGOT)
                .unlockedBy("has_pearl", has(Items.ENDER_PEARL))
                .save(recipeOutput);
        for (WorkshopAnvil anvil : WorkshopAnvil.values()) {
            if (anvil == WorkshopAnvil.HEARTWOOD || anvil == WorkshopAnvil.RUINS) {
                boolean wooden = anvil == WorkshopAnvil.HEARTWOOD;
                Ingredient top = wooden ? Ingredient.of(ItemTags.LOGS) : Ingredient.of(Items.POLISHED_DEEPSLATE);
                Ingredient base = wooden ? Ingredient.of(ItemTags.PLANKS) : Ingredient.of(Items.COBBLED_DEEPSLATE);
                ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, anvil.item.get())
                        .pattern("TTT")
                        .pattern(" B ")
                        .pattern("BBB")
                        .define('T', top)
                        .define('B', base)
                        .unlockedBy("has_top", wooden ? has(ItemTags.LOGS) : has(Items.POLISHED_DEEPSLATE))
                        .unlockedBy("has_base", wooden ? has(ItemTags.PLANKS) : has(Items.COBBLED_DEEPSLATE))
                        .save(recipeOutput);
                continue;
            }
            ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, anvil.item.get())
                    .pattern("BXB")
                    .pattern(" A ")
                    .pattern("B B")
                    .define('B', brass)
                    .define('X', anvil.accent)
                    .define('A', Items.ANVIL)
                    .unlockedBy("has_anvil", has(Items.ANVIL))
                    .save(recipeOutput);
        }
    }
}

