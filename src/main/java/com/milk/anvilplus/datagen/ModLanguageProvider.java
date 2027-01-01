package com.milk.anvilplus.datagen;

import com.milk.anvilplus.registry.WorkshopAnvil;
import com.milk.anvilplus.registry.PlanetStone;
import com.milk.anvilplus.registry.PlanetPillar;
import com.milk.anvilplus.AnvilPlus;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;

public class ModLanguageProvider extends LanguageProvider {
    public ModLanguageProvider(PackOutput output) {
        super(output, AnvilPlus.MODID, "en_us");
    }

    @Override
    protected void addTranslations() {
        add("advancements.anvil_plus.hard_landing.title", "Hard! Landing!");
        add("advancements.anvil_plus.hard_landing.description", "Jump into a forged planet and land after a 300-block drop.");
        add("advancements.anvil_plus.soft_landing.title", "Soft Landing");
        add("advancements.anvil_plus.soft_landing.description", "Reach a planet’s surface through a Celestial Forging Anvil portal.");
        add("biome.anvil_plus.wind_scoured_flats", "Wind-scoured Flats");
        add("biome.anvil_plus.scree_belt", "Scree Belt");
        add("biome.anvil_plus.crystal_fields", "Crystal Fields");
        add("itemGroup.anvil_plus.blocks", "AnvilSpace: Blocks");
        for (var pillar : PlanetPillar.values()) add(pillar.block.get(), pillar.en);
        for (var stone : PlanetStone.values()) {
            add(stone.block.get(), stone.en);
            add(stone.slab.get(), stone.en + " Slab");
            add(stone.stairs.get(), stone.en + " Stairs");
            add(stone.wall.get(), stone.en + " Wall");
        }
        add("item.anvil_plus.pearl_cannon", "Handheld Pearl Cannon");
        add("item.anvil_plus.gravity_crystal", "Gravity Crystal");
        add("item.anvil_plus.gravity_crystal_amulet", "Gravity Crystal Amulet");
        add("tooltip.anvil_plus.gravity_crystal_amulet", "Carry to suppress Gravity Crystals. Equip to maintain 1g.");
        add("tooltip.anvil_plus.pearl_ammo", "Hold use for 1.2 seconds. Release at full charge to fire one ender pearl.");
        add("tooltip.anvil_plus.pearl_sky", "Aim up 75° or more. Reach Mun with the moon overhead or leave a planet from its surface.");
        add("tooltip.anvil_plus.pearl_energy", "%s / %s FE · %s FE per shot · %s shots left");
        add("tooltip.anvil_plus.pearl_power", "Use a charger or hold the cannon with a full capacitor in your inventory.");
        add("message.anvil_plus.recharging", "Pearl cannon recharging");
        add("message.anvil_plus.no_pearl", "Ender pearl required");
        add("message.anvil_plus.surface", "Launch from the planet surface under open sky");
        add("message.anvil_plus.missed", "Orbit missed. Check the launch site and timing.");
        add("anvil_plus.creative.section.forging", "Forging");
        add("biome.anvil_plus.deathly_planet", "Deathly Planet");
        add("screen.anvilcraft.cfa.class.special.resource_flat", "Block Resource Planet");
        add("screen.anvilcraft.cfa.class.special.resource_ocean", "Fluid Resource Planet");
        add("message.anvil_plus.missing_material", "The resource planet requires a missing block or fluid.");
        add("message.anvil_plus.arrive", "%s · Dimension %s · Use /anvilplus return to return near the anvil");
        add("message.anvil_plus.unsafe", "No safe landing site found");
        add("message.anvil_plus.outside", "Only available on a planet");
        add("landform.anvil_plus.arch", "Natural Arch");
        add("landform.anvil_plus.canyon", "Terraced Canyon");
        add("landform.anvil_plus.crater", "Ring Crater");
        add("landform.anvil_plus.peak", "Knife-edge Peaks");
        add("landform.anvil_plus.spires", "Stone Spires");
        add("message.anvil_plus.landform", "%s · Center X %s, Z %s");
        add("message.anvil_plus.no_landforms", "Use this on a standard, living or inhabited planet with the new terrain.");
        add("message.anvil_plus.not_found", "No such landform found nearby.");
        add("message.anvil_plus.viewpoint", "[Suggest camera teleport]");
        add("itemGroup.anvil_plus", "AnvilCraft: AnvilSpace");
        add("tooltip.anvil_plus.ore", "Crush stone on a crushing table for one raw iron, copper or gold.");
        add("tooltip.anvil_plus.deep_ore", "Crush deepslate on a crushing table for one tagged mineral or raw metal.");
        add("jei.anvil_plus.random_one", "One random drop");
        for (WorkshopAnvil anvil : WorkshopAnvil.values()) {
            add(anvil.block.get(), anvil.english);
        }
    }
}

