package com.milk.anvilplus;

import dev.dubhe.anvilcraft.block.entity.celestial.PlanetaryResourceSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;

final class LivingSurface {
    private final boolean inhabited;
    private final long seed;
    private final PlanetResources.Pool<EntityType<? extends Mob>> land = new PlanetResources.Pool<>();
    private final PlanetResources.Pool<EntityType<? extends Mob>> water = new PlanetResources.Pool<>();

    LivingSurface(PlanetKind kind, PlanetaryResourceSet resources, long seed) {
        inhabited = kind == PlanetKind.CIVILIZED;
        this.seed = seed;
        for (var item : resources.getBiologicalItems()) {
            int w = item.weight();
            switch (item.itemId().toString()) {
                case "minecraft:beef", "minecraft:leather" -> land.add(EntityType.COW, w);
                case "minecraft:porkchop" -> land.add(EntityType.PIG, w);
                case "minecraft:feather", "minecraft:chicken", "minecraft:egg" -> land.add(EntityType.CHICKEN, w);
                case "minecraft:mutton", "minecraft:white_wool" -> land.add(EntityType.SHEEP, w);
                case "minecraft:rabbit", "minecraft:rabbit_hide", "minecraft:rabbit_foot" -> land.add(EntityType.RABBIT, w);
                case "minecraft:cod" -> water.add(EntityType.COD, w);
                case "minecraft:salmon" -> water.add(EntityType.SALMON, w);
                case "minecraft:tropical_fish" -> water.add(EntityType.TROPICAL_FISH, w);
                case "minecraft:ink_sac" -> water.add(EntityType.SQUID, w);
                case "minecraft:pufferfish" -> water.add(EntityType.PUFFERFISH, w);
            }
        }
        for (var entry : resources.getBiologicalFluids()) {
            if (entry.fluidId().toString().equals("minecraft:milk")) land.add(EntityType.COW, entry.weight());
        }
    }

    private static int ground(ChunkAccess c, int x, int z) {
        return c.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
    }

    private static void place(ChunkAccess c, int x, int y, int z, Block block) {
        c.setBlockState(c.getPos().getBlockAt(x, y, z), block.defaultBlockState(), false);
    }

    void decorate(ChunkAccess c) {
        ChunkPos pos = c.getPos();
        var random = new XoroshiroRandomSource(seed ^ pos.toLong());
        if (inhabited && ((pos.x == 1 && pos.z == 1) || random.nextInt(36) == 0)
                && settlement(c)) return;
        int tries = 1 + random.nextInt(5);
        for (int n = 0; n < tries + 18; n++) {
            int x = 2 + random.nextInt(12), z = 2 + random.nextInt(12);
            int y = ground(c, x, z);
            BlockPos p = pos.getBlockAt(x, y, z);
            if (Math.hypot(p.getX(), p.getZ()) < 12 || !c.getBlockState(p).is(Blocks.GRASS_BLOCK)) continue;
            if (n >= tries) {
                place(c,x,y+1,z,random.nextInt(7)==0 ? Blocks.DANDELION : Blocks.SHORT_GRASS);
                continue;
            }
            int height = 4 + random.nextInt(3);
            boolean birch = random.nextInt(4) == 0;
            boolean clear = true;
            for (int i=-2;i<=2;i++) for (int j=-2;j<=2;j++)
                if (ground(c,x+i,z+j) > y+1) clear = false;
            if (!clear) continue;
            place(c,x,y,z,Blocks.DIRT);
            for (int h=1;h<=height;h++) place(c,x,y+h,z,birch ? Blocks.BIRCH_LOG : Blocks.OAK_LOG);
            for (int h=height-2;h<=height+1;h++) {
                int radius = h < height ? 2 : 1;
                for (int i=-radius;i<=radius;i++) for (int j=-radius;j<=radius;j++) {
                    if (Math.abs(i)+Math.abs(j)>radius+1 || (i==0 && j==0 && h<=height)) continue;
                    var leaves = birch ? Blocks.BIRCH_LEAVES : Blocks.OAK_LEAVES;
                    int distance = Math.abs(i)+Math.abs(j)+Math.max(0,h-height);
                    c.setBlockState(p.offset(i,h,j),leaves.defaultBlockState().setValue(LeavesBlock.DISTANCE,distance),false);
                }
            }
        }
    }

