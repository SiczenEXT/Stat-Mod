package com.siczenext.streamstat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;
import net.minecraft.client.gui.Font;

public final class StatHudRenderer {
    private static final Identifier NUNITO = Identifier.fromNamespaceAndPath("streamstat", "nunito");

    private StatHudRenderer() { }

    public static void render(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker deltaTracker) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.gui.hud.isHidden()) return;
        draw(graphics, client.font, false);
    }

    public static void draw(GuiGraphicsExtractor graphics, Font font, boolean preview) {
        StreamStatConfig.Data cfg = StreamStatConfig.DATA;
        int yOffset = 0;
        for (StreamStatConfig.Entry entry : cfg.entries) {
            if (entry == null) continue;
            String label = (entry.label == null || entry.label.isBlank()) ? "Stat" : entry.label;
            String value = label + " : " + entry.count;
            Component text = Component.literal(value).withStyle(style -> style.withFont(new FontDescription.Resource(NUNITO)));
            int scalePx = Math.max(7, Math.min(48, cfg.textSize));
            float scale = scalePx / 9.0f;
            int textWidth = Math.max(24, font.width(text));
            int textHeight = 10;
            int pad = 4;
            int x = Math.max(0, cfg.x);
            int y = Math.max(0, cfg.y + yOffset);
            int shadowColor = withOpacity(cfg.shadowColor, 255);
            int background = withOpacity(cfg.backgroundColor, cfg.backgroundOpacity);

            graphics.pose().pushMatrix();
            graphics.pose().translate((float) x, (float) y);
            graphics.pose().scale(scale, scale);

            if (cfg.solidBackground) {
                graphics.fill(0, 0, textWidth + pad * 2, textHeight + pad, background);
            }

            int layers = Math.max(0, Math.min(8, Math.abs(cfg.shadowZ)));
            int sx = Math.max(-12, Math.min(12, cfg.shadowX));
            int sy = Math.max(-12, Math.min(12, cfg.shadowY));
            for (int z = layers; z >= 1; z--) {
                graphics.text(font, text, pad + sx + z, pad / 2 + sy + z, shadowColor, false);
            }

            int color = withOpacity(cfg.textColor, "Light".equalsIgnoreCase(cfg.weight) ? 205 : 255);
            int boldPasses = switch (cfg.weight == null ? "Regular" : cfg.weight) {
                case "Bold" -> 2;
                case "ExtraBold" -> 3;
                default -> 1;
            };
            for (int pass = 0; pass < boldPasses; pass++) {
                graphics.text(font, text, pad + pass, pad / 2, color, false);
            }

            graphics.pose().popMatrix();
            yOffset += Math.max(13, (int) Math.ceil((textHeight + pad) * scale) + 3);
        }
    }

    private static int withOpacity(int color, int opacity) {
        int a = Math.max(0, Math.min(255, opacity));
        return (a << 24) | (color & 0x00FFFFFF);
    }
}
