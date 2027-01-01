package com.milk.anvilplus.registry;

import com.milk.anvilplus.AnvilPlus;
import com.milk.anvilplus.PearlCannonItem;
import dev.dubhe.anvilcraft.api.amulet.Amulet;
import dev.dubhe.anvilcraft.api.amulet.effect.AttributeAmuletEffect;
import dev.dubhe.anvilcraft.api.amulet.effect.IgnoreGravityAmuletEffect;
import dev.dubhe.anvilcraft.init.item.ModAmulets;
import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.init.registry.ModRegistryKeys;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.List;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(AnvilPlus.MODID);
    public static final DeferredItem<Item> GRAVITY_CRYSTAL = ITEMS.registerSimpleItem("gravity_crystal");
    public static final DeferredRegister<Amulet> AMULETS = DeferredRegister.create(ModRegistryKeys.AMULET, AnvilPlus.MODID);
    public static final ResourceLocation NORMAL_GRAVITY = ResourceLocation.fromNamespaceAndPath(AnvilPlus.MODID, "normal_gravity");
    // AnvilCraft manages this synced marker for hands, pockets and amulet boxes.
    private static final DeferredHolder<Amulet, Amulet> GRAVITY =
            AMULETS.register("gravity_crystal", () -> Amulet.of(IgnoreGravityAmuletEffect.INSTANCE,
                    new AttributeAmuletEffect(Attributes.GRAVITY, NORMAL_GRAVITY, 0, AttributeModifier.Operation.ADD_VALUE)));
    public static final DeferredItem<Item> GRAVITY_CRYSTAL_AMULET = ITEMS.register("gravity_crystal_amulet",
            () -> new Item(new Item.Properties().stacksTo(1)
                    .component(ModComponents.AMULET, GRAVITY.getKey())
                    .component(ModComponents.AMULET_WEIGHT, ModAmulets.SMALL_AMULET_WEIGHT)) {
                @Override
                public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
                    lines.add(Component.translatable("tooltip.anvil_plus.gravity_crystal_amulet")
                            .withStyle(ChatFormatting.GRAY));
                }
            });

    public static final DeferredItem<PearlCannonItem> PEARL_CANNON = ITEMS.registerItem(
            "pearl_cannon", PearlCannonItem::new, new Item.Properties().stacksTo(1));

    private ModItems() {
    }
}

