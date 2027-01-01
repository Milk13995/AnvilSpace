package com.milk.anvilplus;

import com.milk.anvilplus.mixin.PlanetServerAccess;
import dev.dubhe.anvilcraft.block.entity.CelestialForgingAnvilBlockEntity;
import dev.dubhe.anvilcraft.block.entity.celestial.CelestialBodyNames;
import dev.dubhe.anvilcraft.block.entity.celestial.GiantPlanetData;
import dev.dubhe.anvilcraft.block.entity.celestial.PressureType;
import dev.dubhe.anvilcraft.block.entity.celestial.PlanetaryResourceSet;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.progress.LoggerChunkProgressListener;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import dev.dubhe.anvilcraft.block.entity.celestial.CelestialBodyData;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;

import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = AnvilPlus.MODID)
public final class PlanetIndex extends SavedData {
    static final ResourceKey<DimensionType> OVERWORLD_TYPE = ResourceKey.create(Registries.DIMENSION_TYPE,
            ResourceLocation.fromNamespaceAndPath(AnvilPlus.MODID, "overworld_planet"));

    private static final String ANVIL_ID = "anvil_plus:controller";
    private final Map<Integer, CompoundTag> planets = new LinkedHashMap<>();
    private int next = 3000;

    static ResourceKey<Level> key(int id) {
        return ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(AnvilPlus.MODID, "planet/" + id));
    }

    private static PlanetIndex get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new Factory<>(PlanetIndex::new, PlanetIndex::load), "anvil_plus_planets");
    }

    private static PlanetIndex load(CompoundTag tag, HolderLookup.Provider registries) {
        PlanetIndex index = new PlanetIndex();
        index.next = Math.max(3000, tag.getInt("next"));
        for (Tag value : tag.getList("planets", Tag.TAG_COMPOUND)) {
            CompoundTag data = (CompoundTag) value;
            int id = data.getInt("id");
            index.planets.put(id, data);
            index.next = Math.max(index.next, id + 1);
        }
        return index;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("next", next);
        ListTag list = new ListTag();
        planets.values().forEach(data -> list.add(data.copy()));
        tag.put("planets", list);
        return tag;
    }

    @SubscribeEvent
    public static void restore(ServerStartingEvent event) {
        // All saved destinations must exist before the first player loads, including offline travellers.
        MinecraftServer server = event.getServer();
        get(server).planets.forEach((id, data) -> {
            var body = CelestialBodyData.fromTag(data.getCompound("identity").getCompound("body"));
            if (body instanceof dev.dubhe.anvilcraft.block.entity.celestial.SpecialCelestialBodyData special
                    && ResourcePlanet.matches(special) && ResourcePlanet.restore(special) == null) {
                AnvilPlus.LOGGER.warn("Skipping planet {} with missing material {}", id, special.recipeId());
                return;
            }
            open(server, id, data);
        });
    }

    static CelestialBodyData bodyFor(ServerLevel level) {
        var path = level.dimension().location().getPath();
        if (!path.startsWith("planet/")) return null;
        try {
            var data = get(level.getServer()).planets.get(Integer.parseInt(path.substring("planet/".length())));
            return data == null ? null : CelestialBodyData.fromTag(data.getCompound("identity").getCompound("body"));
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    public static ServerLevel destination(ServerLevel source, CelestialForgingAnvilBlockEntity anvil) {
        var server = source.getServer();
        var index = get(server);
        var persistent = anvil.getPersistentData();
        if (!persistent.hasUUID(ANVIL_ID)) {
            persistent.putUUID(ANVIL_ID, UUID.randomUUID());
            anvil.setChanged();
        }
        var body = anvil.getCelestialBodyData();
        CompoundTag identity = new CompoundTag();
        identity.putUUID("anvil", persistent.getUUID(ANVIL_ID));
        identity.putString("source", source.dimension().location().toString());
        identity.putLong("pos", anvil.getBlockPos().asLong());
        identity.putLong("bodySeed", anvil.getBodySeed());
        identity.put("body", body.toTag());
        // A new civilization can appear on an already visited world. Keep both stages
        // reachable without overwriting the earlier terrain or player builds.
        var current = PlanetKind.of(body, anvil.getPlanetaryResourceSet());
        for (var entry : index.planets.entrySet()) {
            if (!identity.equals(entry.getValue().get("identity"))) continue;
            var saved = PlanetaryResourceSet.fromTag(entry.getValue().getCompound("resources"));
            if (PlanetKind.of(body, saved) == current) return open(server, entry.getKey(), entry.getValue());
        }
        var storage = ((PlanetServerAccess) server).anvilPlus$storage();
        while (server.getLevel(key(index.next)) != null || Files.exists(storage.getDimensionPath(key(index.next)))) index.next++;
        int id = index.next++;
        CompoundTag data = new CompoundTag();
        data.putInt("id", id);
        // Pin the generator per destination, including after a restart. Older entries have version 0.
        data.putInt("terrainVersion", PlanetLandforms.VERSION);
        if (body instanceof GiantPlanetData giant && giant.pressureType() == PressureType.GAS
                && current == PlanetKind.STANDARD) data.putInt("jetVersion", 1);
        data.put("identity", identity);
        data.putLong("seed", anvil.getBodySeed());
        data.putInt("mass", anvil.getStellarMass());
        data.putInt("age", anvil.getAgeAnvilCount());
        data.putString("name", CelestialBodyNames.key(body));
        if (anvil.getPlanetaryResourceSet() != null) data.put("resources", anvil.getPlanetaryResourceSet().toTag());
        index.planets.put(id, data);
        index.setDirty();
        return open(server, id, data);
    }

    private static ServerLevel open(MinecraftServer server, int id, CompoundTag data) {
        var key = key(id);
        var loaded = server.getLevel(key);
        if (loaded != null) return loaded;
        var access = (PlanetServerAccess) server;
        var world = server.getWorldData();
        var registries = server.registryAccess();
        var body = CelestialBodyData.fromTag(data.getCompound("identity").getCompound("body"));
        long seed = data.getLong("seed");
        LevelStem stem;
        // Only old index records use this preset. New travel uses AnvilCraft's own landing rule.
        if (body instanceof dev.dubhe.anvilcraft.block.entity.celestial.SpecialCelestialBodyData special
                && special.recipeId().equals("anvilcraft:special_celestial_body/overworld_like")) {
            var climates = registries.registryOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST)
                    .getHolderOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD);
            var settings = registries.registryOrThrow(Registries.NOISE_SETTINGS)
                    .getHolderOrThrow(NoiseGeneratorSettings.OVERWORLD);
            var type = registries.registryOrThrow(Registries.DIMENSION_TYPE).getHolderOrThrow(OVERWORLD_TYPE);
            stem = new LevelStem(type, new NoiseBasedChunkGenerator(MultiNoiseBiomeSource.createFromPreset(climates), settings));
        } else {
            var template = server.getLevel(PlanetTravel.PLANET);
            var biome = registries.registryOrThrow(Registries.BIOME)
                    .getHolderOrThrow(ResourceKey.create(Registries.BIOME, PlanetTravel.PLANET.location()));
            var inventory = PlanetaryResourceSet.fromTag(data.getCompound("resources"));
            var regions = PlanetKind.of(body, inventory) == PlanetKind.STANDARD
                    ? java.util.Optional.of(PlanetBiomes.create(registries, seed))
                    : java.util.Optional.<PlanetBiomes>empty();
            stem = new LevelStem(template.dimensionTypeRegistration(), new PlanetGenerator(biome, data, regions));
        }
        dev.dubhe.anvilcraft.util.GravityManager.registerDimensionGravity(key,
                PlanetGravity.surface(data.getInt("mass"), body.size()));
        var level = new ServerLevel(server, access.anvilPlus$executor(), access.anvilPlus$storage(),
                new DerivedLevelData(world, world.overworldData()), key, stem, LoggerChunkProgressListener.createCompleted(),
                false, BiomeManager.obfuscateSeed(seed), List.of(), false, null) {
            @Override public long getSeed() { return seed; }
        };
        server.forgeGetWorldMap().put(key, level);
        server.markWorldsDirty();
        NeoForge.EVENT_BUS.post(new LevelEvent.Load(level));
        AnvilPlus.LOGGER.info("Opened {} ({})", key.location(), data.getString("name"));
        return level;
    }
}
