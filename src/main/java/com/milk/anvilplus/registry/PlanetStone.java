package com.milk.anvilplus.registry;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;

public enum PlanetStone {
    FROSTED("frosted_deepslate", "附霜深板岩", "Frosted Deepslate"),
    SCORCHING("scorching_deepslate", "灼热深板岩", "Scorching Deepslate");

    public final String zh, en;
    public final DeferredBlock<Block> block;
    public final DeferredBlock<SlabBlock> slab;
    public final DeferredBlock<StairBlock> stairs;
    public final DeferredBlock<WallBlock> wall;

    PlanetStone(String id, String zh, String en) {
        this.zh = zh;
        this.en = en;
        var blocks = ModBlocks.BLOCKS;
        block = blocks.register(id, () -> new ThermalDeepslateBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE), this));
        slab = blocks.register(id + "_slab", () -> new SlabBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.COBBLED_DEEPSLATE_SLAB)));
        stairs = blocks.register(id + "_stairs", () -> new StairBlock(block.get().defaultBlockState(),
                BlockBehaviour.Properties.ofFullCopy(Blocks.COBBLED_DEEPSLATE_STAIRS)));
        wall = blocks.register(id + "_wall", () -> new WallBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.COBBLED_DEEPSLATE_WALL)));
        ModItems.ITEMS.registerSimpleBlockItem(block);
        ModItems.ITEMS.registerSimpleBlockItem(slab);
        ModItems.ITEMS.registerSimpleBlockItem(stairs);
        ModItems.ITEMS.registerSimpleBlockItem(wall);
    }
}
