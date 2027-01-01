package com.milk.anvilplus.registry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.List;
import java.util.Locale;

public enum PlanetPillar {
    STONE_PILLAR("石柱", "Stone Pillar", Material.STONE,
            box(2,0,2,14,3,14), box(3,3,4,12,13,12), box(4,13,4,11,16,10)),
    SPLIT_PILLAR("双峰石柱", "Twin Stone Pillar", Material.STONE,
            box(1,0,2,15,4,14), box(2,4,3,8,16,10), box(9,4,6,14,11,13)),
    BROKEN_PILLAR("断层石柱", "Faulted Stone Pillar", Material.STONE,
            box(1,0,2,15,5,13), box(3,5,3,14,8,12), box(2,8,4,11,10,11), box(3,10,4,7,12,10)),
    TABLE_PILLAR("伞岩石柱", "Hoodoo", Material.STONE,
            box(3,0,3,13,3,14), box(5,3,5,11,11,12), box(1,11,2,15,14,14), box(2,14,3,12,15,13)),
    ICE_PILLAR("冰柱", "Ice Pillar", Material.ICE,
            box(3,0,3,13,5,13), box(4,5,4,11,12,11), box(5,12,5,9,15,9), box(6,15,6,8,16,8)),
    ICE_FANG("冰牙柱", "Ice Fang", Material.ICE,
            box(2,0,4,12,4,13), box(5,4,5,12,10,12), box(8,10,6,13,14,10), box(11,14,6,14,16,9)),
    ICE_CLUSTER("簇晶冰柱", "Ice Cluster", Material.ICE,
            box(5,0,3,11,13,9), box(6,13,4,10,16,8), box(1,0,8,5,7,13),
            box(2,7,9,4,9,12), box(10,0,9,15,9,14), box(11,9,10,14,11,13)),
    ICE_BLADE("刃脊冰柱", "Ice Fin", Material.ICE,
            box(1,0,4,15,4,12), box(2,4,5,14,8,10), box(3,8,6,11,13,9), box(3,13,6,7,16,8)),
    LAVA_PILLAR("熔岩柱", "Lava Chimney", Material.LAVA,
            box(2,0,2,14,4,14), box(3,4,3,13,12,13), lava(5,12,5,11,14,11),
            box(3,12,3,13,16,5), box(3,12,11,13,15,13), box(3,12,5,5,15,11), box(11,12,5,13,16,11)),
    LAVA_RIFT("裂隙熔岩柱", "Rift Chimney", Material.LAVA,
            box(1,0,2,15,3,14), box(2,3,3,7,16,13), lava(7,3,4,9,12,12), box(9,3,3,14,14,13)),
    LAVA_BASIN("火口熔岩柱", "Crater Vent", Material.LAVA,
            box(1,0,1,15,5,15), lava(4,5,4,12,7,12), box(1,5,1,15,9,4), box(1,5,12,15,8,15),
            box(1,5,4,4,8,12), box(12,5,4,15,10,12)),
    LAVA_SPIRE("喷泉熔岩柱", "Geyser Spire", Material.LAVA,
            box(2,0,2,14,4,14), box(4,4,4,12,9,12), lava(5,9,5,11,11,11),
            box(3,11,3,13,14,13), lava(6,14,6,10,15,10)),

