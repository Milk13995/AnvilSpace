package com.milk.anvilplus.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.milk.anvilplus.PlanetIndex;
import com.milk.anvilplus.PlanetTravel;
import dev.dubhe.anvilcraft.block.entity.CelestialForgingAnvilBlockEntity;
import dev.dubhe.anvilcraft.block.entity.CelestialForgingAnvilPortalBlockEntity;
import dev.dubhe.anvilcraft.block.entity.celestial.CelestialTravelData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CelestialForgingAnvilPortalBlockEntity.class, remap = false)
abstract class OverworldPortalMixin {
    // A routing marker only. Opening the frame must not create a dimension every tick.
    @Unique private static final CelestialTravelData anvilPlus$surface = new CelestialTravelData(
            PlanetTravel.PLANET.location(),
            new CelestialTravelData.CoordinateRule(CelestialTravelData.CoordinateRule.Type.FIXED_SURFACE,
                    1.0, 0, 64, 0, 8), CelestialTravelData.ReturnRule.DEFAULT);

    @Inject(method = "getLandingData", at = @At("RETURN"), cancellable = true)
    private void anvilPlus$landingRule(CelestialForgingAnvilBlockEntity parent,
                                       CallbackInfoReturnable<CelestialTravelData> result) {
        if (result.getReturnValue() != null || !parent.isAmplifierPresent()
                || parent.getWormholeParamsHash() != null || !(parent.getLevel() instanceof ServerLevel level)
                || PlanetTravel.isPlanet(level)) return;
        var body = parent.getCelestialBodyData();
        if (body != null && PlanetTravel.supports(level, body)) result.setReturnValue(anvilPlus$surface);
    }

    // Keep AnvilCraft's return gate creation and cooldown checks.
    @WrapOperation(method = "tryTouchTeleport", at = @At(value = "INVOKE", target =
            "Ldev/dubhe/anvilcraft/block/entity/celestial/CelestialTravelManager;tryLand("
            + "Lnet/minecraft/world/entity/Entity;Lnet/minecraft/server/level/ServerLevel;"
            + "Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;"
            + "Ldev/dubhe/anvilcraft/block/entity/celestial/CelestialTravelData;)Z"))
    private boolean anvilPlus$land(Entity entity, ServerLevel source, BlockPos pos, Direction facing,
                                   CelestialTravelData rule, Operation<Boolean> original) {
        if (rule != anvilPlus$surface) return original.call(entity, source, pos, facing, rule);
        if (entity.isOnPortalCooldown()) return false;
        var anvil = ((CelestialForgingAnvilPortalBlockEntity) (Object) this).findParentCfa();
        if (anvil == null || !anvil.isAmplifierPresent()) return false;
        var body = anvil.getCelestialBodyData();
        if (!PlanetTravel.supports(source, body) || !PlanetTravel.materialAvailable(body, entity)) return false;
        var planet = PlanetIndex.destination(source, anvil);
        var target = new CelestialTravelData(planet.dimension().location(), rule.coordinateRule(), rule.returnRule());
        boolean moved = original.call(entity, source, pos, facing, target);
        if (moved && entity instanceof ServerPlayer player && player.serverLevel() == planet) {
            PlanetTravel.rememberOrigin(player, source, anvil.getBlockPos(), 24);
            player.resetFallDistance();
            PlanetTravel.awardLanding(player, "soft_landing");
        }
        return moved;
    }
}

