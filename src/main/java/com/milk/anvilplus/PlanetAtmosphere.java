package com.milk.anvilplus;

import dev.dubhe.anvilcraft.block.entity.celestial.*;
import dev.dubhe.anvilcraft.util.GravityManager;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@EventBusSubscriber(modid = AnvilPlus.MODID)
public record PlanetAtmosphere(ResourceLocation dimension, int horizon, float density, float clouds,
                               float wind, float phase) {
    private record Environment(PlanetAtmosphere sky, double gravity, int theme, CompoundTag body) implements CustomPacketPayload {
        @Override public Type<Environment> type() { return TYPE; }
    }

    private static final CustomPacketPayload.Type<Environment> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(AnvilPlus.MODID, "atmosphere"));
    private static final PlanetAtmosphere DEFAULT = new PlanetAtmosphere(
            PlanetTravel.PLANET.location(), 0x425C7D, 0, 0, 0, 0);
    private static PlanetAtmosphere received = DEFAULT;
    private static int theme;
    private static CelestialBodyData receivedBody;

    public static CelestialBodyData body(PlanetAtmosphere sky) {
        return sky == received ? receivedBody : null;
    }

    public static int theme(ResourceLocation dimension) {
        return received.dimension.equals(dimension) ? theme : 0;
    }

    public static PlanetAtmosphere current(ResourceLocation dimension) {
        return received.dimension.equals(dimension) ? received : DEFAULT;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        var skyCodec = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC, PlanetAtmosphere::dimension,
                ByteBufCodecs.INT, PlanetAtmosphere::horizon,
                ByteBufCodecs.FLOAT, PlanetAtmosphere::density,
                ByteBufCodecs.FLOAT, PlanetAtmosphere::clouds,
                ByteBufCodecs.FLOAT, PlanetAtmosphere::wind,
                ByteBufCodecs.FLOAT, PlanetAtmosphere::phase,
                PlanetAtmosphere::new);
        event.registrar("4").playToClient(TYPE, StreamCodec.composite(
                skyCodec, Environment::sky, ByteBufCodecs.DOUBLE, Environment::gravity,
                ByteBufCodecs.INT, Environment::theme, ByteBufCodecs.COMPOUND_TAG, Environment::body,
                Environment::new), (packet, context) -> {
                    receivedBody = CelestialBodyData.fromTag(packet.body);
                    received = packet.sky;
                    theme = packet.theme;
                    var level = context.player().level();
                    if (!level.dimension().location().equals(received.dimension)
                            || GravityManager.getDimensionGravity(level) != packet.gravity) {
                        GravityManager.registerDimensionGravity(
                                ResourceKey.create(Registries.DIMENSION, received.dimension), packet.gravity);
                    }
                });
    }

    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e) { sync(e); }
    @SubscribeEvent public static void change(PlayerEvent.PlayerChangedDimensionEvent e) { sync(e); }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e) { sync(e); }

    private static void sync(PlayerEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var level = player.serverLevel();
        var body = PlanetIndex.bodyFor(level);
        if (body == null) return;
        if (level.dimensionTypeRegistration().is(PlanetIndex.OVERWORLD_TYPE)) {
            PacketDistributor.sendToPlayer(player, new Environment(
                    of(level.dimension().location(), body, level.getSeed(), PlanetKind.LEGACY_OVERWORLD),
                    PlanetGravity.multiplier(level), PlanetKind.LEGACY_OVERWORLD.sky, body.toTag()));
        } else if (level.getChunkSource().getGenerator() instanceof PlanetGenerator generator) {
            PacketDistributor.sendToPlayer(player, new Environment(
                    generator.atmosphere(player.level().dimension().location()), generator.gravity, generator.kind.sky, body.toTag()));
        }
    }

    static PlanetAtmosphere of(ResourceLocation id, CelestialBodyData body, long seed, PlanetKind kind) {
        float phase = new java.util.Random(seed).nextFloat();
        // A separate random stream keeps the existing orbital phase and cloud motion intact.
        float variation = new java.util.SplittableRandom(seed ^ 0x58BACF17C96D248AL).nextFloat();
        if (body instanceof SpecialCelestialBodyData special) {
            int color = special.hasAtmosphere() ? special.atmosphereColor().rgba() & 0xffffff : switch (kind) {
                case INTELLIGENCE -> 0x094948;
                case ERROR -> 0x380735;
                default -> 0x100E22;
            };
            float density = special.hasAtmosphere() ? 0.28f + variation * 0.69f : 0;
            return new PlanetAtmosphere(id, color, density, 0.68f, 0, phase);
        }
        if (body instanceof RockyPlanetData rock) {
            if (!rock.hasAtmosphere()) return new PlanetAtmosphere(id, 0x030510, 0, 0, 0, 0);
            int color = switch (rock.temperature()) {
                case FREEZING -> 0x84CEDD;
                case COLD -> 0x8298D3;
                case MILD -> 0x5B96D8;
                case HOT -> 0xE19A65;
                case SCORCHED -> 0xDA5435;
            };
            float clouds = switch (rock.liquidCoverage()) {
                case NONE -> 0.05f;
                case LOW -> 0.25f;
                case MEDIUM -> 0.5f;
                case HIGH -> 0.75f;
            };
            float density = 0.18f + clouds * 0.22f + variation * 0.60f;
            return new PlanetAtmosphere(id, color, density, clouds, 0, phase);
        }
        GiantPlanetData giant = (GiantPlanetData) body;
        float wind = giant.windSpeed() == WindSpeed.HIGH ? 1 : 2;
        if (giant.pressureType() == PressureType.GAS) {
            return new PlanetAtmosphere(id, 0xF2A253, 1.32f + variation * 0.30f, 1.0f, wind, phase);
        }
        return new PlanetAtmosphere(id, 0x53B9CC, 0.86f + variation * 0.14f, 0.95f, wind, phase);
    }
}
