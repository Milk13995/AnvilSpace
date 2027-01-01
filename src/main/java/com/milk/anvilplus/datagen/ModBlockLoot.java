package com.milk.anvilplus.datagen;

import com.milk.anvilplus.registry.WorkshopAnvil;
import com.milk.anvilplus.registry.PlanetStone;
import com.milk.anvilplus.registry.PlanetPillar;
import com.milk.anvilplus.registry.ModBlocks;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.Set;

public class ModBlockLoot extends BlockLootSubProvider {
    public ModBlockLoot(HolderLookup.Provider registries) {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), registries);
    }

    @Override
    protected void generate() {
        for (var pillar : PlanetPillar.values()) dropSelf(pillar.block.get());
        for (var stone : PlanetStone.values()) {
            dropSelf(stone.block.get());
            add(stone.slab.get(), this::createSlabItemTable);
            dropSelf(stone.stairs.get());
            dropSelf(stone.wall.get());
        }
        for (WorkshopAnvil anvil : WorkshopAnvil.values()) dropSelf(anvil.block.get());
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        var blocks = new ArrayList<Block>();
        for (var entry : ModBlocks.BLOCKS.getEntries()) blocks.add(entry.get());
        return blocks;
    }
}
