package com.milk.anvilplus.registry;

import com.milk.anvilplus.AnvilPlus;
import dev.anvilcraft.lib.v2.registrum.util.CreativeTabSection;
import dev.anvilcraft.lib.v2.registrum.util.CreativeTabSections;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The mod's own creative tab. */
public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, AnvilPlus.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ANVIL_PLUS = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.anvil_plus"))
                    .icon(() -> new ItemStack(WorkshopAnvil.KEEL.item.get()))
                    .displayItems(ModCreativeTabs::displayItems)
                    .build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> PLANET_BLOCKS = TABS.register("blocks",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.anvil_plus.blocks"))
                    .icon(() -> new ItemStack(PlanetStone.FROSTED.block.get()))
                    .displayItems((parameters, output) -> {
                        for (var stone : PlanetStone.values()) {
                            output.accept(stone.block.get());
                            output.accept(stone.slab.get());
                            output.accept(stone.stairs.get());
                            output.accept(stone.wall.get());
                        }
                        for (var pillar : PlanetPillar.values()) output.accept(pillar.block.get());
                    }).build());

    private static void displayItems(CreativeModeTab.ItemDisplayParameters parameters, CreativeModeTab.Output output) {
        Component title = Component.translatable("anvil_plus.creative.section.forging");
        var texture = ResourceLocation.fromNamespaceAndPath(AnvilPlus.MODID,
                "textures/gui/creative_inventory/section/forging.png");
        var forging = CreativeTabSection.builder(texture)
                .textAlignment(CreativeTabSection.TextAlignment.RIGHT)
                .textRange(16, 49)
                .text(title)
                .tooltip(title)
                .build();
        CreativeTabSections.build(ANVIL_PLUS.getId(), parameters, output, sections ->
                sections.section(forging, content -> {
                    for (WorkshopAnvil anvil : WorkshopAnvil.values()) {
                        content.accept(anvil.item.get());
                    }
                    content.accept(ModItems.PEARL_CANNON.get());
                    content.accept(ModItems.GRAVITY_CRYSTAL.get());
                    content.accept(ModItems.GRAVITY_CRYSTAL_AMULET.get());
                }));
    }

    private ModCreativeTabs() {
    }
}

