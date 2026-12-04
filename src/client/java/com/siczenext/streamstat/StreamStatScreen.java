package com.siczenext.streamstat;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class StreamStatScreen extends Screen {
    private int tab;
    private int selected;
    private EditBox labelBox;
    private EditBox blockBox;
    private EditBox textColorBox;
    private EditBox textSizeBox;
    private EditBox shadowXBox;
    private EditBox shadowYBox;
    private EditBox shadowZBox;
    private EditBox shadowColorBox;
    private EditBox backgroundColorBox;
    private EditBox opacityBox;
    private boolean dragging;

    public StreamStatScreen() {
        this(0, 0);
    }

    private StreamStatScreen(int tab, int selected) {
        super(Component.literal("Stream Stat Overlay"));
        this.tab = tab;
        this.selected = selected;
    }

    @Override
    protected void init() {
        int center = this.width / 2;
        addButton("Counters", center - 190, 38, 120, () -> changeTab(0));
        addButton("Text Style", center - 60, 38, 120, () -> changeTab(1));
        addButton("Position", center + 70, 38, 120, () -> changeTab(2));

        if (tab == 0) initCounters(center);
        if (tab == 1) initStyle(center);
        if (tab == 2) initPosition(center);

        addButton("Save & Close", center - 65, this.height - 38, 130, () -> {
            saveFields();
            StreamStatConfig.save();
            this.minecraft.gui.setScreen(null);
        });
    }

    private void initCounters(int center) {
        StreamStatConfig.Data cfg = StreamStatConfig.DATA;
        selected = Math.max(0, Math.min(selected, cfg.entries.size() - 1));
        StreamStatConfig.Entry entry = currentEntry();

        addButton("Previous", center - 205, 92, 88, () -> switchEntry(-1));
        addButton("Next", center - 110, 92, 88, () -> switchEntry(1));
        addButton("Add Counter", center + 5, 92, 100, () -> addCounter());
        addButton("Remove", center + 112, 92, 88, () -> removeCounter());

        labelBox = addEditBox(entry.label, center - 205, 152, 195, "Label");
        blockBox = addEditBox(entry.blockId, center + 10, 152, 195, "minecraft:deepslate");

        addButton("Track: " + modeName(entry.mode), center - 205, 205, 195, () -> {
            saveFields();
            StreamStatConfig.Entry active = currentEntry();
            active.mode = "MINED".equalsIgnoreCase(active.mode) ? "PLACED" : "MINED";
            openSame();
        });
    }

    private void initStyle(int center) {
        StreamStatConfig.Data cfg = StreamStatConfig.DATA;
        textColorBox = addEditBox(hex(cfg.textColor), center - 205, 112, 195, "#FFFFFF");
        textSizeBox = addEditBox(String.valueOf(cfg.textSize), center + 10, 112, 195, "16");

        addButton("Weight: " + cfg.weight, center - 205, 164, 195, () -> {
            saveFields();
            cfg.weight = switch (cfg.weight == null ? "Regular" : cfg.weight) {
                case "Light" -> "Regular";
                case "Regular" -> "Bold";
                case "Bold" -> "ExtraBold";
                default -> "Light";
            };
            openSame();
        });
        shadowColorBox = addEditBox(hex(cfg.shadowColor), center + 10, 164, 195, "#000000");

        shadowXBox = addEditBox(String.valueOf(cfg.shadowX), center - 205, 218, 125, "2");
        shadowYBox = addEditBox(String.valueOf(cfg.shadowY), center - 70, 218, 125, "2");
        shadowZBox = addEditBox(String.valueOf(cfg.shadowZ), center + 65, 218, 140, "1");

        addButton("Background: " + (cfg.solidBackground ? "Solid" : "Transparent"), center - 205, 270, 195, () -> {
            saveFields();
            cfg.solidBackground = !cfg.solidBackground;
            openSame();
        });
        backgroundColorBox = addEditBox(hex(cfg.backgroundColor), center + 10, 270, 125, "#101018");
        opacityBox = addEditBox(String.valueOf(cfg.backgroundOpacity), center + 145, 270, 60, "150");
    }

    private void initPosition(int center) {
        addButton("Reset Position", center - 85, 90, 170, () -> {
            StreamStatConfig.DATA.x = 24;
            StreamStatConfig.DATA.y = 24;
            StreamStatConfig.save();
            openSame();
        });

        ScreenMouseEvents.afterMouseClick(this).register((screen, event, consumed) -> {
            if (consumed || event.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
            int width = previewWidth();
            int height = previewHeight();
            double mx = event.x();
            double my = event.y();
            StreamStatConfig.Data cfg = StreamStatConfig.DATA;
            if (mx >= cfg.x && mx <= cfg.x + width && my >= cfg.y && my <= cfg.y + height) {
                dragging = true;
                return true;
            }
            return false;
        });

        ScreenMouseEvents.afterMouseDrag(this).register((screen, event, dx, dy, consumed) -> {
            if (!dragging) return false;
            StreamStatConfig.Data cfg = StreamStatConfig.DATA;
            cfg.x = Math.max(0, Math.min(this.width - 40, cfg.x + (int) Math.round(dx)));
            cfg.y = Math.max(0, Math.min(this.height - 35, cfg.y + (int) Math.round(dy)));
            StreamStatConfig.save();
            return true;
        });

        ScreenMouseEvents.afterMouseRelease(this).register((screen, event, consumed) -> {
            dragging = false;
            return false;
        });
    }

    private int previewWidth() {
        String text = currentPreviewText();
        return Math.max(70, this.font.width(text) + 12) * Math.max(1, StreamStatConfig.DATA.textSize) / 9;
    }

    private int previewHeight() {
        return Math.max(18, StreamStatConfig.DATA.textSize + 8);
    }

    private String currentPreviewText() {
        StreamStatConfig.Entry entry = currentEntry();
        return (entry.label == null ? "Deepslate" : entry.label) + " : " + entry.count;
    }

    private void addButton(String text, int x, int y, int width, Runnable action) {
        this.addRenderableWidget(Button.builder(Component.literal(text), button -> action.run())
                .bounds(x, y, width, 20).build());
    }

    private EditBox addEditBox(String value, int x, int y, int width, String hint) {
        EditBox box = new EditBox(this.font, x, y, width, 20, Component.literal(hint));
        box.setMaxLength(128);
        box.setValue(value == null ? "" : value);
        this.addRenderableWidget(box);
        return box;
    }

    private void changeTab(int nextTab) {
        saveFields();
        this.minecraft.gui.setScreen(new StreamStatScreen(nextTab, selected));
    }

    private void switchEntry(int direction) {
        saveFields();
        int next = selected + direction;
        if (next < 0) next = StreamStatConfig.DATA.entries.size() - 1;
        if (next >= StreamStatConfig.DATA.entries.size()) next = 0;
        this.minecraft.gui.setScreen(new StreamStatScreen(tab, next));
    }

    private void addCounter() {
        saveFields();
        StreamStatConfig.DATA.entries.add(new StreamStatConfig.Entry());
        StreamStatConfig.save();
        this.minecraft.gui.setScreen(new StreamStatScreen(0, StreamStatConfig.DATA.entries.size() - 1));
    }

    private void removeCounter() {
        saveFields();
        if (StreamStatConfig.DATA.entries.size() > 1) {
            StreamStatConfig.DATA.entries.remove(selected);
            selected = Math.max(0, Math.min(selected, StreamStatConfig.DATA.entries.size() - 1));
        } else {
            StreamStatConfig.DATA.entries.set(0, new StreamStatConfig.Entry());
            selected = 0;
        }
        StreamStatConfig.save();
        openSame();
    }

    private void openSame() {
        StreamStatConfig.save();
        this.minecraft.gui.setScreen(new StreamStatScreen(tab, selected));
    }

    private StreamStatConfig.Entry currentEntry() {
        if (StreamStatConfig.DATA.entries.isEmpty()) {
            StreamStatConfig.DATA.entries.add(new StreamStatConfig.Entry());
        }
        selected = Math.max(0, Math.min(selected, StreamStatConfig.DATA.entries.size() - 1));
        return StreamStatConfig.DATA.entries.get(selected);
    }

    private void saveFields() {
        StreamStatConfig.Entry entry = currentEntry();
        if (labelBox != null) entry.label = labelBox.getValue().trim();
        if (blockBox != null) {
            String block = blockBox.getValue().trim().toLowerCase();
            entry.blockId = block.contains(":") ? block : "minecraft:" + block;
        }
        StreamStatConfig.Data cfg = StreamStatConfig.DATA;
        if (textColorBox != null) cfg.textColor = parseHex(textColorBox.getValue(), cfg.textColor);
        if (textSizeBox != null) cfg.textSize = clamp(parseInt(textSizeBox.getValue(), cfg.textSize), 7, 48);
        if (shadowXBox != null) cfg.shadowX = clamp(parseInt(shadowXBox.getValue(), cfg.shadowX), -12, 12);
        if (shadowYBox != null) cfg.shadowY = clamp(parseInt(shadowYBox.getValue(), cfg.shadowY), -12, 12);
        if (shadowZBox != null) cfg.shadowZ = clamp(parseInt(shadowZBox.getValue(), cfg.shadowZ), 0, 8);
        if (shadowColorBox != null) cfg.shadowColor = parseHex(shadowColorBox.getValue(), cfg.shadowColor);
        if (backgroundColorBox != null) cfg.backgroundColor = parseHex(backgroundColorBox.getValue(), cfg.backgroundColor);
        if (opacityBox != null) cfg.backgroundOpacity = clamp(parseInt(opacityBox.getValue(), cfg.backgroundOpacity), 0, 255);
        StreamStatConfig.save();
    }

    private static String modeName(String mode) {
        return "PLACED".equalsIgnoreCase(mode) ? "Block Placed" : "Block Mined";
    }

    private static int parseInt(String value, int fallback) {
        try { return Integer.parseInt(value.trim()); } catch (Exception e) { return fallback; }
    }

    private static int parseHex(String value, int fallback) {
        try {
            String clean = value.trim().replace("#", "");
            if (clean.length() == 8) return (int) Long.parseLong(clean, 16);
            if (clean.length() == 6) return (int) (0xFF000000L | Long.parseLong(clean, 16));
        } catch (Exception ignored) { }
        return fallback;
    }

    private static String hex(int color) {
        return String.format("#%06X", color & 0x00FFFFFF);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    @Override
    public void onClose() {
        saveFields();
        StreamStatConfig.save();
        super.onClose();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        this.extractBackground(graphics, mouseX, mouseY, delta);
        graphics.text(this.font, Component.literal("STREAM STAT OVERLAY").withStyle(style -> style.withBold(true)),
                this.width / 2 - 100, 14, 0xFFFFFFFF);
        graphics.text(this.font, Component.literal("Press O in-game to open this menu")
                , this.width / 2 - 100, this.height - 60, 0xFFBBBBBB);

        if (tab == 0) {
            graphics.text(this.font, Component.literal("Choose what to count. Use a block ID such as minecraft:dirt.")
                    , this.width / 2 - 205, 126, 0xFFDDDDDD);
            graphics.text(this.font, Component.literal("Overlay name"), this.width / 2 - 205, 143, 0xFFFFFFFF);
            graphics.text(this.font, Component.literal("Block ID"), this.width / 2 + 10, 143, 0xFFFFFFFF);
            graphics.text(this.font, Component.literal("Counters: " + (selected + 1) + "/" + StreamStatConfig.DATA.entries.size())
                    , this.width / 2 - 205, 76, 0xFFBBBBBB);
        } else if (tab == 1) {
            graphics.text(this.font, Component.literal("Text color"), this.width / 2 - 205, 99, 0xFFFFFFFF);
            graphics.text(this.font, Component.literal("Text size (px)"), this.width / 2 + 10, 99, 0xFFFFFFFF);
            graphics.text(this.font, Component.literal("Font weight"), this.width / 2 - 205, 151, 0xFFFFFFFF);
            graphics.text(this.font, Component.literal("Shadow color"), this.width / 2 + 10, 151, 0xFFFFFFFF);
            graphics.text(this.font, Component.literal("Shadow X"), this.width / 2 - 205, 205, 0xFFFFFFFF);
            graphics.text(this.font, Component.literal("Shadow Y"), this.width / 2 - 70, 205, 0xFFFFFFFF);
            graphics.text(this.font, Component.literal("Shadow Z"), this.width / 2 + 65, 205, 0xFFFFFFFF);
            graphics.text(this.font, Component.literal("Background"), this.width / 2 - 205, 257, 0xFFFFFFFF);
            graphics.text(this.font, Component.literal("Background color"), this.width / 2 + 10, 257, 0xFFFFFFFF);
            graphics.text(this.font, Component.literal("Opacity 0-255"), this.width / 2 + 145, 257, 0xFFFFFFFF);
        } else {
            graphics.text(this.font, Component.literal("Drag the HUD text to move it. Position is saved automatically.")
                    , this.width / 2 - 205, 72, 0xFFFFFFFF);
            graphics.text(this.font, Component.literal("Current position: X " + StreamStatConfig.DATA.x + " / Y " + StreamStatConfig.DATA.y)
                    , this.width / 2 - 205, 116, 0xFFBBBBBB);
            graphics.text(this.font, Component.literal(currentPreviewText()).withStyle(style -> style.withBold(true)),
                    StreamStatConfig.DATA.x + 4, StreamStatConfig.DATA.y + 4, StreamStatConfig.DATA.textColor);
        }

        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }
}