    private boolean settlement(ChunkAccess c) {
        int y = ground(c,8,8);
        if (y < 67 || y > 112) return false;
        for (int x=1;x<=14;x++) for (int z=1;z<=14;z++) {
            int h = ground(c,x,z);
            if (Math.abs(h-y)>2 || !c.getBlockState(c.getPos().getBlockAt(x,h,z)).getFluidState().isEmpty()) return false;
        }
        for (int x=1;x<=14;x++) for (int z=1;z<=14;z++) {
            int h = ground(c,x,z);
            for (int k=y+1;k<=h;k++) place(c,x,k,z,Blocks.AIR);
            for (int k=h;k<y;k++) place(c,x,k,z,Blocks.DIRT);
            place(c,x,y,z,x==7 || x==8 || z==8 ? Blocks.GRAVEL : Blocks.GRASS_BLOCK);
        }
        hut(c,1,y,2,1);
        hut(c,10,y,13,-1);
        place(c,8,y+1,8,Blocks.CHISELED_STONE_BRICKS);
        place(c,8,y+2,8,Blocks.LANTERN);
        for(int x=2;x<=5;x++) for(int z=10;z<=13;z++)
            place(c,x,y+1,z,(x+z)%3==0 ? Blocks.PUMPKIN : Blocks.HAY_BLOCK);
        return true;
    }

    private static void hut(ChunkAccess c,int left,int y,int back,int dir) {
        for (int x=0;x<5;x++) for (int z=0;z<5;z++) {
            int px=left+x, pz=back+dir*z;
            place(c,px,y,pz,Blocks.COBBLESTONE);
            boolean side = x==0 || x==4, end = z==0 || z==4;
            if (!side && !end) continue;
            for(int h=1;h<=3;h++) {
                if (z==4 && x==2 && h<3) continue;
                if (side && z==2 && h==2) continue;
                place(c,px,y+h,pz,side && end ? Blocks.OAK_LOG : Blocks.OAK_PLANKS);
            }
        }
        place(c,left+1,y+1,back+dir,Blocks.CRAFTING_TABLE);
        for(int h=0;h<=2;h++) for(int x=h-1;x<=5-h;x++) for(int z=-1;z<=5;z++)
            if (h==2 || x==h-1 || x==5-h || z==0 || z==4)
                place(c,left+x,y+4+h,back+dir*z,Blocks.SPRUCE_PLANKS);
    }

    void populate(WorldGenRegion region) {
        ChunkPos pos = region.getCenter();
        var random = new XoroshiroRandomSource(seed ^ ~pos.toLong());
        int top = region.getHeight(Heightmap.Types.WORLD_SURFACE,pos.getMinBlockX()+8,pos.getMinBlockZ()+8);
        if (inhabited && region.getBlockState(pos.getBlockAt(8,top-2,8)).is(Blocks.CHISELED_STONE_BRICKS)) {
            spawn(region,EntityType.VILLAGER,pos.getBlockAt(6,top-2,8));
            spawn(region,EntityType.VILLAGER,pos.getBlockAt(10,top-2,7));
        }
        if (random.nextInt(3)!=0) return;
        for (int i=0;i<3;i++) {
            int x=pos.getMinBlockX()+2+random.nextInt(12),z=pos.getMinBlockZ()+2+random.nextInt(12);
            int y=region.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z);
            BlockPos feet = new BlockPos(x,y,z);
            if (Math.hypot(x,z)<10) continue;
            if (!water.empty() && region.getBlockState(feet.below(2)).is(Blocks.WATER))
                spawn(region,water.at(random.nextLong()),feet.below(2));
            else if (!land.empty() && region.getBlockState(feet.below()).is(Blocks.GRASS_BLOCK)
                    && region.isEmptyBlock(feet) && region.isEmptyBlock(feet.above()))
                spawn(region,land.at(random.nextLong()),feet);
        }
    }

    private static void spawn(WorldGenRegion region, EntityType<? extends Mob> type, BlockPos pos) {
        Mob mob = type.create(region.getLevel());
        if (mob == null) return;
        mob.moveTo(pos.getX()+0.5,pos.getY(),pos.getZ()+0.5,0,0);
        if (type == EntityType.VILLAGER) mob.setPersistenceRequired();
        region.addFreshEntity(mob);
    }
}

