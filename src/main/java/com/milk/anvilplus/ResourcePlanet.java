package com.milk.anvilplus;

import dev.dubhe.anvilcraft.block.entity.celestial.*;
import dev.dubhe.anvilcraft.block.entity.CelestialForgingAnvilBlockEntity;
import dev.dubhe.anvilcraft.init.recipe.ModRecipeTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ColorRGBA;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;

public record ResourcePlanet(boolean ocean, ResourceLocation id, BlockState material) {
    private static final String PREFIX = "anvil_plus:resource/";

    public static boolean amplified(CelestialForgingAnvilBlockEntity owner) {
        return owner.isAmplify() && owner.isAmplifierPresent();
    }

    public static ResourcePlanet recipe(CelestialForgingAnvilBlockEntity owner) {
        for (int slot = 0; slot < 4; slot++) if (owner.getAnvilCount(slot) != 64) return null;
        var seed = owner.getAnvilInventory().getItem(4);
        if (seed.isEmpty() || CelestialSnapshotCodec.extract(seed) != null) return null;
        // An explicit third-party recipe takes precedence over the generic material rule.
        // Clients only know candidate seeds. The server selects the effective one using the world seed.
        var level = owner.getLevel();
        if (level != null) {
            for (var holder : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.SPECIAL_CELESTIAL_BODY_TYPE.get())) {
                var r = holder.value();
                if (holder.id().getNamespace().equals("anvilcraft") || r.time() != 64 || r.space() != 64
                        || r.mass() != 64 || r.energy() != 64) continue;
                if (level instanceof ServerLevel server ? r.isEffectiveSeedItem(seed.getItem(), server.getSeed())
                        : r.seedItems().contains(BuiltInRegistries.ITEM.getKey(seed.getItem()))) return null;
            }
        }
        return fromSeed(seed);
    }

    public static ResourcePlanet fromSeed(ItemStack seed) {
        Fluid fluid = FluidUtil.getFluidContained(seed.copyWithCount(1)).map(FluidStack::getFluid)
                .orElseGet(() -> seed.getItem() instanceof BucketItem bucket ? bucket.content : Fluids.EMPTY);
        if (fluid != Fluids.EMPTY) return ocean(fluid);
        if (!(seed.getItem() instanceof BlockItem item)) return null;
        return solid(item.getBlock());
    }

    private static ResourcePlanet solid(Block block) {
        var state = block.defaultBlockState();
        var empty = EmptyBlockGetter.INSTANCE;
        if (state.isAir() || !state.getFluidState().isEmpty()
                || !Block.isShapeFullBlock(state.getShape(empty, BlockPos.ZERO))
                || !state.isCollisionShapeFullBlock(empty, BlockPos.ZERO)) return null;
        return new ResourcePlanet(false, BuiltInRegistries.BLOCK.getKey(block), state);
    }

    private static ResourcePlanet ocean(Fluid fluid) {
        var state = fluid.defaultFluidState().createLegacyBlock();
        var source = state.getFluidState();
        if (state.isAir() || source.isEmpty() || !source.isSource() || !source.getType().isSame(fluid)) return null;
        return new ResourcePlanet(true, BuiltInRegistries.FLUID.getKey(source.getType()), state);
    }

    public static boolean matches(SpecialCelestialBodyData body) {
        return body.recipeId().startsWith(PREFIX);
    }

    // Persist registry names rather than runtime IDs or container NBT.
    public static ResourcePlanet restore(SpecialCelestialBodyData body) {
        String[] parts = body.recipeId().substring(PREFIX.length()).split("/", 3);
        if (parts.length != 3 || !(parts[0].equals("fluid") || parts[0].equals("block"))) return null;
        var key = ResourceLocation.tryBuild(parts[1], parts[2]);
        if (key == null) return null;
        return parts[0].equals("fluid") ? ocean(BuiltInRegistries.FLUID.get(key))
                : solid(BuiltInRegistries.BLOCK.get(key));
    }

    public SpecialCelestialBodyData body() {
        String recipe = PREFIX + (ocean ? "fluid/" : "block/") + id.getNamespace() + "/" + id.getPath();
        return new SpecialCelestialBodyData(recipe, ocean ? "resource_ocean" : "resource_flat",
                64, 0, 2, 2, Temperature.MILD, new ColorRGBA(0x0099ccff),
                ocean ? LiquidCoverage.HIGH : LiquidCoverage.NONE, false, false, false,
                ocean ? "planet_oceanic" : "planet_arid", null, null);
    }

    public PlanetaryResourceSet resources(ItemStack seed) {
        var tag = new CompoundTag();
        var entries = new ListTag();
        entries.add(ocean ? new PlanetaryResourceSet.WeightedFluidStack(id, 100).toTag()
                : new PlanetaryResourceSet.WeightedItemStack(BuiltInRegistries.ITEM.getKey(seed.getItem()), 100).toTag());
        tag.put(ocean ? "fluids" : "minerals", entries);
        return PlanetaryResourceSet.fromTag(tag);
    }
}
