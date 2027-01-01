package com.milk.anvilplus.mixin;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.concurrent.Executor;

@Mixin(MinecraftServer.class)
public interface PlanetServerAccess {
    @Accessor("storageSource") LevelStorageSource.LevelStorageAccess anvilPlus$storage();
    @Accessor("executor") Executor anvilPlus$executor();
}
