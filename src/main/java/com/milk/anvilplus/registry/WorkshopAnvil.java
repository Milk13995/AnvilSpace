package com.milk.anvilplus.registry;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/** One matching block, inventory item and crafting accent for each workshop. */
public enum WorkshopAnvil {
    KEEL("keel_anvil", "Keel Anvil", "龙骨罗盘砧", Items.COMPASS),
    VESPER("vesper_anvil", "Vesper Anvil", "暮钟砧", Items.BELL),
    APIARY("apiary_anvil", "Apiary Anvil", "蜂房砧", Items.HONEYCOMB_BLOCK),
    SCRIPTORIUM("scriptorium_anvil", "Scriptorium Anvil", "墨契砧", Items.WRITABLE_BOOK),
    COMPRESSOR("compressor_anvil", "Twin Piston Anvil", "双缸锻压砧", Items.PISTON),
    DYNAMO("dynamo_anvil", "Induction Anvil", "感应线圈砧", Items.LIGHTNING_ROD),
    ESCAPEMENT("escapement_anvil", "Clockwork Anvil", "擒纵齿轮砧", Items.CLOCK),
    HEARTWOOD("heartwood_anvil", "Heartwood Anvil", "橡木心材砧", Items.OAK_LOG),
    SAKURA("sakura_anvil", "Lightning Anvil", "闪电铁砧", Items.CHERRY_LOG),
    RUINS("ruins_anvil", "Deepslate Anvil", "深板岩砧", Items.COBBLED_DEEPSLATE),
    DUNE("dune_anvil", "Sunstone Anvil", "砂岩日轮砧", Items.CHISELED_SANDSTONE),
    DIAMOND_VEIN("diamond_vein_anvil", "Ore Anvil", "矿石砧", Items.DIAMOND_ORE),
    REDSTONE_VEIN("redstone_vein_anvil", "Deep Ore Anvil", "深层矿砧", Items.DEEPSLATE_REDSTONE_ORE);

    public final String id;
    public final String english;
    public final String chinese;
    public final Item accent;
    public final DeferredBlock<AnvilBlock> block;
    public final DeferredItem<BlockItem> item;

    WorkshopAnvil(String id, String english, String chinese, Item accent) {
        this.id = id;
        this.english = english;
        this.chinese = chinese;
        this.accent = accent;
        this.block = ModBlocks.BLOCKS.register(id,
                () -> new AnvilBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.ANVIL).noOcclusion()));
        this.item = ModItems.ITEMS.registerSimpleBlockItem(id, block);

        // Resolve previously saved blocks and inventory stacks without registering duplicates.
        ResourceLocation previousId = ResourceLocation.fromNamespaceAndPath("xeno_synthesis", id);
        ModBlocks.BLOCKS.addAlias(previousId, block.getId());
        ModItems.ITEMS.addAlias(previousId, item.getId());
    }
}
