package com.milk.anvilplus;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.stream.Stream;

final class PlanetBiomes extends BiomeSource {
    static final DeferredRegister<MapCodec<? extends BiomeSource>> TYPES =
            DeferredRegister.create(Registries.BIOME_SOURCE, AnvilPlus.MODID);
    static final MapCodec<PlanetBiomes> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.LONG.fieldOf("seed").forGetter((PlanetBiomes b) -> b.seed),
            Biome.CODEC.fieldOf("flats").forGetter(b -> b.flats),
            Biome.CODEC.fieldOf("scree").forGetter(b -> b.scree),
            Biome.CODEC.fieldOf("crystals").forGetter(b -> b.crystals)
    ).apply(i, PlanetBiomes::new));
    static { TYPES.register("planet", () -> CODEC); }

    enum Region { FLATS, SCREE, CRYSTALS }
    private final long seed;
    private final Holder<Biome> flats, scree, crystals;
    private final ImprovedNoise erosion, minerals;

    static PlanetBiomes create(HolderLookup.Provider registries, long seed) {
        var registry = registries.lookupOrThrow(Registries.BIOME);
        return new PlanetBiomes(seed, registry.getOrThrow(key("wind_scoured_flats")),
                registry.getOrThrow(key("scree_belt")), registry.getOrThrow(key("crystal_fields")));
    }

    private static ResourceKey<Biome> key(String path) {
        return ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(AnvilPlus.MODID, path));
    }

    private PlanetBiomes(long seed, Holder<Biome> flats, Holder<Biome> scree, Holder<Biome> crystals) {
        this.seed = seed;
        this.flats = flats;
        this.scree = scree;
        this.crystals = crystals;
        var random = new XoroshiroRandomSource(seed ^ 0x68AD3254L);
        erosion = new ImprovedNoise(random);
        minerals = new ImprovedNoise(random);
    }

    // Biome samples are four blocks apart. Decoration uses the very same coordinates.
    Region region(int qx, int qz) {
        double wear = erosion.noise(qx/32.0, 7, qz/32.0) + 0.23*erosion.noise(qx/9.0, 3, qz/9.0);
        double crystal = minerals.noise(qx/25.0, 19, qz/25.0);
        if (crystal - 0.3*wear > 0.21) return Region.CRYSTALS;
        return wear > 0.015 ? Region.SCREE : Region.FLATS;
    }

    @Override public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        return switch (region(x,z)) {
            case FLATS -> flats;
            case SCREE -> scree;
            case CRYSTALS -> crystals;
        };
    }

    @Override protected Stream<Holder<Biome>> collectPossibleBiomes() { return Stream.of(flats,scree,crystals); }
    @Override protected MapCodec<? extends BiomeSource> codec() { return CODEC; }
}
