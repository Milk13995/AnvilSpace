package com.milk.anvilplus;

import com.milk.anvilplus.registry.PlanetStone;
import com.milk.anvilplus.registry.ThermalDeepslateBlock;
import com.milk.anvilplus.registry.PlanetPillar;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.dubhe.anvilcraft.block.entity.celestial.*;
import dev.dubhe.anvilcraft.api.block.INegativeShapeBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.Mth;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class PlanetGenerator extends ChunkGenerator {
    static final DeferredRegister<MapCodec<? extends ChunkGenerator>> TYPES =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, AnvilPlus.MODID);
    private static final MapCodec<PlanetGenerator> PLANET_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Biome.CODEC.fieldOf("biome").forGetter((PlanetGenerator g) -> g.biome),
            CompoundTag.CODEC.fieldOf("planet").forGetter((PlanetGenerator g) -> g.data),
            PlanetBiomes.CODEC.codec().optionalFieldOf("regions").forGetter(g -> g.biomes)
    ).apply(i, PlanetGenerator::new));
    static { TYPES.register("planet", () -> PLANET_CODEC); }

    private static final BlockState ROCK = Blocks.DEEPSLATE.defaultBlockState();
    private static final int CLIMATE_CRUST_DEPTH = 1;
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    static final int SEA = 65;
    private final Holder<Biome> biome;
    private final CompoundTag data;
    final long seed;
    final double gravity;
    final PlanetKind kind;
    final PlanetLandforms landforms;
    private final GasGiantTerrain jets;
    private final boolean rolling, airless;
    private final LivingSurface living;
    private final PlanetResources resources;
    private final ResourcePlanet resourcePlanet;
    private final boolean islands;
    private static final Column VOID = new Column(0, AIR, AIR, AIR, 0, AIR, 0);
    private final ImprovedNoise basin, ridge, river, detail, regions, strata, uplands, erosion, fault;
    private final double width, relief, stretch;
    private final int base;
    private final boolean dry, frozen, volcanic;
    private final PlanetStone climateStone;
    private final PlanetPillar[] pillars;
    private final PlanetPillar[] groundCover;

    private final java.util.Optional<PlanetBiomes> biomes;

    PlanetGenerator(Holder<Biome> biome, CompoundTag data, java.util.Optional<PlanetBiomes> biomes) {
        super(biomes.isPresent() ? biomes.get() : new FixedBiomeSource(biome));
        this.biomes = biomes;
        this.biome = biome;
        this.data = data;
        seed = data.getLong("seed");
        var body = CelestialBodyData.fromTag(data.getCompound("identity").getCompound("body"));
        gravity = PlanetGravity.surface(data.getInt("mass"), body.size());
        var inventory = PlanetaryResourceSet.fromTag(data.getCompound("resources"));
        kind = PlanetKind.of(body, inventory);
        resourcePlanet = kind == PlanetKind.RESOURCE ? ResourcePlanet.restore((SpecialCelestialBodyData) body) : null;
        islands = resourcePlanet != null && !resourcePlanet.ocean()
                && (resourcePlanet.material().getBlock() instanceof INegativeShapeBlock<?>
                    || resourcePlanet.material().hasBlockEntity());
        living = kind.fertile() ? new LivingSurface(kind, inventory, seed) : null;
        resources = new PlanetResources(inventory);
        var random = new XoroshiroRandomSource(seed);
        basin = new ImprovedNoise(random);
        ridge = new ImprovedNoise(random);
        river = new ImprovedNoise(random);
        detail = new ImprovedNoise(random);
        regions = new ImprovedNoise(random);
        // Append noise sources so old saves retain their terrain and fluid seeds.
        strata = new ImprovedNoise(random);
        uplands = new ImprovedNoise(random);
        erosion = new ImprovedNoise(random);
        fault = new ImprovedNoise(random);
        var temperature = body instanceof RockyPlanetData planet ? planet.temperature()
                : body instanceof SpecialCelestialBodyData special && kind == PlanetKind.STANDARD ? special.temperature() : null;
        volcanic = temperature == Temperature.SCORCHED || temperature == Temperature.HOT;
        width = 110 + body.size() * 3.5;
        relief = Mth.clamp(42 + data.getInt("mass") * 0.85 - data.getInt("age") * 0.32, 22, 86);
        if (body instanceof SpecialCelestialBodyData special) {
            stretch = 1 + Math.min(0.6, Math.abs(special.axialTilt()) / 120.0);
            dry = special.liquidCoverage() == null || special.liquidCoverage() == LiquidCoverage.NONE;
            frozen = special.temperature() == Temperature.FREEZING;
            base = dry ? 99 : switch (special.liquidCoverage()) {
                case HIGH -> 63;
                case MEDIUM -> 77;
                default -> 92;
            };
        } else if (body instanceof RockyPlanetData rocky) {
            stretch = rocky.hasAtmosphere() ? 1.22 : 0.88;
            dry = rocky.liquidCoverage() == LiquidCoverage.NONE;
            frozen = rocky.temperature() == Temperature.FREEZING;
            base = switch (rocky.liquidCoverage()) {
                case NONE -> 102;
                case LOW -> 95;
                case MEDIUM -> 77;
                case HIGH -> 62;
            };
        } else {
            GiantPlanetData giant = (GiantPlanetData) body;
            stretch = giant.windSpeed() == WindSpeed.HIGH ? 2.2 : 3.6;
            dry = false;
            frozen = giant.pressureType() == PressureType.ICE;
            base = frozen ? 80 : 68;
        }
        climateStone = volcanic ? PlanetStone.SCORCHING
                : frozen || temperature == Temperature.COLD ? PlanetStone.FROSTED : null;
        var material = volcanic ? PlanetPillar.Material.LAVA
                : climateStone == PlanetStone.FROSTED ? PlanetPillar.Material.ICE : PlanetPillar.Material.STONE;
        pillars = java.util.Arrays.stream(PlanetPillar.values()).filter(p -> p.material == material)
                .toArray(PlanetPillar[]::new);
        groundCover = volcanic
                ? new PlanetPillar[]{PlanetPillar.SULFUR_CRUST, PlanetPillar.SULFUR_TERRACE, PlanetPillar.SULFUR_BUDS, PlanetPillar.SULFUR_CROWN}
                : climateStone == PlanetStone.FROSTED
                ? new PlanetPillar[]{PlanetPillar.FROST_FLAKES, PlanetPillar.FROST_ROSETTE, PlanetPillar.FROST_COMB, PlanetPillar.FROST_CUP}
                : new PlanetPillar[]{PlanetPillar.SLATE_CHIPS, PlanetPillar.SLATE_FAN, PlanetPillar.SLATE_RIBS, PlanetPillar.SLATE_GEODE};
        int version = data.getInt("terrainVersion");
        rolling = version == 2;
        airless = body instanceof RockyPlanetData rock ? !rock.hasAtmosphere()
                : body instanceof SpecialCelestialBodyData special && !special.hasAtmosphere();
        jets = data.getInt("jetVersion") == 1
                ? new GasGiantTerrain(seed, atmosphere(PlanetTravel.PLANET.location()), width, relief) : null;
        landforms = jets == null && (version == 1 || rolling) && (kind == PlanetKind.STANDARD || kind.fertile())
                ? new PlanetLandforms(seed, relief, volcanic, frozen, dry, rolling, airless) : null;
        if (living != null && !dry && resources.fluids.empty()) resources.fluids.add(Blocks.WATER.defaultBlockState(), 1);
        if (!dry && resources.fluids.empty() && body instanceof RockyPlanetData rocky
                && !data.contains("resources")) {
            var fallback = rocky.temperature() == Temperature.SCORCHED ? Blocks.LAVA : Blocks.WATER;
            resources.fluids.add(fallback.defaultBlockState(), 1);
        }
    }

    PlanetAtmosphere atmosphere(net.minecraft.resources.ResourceLocation id) {
        var body = CelestialBodyData.fromTag(data.getCompound("identity").getCompound("body"));
        return PlanetAtmosphere.of(id, body, seed, kind);
    }

    private static long mix(long x) {
        x = (x ^ (x >>> 30)) * 0xbf58476d1ce4e5b9L;
        x = (x ^ (x >>> 27)) * 0x94d049bb133111ebL;
        return x ^ (x >>> 31);
    }

    private record Column(int bed, BlockState liquid, BlockState cap, BlockState soil, int depth,
                          BlockState outcrop, int rise, int cavityFloor, int cavityRoof, Layers layers) {
        Column(int bed, BlockState liquid, BlockState cap, BlockState soil, int depth, BlockState outcrop, int rise) {
            this(bed, liquid, cap, soil, depth, outcrop, rise, 0, 0, null);
        }
        int height() { return bed + rise; }
        int top() { return liquid.isAir() ? height() : Math.max(SEA, height()); }
        BlockState at(int y) {
            if (y >= top() || (y >= cavityFloor && y < cavityRoof)) return AIR;
            if (soil.getBlock() instanceof ThermalDeepslateBlock stone) {
                // The stair-step slab itself is the skin. Never paint another layer below it.
                if (rise > 0 && y >= bed) {
                    if (y == height()-1 && !(outcrop.getBlock() instanceof net.minecraft.world.level.block.SlabBlock))
                        return soil;
                    return outcrop;
                }
                if (rise == 0 && y == top()-1 && !cap.isAir()) return cap;
                if (y >= bed) return liquid;
                int surface = bed - (top() == bed && !cap.isAir() ? 1 : 0);
                if (rise == 0 && y >= surface-depth)
                    return soil.setValue(ThermalDeepslateBlock.COVERED,
                            !liquid.isAir() || !cap.isAir() && !stone.matchesCap(cap));
            } else {
                if (y >= bed && rise > 0) return outcrop;
                if (y == top() - 1 && !cap.isAir()) return cap;
                if (y >= bed) return liquid;
                if (y >= bed - depth) return soil;
            }
            return layers == null ? ROCK : layers.at(y);
        }
    }

    // Two bent seams at different altitudes break up tall cliffs. Sample the offsets once
    // per column rather than evaluating 3-D noise for every solid block.
    private record Layers(int lower, int upper, BlockState dark, BlockState light) {
        BlockState at(int y) {
            if (y >= lower && y < lower + 5 || y >= upper + 7 && y < upper + 9) return dark;
            if (y >= upper && y < upper + 4 || y == lower - 2) return light;
            return ROCK;
        }
    }

    private Column geology(int x, int z, Column col, PlanetLandforms.Profile profile) {
        if ((col.bed < 78 && profile.roof() == 0) || Math.hypot(x, z) <= 14) return col;
        double fold = strata.noise(x / 79.0, 17, z / 79.0);
        double chip = detail.noise(x / 12.0, 7, z / 12.0);
        int lower = 91 + (int)(fold * 18 + chip * 2);
        int upper = 131 + (int)(fold * 32 - chip * 3);
        var dark = volcanic ? Blocks.BLACKSTONE : frozen ? Blocks.ANDESITE : Blocks.TUFF;
        var light = volcanic ? Blocks.SMOOTH_BASALT : frozen ? Blocks.CALCITE : Blocks.ANDESITE;
        var layers = new Layers(lower, upper, dark.defaultBlockState(), light.defaultBlockState());
        var cap = col.cap;
        var soil = col.soil;
        int depth = col.depth;
        if (col.bed > (frozen ? 103 : 151) + fold * 18 + chip * 9 && col.liquid.isAir()) {
            if (volcanic) {
                soil = Blocks.BASALT.defaultBlockState();
            } else if (frozen || kind.fertile()) {
                soil = Blocks.CALCITE.defaultBlockState();
                if (kind != PlanetKind.STANDARD && resources.ice.empty() && !dry)
                    cap = Blocks.SNOW_BLOCK.defaultBlockState();
            } else {
                soil = (chip + fold > 0.15 ? Blocks.CALCITE : Blocks.ANDESITE).defaultBlockState();
            }
            depth = 3;
        }
        return new Column(col.bed, col.liquid, cap, soil, depth, col.outcrop, col.rise,
                profile.floor(), profile.roof(), layers);
    }

    private Column surface(int x, int z, int bed, double channel, BlockState liquid, BlockState cap) {
        if (Math.hypot(x, z) <= 8) return new Column(bed, liquid, cap, ROCK, 0, AIR, 0);
        // Broad, bent strata intersect slopes. Fine noise breaks up the edges of each exposure.
        double grain = strata.noise(x / 4.5, 11, z / 4.5);
        double layer = strata.noise(x / 29.0, bed / 8.0, z / 29.0) + grain * 0.32;
        boolean hot = volcanic || liquid.is(Blocks.LAVA);
        boolean shore = !liquid.isAir() || channel < 0.14 || (!dry && Math.abs(bed - SEA) <= 2);
        var soil = Blocks.DEEPSLATE;
        if (hot) {
            if (layer > 0.16) soil = Blocks.BASALT;
            else if (layer < -0.25) soil = Blocks.BLACKSTONE;
            else if (shore && grain > 0.10) soil = Blocks.SMOOTH_BASALT;
        } else if (shore && layer > -0.06) {
            soil = layer > 0.30 ? Blocks.GRAVEL : Blocks.TUFF;
        } else if (layer < -0.36) {
            soil = frozen ? Blocks.CALCITE : Blocks.ANDESITE;
        } else if (layer > 0.28) {
            soil = Blocks.TUFF;
        } else if (grain < -0.40) {
            soil = Blocks.COBBLED_DEEPSLATE;
        }
        int depth = soil == Blocks.DEEPSLATE ? 0 : 1 + (int)Math.min(2, Math.abs(layer) * 4);

        // Jittered world-space cells keep a boulder intact across chunk borders.
        int rise = 0;
        var stone = hot ? Blocks.BASALT : Blocks.COBBLED_DEEPSLATE;
        if (liquid.isAir() && (dry || bed > SEA + 1)) {
            int gx = Math.floorDiv(x, 19), gz = Math.floorDiv(z, 19);
            long cell = mix(seed ^ ChunkPos.asLong(gx, gz) ^ 0x7324A618L);
            if ((cell & 3) != 0) {
                int dx = x - (gx * 19 + 4 + (int)((cell >>> 2) % 11));
                int dz = z - (gz * 19 + 4 + (int)((cell >>> 8) % 11));
                boolean spire = ((cell >>> 24) & 7) == 0 || (hot && (cell & 64) == 0);
                double radius = 1.6 + ((cell >>> 20) & 7) * 0.24;
                double distance = Math.sqrt(dx * dx + dz * dz * 1.45) / radius;
                double profile = 1.0 - distance * distance + grain * 0.32;
                rise = Math.max(0, (int)Math.ceil(profile * (spire ? 4.5 : 1.7)));
                if (spire) stone = hot ? Blocks.BLACKSTONE : frozen ? Blocks.CALCITE : Blocks.BASALT;
                else if ((cell & 128) != 0) stone = hot ? Blocks.SMOOTH_BASALT : Blocks.ANDESITE;
            }
        }
        return new Column(bed, liquid, cap, soil.defaultBlockState(), depth, stone.defaultBlockState(), rise);
    }

    // Round the junctions of the valley walls, banks and arrival shelf within a narrow band.
    private static double smoothMin(double a, double b, double band) {
        double t = Math.max(0, 1 - Math.abs(a - b) / band);
        return Math.min(a, b) - band * t * t * 0.25;
    }

    private static double fade(double lo, double hi, double value) {
        double t = Mth.clamp((value - lo) / (hi - lo), 0.0, 1.0);
        return t * t * (3 - 2 * t);
    }

    // All masks use world coordinates. A river crossing a plateau carves a narrow
    // gorge, but the same river spreads into a shallow valley across a plain.
    private double landscape(double u, double v, double broad, double peaks, double fine,
                             double ground, double channel, double bank) {
        double province = uplands.noise(u * 0.66, 5, v * 0.66)
                + 0.24 * uplands.noise(u * 1.82, 19, v * 1.82);
        double wear = erosion.noise(u * 0.91, 34, v * 0.91);
        double high = fade(0.025, 0.36, province);
        double plain = (1 - fade(-0.24, 0.06, province)) * fade(-0.38, 0.02, wear);
        double scale = 0.72 + relief / 130.0;

        // Wide low-relief benches with a gentle regional tilt and small undulations.
        double lowland = Math.max(SEA + 5, base - 9) + broad * 7 + fine * 1.8;
        ground = Mth.lerp(plain, ground, lowland);
        double plateau = Math.max(SEA + 12, base) + scale * (34 + 19 * broad - 11 * peaks)
                + 3.5 * fine;
        ground = Mth.lerp(high, ground, plateau);

        // A narrow, warped fault front leaves steep scarps and a walkable upper shelf.
        double line = fault.noise(u * 1.24, 11, v * 1.24) + 0.045 * fine;
        double scarp = fade(-0.025, 0.025, line) * fade(-0.28, 0.16, province)
                * (1 - fade(0.06, 0.42, wear));
        ground += scarp * 26 * scale;

        double gorge = Math.max(high, scarp) * (1 - fade(0.05, 0.54, wear));
        double valley = 58 + 72 * channel + 190 * bank;
        double walls = fade(0.028, 0.155, channel);
        double canyon = 53 + 100 * channel + walls * (78 * scale + 12 * fine);
        return smoothMin(ground, Mth.lerp(gorge, valley, canyon), 4);
    }

    // Continental shelves, broad interior plains and narrow ridged mountain ranges.
    private double continents(int x, int z, double u, double v, double broad, double peaks,
                              double fine, double channel) {
        double land = uplands.noise(u * 0.54, 13, v * 0.54) + 0.35 * broad;
        double coast = fade(-0.30, 0.16, land);
        double inland = fade(-0.05, 0.34, land);
        double belt = fade(-0.10, 0.33, erosion.noise(u, 3, v));
        double mountain = inland * belt * Math.pow(Math.max(0, 1 - peaks), 2);
        double h = SEA + (base - 77) * 0.86 - 25 + 38 * coast + 9 * broad
                + (relief + 28) * mountain + (2.4 + mountain * 8) * fine;
        double valley = dry ? 64 : 60;
        h = smoothMin(h, valley + 103 * channel + 260 * Math.max(0, channel - 0.09), 3);
        if (kind == PlanetKind.ERROR) {
            double shift = fault.noise(Math.floor(x / 12.0) / 7, 0, Math.floor(z / 12.0) / 7);
            h = Math.floor((h + shift * 45) / 6) * 6;
        } else if (kind == PlanetKind.INTELLIGENCE) {
            h = Mth.lerp(0.55, h, Math.floor(h / 4) * 4);
        } else if (kind == PlanetKind.FLESH) {
            h += 6 * Math.abs(strata.noise(x / 16.0, 0, z / 24.0));
        }
        // Provide a dry approach even on ocean planets. Blend the first settlement
        // into surrounding terrain instead of placing its houses on a cliff.
        double distance = Math.hypot(x, z);
        h = Mth.lerp(fade(8, 38, distance), 75, h);
        if (kind == PlanetKind.CIVILIZED) {
            double edge = Math.max(Math.abs(x - 24), Math.abs(z - 24));
            h = Mth.lerp(fade(9, 27, edge), 75, h);
        }
        return h;
    }

    private Column themed(int x, int z, int bed, BlockState liquid, BlockState cap) {
        double patch = strata.noise(x / 23.0, 8, z / 23.0);
        boolean beach = !dry && bed <= SEA + 1;
        if (kind.fertile()) {
            var ground = beach ? (patch > 0 ? Blocks.SAND : Blocks.GRAVEL) : Blocks.DIRT;
            if (!beach && cap.isAir()) {
                cap = (bed > 116 ? Blocks.SNOW_BLOCK : patch > 0.39 ? Blocks.COARSE_DIRT : Blocks.GRASS_BLOCK)
                        .defaultBlockState();
            }
            return new Column(bed, liquid, cap, ground.defaultBlockState(), 4, AIR, 0);
        }
        if (kind == PlanetKind.HOLLOW) {
            // The lower crust remains solid. Sinkholes connect it to the outside.
            double shell = fault.noise(x / 48.0, 7, z / 48.0);
            int floor = 22 + (int)(patch * 8);
            int ceiling = bed - 11 - (int)(shell * 9);
            boolean open = shell < -0.42 && Math.hypot(x, z) > 16;
            var rock = patch > 0.32 ? Blocks.OBSIDIAN : Blocks.BLACKSTONE;
            return new Column(open ? floor : bed, liquid, cap, rock.defaultBlockState(), 3, AIR, 0,
                    floor, open || shell > 0.38 ? floor : ceiling, null);
        }
        if (kind == PlanetKind.FLESH) {
            boolean bone = Math.abs(patch) < 0.046;
            var baseRock = patch < 0 ? Blocks.NETHERRACK : Blocks.RED_TERRACOTTA;
            int rib = bone && Math.hypot(x,z) > 10 ? 1 + (int)(2 * Math.abs(ridge.noise(x/9.0, 4, z/9.0))) : 0;
            return new Column(bed, liquid, cap, baseRock.defaultBlockState(), 5, Blocks.BONE_BLOCK.defaultBlockState(), rib);
        }
        if (kind == PlanetKind.INTELLIGENCE) {
            boolean line = Math.floorMod(x, 17) == 0 || Math.floorMod(z, 17) == 0;
            var tile = line ? Blocks.DARK_PRISMARINE : patch > 0 ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE_TILES;
            if (line && Math.floorMod(x + z, 17) == 0 && liquid.isAir()) cap = Blocks.SEA_LANTERN.defaultBlockState();
            return new Column(bed, liquid, cap, tile.defaultBlockState(), 2, AIR, 0);
        }
        var tile = patch > 0.14 ? Blocks.MAGENTA_TERRACOTTA : Blocks.BLACK_CONCRETE;
        return new Column(bed, liquid, cap, tile.defaultBlockState(), 3, AIR, 0);
    }

    // One seed-stable island per 32x32 cell. Even with jitter, no island crosses its cell boundary.
    private Column islandColumn(int x, int z) {
        int cx = (x + 16) >> 5, cz = (z + 16) >> 5;
        long hash = mix(seed ^ ChunkPos.asLong(cx, cz));
        boolean home = cx == 0 && cz == 0;
        int dx = x - 32 * cx - (home ? 0 : (int)(hash & 7) - 4);
        int dz = z - 32 * cz - (home ? 0 : (int)((hash >>> 3) & 7) - 4);
        int radius = home ? 7 : 4 + (int)((hash >>> 6) & 3);
        int d2 = dx * dx + dz * dz;
        if (d2 > (radius + 1) * (radius + 1)) return VOID;
        double edge = radius - Math.sqrt(d2) + detail.noise(x * 0.29, 0, z * 0.29);
        if (edge < 0) return VOID;
        int top = SEA + (home ? 0 : (int)((hash >>> 8) & 15) - 7);
        int depth = 1 + (int)(edge * 0.85);
        var material = resourcePlanet.material();
        boolean pad = home && Math.abs(dx) <= 2 && Math.abs(dz) <= 2;
        // Separate machines so neighbouring networks cannot form a massive ticking grid.
        boolean machine = material.hasBlockEntity();
        var base = machine ? ROCK : material;
        var cap = pad ? Blocks.STONE.defaultBlockState()
                : machine && dx % 3 == 0 && dz % 3 == 0 && edge >= 1 ? material : AIR;
        return new Column(top, AIR, cap, base, depth, AIR, 0, 0, top - depth, null);
    }

    // Select mountain provinces independently of the small undulations on their plains.
    private Column rollingColumn(int x, int z, PlanetLandforms.Site site) {
        double u = x / width, v = z / width;
        double broad = basin.noise(u * 0.66, 0, v * 0.66);
        double fine = detail.noise(x / 36.0, 0, z / 36.0);
        double swell = erosion.noise(x / 85.0, 6, z / 85.0);
        double province = uplands.noise(u * 0.78, 13, v * 0.78) + 0.11 * swell;
        double belt = airless ? fade(0.34, 0.66, province) : fade(0.22, 0.58, province);
        double spine = ridge.noise(u * 1.54 + swell * 0.27, 4, v * 1.54);
        double hill = (airless ? 26 : 39) + relief * 0.30;
        double plains = (dry ? 80 : SEA + (base - 65) * 0.54)
                + (dry ? 11 : 21) * broad + 5 * swell + 1.8 * fine;
        double ground = plains + belt * hill * (1 - fade(0, 0.78, Math.abs(spine)));
        double channel = Math.abs(river.noise(u, 0, v) + 0.12 * river.noise(u * 3.1, 9, v * 3.1));
        double valley = dry ? ground - 3 : Math.min(ground, SEA - 5 + fine);
        ground = Mth.lerp(fade(0.008, dry ? 0.16 : 0.21, channel), valley, ground);
        double distance = Math.hypot(x, z);
        ground = Mth.lerp(fade(8, 72, distance), 75, ground);
        if (kind == PlanetKind.CIVILIZED) {
            double edge = Math.max(Math.abs(x - 24), Math.abs(z - 24));
            ground = Mth.lerp(fade(9, 32, edge), 75, ground);
        }
        var profile = landforms.sculpt(site, x, z, ground, fine);
        return finishSurface(x, z, profile.height(), channel, profile);
    }

    private Column rawColumn(int x, int z, PlanetLandforms.Site site) {
        if (kind == PlanetKind.RESOURCE) {
            if (resourcePlanet == null) return VOID;
            if (islands) return islandColumn(x,z);
            var material = resourcePlanet.material();
            var stone = Blocks.STONE.defaultBlockState();
            boolean platform = Math.abs(x) <= 3 && Math.abs(z) <= 3;
            if (!resourcePlanet.ocean()) {
                // The landing check rejects magma. Keep the resource layers intact underneath.
                if (platform && material.is(Blocks.MAGMA_BLOCK))
                    return new Column(SEA, AIR, AIR, material, SEA, stone, 1);
                return new Column(SEA, AIR, AIR, material, SEA, AIR, 0);
            }
            return new Column(16, material, platform ? stone : AIR, stone, 16, AIR, 0);
        }
        if (jets != null) {
            double radius = Math.hypot(x, z);
            double height = jets.height(x, z);
            if (rolling) {
                double belt = fade(0.2, 0.62, uplands.noise(x / 260.0, 13, z / 195.0));
                height = 73 + (height - 79) * (0.21 + 0.46 * belt) + 10 * basin.noise(x / 230.0, 0, z / 132.0);
            }
            double ground = Mth.lerp(fade(6, 40, radius), 76, height);
            return finishSurface(x, z, ground, 1, null);
        }
        if (rolling && landforms != null) return rollingColumn(x, z, site);
        double u = x / width, v = z / (width * stretch);
        double broad = basin.noise(u, 0, v) + 0.42 * basin.noise(u*2.3, 17, v*2.3);
        double peaks = Math.abs(ridge.noise(u*2.8, 0, v*2.8));
        double fine = detail.noise(x/19.0, 0, z/19.0);
        double channel = Math.abs(river.noise(u, 0, v) + 0.25 * river.noise(u*3.7, 9, v*3.7));
        double terrain;
        if (kind != PlanetKind.STANDARD) {
            terrain = continents(x, z, u, v, broad, peaks, fine, channel);
        } else {
            // Quieter foothills, retaining sharp relief along the high ridges.
            double radius = Math.hypot(x, z);
            double roughness = radius <= 8 ? 1 : Mth.clamp((broad - 0.10) * 3, 0, 1);
            double ground = base + relief * (broad - 0.56 * peaks) + (5.5 + 2.5 * roughness) * fine;
            // Ease into the steep outer bank rather than introducing a sharp crease.
            double edge = Math.max(0, channel - 0.10);
            double bank = edge < 0.04 ? edge * edge / 0.08 : edge - 0.02;
            double original = radius <= 8 ? Math.min(ground, 58 + 72 * channel + 190 * Math.max(0, channel - 0.12))
                    : smoothMin(ground, 58 + 72 * channel + 190 * bank, 4);
            double shaped = landscape(u, v, broad, peaks, fine, ground, channel, bank);
            ground = Mth.lerp(fade(16, 96, radius), original, shaped);
            // A continuous raised shelf around the entry keeps even ocean worlds accessible.
            double shelf = 74 - Math.max(0, radius - 5) * 0.66;
            terrain = radius <= 8 ? Math.max(ground, shelf) : -smoothMin(-ground, -shelf, 3);
        }
        PlanetLandforms.Profile profile = null;
        if (landforms != null) {
            double rise = fade(14, 62, Math.hypot(x,z));
            if (kind == PlanetKind.CIVILIZED) {
                rise *= fade(10, 30, Math.max(Math.abs(x - 24), Math.abs(z - 24)));
            }
            double ranges = landforms.ranges(x, z, u, v, terrain, channel, fine);
            profile = landforms.sculpt(site, x, z, ranges, fine);
            terrain = Mth.lerp(rise, terrain, profile.height());
            // Ease the tallest peaks towards the upper limit without shaving them into flat tables.
            if (terrain > 204) terrain = 204 + 16 * (terrain - 204) / (terrain - 188);
        }
        return finishSurface(x, z, terrain, channel, profile);
    }

    private Column finishSurface(int x, int z, double terrain, double channel, PlanetLandforms.Profile profile) {
        int height = Mth.clamp((int)terrain, 24, 220);

        BlockState liquid = AIR, cap = AIR;
        if (!dry && !resources.fluids.empty() && height < SEA) {
            double region = regions.noise(x/128.0, 42, z/128.0);
            liquid = resources.fluids.at(mix((long)Math.floor(region*5)));
            if (frozen && liquid.is(Blocks.WATER)) cap = Blocks.ICE.defaultBlockState();
        }
        // Keep ice oceans intact, but leave room for frost fractures on giant landmasses.
        if (frozen && !resources.ice.empty() && (!liquid.isAir() || kind != PlanetKind.STANDARD
                || regions.noise(x/25.0, 73, z/25.0) > 0.22)) {
            long sample = (long)((regions.noise(x/120.0, 0, z/120.0)+1) * 1000000);
            cap = resources.ice.at(sample);
        }
        Column col = kind == PlanetKind.STANDARD ? surface(x,z,height,channel,liquid,cap) : themed(x,z,height,liquid,cap);
        if (profile != null) col = geology(x, z, col, profile);
        if (kind == PlanetKind.STANDARD && climateStone != null) return fracturedSurface(x,z,col);
        return col;
    }

    private Column fracturedSurface(int x, int z, Column col) {
        // The fractured pattern now controls only the occasional snow or magma accent.
        double u = x + 2.4 * detail.noise(x/13.0, 71, z/13.0);
        double v = z + 2.4 * detail.noise(x/13.0, 93, z/13.0);
        int cell = 24, cx = Mth.floor(u/cell), cz = Mth.floor(v/cell);
        double first = Double.MAX_VALUE, second = Double.MAX_VALUE;
        for (int i=cx-1; i<=cx+1; i++) for (int j=cz-1; j<=cz+1; j++) {
            long hash = mix(seed ^ ChunkPos.asLong(i,j) ^ 0x5297E77BL);
            double dx = u - (i*cell + 5 + (hash & 65535)*14.0/65536);
            double dz = v - (j*cell + 5 + ((hash >>> 16) & 65535)*14.0/65536);
            double d = dx*dx + dz*dz;
            if (d < first) {
                second = first;
                first = d;
            } else if (d < second) second = d;
        }
        double gap = Math.sqrt(second) - Math.sqrt(first);
        var soil = climateStone.block.get().defaultBlockState();
        int depth = CLIMATE_CRUST_DEPTH;
        var cap = col.cap;
        if (col.liquid.isAir() && col.rise == 0 && Math.hypot(x,z) > 12 && cap.isAir()
                && gap < 3 && strata.noise(x/5.0, 33, z/5.0) > 0.39) {
            cap = (volcanic ? Blocks.MAGMA_BLOCK : Blocks.SNOW_BLOCK).defaultBlockState();
        }
        return new Column(col.bed, col.liquid, cap, soil, depth, col.outcrop, col.rise,
                col.cavityFloor, col.cavityRoof, col.layers);
    }

    private Column finishColumn(int x, int z, Column center, Column west, Column east, Column north, Column south) {
        int low = Math.min(Math.min(west.top(), east.top()), Math.min(north.top(), south.top()));
        // Tall walls need an exposed rock face, not a coat of dirt or snow on every ledge.
        // Keep the original soil on gentle slopes so vegetation and villages still have a foothold.
        if (landforms != null && kind.fertile() && center.bed > SEA + 1 && center.bed - low >= 3) {
            var rock = center.soil.is(Blocks.CALCITE) ? Blocks.ANDESITE.defaultBlockState() : ROCK;
            return new Column(center.bed, AIR, AIR, rock, 1, AIR, 0,
                    center.cavityFloor, center.cavityRoof, center.layers);
        }
        if (kind != PlanetKind.STANDARD) return center;
        if (center.rise != 0 || !center.cap.isAir() || !center.liquid.isAir() || Math.hypot(x, z) <= 8)
            return center;
        int high = Math.max(Math.max(west.top(), east.top()), Math.max(north.top(), south.top()));
        // Only bridge a one-block step from its low side. Raising a through-slope
        // would leave a 1.5-block drop on its downhill side.
        if (low < center.bed || high != center.bed + 1) return center;
        var slab = Blocks.COBBLED_DEEPSLATE_SLAB;
        if (climateStone != null && center.soil.is(climateStone.block.get())) slab = climateStone.slab.get();
        else if (center.soil.is(Blocks.BLACKSTONE) || center.soil.is(Blocks.BASALT)
                || center.soil.is(Blocks.SMOOTH_BASALT)) slab = Blocks.BLACKSTONE_SLAB;
        else if (center.soil.is(Blocks.GRAVEL) || center.soil.is(Blocks.TUFF)) slab = Blocks.TUFF_SLAB;
        else if (center.soil.is(Blocks.ANDESITE) || center.soil.is(Blocks.CALCITE)) slab = Blocks.ANDESITE_SLAB;
        return new Column(center.bed, AIR, AIR, center.soil, center.depth, slab.defaultBlockState(), 1,
                center.cavityFloor, center.cavityRoof, center.layers);
    }

    private Column column(int x, int z) {
        var site = landforms == null ? null : landforms.at(x,z);
        var center = rawColumn(x,z,site);
        if (kind == PlanetKind.STANDARD) {
            if (center.rise != 0 || !center.cap.isAir() || !center.liquid.isAir()) return center;
        } else if (landforms == null || center.bed <= SEA + 1) return center;
        return finishColumn(x, z, center, rawColumn(x-1, z, site), rawColumn(x+1, z, site),
                rawColumn(x, z-1, site), rawColumn(x, z+1, site));
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState state,
                                                         StructureManager structures, ChunkAccess chunk) {
        var pos = chunk.getPos();
        var cursor = new BlockPos.MutableBlockPos();
        var surface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        var floor = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        if (kind == PlanetKind.RESOURCE) {
            // Skip the noise grid, ore pass, void columns and all air below each island.
            for (int dx = 0; dx < 16; dx++) for (int dz = 0; dz < 16; dz++) {
                int x = pos.getMinBlockX() + dx, z = pos.getMinBlockZ() + dz;
                Column col = rawColumn(x, z, null);
                if (col.top() == 0) continue;
                for (int y = col.cavityRoof; y < col.top(); y++) {
                    var block = col.at(y);
                    chunk.setBlockState(cursor.set(x,y,z), block, false);
                    if (islands && block.hasBlockEntity()
                            && block.getBlock() instanceof net.minecraft.world.level.block.EntityBlock factory) {
                        var entity = factory.newBlockEntity(cursor.immutable(), block);
                        if (entity != null) chunk.setBlockEntity(entity);
                    }
                }
                surface.update(dx, col.top()-1, dz, col.at(col.top()-1));
                int bed = col.cap.isAir() ? col.height() : col.top();
                floor.update(dx, bed-1, dz, col.at(bed-1));
            }
            return CompletableFuture.completedFuture(chunk);
        }
        // One sample of padding on every side, independent of neighbour chunk load order.
        Column[] grid = new Column[18 * 18];
        var site = landforms == null ? null : landforms.at(pos.getMinBlockX(), pos.getMinBlockZ());
        for (int i = 0; i < grid.length; i++) {
            grid[i] = rawColumn(pos.getMinBlockX() + i / 18 - 1, pos.getMinBlockZ() + i % 18 - 1, site);
        }
        Column[] columns = new Column[16 * 16];
        int highest = 0;
        for (int dx = 0; dx < 16; dx++) for (int dz = 0; dz < 16; dz++) {
            int x = pos.getMinBlockX() + dx, z = pos.getMinBlockZ() + dz;
            int i = (dx + 1) * 18 + dz + 1;
            Column col = finishColumn(x, z, grid[i], grid[i-18], grid[i+18], grid[i-1], grid[i+1]);
            columns[dz * 16 + dx] = col;
            highest = Math.max(highest, col.top());
            surface.update(dx, col.top()-1, dz, col.at(col.top()-1));
            floor.update(dx, col.height()-1, dz, col.at(col.height()-1));
            if (!col.cap.isAir() && col.rise == 0) floor.update(dx, col.top()-1, dz, col.cap);
        }
        // Like the vanilla noise pass, lock each section once. The two WG heightmaps
        // above already know their final heights, even for columns spanning an arch.
        for (int baseY = 0; baseY < highest; baseY += 16) {
            var section = chunk.getSection(chunk.getSectionIndex(baseY));
            section.acquire();
            try {
                for (int i = 0; i < columns.length; i++) {
                    Column col = columns[i];
                    int end = Math.min(col.top(), baseY + 16);
                    for (int y = baseY; y < end; y++) {
                        if (y >= col.cavityFloor && y < col.cavityRoof) continue;
                        section.setBlockState(i & 15, y & 15, i >> 4, col.at(y), false);
                    }
                }
            } finally {
                section.release();
            }
        }
        deposits(chunk, pos, grid);
        return CompletableFuture.completedFuture(chunk);
    }

    private void deposits(ChunkAccess chunk, ChunkPos pos, Column[] grid) {
        var random = new XoroshiroRandomSource(mix(seed ^ mix(pos.toLong())));
        var cursor = new BlockPos.MutableBlockPos();
        // Keep each cluster wholly inside its own chunk so generation order cannot affect it.
        for (int i = 0; i < 19; i++) {
            boolean pocket = i == 0 && !resources.fluids.empty();
            if (!pocket && resources.ores.empty()) continue;
            var block = (pocket ? resources.fluids : resources.ores).at(random.nextLong());
            int x = pos.getMinBlockX()+3+random.nextInt(10), z = pos.getMinBlockZ()+3+random.nextInt(10);
            int y = 5 + random.nextInt(pocket ? 12 : Math.max(1, grid[((x & 15) + 1) * 18 + (z & 15) + 1].bed - 9));
            int length = pocket ? 3 : 1+random.nextInt(3);
            for (int dx=-length; dx<=length; dx++) for (int dz=-2; dz<=2; dz++) for (int dy=-1; dy<=1; dy++) {
                double distance = (double)dx*dx/(length*length) + dz*dz*0.37 + dy*dy*0.8;
                if (distance > 0.76 + random.nextDouble()*0.65) continue;
                cursor.set(x+dx,y+dy,z+dz);
                var host = chunk.getBlockState(cursor);
                if (host.is(Blocks.DEEPSLATE) || host.is(Blocks.TUFF) || host.is(Blocks.ANDESITE)
                        || host.is(Blocks.COBBLED_DEEPSLATE) || host.is(Blocks.CALCITE) || host.is(Blocks.GRAVEL)
                        || host.is(Blocks.BASALT) || host.is(Blocks.BLACKSTONE) || host.is(Blocks.SMOOTH_BASALT)) {
                    chunk.setBlockState(cursor, block, false);
                }
            }
        }
        // Some CFA fluids (e.g. primordial matter) have a bucket but no placeable fluid block.
        if (!resources.supplies.empty() && random.nextInt(6) == 0) {
            BlockPos at = pos.getBlockAt(8, 6 + random.nextInt(12), 8);
            if (!chunk.getBlockState(at).is(Blocks.DEEPSLATE)) return;
            var state = Blocks.BARREL.defaultBlockState();
            chunk.setBlockState(at, state, false);
            var barrel = new BarrelBlockEntity(at, state);
            for (int i=0; i<3; i++) barrel.setItem(i, resources.supplies.at(random.nextLong()).getDefaultInstance());
            chunk.setBlockEntity(barrel);
        }
    }

    record Viewpoint(double x, double y, double z, double yaw, double pitch) {}

    // Compare both ends of the long sight line using the same height sampler as generation.
    Viewpoint viewpoint(PlanetLandforms.Site site) {
        double distance = switch (site.form()) {
            case CRATER -> 64 * site.size();
            case CANYON -> 72 * site.size();
            case ARCH -> 92;
            // Height varies independently of footprint, so narrow peaks also need headroom.
            case PEAK, SPIRES -> 115;
        };
        int target = switch (site.form()) {
            case ARCH -> 108;
            case CANYON -> 94;
            case CRATER -> SEA + 10;
            case SPIRES -> 136;
            case PEAK -> 155;
        };
        int altitude = switch (site.form()) {
            case ARCH -> 86;
            case CANYON -> 118;
            case CRATER -> 201;
            case SPIRES -> 128;
            case PEAK -> 149;
        };
        Viewpoint best = null;
        for (int sign : new int[]{1, -1}) {
            double dx = site.sin() * sign, dz = -site.cos() * sign;
            double y = altitude;
            for (double d = distance; d > distance * 0.35; d -= 4) {
                int x = site.x() + (int)Math.round(dx * d), z = site.z() + (int)Math.round(dz * d);
                int top = column(x, z).top();
                y = Math.max(y, target + (top + 6 - target) * distance / d);
            }
            y = Math.min(245, y);
            if (best == null || y < best.y) {
                best = new Viewpoint(site.x() + 0.5 + distance * dx, y, site.z() + 0.5 + distance * dz,
                        Math.toDegrees(Math.atan2(dx, -dz)), Math.toDegrees(Math.atan2(y - target, distance)));
            }
        }
        return best;
    }

    @Override public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        var col = column(x,z);
        if (col.top() == 0) return 0;
        return type.isOpaque().test(col.at(col.top()-1)) ? col.top() : col.height();
    }
    @Override public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        var col = column(x,z);
        var blocks = new BlockState[getGenDepth()];
        Arrays.setAll(blocks, col::at);
        return new NoiseColumn(0, blocks);
    }
    @Override public void addDebugScreenInfo(List<String> lines, RandomState state, BlockPos pos) {
        lines.add("Planet " + data.getInt("id") + " / " + data.getString("name"));
    }
    @Override protected MapCodec<PlanetGenerator> codec() { return PLANET_CODEC; }
    @Override public int getGenDepth() { return 256; }
    @Override public int getSeaLevel() { return SEA; }
    @Override public int getMinY() { return 0; }
    @Override public void createStructures(RegistryAccess registry, ChunkGeneratorStructureState state,
            StructureManager manager, ChunkAccess chunk, StructureTemplateManager templates) {}
    @Override public void applyCarvers(WorldGenRegion region, long seed, RandomState state, BiomeManager biomes,
            StructureManager structures, ChunkAccess chunk, GenerationStep.Carving step) {}
    @Override public void buildSurface(WorldGenRegion region, StructureManager structures, RandomState state, ChunkAccess chunk) {
        if (living != null) living.decorate(chunk);
        if (kind == PlanetKind.STANDARD) scatterPillars(chunk);
        if (kind == PlanetKind.STANDARD) biomes.ifPresent(source -> scatterGroundCover(chunk, source));
    }

    private void scatterGroundCover(ChunkAccess chunk, PlanetBiomes source) {
        var pos = chunk.getPos();
        var cursor = new BlockPos.MutableBlockPos();
        var height = Heightmap.Types.WORLD_SURFACE_WG;
        // Consider patch origins on both sides of a chunk edge, but write only our own blocks.
        int minX = pos.getMinBlockX(), minZ = pos.getMinBlockZ();
        for (int gx = Math.floorDiv(minX-3,9); gx <= Math.floorDiv(minX+18,9); gx++) {
            for (int gz = Math.floorDiv(minZ-3,9); gz <= Math.floorDiv(minZ+18,9); gz++) {
                var random = new XoroshiroRandomSource(mix(seed ^ ChunkPos.asLong(gx,gz) ^ 0x795C240B3L));
                int cx = gx*9 + random.nextInt(9), cz = gz*9 + random.nextInt(9);
                var region = source.region(cx >> 2, cz >> 2);
                int tries = switch (region) {
                    case FLATS -> 1;
                    case SCREE -> 4;
                    case CRYSTALS -> 3;
                };
                for (int i=0; i<tries; i++) {
                    int x = cx + random.nextInt(4) - random.nextInt(4);
                    int z = cz + random.nextInt(4) - random.nextInt(4);
                    // Draw all randomness before rejecting a candidate so both chunks see the same patch.
                    int roll = random.nextInt(100);
                    if (x<minX || x>=minX+16 || z<minZ || z>=minZ+16 || Math.hypot(x,z)<12) continue;
                    int dx = x & 15, dz = z & 15;
                    int y = chunk.getHeight(height,dx,dz);
                    if (y < chunk.getMinBuildHeight() || y+1 >= chunk.getMaxBuildHeight()) continue;
                    var floor = chunk.getBlockState(cursor.set(x,y,z));
                    if (!floor.getFluidState().isEmpty() || !floor.isCollisionShapeFullBlock(chunk,cursor)) continue;
                    boolean seam = climateStone != null && (floor.is(Blocks.MAGMA_BLOCK)
                            || floor.is(Blocks.SNOW_BLOCK) || strata.noise(x/8.0, 33, z/8.0) > 0.34);
                    boolean shore = !dry && !resources.fluids.empty() && Math.abs(y+1-SEA)<=2;
                    boolean slope = chunk.getHeight(height,dx^1,dz) >= y+2 || chunk.getHeight(height,dx,dz^1) >= y+2;
                    if (!seam && !slope && !shore && region == PlanetBiomes.Region.FLATS && roll >= 28) continue;
                    int form;
                    if (seam) form = roll < 45 ? 3 : 2;
                    else if (shore) form = roll < 72 ? 0 : 1;
                    else if (slope) form = roll < 60 ? 1 : 0;
                    else form = switch (region) {
                        case FLATS -> 0;
                        case SCREE -> roll < 50 ? 0 : roll < 90 ? 1 : 2;
                        case CRYSTALS -> roll < 45 ? 2 : roll < 80 ? 3 : 1;
                    };
                    cursor.setY(y+1);
                    if (chunk.getBlockState(cursor).isAir())
                        chunk.setBlockState(cursor, groundCover[form].block.get().defaultBlockState(), false);
                }
            }
        }
    }

    private void scatterPillars(ChunkAccess chunk) {
        var pos = chunk.getPos();
        var random = new XoroshiroRandomSource(mix(seed ^ pos.toLong() ^ 0x31CA715E9L));
        var cursor = new BlockPos.MutableBlockPos();
        // Disjoint patches stay inside this chunk, independent of neighbor generation order.
        for (int patch = 0; patch < 4; patch++) {
            if (!random.nextBoolean()) continue;
            int cx = pos.getMinBlockX() + (patch & 1) * 8 + 2 + random.nextInt(4);
            int cz = pos.getMinBlockZ() + (patch >> 1) * 8 + 2 + random.nextInt(4);
            if (biomes.isPresent() && biomes.get().region(cx >> 2, cz >> 2) == PlanetBiomes.Region.FLATS
                    && (mix(seed ^ ChunkPos.asLong(cx,cz)) & 3) != 0) continue;
            int count = 1 + random.nextInt(3);
            for (int i = 0; i < count; i++) {
                int x = i == 0 ? cx : cx + random.nextInt(5) - 2;
                int z = i == 0 ? cz : cz + random.nextInt(5) - 2;
                if (Math.hypot(x,z) < 12) continue;
                int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x & 15, z & 15);
                if (y < chunk.getMinBuildHeight() || y + 1 >= chunk.getMaxBuildHeight()) continue;
                var support = chunk.getBlockState(cursor.set(x,y,z));
                if (!support.getFluidState().isEmpty() || !support.isCollisionShapeFullBlock(chunk,cursor)) continue;
                cursor.setY(y+1);
                if (!chunk.getBlockState(cursor).isAir()) continue;
                var pillar = pillars[random.nextInt(pillars.length)].block.get().defaultBlockState();
                chunk.setBlockState(cursor, pillar, false);
            }
        }
    }
    @Override public void spawnOriginalMobs(WorldGenRegion region) {
        if (living != null) living.populate(region);
    }
}
