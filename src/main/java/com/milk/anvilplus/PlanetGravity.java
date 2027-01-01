package com.milk.anvilplus;

import dev.dubhe.anvilcraft.block.entity.celestial.CelestialMassTable;
import dev.dubhe.anvilcraft.inventory.CelestialForgingAnvilMenu;
import dev.dubhe.anvilcraft.util.GravityManager;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

@EventBusSubscriber(modid = AnvilPlus.MODID)
public final class PlanetGravity {
    private PlanetGravity() {}

    // CFA 1.6 exposes a numeric mass table but only a formatted radius table.
    // Use the base tier, never the cosmetic offsets in the information panel.
    static double surface(int massTier, int radiusTier) {
        if (massTier < 1 || massTier > 64 || radiusTier < 1 || radiusTier > 64) return 1;
        var mass = CelestialMassTable.at(massTier);
        double earthMasses = mass.unit() == CelestialMassTable.Unit.EARTH ? mass.value() : mass.value() * 332946.0;
        String radius = CelestialForgingAnvilMenu.formatRadius(radiusTier);
        int split = radius.indexOf(' ');
        if (split <= 0) return 1;
        String number = radius.substring(0, split);
        double earthRadii;
        try {
            earthRadii = number.endsWith("k")
                    ? Double.parseDouble(number.substring(0, number.length() - 1)) * 1000
                    : Double.parseDouble(number);
        } catch (NumberFormatException ignored) {
            return 1;
        }
        if (radius.endsWith("R☉")) earthRadii *= 695700.0 / 6371.0;
        else if (!radius.endsWith("R⊕")) return 1;
        if (!(earthRadii > 0)) return 1;
        // G cancels when normalizing GM/R² to Earth's surface gravity.
        return Math.clamp(earthMasses / (earthRadii * earthRadii), 0.1, 4.0);
    }

    // Vanilla uses distance alone. Keep low-gravity jumps safe without making a
    // single step down on heavy worlds deal damage.
    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        double scale = multiplier(event.getEntity().level());
        if (scale < 1) event.setDistance((float) (event.getDistance() * scale));
    }

    public static double multiplier(Level level) {
        var id = level.dimension().location();
        return AnvilPlus.MODID.equals(id.getNamespace()) && id.getPath().startsWith("planet/")
                ? GravityManager.getDimensionGravity(level) : 1;
    }
}
