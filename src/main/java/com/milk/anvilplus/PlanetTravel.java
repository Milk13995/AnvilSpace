package com.milk.anvilplus;

import dev.dubhe.anvilcraft.block.entity.CelestialForgingAnvilBlockEntity;
import dev.dubhe.anvilcraft.block.entity.celestial.CelestialBodyData;
import dev.dubhe.anvilcraft.block.entity.celestial.CelestialBodyNames;
import dev.dubhe.anvilcraft.block.entity.celestial.GiantPlanetData;
import dev.dubhe.anvilcraft.block.entity.celestial.RockyPlanetData;
import dev.dubhe.anvilcraft.block.entity.celestial.SpecialCelestialBodyData;
import dev.dubhe.anvilcraft.block.entity.celestial.SpecialCelestialBodyRecipe;
import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@EventBusSubscriber(modid = AnvilPlus.MODID)
public final class PlanetTravel {
    public static final ResourceKey<Level> PLANET = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(AnvilPlus.MODID, "deathly_planet"));
    private static final String ORIGIN = "anvil_plus:planet_origin";
    private static final String DESCENT = "anvil_plus:descent";
    private static final int DROP_HEIGHT = 300;
    private record Trip(ServerLevel source, BlockPos center, int clearance, long seed) {}
    private static final Map<ServerPlayer, Trip> pending = new HashMap<>();

    private PlanetTravel() {}

    public static boolean supports(ServerLevel level, CelestialBodyData body) {
        if (body instanceof RockyPlanetData || body instanceof GiantPlanetData
                || PlanetKind.special(body) != PlanetKind.STANDARD) return true;
        if (!(body instanceof SpecialCelestialBodyData special) || special.isLandable()) return false;
        // Resolve the exact recipe, including custom paths. Keep built-in non-planets and easter eggs native.
        var id = ResourceLocation.tryParse(special.recipeId());
        return id != null && !id.getNamespace().equals("anvilcraft")
                && level.getRecipeManager().byKey(id).map(holder ->
                holder.value() instanceof SpecialCelestialBodyRecipe recipe && recipe.landing().isEmpty()).orElse(false);
    }

    public static void rememberOrigin(ServerPlayer player, ServerLevel source, BlockPos center, int clearance) {
        CompoundTag tag = new CompoundTag();
        tag.putString("dimension", source.dimension().location().toString());
        tag.putLong("center", center.asLong());
        tag.putInt("clearance", clearance);
        player.getPersistentData().put(ORIGIN, tag);
    }

    public static boolean materialAvailable(CelestialBodyData body, Entity entity) {
        if (!(body instanceof SpecialCelestialBodyData special)
                || !ResourcePlanet.matches(special) || ResourcePlanet.restore(special) != null) return true;
        if (entity instanceof ServerPlayer player)
            player.sendSystemMessage(Component.translatable("message.anvil_plus.missing_material"));
        return false;
    }

    public static void awardLanding(ServerPlayer player, String id) {
        var advancement = player.serverLevel().getServer().getAdvancements()
                .get(ResourceLocation.fromNamespaceAndPath(AnvilPlus.MODID, id));
        if (advancement != null) player.getAdvancements().award(advancement, "land");
    }

    private static void touchDown(ServerPlayer player) {
        var data = player.getPersistentData();
        if (!data.contains(DESCENT)) return;
        boolean arrived = data.getString(DESCENT).equals(player.level().dimension().location().toString());
        data.remove(DESCENT);
        if (arrived && !player.isSpectator()) awardLanding(player, "hard_landing");
    }

    // Fall events fire before lethal impact. Water and creative-mode landings can skip them.
    @SubscribeEvent public static void impact(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getDistance() > 0) touchDown(player);
    }

    @SubscribeEvent public static void landed(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getPersistentData().contains(DESCENT)
                && (player.onGround() || player.isInWater() || player.isInLava())) touchDown(player);
    }

    @SubscribeEvent public static void clearDescent(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) player.getPersistentData().remove(DESCENT);
    }

    public static boolean isPlanet(ServerLevel level) {
        return level.dimension().equals(PLANET) || level.dimensionTypeRegistration().is(PlanetIndex.OVERWORLD_TYPE)
                || level.getChunkSource().getGenerator() instanceof PlanetGenerator;
    }

    public static boolean queue(ServerPlayer player, BlockPos center, int gravityRadius) {
        if (player.isSpectator() || !player.isAlive() || player instanceof FakePlayer
                || center == null || isPlanet(player.serverLevel())
                || player.serverLevel().getServer().getLevel(PLANET) == null) return false;
        if (!(player.level().getBlockEntity(center) instanceof CelestialForgingAnvilBlockEntity anvil)) return false;
        pending.putIfAbsent(player, new Trip(player.serverLevel(), center.immutable(), gravityRadius + 3, anvil.getBodySeed()));
        return true;
    }

    // Contact can run inside Entity.move. Finish movement before changing the player's level.
    @SubscribeEvent
    public static void finishTrips(ServerTickEvent.Post event) {
        if (pending.isEmpty()) return;
        var trips = Map.copyOf(pending);
        pending.clear();
        trips.forEach((player, trip) -> {
            if (!player.isAlive() || player.hasDisconnected() || player.isSpectator()
                    || player.level() != trip.source()) return;
            if (!(trip.source().getBlockEntity(trip.center()) instanceof CelestialForgingAnvilBlockEntity anvil)
                    || anvil.getBodySeed() != trip.seed()) return;
            var body = anvil.getCelestialBodyData();
            if (!supports(trip.source(), body)) return;
            if (!materialAvailable(body, player)) return;
            ServerLevel planet = PlanetIndex.destination(trip.source(), anvil);
            BlockPos landing = findBank(planet, BlockPos.ZERO);
            if (!transfer(player, planet, landing == null ? null : landing.above(DROP_HEIGHT))) return;
            player.setOnGround(false);
            if (player.getAbilities().flying) {
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
            }
            player.getPersistentData().putString(DESCENT, planet.dimension().location().toString());
            rememberOrigin(player, trip.source(), trip.center(), trip.clearance());
            String key = CelestialBodyNames.key(body);
            Component name = body instanceof SpecialCelestialBodyData special
                    ? Component.translatableWithFallback(key, special.name().replace('_', ' '))
                    : Component.translatable(key);
            player.sendSystemMessage(Component.translatable("message.anvil_plus.arrive",
                    name, planet.dimension().location().getPath().substring("planet/".length()))
                    .append(String.format(java.util.Locale.ROOT, "  ·  %.2f g", PlanetGravity.multiplier(planet))));
        });
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        pending.clear();
    }

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event) {
        var locate = Commands.literal("locate").requires(source -> source.hasPermission(2));
        for (var form : PlanetLandforms.Form.values()) {
            locate.then(Commands.literal(form.name().toLowerCase(Locale.ROOT))
                    .executes(ctx -> locate(ctx.getSource(), form)));
        }
        event.getDispatcher().register(Commands.literal("anvilplus")
                .then(locate)
                .then(Commands.literal("return").executes(ctx -> back(ctx.getSource().getPlayerOrException()))));
    }

    private static int locate(CommandSourceStack source, PlanetLandforms.Form form) {
        var level = source.getLevel();
        if (!(level.getChunkSource().getGenerator() instanceof PlanetGenerator generator) || generator.landforms == null) {
            source.sendFailure(Component.translatable("message.anvil_plus.no_landforms"));
            return 0;
        }
        var pos = BlockPos.containing(source.getPosition());
        var border = level.getWorldBorder();
        var site = generator.landforms.nearest(form, pos.getX(), pos.getZ(),
                candidate -> border.isWithinBounds(new BlockPos(candidate.x(), 0, candidate.z())));
        if (site == null) {
            source.sendFailure(Component.translatable("message.anvil_plus.not_found"));
            return 0;
        }
        var label = Component.translatable("landform.anvil_plus." + form.name().toLowerCase(Locale.ROOT));
        var message = Component.translatable("message.anvil_plus.landform", label, site.x(), site.z());
        if (source.getEntity() instanceof ServerPlayer viewer && viewer.isSpectator()) {
            // Suggest a camera position, never load chunks or teleport during a search.
            var view = generator.viewpoint(site);
            if (!border.isWithinBounds(BlockPos.containing(view.x(), view.y(), view.z()))) {
                source.sendSuccess(() -> message, false);
                return 1;
            }
            String tp = String.format(Locale.ROOT, "/tp @s %.1f %.1f %.1f %.1f %.1f",
                    view.x(), view.y(), view.z(), view.yaw(), view.pitch());
            message.append(" ").append(Component.translatable("message.anvil_plus.viewpoint")
                    .withStyle(style -> style.withUnderlined(true).withColor(0x7EDDD9)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, tp))));
        }
        source.sendSuccess(() -> message, false);
        return 1;
    }

    static int back(ServerPlayer player) {
        if (!isPlanet(player.serverLevel())) {
            player.sendSystemMessage(Component.translatable("message.anvil_plus.outside"));
            return 0;
        }
        var server = player.serverLevel().getServer();
        var tag = player.getPersistentData().getCompound(ORIGIN);
        var id = ResourceLocation.tryParse(tag.getString("dimension"));
        var source = id == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
        BlockPos landing = null;
        if (source != null && source != player.level() && tag.contains("center")) {
            landing = findLanding(source, BlockPos.of(tag.getLong("center")), Math.max(6, tag.getInt("clearance")));
        }
        if (landing == null) {
            source = server.overworld();
            landing = findLanding(source, source.getSharedSpawnPos(), 0);
        }
        if (!transfer(player, source, landing)) return 0;
        player.getPersistentData().remove(ORIGIN);
        return 1;
    }

    // A river can occupy the whole arrival chunk. Try the closest dry columns first.
    private static BlockPos findBank(ServerLevel planet, BlockPos origin) {
        BlockPos base = planet.getWorldBorder().clampToBounds(origin);
        for (int r = 0; r <= 128; r += r < 16 ? 1 : 4) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos column = base.relative(side, r);
                if (!planet.getWorldBorder().isWithinBounds(column)) continue;
                planet.getChunkAt(column);
                BlockPos feet = planet.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);
                if (feet.getY() + 1 < planet.getMaxBuildHeight() && planet.isEmptyBlock(feet)
                        && planet.isEmptyBlock(feet.above()) && safeFloor(planet, feet.below())) return feet;
                if (r == 0) break;
            }
        }
        return null;
    }

    private static boolean safeFloor(ServerLevel level, BlockPos pos) {
        var floor = level.getBlockState(pos);
        return floor.isFaceSturdy(level, pos, Direction.UP) && floor.getFluidState().isEmpty()
                && !floor.is(Blocks.MAGMA_BLOCK) && !(floor.getBlock() instanceof CampfireBlock)
                && !floor.is(Blocks.CACTUS);
    }

    // Search outside the original gravity field on return. Never clear or replace player builds.
    private static BlockPos findLanding(ServerLevel level, BlockPos origin, int clearance) {
        BlockPos base = level.getWorldBorder().clampToBounds(origin);
        for (int r = clearance; r <= clearance + 6; r++) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos column = base.relative(side, r);
                if (!level.getWorldBorder().isWithinBounds(column)) continue;
                level.getChunkAt(column);
                int top = Math.min(level.getMaxBuildHeight() - 2,
                        level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ()));
                if (level.dimensionType().hasCeiling()) top = Math.min(top,
                        level.getMinBuildHeight() + level.dimensionType().logicalHeight() - 2);
                for (int y = top; y > level.getMinBuildHeight(); y--) {
                    BlockPos feet = column.atY(y);
                    if (!level.isEmptyBlock(feet) || !level.isEmptyBlock(feet.above())) continue;
                    if (safeFloor(level, feet.below())) return feet;
                }
                if (r == 0) break;
            }
        }
        return null;
    }

    private static boolean transfer(ServerPlayer player, ServerLevel target, BlockPos feet) {
        if (feet == null) {
            player.sendSystemMessage(Component.translatable("message.anvil_plus.unsafe"));
            return false;
        }
        player.stopRiding();
        if (!player.teleportTo(target, feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5,
                Set.of(), player.getYRot(), player.getXRot())) return false;
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.resetFallDistance();
        return true;
    }
}

