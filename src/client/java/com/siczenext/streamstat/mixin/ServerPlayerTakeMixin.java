package com.siczenext.streamstat.mixin;

import com.siczenext.streamstat.StreamStatConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Captures successful item pickups. The take(Entity, int) method is declared
 * by Player, not ServerPlayer, so the mixin must target Player.
 */
@Mixin(Player.class)
public abstract class ServerPlayerTakeMixin {
    @Inject(method = "take", at = @At("HEAD"))
    private void streamstat$onItemPickup(Entity entity, int amount, CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayer
                && entity instanceof ItemEntity itemEntity
                && amount > 0) {
            String itemId = BuiltInRegistries.ITEM.getKey(itemEntity.getItem().getItem()).toString();
            StreamStatConfig.incrementTracked("ITEM_PICKUP", itemId, amount);
        }
    }
}
