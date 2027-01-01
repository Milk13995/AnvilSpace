package com.milk.anvilplus;

import com.milk.anvilplus.registry.ModItems;
import dev.dubhe.anvilcraft.api.energy.ItemFEStorage;
import dev.dubhe.anvilcraft.init.item.ModComponents;
import dev.dubhe.anvilcraft.item.weapon.EnergyWeaponItem;
import dev.dubhe.anvilcraft.item.weapon.EnergyWeaponReload;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.List;

@EventBusSubscriber(modid = AnvilPlus.MODID)
public final class PearlCannonItem extends EnergyWeaponItem {
    private static final int SHOT_FE = 2_000_000;
    private static final String FLIGHT = "anvil_plus:pearl_flight";
    private static final int ORBIT = 1, RETURN = 2;
    // Leave enough speed after drag and gravity to cross Y=512 above 32 blocks/tick.
    private static final double LAUNCH_SPEED = 44.0;
    public static final int CHARGE_TICKS = 24;
    private static final int HOLD_DURATION = 72000;

    public PearlCannonItem(Properties properties) {
        super(properties);
    }

    @SubscribeEvent
    public static void registerEnergy(RegisterCapabilitiesEvent event) {
        event.registerItem(Capabilities.EnergyStorage.ITEM,
                (stack, context) -> new ItemFEStorage(stack, maxEnergy()), ModItems.PEARL_CANNON.get());
    }

    @Override
    protected int minimumEnergy() {
        return Math.min(SHOT_FE, maxEnergy());
    }

    @Override
    public boolean canFire(Player player, ItemStack cannon) {
        return player.hasInfiniteMaterials() || (!EnergyWeaponReload.isReloading(player, cannon)
                && super.canFire(player, cannon));
    }

