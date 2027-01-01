package com.milk.anvilplus.integration.jei;

import com.milk.anvilplus.AnvilPlus;
import com.milk.anvilplus.registry.WorkshopAnvil;
import dev.dubhe.anvilcraft.integration.jei.AnvilCraftJeiPlugin;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import net.minecraft.resources.ResourceLocation;

@JeiPlugin
public final class AnvilPlusJei implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(AnvilPlus.MODID, "jei");
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        // Only categories in which AnvilCraft itself accepts ordinary falling anvils.
        RecipeType<?>[] types = {
                AnvilCraftJeiPlugin.BLOCK_COMPRESS, AnvilCraftJeiPlugin.BLOCK_CRUSH,
                AnvilCraftJeiPlugin.BLOCK_SMEAR, AnvilCraftJeiPlugin.ITEM_CRUSH,
                AnvilCraftJeiPlugin.ITEM_COMPRESS, AnvilCraftJeiPlugin.SQUEEZING,
                AnvilCraftJeiPlugin.ITEM_INJECT, AnvilCraftJeiPlugin.MASS_INJECT,
                AnvilCraftJeiPlugin.MESH, AnvilCraftJeiPlugin.UNPACK, AnvilCraftJeiPlugin.STAMPING,
                AnvilCraftJeiPlugin.FAST_COOKING, AnvilCraftJeiPlugin.NEUTRON_IRRADIATION,
                AnvilCraftJeiPlugin.SOLID_LIQUID, AnvilCraftJeiPlugin.SUPER_HEATING,
                AnvilCraftJeiPlugin.TIME_WARP, AnvilCraftJeiPlugin.PROCEDURAL_PROCESS
        };
        for (WorkshopAnvil anvil : WorkshopAnvil.values()) {
            registration.addRecipeCatalyst(anvil.item.get(), types);
        }
    }
}
