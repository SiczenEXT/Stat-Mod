package com.siczenext.streamstat;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.client.player.ClientPlayerBlockBreakEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;

public final class StreamStatOverlayClient implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("Stream Stat Overlay");
    private static final List<PendingPlacement> PENDING = new ArrayList<>();
    private static KeyMapping openMenuKey;
    private static KeyMapping toggleOverlayKey;

    @Override
    public void onInitializeClient() {
        StreamStatConfig.save();

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("streamstat", "general"));
        openMenuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.streamstat.open_config",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_O,
                category
        ));
        toggleOverlayKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.streamstat.toggle_hud",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_F8,
                category
        ));

        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath("streamstat", "stat_overlay"),
                StatHudRenderer::render
        );

        ClientPlayerBlockBreakEvents.AFTER.register((level, player, pos, state) -> {
            if (player == Minecraft.getInstance().player) {
                StreamStatConfig.increment(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString(), "MINED");
            }
        });

        // Only count kills credited to this local player's integrated-server player.
        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((level, killer, killed, damageSource) -> {
            Minecraft client = Minecraft.getInstance();
            if (killer instanceof ServerPlayer serverPlayer
                    && client.player != null
                    && serverPlayer.getUUID().equals(client.player.getUUID())
                    && killed instanceof Mob) {
                String mobId = BuiltInRegistries.ENTITY_TYPE.getKey(killed.getType()).toString();
                StreamStatConfig.incrementTracked("MOB_KILL", mobId, 1);
            }
        });

        UseBlockCallback.EVENT.register((player, level, hand, hitResult) -> {
            Minecraft client = Minecraft.getInstance();
            if (level.isClientSide() && player == client.player) {
                ItemStack held = player.getItemInHand(hand);
                if (held.getItem() instanceof BlockItem blockItem) {
                    BlockPos destination = hitResult.getBlockPos().relative(hitResult.getDirection());
                    PENDING.add(new PendingPlacement(destination, blockItem.getBlock(), 6));
                }
            }
            return InteractionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (toggleOverlayKey.consumeClick() && client.player != null && client.gui.screen() == null) {
                StreamStatConfig.DATA.enabled = !StreamStatConfig.DATA.enabled;
                StreamStatConfig.save();
                LOGGER.info("Stream Stat Overlay {}", StreamStatConfig.DATA.enabled ? "enabled" : "disabled");
            }

            if (openMenuKey.consumeClick() && client.player != null) {
                try {
                    if (client.gui.screen() == null) {
                        client.gui.setScreen(new StreamStatScreen());
                    }
                } catch (Throwable error) {
                    LOGGER.error("Could not open Stream Stat Overlay settings screen", error);
                }
            }

            if (client.level == null || client.player == null || !StreamStatConfig.DATA.enabled) {
                PENDING.clear();
                return;
            }

            Iterator<PendingPlacement> iterator = PENDING.iterator();
            while (iterator.hasNext()) {
                PendingPlacement pending = iterator.next();
                BlockState placedState = client.level.getBlockState(pending.position);
                if (placedState.is(pending.block)) {
                    StreamStatConfig.increment(BuiltInRegistries.BLOCK.getKey(pending.block).toString(), "PLACED");
                    iterator.remove();
                } else if (--pending.ticksLeft <= 0) {
                    iterator.remove();
                }
            }
        });
    }

    private static final class PendingPlacement {
        private final BlockPos position;
        private final Block block;
        private int ticksLeft;

        private PendingPlacement(BlockPos position, Block block, int ticksLeft) {
            this.position = position;
            this.block = block;
            this.ticksLeft = ticksLeft;
        }
    }
}
