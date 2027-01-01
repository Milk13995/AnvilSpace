package com.milk.anvilplus;

import com.milk.anvilplus.registry.WorkshopAnvil;
import com.milk.anvilplus.registry.PlanetStone;
import com.milk.anvilplus.registry.PlanetPillar;
import com.milk.anvilplus.datagen.DataGenerators;
import com.milk.anvilplus.registry.ModBlocks;
import com.milk.anvilplus.registry.ModCreativeTabs;
import com.milk.anvilplus.registry.ModItems;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.slf4j.Logger;

@Mod(AnvilPlus.MODID)
public class AnvilPlus {
    public static final String MODID = "anvil_plus";
    public static final Logger LOGGER = LogUtils.getLogger();

    public AnvilPlus(IEventBus modEventBus) {
        // Initialize the paired registrations before subscribing the deferred registers.
        WorkshopAnvil.values();
        PlanetStone.values();
        PlanetPillar.values();
        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModItems.AMULETS.register(modEventBus);
        OreCrushRecipe.SERIALIZERS.register(modEventBus);
        PlanetGenerator.TYPES.register(modEventBus);
        PlanetBiomes.TYPES.register(modEventBus);
        ModCreativeTabs.TABS.register(modEventBus);

        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(DataGenerators::gatherData);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        LOGGER.info("AnvilCraft-AnvilPlus loaded: {} block(s), {} item(s)",
                ModBlocks.BLOCKS.getEntries().size(), ModItems.ITEMS.getEntries().size());
    }
}