    SLATE_CHIPS("板岩碎片", "Slate Chips", Material.SHALE,
            box(2,0,3,9,2,9), box(10,0,6,15,1,11), box(5,0,11,8,1,14)),
    SLATE_FAN("扇状板岩", "Slate Fan", Material.SHALE,
            box(1,0,5,15,2,12), box(3,2,4,12,3,10), box(5,3,3,11,5,8)),
    SLATE_RIBS("棱脊板岩", "Slate Ribs", Material.SHALE,
            box(2,0,4,5,3,11), box(6,0,2,9,6,13), box(10,0,6,13,4,14)),
    SLATE_GEODE("板岩晶洞", "Slate Geode", Material.SHALE,
            box(2,0,3,14,2,13), box(2,2,3,5,5,11), box(5,2,3,13,6,6),
            box(11,2,6,14,4,13), box(6,2,7,9,5,10)),
    FROST_FLAKES("霜鳞", "Frost Scales", Material.RIME,
            box(1,0,6,8,1,12), box(6,0,2,13,2,6), box(10,0,8,15,1,13)),
    FROST_ROSETTE("霜花", "Frost Rosette", Material.RIME,
            box(5,0,5,11,5,11), box(6,0,1,10,3,5), box(6,0,11,10,3,15),
            box(1,0,6,5,3,10), box(11,0,6,15,3,10), box(7,5,7,9,7,9)),
    FROST_COMB("梳状冰晶", "Frost Comb", Material.RIME,
            box(2,0,5,14,2,11), box(3,2,6,5,5,9), box(6,2,6,8,8,10),
            box(9,2,6,11,6,10), box(12,2,7,14,4,10)),
    FROST_CUP("杯状霜晶", "Frost Cup", Material.RIME,
            box(4,0,4,12,2,12), box(3,2,3,13,5,5), box(3,2,11,13,5,13),
            box(3,2,5,5,6,11), box(11,2,5,13,6,11)),
    SULFUR_CRUST("硫华薄壳", "Sulfur Crust", Material.SULFUR,
            box(2,0,3,11,1,10), box(7,0,10,14,2,14), box(12,0,5,15,1,8)),
    SULFUR_TERRACE("阶状硫华", "Sulfur Terraces", Material.SULFUR,
            box(1,0,3,15,2,13), box(3,2,3,14,3,10), box(6,3,4,13,5,8)),
    SULFUR_BUDS("硫晶芽", "Sulfur Buds", Material.SULFUR,
            box(2,0,2,8,4,8), box(3,4,3,7,6,7), box(8,0,6,14,3,12),
            box(9,3,7,13,5,11), box(4,0,10,7,2,13)),
    SULFUR_CROWN("冠状硫晶", "Sulfur Crown", Material.SULFUR,
            box(2,0,3,14,2,13), box(3,2,4,6,6,9), box(7,2,4,10,8,7),
            box(11,2,6,14,5,10), box(5,2,10,10,4,12));

    public enum Material { STONE, ICE, LAVA, SHALE, RIME, SULFUR }
    public record Part(int x, int y, int z, int u, int v, int w, boolean molten) {}
    public final String zh, en;
    public final Material material;
    public final List<Part> parts;
    public final DeferredBlock<Block> block;

    private static Part box(int x,int y,int z,int u,int v,int w) { return new Part(x,y,z,u,v,w,false); }
    private static Part lava(int x,int y,int z,int u,int v,int w) { return new Part(x,y,z,u,v,w,true); }

    PlanetPillar(String zh, String en, Material material, Part... parts) {
        this.zh = zh;
        this.en = en;
        this.material = material;
        this.parts = List.of(parts);
        block = ModBlocks.BLOCKS.register(name().toLowerCase(Locale.ROOT), () -> new PillarBlock(this));
        ModItems.ITEMS.registerSimpleBlockItem(block);
    }

    private static final class PillarBlock extends Block {
        private final VoxelShape shape;
        private final int vent;

        PillarBlock(PlanetPillar pillar) {
            super(BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE).noOcclusion()
                    .sound(pillar.material == Material.ICE || pillar.material == Material.RIME
                            ? SoundType.GLASS : SoundType.DEEPSLATE)
                    .lightLevel(s -> pillar.material == Material.LAVA ? 10 : 0));
            var result = Shapes.empty();
            int top = 0;
            for (var p : pillar.parts) {
                result = Shapes.or(result, Block.box(p.x,p.y,p.z,p.u,p.v,p.w));
                if (p.molten) top = Math.max(top, p.v);
            }
            shape = result;
            vent = top;
        }

        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return shape;
        }

        @Override public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (vent == 0 || !level.isEmptyBlock(pos.above())) return;
            double x = pos.getX()+0.4+random.nextDouble()*0.2, y = pos.getY()+vent/16.0+0.02;
            double z = pos.getZ()+0.4+random.nextDouble()*0.2;
            level.addParticle(ParticleTypes.SMOKE, x,y,z, 0,0.045,0);
            if (random.nextInt(3)==0) level.addParticle(ParticleTypes.LAVA, x,y,z, 0,0,0);
        }
    }
}
