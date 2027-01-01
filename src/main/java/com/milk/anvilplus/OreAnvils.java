package com.milk.anvilplus;

import com.milk.anvilplus.registry.WorkshopAnvil;
import dev.dubhe.anvilcraft.api.event.AnvilBehaviorRegisterEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@EventBusSubscriber(modid = AnvilPlus.MODID)
public final class OreAnvils {
    public static final List<Item> SURFACE = List.of(Items.RAW_IRON, Items.RAW_COPPER, Items.RAW_GOLD);
    private static List<Item> raw = SURFACE;
    private static List<Block> ores = List.of();

    private OreAnvils() {}

    private static boolean family(ResourceLocation id, String path) {
        return id.getNamespace().equals("c") && (id.getPath().equals(path) || id.getPath().startsWith(path + "/"));
    }

    private static boolean oreTag(ResourceLocation id) {
        return family(id, "ores") || family(id, "ores_in_ground");
    }

    @SubscribeEvent
    public static void refresh(TagsUpdatedEvent event) {
        if (event.getUpdateCause() != TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD) return;
        Pool pool = readPool();
        raw = pool.raw();
        ores = pool.ores();
    }

    public record Pool(List<Item> raw, List<Block> ores) {}

    public static Pool readPool() {
        Set<Item> materials = new LinkedHashSet<>(SURFACE);
        Set<Block> blocks = new LinkedHashSet<>();
        BuiltInRegistries.ITEM.getTags().forEach(pair -> {
            ResourceLocation id = pair.getFirst().location();
            if (family(id, "raw_materials")) {
                pair.getSecond().forEach(holder -> {
                    Item item = holder.value();
                    if (item != Items.AIR && !(item instanceof BlockItem)) materials.add(item);
                });
            } else if (oreTag(id)) {
                pair.getSecond().forEach(holder -> {
                    if (holder.value() instanceof BlockItem item) blocks.add(item.getBlock());
                });
            }
        });
        BuiltInRegistries.BLOCK.getTags().forEach(pair -> {
            if (oreTag(pair.getFirst().location())) {
                pair.getSecond().forEach(holder -> blocks.add(holder.value()));
            }
        });
        blocks.removeIf(block -> block.defaultBlockState().hasBlockEntity() || block == Blocks.AIR);
        return new Pool(List.copyOf(materials), List.copyOf(blocks));
    }

    static ItemStack roll(ServerLevel level, BlockPos pos, boolean deep) {
        return deep ? mine(level, pos) : new ItemStack(SURFACE.get(level.random.nextInt(SURFACE.size())));
    }

    private static ItemStack mine(ServerLevel level, BlockPos pos) {
        int index = level.random.nextInt(raw.size() + ores.size());
        if (index < raw.size()) return new ItemStack(raw.get(index));
        // Resolve loot at the impact, preserving modded components but never returning a block.
        Block ore = ores.get(index - raw.size());
        var drops = Block.getDrops(ore.defaultBlockState(), level, pos, null, null, new ItemStack(Items.NETHERITE_PICKAXE))
                .stream().filter(stack -> !stack.isEmpty() && (stack.is(Items.REDSTONE) || !(stack.getItem() instanceof BlockItem))).toList();
        if (drops.isEmpty()) return new ItemStack(raw.get(level.random.nextInt(raw.size())));
        return drops.get(level.random.nextInt(drops.size())).copyWithCount(1);
    }

    @SubscribeEvent
    public static void register(AnvilBehaviorRegisterEvent event) {
        register(event, Blocks.STONE, WorkshopAnvil.DIAMOND_VEIN);
        register(event, Blocks.DEEPSLATE, WorkshopAnvil.REDSTONE_VEIN);
    }

    private static void register(AnvilBehaviorRegisterEvent event, Block input, WorkshopAnvil anvil) {
        event.registerBehavior(input, (world, pos, state, distance, hit) -> {
            if (!(world instanceof ServerLevel level) || !hit.getEntity().getBlockState().is(anvil.block.get())
                    || !level.getBlockState(pos.below()).is(Blocks.CAULDRON)
                    || !level.getBlockState(pos).is(input)) return false;
            ItemStack result = roll(level, pos, input == Blocks.DEEPSLATE);
            if (!level.removeBlock(pos, false)) return false;
            // Keep the drop over the press for collection rather than scattering it sideways.
            var drop = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 2.05, pos.getZ() + 0.5,
                    result, 0, 0.12, 0);
            drop.setDefaultPickUpDelay();
            level.addFreshEntity(drop);
            return true;
        });
    }

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        if (event.getItemStack().is(WorkshopAnvil.DIAMOND_VEIN.item.get())) {
            event.getToolTip().add(Component.translatable("tooltip.anvil_plus.ore"));
        } else if (event.getItemStack().is(WorkshopAnvil.REDSTONE_VEIN.item.get())) {
            event.getToolTip().add(Component.translatable("tooltip.anvil_plus.deep_ore"));
        }
    }
}
