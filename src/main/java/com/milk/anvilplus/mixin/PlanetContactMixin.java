package com.milk.anvilplus.mixin;

import com.milk.anvilplus.PlanetTravel;
import dev.dubhe.anvilcraft.block.entity.celestial.CelestialBodyData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "dev.dubhe.anvilcraft.block.entity.CfaGravityController", remap = false)
abstract class PlanetContactMixin {
    @Shadow private boolean active;
    @Shadow private double bodyRadius;
    @Shadow private Vec3 center;
    @Shadow private int radius;

    @Unique private BlockPos anvilPlus$controller;

    // The native swept collision already selected this body. Replace only its player damage.
    @Inject(method = "handleEntityContact", at = @At("HEAD"), cancellable = true)
    private void anvilPlus$contact(Level level, CelestialBodyData body, Entity entity, CallbackInfo ci) {
        if (active && entity instanceof ServerPlayer player && player.level() == level
                && PlanetTravel.supports(player.serverLevel(), body)
                && PlanetTravel.queue(player, anvilPlus$controller, radius)) ci.cancel();
    }

    // AnvilCraft skips flying players and its movement hook does not run on stationary players.
    @Inject(method = "tick", at = @At("TAIL"))
    private void anvilPlus$overlap(Level level, BlockPos pos, boolean amplified, boolean amplifierPresent,
                                  CelestialBodyData body, int mass, int signal, CallbackInfo ci) {
        anvilPlus$controller = pos;
        if (!active || !(level instanceof ServerLevel server) || !PlanetTravel.supports(server, body)) return;
        double r = bodyRadius + 1.0e-7;
        AABB bounds = AABB.ofSize(center, 2*r, 2*r, 2*r);
        for (ServerPlayer player : server.getEntitiesOfClass(ServerPlayer.class, bounds)) {
            if (player.getBoundingBox().distanceToSqr(center) <= r*r) PlanetTravel.queue(player, anvilPlus$controller, radius);
        }
    }
}
