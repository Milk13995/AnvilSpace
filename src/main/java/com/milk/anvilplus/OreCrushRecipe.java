package com.milk.anvilplus;

import com.milk.anvilplus.registry.WorkshopAnvil;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import dev.anvilcraft.lib.v2.recipe.outcome.SpawnItem;
import dev.anvilcraft.lib.v2.recipe.util.InWorldRecipeContext;
import dev.anvilcraft.lib.v2.util.predicate.ChanceItemStack;
import dev.anvilcraft.lib.v2.util.predicate.ItemIngredientPredicate;
import dev.dubhe.anvilcraft.recipe.anvil.wrap.ItemCrushRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Supplier;

// Keep AnvilCraft's item_crush type, table predicate, input consumption and output position.
// The standard serializer cannot express a specific falling anvil or a mutually exclusive roll.
public final class OreCrushRecipe extends ItemCrushRecipe {
    static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, AnvilPlus.MODID);
    private static final Supplier<OreSerializer> SERIALIZER = SERIALIZERS.register("ore_crush", OreSerializer::new);
    private final boolean deep;

    private OreCrushRecipe(boolean deep) {
        super(List.of(ItemIngredientPredicate.of(deep ? Items.DEEPSLATE : Items.STONE).build()), List.of());
        this.deep = deep;
    }

    public WorkshopAnvil anvil() {
        return deep ? WorkshopAnvil.REDSTONE_VEIN : WorkshopAnvil.DIAMOND_VEIN;
    }

    @Override
    public boolean matches(InWorldRecipeContext context, Level level) {
        return context.getEntity() instanceof FallingBlockEntity falling
                && falling.getBlockState().is(anvil().block.get()) && super.matches(context, level);
    }

    // The standard stone -> cobblestone recipe also matches this input.
    @Override public int priority() { return super.priority() + 2; }
    @Override public int maxEfficiency() { return 1; }

    @Override
    public ItemStack assemble(InWorldRecipeContext context, HolderLookup.Provider registries) {
        super.assemble(context, registries);
        ItemStack result = OreAnvils.roll(context.getLevel(), BlockPos.containing(context.getPos()).below(), deep);
        SpawnItem.fromChance(ChanceItemStack.of(result), new Vec3(0, -1, 0)).acceptWithChance(context);
        return ItemStack.EMPTY;
    }

    @Override public RecipeSerializer<ItemCrushRecipe> getSerializer() { return SERIALIZER.get(); }

    private static final class OreSerializer implements RecipeSerializer<ItemCrushRecipe> {
        private static boolean deep(ItemCrushRecipe recipe) { return ((OreCrushRecipe) recipe).deep; }
        @Override public MapCodec<ItemCrushRecipe> codec() {
            return Codec.BOOL.fieldOf("deep").xmap(OreCrushRecipe::new, OreSerializer::deep);
        }
        @Override public StreamCodec<RegistryFriendlyByteBuf, ItemCrushRecipe> streamCodec() {
            return StreamCodec.composite(ByteBufCodecs.BOOL, OreSerializer::deep, OreCrushRecipe::new);
        }
    }
}
