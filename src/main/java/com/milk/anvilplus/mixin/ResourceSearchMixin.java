package com.milk.anvilplus.mixin;

import com.milk.anvilplus.ResourcePlanet;
import dev.dubhe.anvilcraft.block.entity.CelestialForgingAnvilBlockEntity;
import dev.dubhe.anvilcraft.block.entity.celestial.CelestialBodyData;
import dev.dubhe.anvilcraft.block.entity.celestial.PlanetaryResourceSet;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "dev.dubhe.anvilcraft.block.entity.CfaSearchController", remap = false)
abstract class ResourceSearchMixin {
    @Shadow private ItemStack capturedSeedStack;
    @Shadow private CompoundTag capturedSnapshot;
    @Shadow private static void applyResult(CelestialForgingAnvilBlockEntity owner, CelestialBodyData body,
                                            PlanetaryResourceSet resources) { throw new AssertionError(); }
    @Shadow private static void consumeSeed(CelestialForgingAnvilBlockEntity owner, boolean matched) { throw new AssertionError(); }
    @Shadow private static void sync(CelestialForgingAnvilBlockEntity owner) { throw new AssertionError(); }
    @Shadow protected abstract void stopAndUnlock(CelestialForgingAnvilBlockEntity owner, boolean failed, boolean powerInsufficient);

    @Inject(method = "start", at = @At("HEAD"), cancellable = true)
    private void anvilPlus$checkAmplifier(CelestialForgingAnvilBlockEntity owner, CallbackInfo ci) {
        if (owner.getLevel() instanceof ServerLevel && !ResourcePlanet.amplified(owner)
                && ResourcePlanet.recipe(owner) != null) {
            stopAndUnlock(owner, true, false);
            sync(owner);
            ci.cancel();
        }
    }

    // Let the original search assign its body seed, age and mass first.
    @Inject(method = "match", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Ldev/dubhe/anvilcraft/block/entity/CelestialForgingAnvilBlockEntity;setStellarMass(I)V"),
            cancellable = true)
    private void anvilPlus$resource(CelestialForgingAnvilBlockEntity owner, CallbackInfo ci) {
        if (!(owner.getLevel() instanceof ServerLevel) || capturedSeedStack == null || capturedSnapshot != null) return;
        var seed = owner.getAnvilInventory().getItem(4);
        if (seed.isEmpty() || !ItemStack.isSameItemSameComponents(seed, capturedSeedStack)) return;
        var planet = ResourcePlanet.recipe(owner);
        if (planet == null) return;
        // A dismantled amplifier must not fall through to the ordinary 64/64/64/64 recipe.
        if (!ResourcePlanet.amplified(owner)) {
            stopAndUnlock(owner, true, false);
            sync(owner);
            ci.cancel();
            return;
        }
        applyResult(owner, planet.body(), planet.resources(seed));
        consumeSeed(owner, true);
        sync(owner);
        ci.cancel();
    }
}
