package com.siczenext.streamstat;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

public final class StatHudRenderer {
    private static final int VANILLA_LINE_HEIGHT = 12;
    private static final int PANEL_PADDING = 4;

    private StatHudRenderer() { }

    public static void render(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker deltaTracker) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.gui.hud.isHidden()) return;

        StreamStatConfig.Data cfg = StreamStatConfig.DATA;
        Font font = client.font;

        List<Component> lines = new ArrayList<>();
        int widestLine = 0;
        for (StreamStatConfig.Entry entry : cfg.entries) {
            if (entry == null) continue;

            String label = (entry.label == null || entry.label.isBlank()) ? "Stat" : entry.label;
            Component text = Component.literal(label + " : " + entry.count);
            lines.add(text);
            widestLine = Math.max(widestLine, font.width(text));
        }
        if (lines.isEmpty()) return;

        float scale = Math.max(6, Math.min(36, cfg.textSize)) / 9.0f;
        int panelWidth = widestLine + PANEL_PADDING * 2;
        int panelHeight = lines.size() * VANILLA_LINE_HEIGHT + PANEL_PADDING * 2;
        int scaledWidth = (int) Math.ceil(panelWidth * scale);
        int scaledHeight = (int) Math.ceil(panelHeight * scale);

        int screenWidth = client.getWindow().getGuiScaledWidth();
        int screenHeight = client.getWindow().getGuiScaledHeight();
        int margin = Math.max(0, Math.min(64, cfg.margin));

        String anchor = cfg.anchor == null ? "TOP_LEFT" : cfg.anchor.toUpperCase();
        boolean right = anchor.endsWith("RIGHT");
        boolean bottom = anchor.startsWith("BOTTOM");

        int x = right ? screenWidth - margin - scaledWidth : margin;
        int y = bottom ? screenHeight - margin - scaledHeight : margin;
        x = Math.max(0, Math.min(x, Math.max(0, screenWidth - scaledWidth)));
        y = Math.max(0, Math.min(y, Math.max(0, screenHeight - scaledHeight)));

        graphics.pose().pushMatrix();
        graphics.pose().translate((float) x, (float) y);
        graphics.pose().scale(scale, scale);

        if (cfg.solidBackground) {
            graphics.fill(0, 0, panelWidth, panelHeight, cfg.backgroundColor | 0xFF000000);
        }

        int textY = PANEL_PADDING;
        for (Component line : lines) {
            graphics.text(font, line, PANEL_PADDING, textY, cfg.textColor | 0xFF000000, true);
            textY += VANILLA_LINE_HEIGHT;
        }

        graphics.pose().popMatrix();
    }
}
