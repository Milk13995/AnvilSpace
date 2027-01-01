package com.milk.anvilplus;

import com.milk.anvilplus.registry.WorkshopAnvil;
import dev.dubhe.anvilcraft.api.event.AnvilEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = AnvilPlus.MODID)
public final class LightningAnvilHandler {
    private LightningAnvilHandler() {}

    @SubscribeEvent
    public static void onLand(AnvilEvent.OnLand event) {
        if (!(event.getLevel() instanceof ServerLevel level)
                || !event.getEntity().getBlockState().is(WorkshopAnvil.SAKURA.block.get())) {
            return;
        }
        BlockPos landing = event.getPos();
        if (!level.getBlockState(landing.below()).is(Blocks.LIGHTNING_ROD)) {
            return;
        }

        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            // Vanilla powers the block immediately below the bolt's origin.
            bolt.moveTo(Vec3.atBottomCenterOf(landing));
            level.addFreshEntity(bolt);
        }
    }
}