    private static ItemStack ammunition(Player player) {
        if (!player.hasInfiniteMaterials()) {
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack stack = player.getInventory().getItem(i);
                if (stack.is(Items.ENDER_PEARL)) {
                    return stack;
                }
            }
        }
        return ItemStack.EMPTY;
    }

    private boolean canCharge(Level level, Player player, ItemStack cannon, ItemStack ammo) {
        if (player.getCooldowns().isOnCooldown(this)) return false;
        if (!canFire(player, cannon)) {
            if (!level.isClientSide) {
                if (EnergyWeaponReload.isReloading(player, cannon)) {
                    player.displayClientMessage(Component.translatable("message.anvil_plus.recharging"), true);
                } else {
                    showInsufficientPower(player);
                }
            }
            return false;
        }
        if (!player.hasInfiniteMaterials() && ammo.isEmpty()) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable("message.anvil_plus.no_pearl"), true);
            return false;
        }
        if (level instanceof ServerLevel server && player.getXRot() <= -75
                && PlanetTravel.isPlanet(server) && !onSurface(server, player)) {
            player.displayClientMessage(Component.translatable("message.anvil_plus.surface"), true);
            return false;
        }
        return true;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return HOLD_DURATION;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var cannon = player.getItemInHand(hand);
        if (!canCharge(level, player, cannon, ammunition(player))) return InteractionResultHolder.fail(cannon);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(cannon);
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        int elapsed = HOLD_DURATION - remaining + 1;
        if (level instanceof ServerLevel server && elapsed <= CHARGE_TICKS && elapsed % 6 == 0) {
            boolean full = elapsed == CHARGE_TICKS;
            server.playSound(null, user.blockPosition(), full ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.BEACON_POWER_SELECT,
                    SoundSource.PLAYERS, full ? 0.8f : 0.23f, 0.75f + elapsed / 24f);
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int remaining) {
        if (HOLD_DURATION - remaining < CHARGE_TICKS || !(user instanceof Player player) || !player.isAlive()) return;
        if (level instanceof ServerLevel server) {
            ItemStack ammo = ammunition(player);
            if (!canCharge(server, player, stack, ammo)) return;
            boolean planet = PlanetTravel.isPlanet(server);
            boolean vertical = player.getXRot() <= -75;
            var pearl = new ThrownEnderpearl(server, player);
            pearl.setItem(ammo.isEmpty() ? Items.ENDER_PEARL.getDefaultInstance() : ammo.copyWithCount(1));
            if (vertical) {
                pearl.setDeltaMovement(0, LAUNCH_SPEED, 0);
                pearl.getPersistentData().putInt(FLIGHT, planet ? RETURN : ORBIT);
            } else {
                Vec3 look = player.getLookAngle();
                pearl.shoot(look.x, look.y, look.z, 3.5f, 0);
            }
            if (!server.addFreshEntity(pearl)) return;
            if (!player.hasInfiniteMaterials()) {
                // Only a spawned projectile costs energy. Clamp legacy defaults to the server capacity.
                int left = getEnergyStorage(stack).getEnergyStored() - minimumEnergy();
                stack.set(ModComponents.STORED_ENERGY, Math.max(0, left));
                setExhausted(stack, left < minimumEnergy());
            }
            if (!ammo.isEmpty()) ammo.shrink(1);
            player.getCooldowns().addCooldown(this, 24);
            player.awardStat(Stats.ITEM_USED.get(this));
            server.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THROW.value(),
                    SoundSource.PLAYERS, 0.9f, 0.7f);
            server.playSound(null, player.blockPosition(), SoundEvents.ENDER_PEARL_THROW,
                    SoundSource.PLAYERS, 0.8f, 1.25f);
            Vec3 origin = player.getEyePosition();
            Vec3 direction = pearl.getDeltaMovement().normalize();
            Vec3 muzzle = origin.add(direction.scale(0.9));
            Vec3 hit = server.clip(new ClipContext(origin, origin.add(direction.scale(18)),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
            CannonFlash.send(player, origin, hit.subtract(origin));
            server.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(),
                    SoundSource.PLAYERS, 0.45f, 1.7f);
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, muzzle.x, muzzle.y, muzzle.z, 16, 0.11, 0.11, 0.11, 0.18);
            server.sendParticles(ParticleTypes.REVERSE_PORTAL, muzzle.x, muzzle.y, muzzle.z, 18, 0.12, 0.12, 0.12, 0.12);
        }
    }

    private static boolean onSurface(ServerLevel level, Player player) {
        // Heightmaps update on block placement even before skylight propagation.
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, player.getBlockX(), player.getBlockZ());
        return player.getY() >= y - 0.6 && player.getY() <= y + 2.0;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void flight(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof ThrownEnderpearl pearl) || pearl.isRemoved()
                || !(pearl.level() instanceof ServerLevel level)) return;
        int mode = pearl.getPersistentData().getInt(FLIGHT);
        if (mode == 0) return;
        if (!(pearl.getOwner() instanceof ServerPlayer owner) || !owner.isAlive()
                || owner.level() != level || !owner.connection.isAcceptingMessages()) {
            pearl.discard();
            return;
        }
        if (pearl.getY() > 512 && pearl.getDeltaMovement().y > 0 && pearl.getDeltaMovement().lengthSqr() >= 32 * 32
                && mode == RETURN && PlanetTravel.isPlanet(level)) {
            pearl.discard();
            if (PlanetTravel.back(owner) == 1) {
                owner.serverLevel().playSound(null, owner.blockPosition(), SoundEvents.PLAYER_TELEPORT,
                        SoundSource.PLAYERS, 1, 1);
            }
            return;
        }
        // AnvilCraft handles Mun before this listener. Retire missed launches instead
        // of leaving a pearl in orbit which could teleport its owner much later.
        if (pearl.getY() > 640 || pearl.tickCount > 40) {
            pearl.discard();
            owner.displayClientMessage(Component.translatable("message.anvil_plus.missed"), true);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        int stored = Math.clamp(stack.getOrDefault(ModComponents.STORED_ENERGY, 0), 0, maxEnergy());
        int cost = minimumEnergy();
        lines.add(Component.translatable("tooltip.anvil_plus.pearl_energy", stored, maxEnergy(), cost, stored / cost)
                .withStyle(stored < cost ? ChatFormatting.RED : ChatFormatting.AQUA));
        lines.add(Component.translatable("tooltip.anvil_plus.pearl_power").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.anvil_plus.pearl_ammo").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.anvil_plus.pearl_sky").withStyle(ChatFormatting.AQUA));
    }
}

