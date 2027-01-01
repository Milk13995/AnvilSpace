package com.milk.anvilplus;

import com.milk.anvilplus.registry.ModItems;
import dev.dubhe.anvilcraft.init.item.ModComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Map;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = AnvilPlus.MODID)
public final class GravityCrystal {
    private static final ResourceLocation EFFECT = ResourceLocation.fromNamespaceAndPath(
            AnvilPlus.MODID, "gravity_crystal");
    private static final Map<ServerPlayer, Integer> NEXT_ROLL = new WeakHashMap<>();

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Integer next = NEXT_ROLL.get(player);
        var gravity = player.getAttribute(Attributes.GRAVITY);
        if (!player.isAlive() || gravity == null || !carriesCrystal(player)
                || gravity.hasModifier(ModItems.NORMAL_GRAVITY) || carriesAmulet(player)) {
            if (next != null) {
                NEXT_ROLL.remove(player);
                if (gravity != null) gravity.removeModifier(EFFECT);
            }
            return;
        }
        if (next != null && player.tickCount - next < 0) return;
        // AnvilCraft applies the planet's gravity after the player's attribute modifiers.
        double factor = 0.25 + player.getRandom().nextDouble() * 1.75;
        gravity.removeModifier(EFFECT);
        gravity.addTransientModifier(new AttributeModifier(EFFECT, factor - 1.0,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        NEXT_ROLL.put(player, player.tickCount + 40);
    }

    private static boolean carriesCrystal(ServerPlayer player) {
        var crystal = ModItems.GRAVITY_CRYSTAL.get();
        if (player.getOffhandItem().is(crystal)) return true;
        for (var stack : player.getInventory().items) {
            if (stack.is(crystal)) return true;
        }
        return false;
    }

    // Carrying the amulet suppresses random rolls. Only AnvilCraft's equipped effect sets 1g.
    private static boolean carriesAmulet(ServerPlayer player) {
        if (containsAmulet(player.getOffhandItem())) return true;
        for (var stack : player.getInventory().items) {
            if (containsAmulet(stack)) return true;
        }
        return false;
    }

    private static boolean containsAmulet(ItemStack stack) {
        if (stack.isEmpty()) return false;
        var amulet = ModItems.GRAVITY_CRYSTAL_AMULET.get();
        if (stack.is(amulet)) return true;
        var box = stack.get(ModComponents.BOX_CONTENTS);
        if (box != null) {
            for (var stored : box.amulets()) {
                if (stored.is(amulet)) return true;
            }
        }
        return false;
    }
}
