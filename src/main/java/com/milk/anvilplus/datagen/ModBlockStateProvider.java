package com.milk.anvilplus.datagen;

import com.milk.anvilplus.registry.WorkshopAnvil;
import com.milk.anvilplus.registry.PlanetStone;
import com.milk.anvilplus.registry.ThermalDeepslateBlock;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import com.milk.anvilplus.registry.PlanetPillar;
import com.milk.anvilplus.AnvilPlus;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

public class ModBlockStateProvider extends BlockStateProvider {
    public ModBlockStateProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, AnvilPlus.MODID, existingFileHelper);
    }

    @Override
    protected void registerStatesAndModels() {
        for (var pillar : PlanetPillar.values()) {
            var block = pillar.block.get();
            var side = switch (pillar.material) {
                case STONE -> modLoc("block/pillar_stone");
                case ICE -> modLoc("block/pillar_ice");
                case LAVA -> modLoc("block/scorching_deepslate");
                case SHALE -> modLoc("block/slate_chips");
                case RIME -> modLoc("block/frost_petals");
                case SULFUR -> modLoc("block/sulfur_bloom");
            };
            var end = switch (pillar.material) {
                case STONE -> mcLoc("block/deepslate_top");
                case ICE -> modLoc("block/pillar_ice_top");
                case LAVA -> modLoc("block/scorching_deepslate_top");
                case SHALE, RIME, SULFUR -> side;
            };
            var model = models().withExistingParent(pillar.block.getId().getPath(), mcLoc("block/block"))
                    .texture("particle", side).texture("side", side).texture("end", end);
            if (pillar.material == PlanetPillar.Material.LAVA) model.texture("lava", mcLoc("block/lava_still"));
            for (var part : pillar.parts) {
                int x = part.x(), y = part.y(), z = part.z(), u = part.u(), v = part.v(), w = part.w();
                var element = model.element().from(x,y,z).to(u,v,w);
                String wall = part.molten() ? "#lava" : "#side";
                String cap = part.molten() ? "#lava" : "#end";
                element.face(net.minecraft.core.Direction.NORTH).uvs(16-u,16-v,16-x,16-y).texture(wall);
                element.face(net.minecraft.core.Direction.SOUTH).uvs(x,16-v,u,16-y).texture(wall);
                element.face(net.minecraft.core.Direction.WEST).uvs(z,16-v,w,16-y).texture(wall);
                element.face(net.minecraft.core.Direction.EAST).uvs(16-w,16-v,16-z,16-y).texture(wall);
                element.face(net.minecraft.core.Direction.UP).uvs(x,z,u,w).texture(cap);
                element.face(net.minecraft.core.Direction.DOWN).uvs(x,16-w,u,16-z).texture(cap);
                element.end();
            }
            simpleBlockWithItem(block, model);
        }
        for (var stone : PlanetStone.values()) {
            var base = stone.block.get();
            var side = blockTexture(base);
            var top = side.withSuffix("_top");
            var rim = side.withSuffix("_rim");
            var cap = side.withSuffix("_surface");
            var rock = mcLoc("block/deepslate_top");
            var name = stone.block.getId().getPath();
            var surface = models().cubeBottomTop(name, rim, rock, cap);
            var buried = models().cubeBottomTop(name + "_covered", side, rock, top);
            getVariantBuilder(base).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(state.getValue(ThermalDeepslateBlock.COVERED) ? buried : surface).build());
            simpleBlockItem(base, surface);
            var lower = models().withExistingParent(name + "_slab", modLoc("block/template_frost_slab"))
                    .texture("side",rim).texture("bottom",rock).texture("top",cap);
            var upper = models().slabTop(name + "_slab_top",rim,rock,cap);
            slabBlock(stone.slab.get(), lower, upper, surface);
            simpleBlockItem(stone.slab.get(), lower);
            stairsBlock(stone.stairs.get(), rim, rock, cap);
            simpleBlockItem(stone.stairs.get(), models().getExistingFile(blockTexture(stone.stairs.get())));
            wallBlock(stone.wall.get(), side);
            simpleBlockItem(stone.wall.get(), models().wallInventory(name + "_wall_inventory",side));
        }
        for (WorkshopAnvil anvil : WorkshopAnvil.values()) {
            var model = models().getExistingFile(modLoc("block/" + anvil.id));
            horizontalBlock(anvil.block.get(), model);
            simpleBlockItem(anvil.block.get(), model);
        }
    }
}
