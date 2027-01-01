package com.milk.anvilplus.client;

import com.milk.anvilplus.AnvilPlus;
import com.milk.anvilplus.PlanetAtmosphere;
import com.milk.anvilplus.PlanetTravel;
import dev.dubhe.anvilcraft.block.entity.celestial.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = AnvilPlus.MODID, value = Dist.CLIENT)
public final class PlanetAir {
    private static final RandomSource RANDOM = RandomSource.create();

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null || mc.player == null || mc.isPaused()) return;
        var id = level.dimension().location();
        if (!id.equals(PlanetTravel.PLANET.location()) &&
                !(id.getNamespace().equals(AnvilPlus.MODID) && id.getPath().startsWith("planet/"))) return;
        var camera = mc.gameRenderer.getMainCamera();
        if (!camera.isInitialized() || camera.getFluidInCamera() != FogType.NONE) return;
        var sky = PlanetAtmosphere.current(id);
        // At most two local motes per tick. Airless worlds only have occasional drifting dust.
        int count = sky.wind() > 0 ? 2 : RANDOM.nextFloat() < 0.28f + sky.density()*0.65f ? 1 : 0;
        var eye = camera.getPosition();
        for (int i = 0; i < count; i++) {
            double x = eye.x + RANDOM.nextDouble()*20-10, z = eye.z + RANDOM.nextDouble()*20-10;
            double y = eye.y + RANDOM.nextDouble()*9-3;
            var pos = BlockPos.containing(x,y,z);
            if (eye.distanceToSqr(x,y,z) < 4 || !level.hasChunkAt(pos) || !level.isEmptyBlock(pos)) continue;
            var type = particle(PlanetAtmosphere.theme(id), PlanetAtmosphere.body(sky));
            double speed = 0.012 + sky.wind()*0.036;
            double angle = sky.phase()*Math.PI*2;
            level.addParticle(type, x,y,z, Math.cos(angle)*speed, type == ParticleTypes.SNOWFLAKE ? -0.025 : 0.006,
                    Math.sin(angle)*speed);
        }
    }

    private static SimpleParticleType particle(int theme, CelestialBodyData body) {
        return switch (theme) {
            case 1 -> ParticleTypes.CRIMSON_SPORE;
            case 2 -> ParticleTypes.WHITE_ASH;
            case 3 -> ParticleTypes.ELECTRIC_SPARK;
            case 4 -> ParticleTypes.REVERSE_PORTAL;
            case 5, 6, 7 -> ParticleTypes.SPORE_BLOSSOM_AIR;
            default -> {
                if (body instanceof GiantPlanetData giant)
                    yield giant.pressureType() == PressureType.ICE ? ParticleTypes.SNOWFLAKE : ParticleTypes.ASH;
                var temperature = body instanceof RockyPlanetData rock ? rock.temperature()
                        : body instanceof SpecialCelestialBodyData special ? special.temperature() : Temperature.MILD;
                yield switch (temperature) {
                    case COLD, FREEZING -> ParticleTypes.SNOWFLAKE;
                    case HOT, SCORCHED -> RANDOM.nextInt(10) == 0 ? ParticleTypes.SMALL_FLAME : ParticleTypes.ASH;
                    default -> ParticleTypes.WHITE_ASH;
                };
            }
        };
    }
}
