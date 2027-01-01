package com.milk.anvilplus.datagen;

import com.milk.anvilplus.registry.WorkshopAnvil;
import com.milk.anvilplus.registry.PlanetStone;
import com.milk.anvilplus.registry.PlanetPillar;
import com.milk.anvilplus.AnvilPlus;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.BlockTags;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

import java.util.concurrent.CompletableFuture;

public class ModBlockTagsProvider extends BlockTagsProvider {
    public ModBlockTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider,
                                ExistingFileHelper existingFileHelper) {
        super(output, lookupProvider, AnvilPlus.MODID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        for (var pillar : PlanetPillar.values()) tag(BlockTags.MINEABLE_WITH_PICKAXE).add(pillar.block.get());
        for (var stone : PlanetStone.values()) {
            tag(BlockTags.MINEABLE_WITH_PICKAXE).add(stone.block.get(), stone.slab.get(), stone.stairs.get(), stone.wall.get());
            tag(BlockTags.SLABS).add(stone.slab.get());
            tag(BlockTags.STAIRS).add(stone.stairs.get());
            tag(BlockTags.WALLS).add(stone.wall.get());
        }
        for (WorkshopAnvil anvil : WorkshopAnvil.values()) {
            tag(BlockTags.ANVIL).add(anvil.block.get());
            tag(BlockTags.MINEABLE_WITH_PICKAXE).add(anvil.block.get());
            tag(dev.dubhe.anvilcraft.init.block.ModBlockTags.CANT_BROKEN_ANVIL).add(anvil.block.get());
        }
    }
}
