package com.siczenext.streamstat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

public final class StatHudRenderer {
    private StatHudRenderer() { }

    public static void render(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker deltaTracker) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.gui.hud.isHidden()) return;

        StreamStatConfig.Data cfg = StreamStatConfig.DATA;
        Font font = client.font;
        int y = Math.max(0, cfg.y);

        for (StreamStatConfig.Entry entry : cfg.entries) {
            if (entry == null) continue;

            String label = (entry.label == null || entry.label.isBlank()) ? "Stat" : entry.label;
            Component text = Component.literal(label + " : " + entry.count);

            graphics.text(font, text, Math.max(0, cfg.x), y, 0xFFFFFFFF, true);
            y += 12;
        }
    }
}
