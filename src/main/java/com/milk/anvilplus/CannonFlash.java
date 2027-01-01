package com.milk.anvilplus;

import com.milk.anvilplus.client.CannonEffects;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.joml.Vector3f;

@EventBusSubscriber(modid = AnvilPlus.MODID)
public record CannonFlash(double x, double y, double z, Vector3f ray, int side, int shooter) implements CustomPacketPayload {
    private static final Type<CannonFlash> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(
            AnvilPlus.MODID, "cannon_flash"));

    @Override public Type<CannonFlash> type() { return TYPE; }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, StreamCodec.composite(
                ByteBufCodecs.DOUBLE, CannonFlash::x, ByteBufCodecs.DOUBLE, CannonFlash::y,
                ByteBufCodecs.DOUBLE, CannonFlash::z, ByteBufCodecs.VECTOR3F, CannonFlash::ray,
                ByteBufCodecs.INT, CannonFlash::side, ByteBufCodecs.VAR_INT, CannonFlash::shooter, CannonFlash::new),
                (flash, context) -> CannonEffects.fire(flash));
    }

    static void send(Player player, Vec3 start, Vec3 ray) {
        boolean right = (player.getUsedItemHand() == InteractionHand.MAIN_HAND)
                == (player.getMainArm() == HumanoidArm.RIGHT);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new CannonFlash(start.x, start.y, start.z, ray.toVector3f(), right ? 1 : -1, player.getId()));
    }
}
