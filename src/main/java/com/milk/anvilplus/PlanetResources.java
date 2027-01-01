package com.milk.anvilplus;

import dev.dubhe.anvilcraft.block.entity.celestial.PlanetaryResourceSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

final class PlanetResources {
    static final class Pool<T> {
        private record Entry<T>(T value, long limit) {}
        private final List<Entry<T>> entries = new ArrayList<>();
        private long total;

        void add(T value, int weight) {
            if (weight > 0) entries.add(new Entry<>(value, total += weight));
        }

        boolean empty() { return entries.isEmpty(); }

        T at(long sample) {
            long roll = Math.floorMod(sample, total);
            for (var entry : entries) if (roll < entry.limit()) return entry.value();
            throw new IllegalStateException("Empty planet resource pool");
        }
    }

    final Pool<BlockState> ores = new Pool<>();
    final Pool<BlockState> fluids = new Pool<>();
    final Pool<BlockState> ice = new Pool<>();
    final Pool<Item> supplies = new Pool<>();

    PlanetResources(PlanetaryResourceSet resources) {
        for (var mineral : resources.getMinerals()) {
            Block ore = deepOre(mineral.itemId());
            if (ore != Blocks.AIR) ores.add(ore.defaultBlockState(), mineral.weight());
            else store(mineral);
        }
        for (var item : resources.getGiantItems()) {
            Block block = BuiltInRegistries.BLOCK.get(item.itemId());
            if (block == Blocks.ICE || block == Blocks.PACKED_ICE || block == Blocks.BLUE_ICE)
                ice.add(block.defaultBlockState(), item.weight());
            else store(item);
        }
        resources.getFluids().forEach(this::fluid);
        resources.getGiantFluids().forEach(this::fluid);
        resources.getBiologicalItems().forEach(this::store);
        resources.getOfferings().forEach(this::store);
        resources.getWastelandItems().forEach(this::store);
        resources.getBiologicalFluids().forEach(entry -> bucket(entry));
    }

    private void store(PlanetaryResourceSet.WeightedItemStack entry) {
        var item = BuiltInRegistries.ITEM.get(entry.itemId());
        if (item != Items.AIR) supplies.add(item, entry.weight());
    }

    private void bucket(PlanetaryResourceSet.WeightedFluidStack entry) {
        Item bucket = BuiltInRegistries.FLUID.get(entry.fluidId()).getBucket();
        if (bucket != null && bucket != Items.AIR && bucket != Items.BUCKET) supplies.add(bucket, entry.weight());
    }

    private void fluid(PlanetaryResourceSet.WeightedFluidStack entry) {
        var state = BuiltInRegistries.FLUID.get(entry.fluidId()).defaultFluidState();
        var block = state.createLegacyBlock();
        if (state.isSource() && !block.isAir()) fluids.add(block, entry.weight());
        else bucket(entry);
    }

    private static Block deepOre(ResourceLocation id) {
        String name = id.getPath().replaceFirst("^(raw_|deepslate_)", "").replaceFirst("_ore$", "");
        if (name.equals("lapis_lazuli")) name = "lapis";
        for (String namespace : List.of(id.getNamespace(), "minecraft", "anvilcraft")) {
            Block direct = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(namespace, "deepslate_" + name + "_ore"));
            if (direct != Blocks.AIR) return direct;
        }
        // Other mods need not follow the vanilla naming convention.
        var material = BuiltInRegistries.ITEM.get(id).builtInRegistryHolder().tags()
                .map(t -> t.location().toString()).filter(t -> t.startsWith("c:raw_materials/"))
                .map(t -> t.substring("c:raw_materials/".length())).sorted().findFirst().orElse(name);
        return BuiltInRegistries.BLOCK.getTags()
                .filter(p -> p.getFirst().location().toString().equals("c:ores/" + material))
                .flatMap(p -> p.getSecond().stream())
                .filter(h -> h.tags().anyMatch(t -> t.location().toString().equals("c:ores_in_ground/deepslate"))
                        || BuiltInRegistries.BLOCK.getKey(h.value()).getPath().contains("deepslate"))
                .map(h -> BuiltInRegistries.BLOCK.getKey(h.value())).sorted()
                .map(BuiltInRegistries.BLOCK::get).findFirst().orElse(Blocks.AIR);
    }
}
