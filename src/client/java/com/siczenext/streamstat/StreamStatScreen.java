package com.siczenext.streamstat;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class StreamStatScreen extends Screen {
    private int tab;
    private int selected;

    private EditBox labelBox;
    private EditBox blockBox;
    private EditBox textColorBox;
    private EditBox textSizeBox;
    private EditBox backgroundColorBox;

    public StreamStatScreen() {
        this(0, 0);
    }

    private StreamStatScreen(int tab, int selected) {
        super(Component.literal("Stream Stat Overlay"));
        this.tab = Math.max(0, Math.min(2, tab));
        this.selected = selected;
    }

    @Override
    protected void init() {
        // Always initialize a valid selected entry before creating any controls.
        currentEntry();

        int center = this.width / 2;
        addButton("Counters", center - 190, 40, 120, () -> changeTab(0));
        addButton("Position", center - 60, 40, 120, () -> changeTab(1));
        addButton("Customization", center + 70, 40, 120, () -> changeTab(2));

        if (tab == 0) {
            initCounters(center);
        } else if (tab == 1) {
            initPosition(center);
        } else {
            initCustomization(center);
        }

        addButton("Done", center - 50, this.height - 38, 100, () -> closeMenu());
    }

    private void initCounters(int center) {
        StreamStatConfig.Entry entry = currentEntry();

        addButton("Previous", center - 205, 100, 88, () -> switchEntry(-1));
        addButton("Next", center - 110, 100, 88, () -> switchEntry(1));
        addButton("Add Counter", center + 5, 100, 100, this::addCounter);
        addButton("Remove", center + 112, 100, 88, this::removeCounter);

        addButton("Reset Count", center - 85, 137, 170, () -> resetCount());

        labelBox = addEditBox(entry.label, center - 205, 190, 195, "Deepslate");
        blockBox = addEditBox(entry.blockId, center + 10, 190, 195, "minecraft:deepslate");

        addButton("Tracking: " + modeName(entry.mode), center - 205, 240, 195, () -> {
            saveFields();
            StreamStatConfig.Entry active = currentEntry();
            active.mode = "MINED".equalsIgnoreCase(active.mode) ? "PLACED" : "MINED";
            openSame();
        });
    }

    private void initPosition(int center) {
        StreamStatConfig.Entry entry = currentEntry();

        addButton("Previous Counter", center - 170, 100, 150, () -> switchEntry(-1));
        addButton("Next Counter", center + 20, 100, 150, () -> switchEntry(1));

        addButton(anchorButtonLabel(entry, "TOP_LEFT", "Top Left"),
                center - 195, 160, 185, () -> setAnchor("TOP_LEFT"));
        addButton(anchorButtonLabel(entry, "TOP_RIGHT", "Top Right"),
                center + 10, 160, 185, () -> setAnchor("TOP_RIGHT"));
        addButton(anchorButtonLabel(entry, "BOTTOM_LEFT", "Bottom Left"),
                center - 195, 195, 185, () -> setAnchor("BOTTOM_LEFT"));
        addButton(anchorButtonLabel(entry, "BOTTOM_RIGHT", "Bottom Right"),
                center + 10, 195, 185, () -> setAnchor("BOTTOM_RIGHT"));

        addButton("Reset This Counter Position", center - 100, 245, 200, () -> {
            StreamStatConfig.Entry active = currentEntry();
            active.anchor = "TOP_LEFT";
            active.margin = 8;
            StreamStatConfig.save();
            openSame();
        });
    }

    private void initCustomization(int center) {
        StreamStatConfig.Data cfg = StreamStatConfig.DATA;

        textColorBox = addEditBox(hex(cfg.textColor), center - 195, 125, 185, "#FFFFFF");
        textSizeBox = addEditBox(String.valueOf(cfg.textSize), center + 10, 125, 185, "9");

        addButton("Background: " + (cfg.solidBackground ? "Solid" : "Transparent"),
                center - 195, 195, 185, () -> {
                    saveFields();
                    cfg.solidBackground = !cfg.solidBackground;
                    openSame();
                });
        backgroundColorBox = addEditBox(hex(cfg.backgroundColor), center + 10, 195, 185, "#202020");
    }

    private String anchorButtonLabel(StreamStatConfig.Entry entry, String anchor, String label) {
        return anchor.equalsIgnoreCase(entry.anchor) ? "[Selected] " + label : label;
    }

    private void setAnchor(String anchor) {
        saveFields();
        StreamStatConfig.Entry entry = currentEntry();
        entry.anchor = anchor;
        entry.margin = 8;
        StreamStatConfig.save();
        openSame();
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

    private void resetCount() {
        saveFields();
        currentEntry().count = 0;
        StreamStatConfig.save();
        openSame();
    }

    private void openSame() {
        saveFields();
        this.minecraft.gui.setScreen(new StreamStatScreen(tab, selected));
    }

    private StreamStatConfig.Entry currentEntry() {
        if (StreamStatConfig.DATA.entries == null) {
            StreamStatConfig.DATA.entries = new java.util.ArrayList<>();
        }
        if (StreamStatConfig.DATA.entries.isEmpty()) {
            StreamStatConfig.DATA.entries.add(new StreamStatConfig.Entry());
        }
        selected = Math.max(0, Math.min(selected, StreamStatConfig.DATA.entries.size() - 1));
        StreamStatConfig.Entry entry = StreamStatConfig.DATA.entries.get(selected);
        if (entry.anchor == null || entry.anchor.isBlank()) entry.anchor = "TOP_LEFT";
        return entry;
    }

    private void saveFields() {
        StreamStatConfig.Entry entry = currentEntry();
        if (labelBox != null) entry.label = labelBox.getValue().trim();

        if (blockBox != null) {
            String block = blockBox.getValue().trim().toLowerCase();
            if (!block.isBlank()) {
                entry.blockId = block.contains(":") ? block : "minecraft:" + block;
            }
        }

        StreamStatConfig.Data cfg = StreamStatConfig.DATA;
        if (textColorBox != null) cfg.textColor = parseHex(textColorBox.getValue(), cfg.textColor);
        if (textSizeBox != null) cfg.textSize = clamp(parseInt(textSizeBox.getValue(), cfg.textSize), 6, 36);
        if (backgroundColorBox != null) {
            cfg.backgroundColor = parseHex(backgroundColorBox.getValue(), cfg.backgroundColor) | 0xFF000000;
        }

        StreamStatConfig.save();
    }

    private void closeMenu() {
        saveFields();
        this.minecraft.gui.setScreen(null);
    }

    private static String modeName(String mode) {
        return "PLACED".equalsIgnoreCase(mode) ? "Block Placed" : "Block Mined";
    }

    private static int parseInt(String value, int fallback) {
        try {
            return Integer.parseInt(value.trim());
        } catch (Exception ignored) {
            return fallback;
        }
    }

    private static int parseHex(String value, int fallback) {
        try {
            String clean = value.trim().replace("#", "");
            if (clean.startsWith("0x") || clean.startsWith("0X")) clean = clean.substring(2);
            if (clean.length() == 8) return (int) Long.parseLong(clean, 16);
            if (clean.length() == 6) return (int) (0xFF000000L | Long.parseLong(clean, 16));
        } catch (Exception ignored) {
            // Keep the last valid color.
        }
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
        super.extractRenderState(graphics, mouseX, mouseY, delta);

        graphics.text(this.font, Component.literal("STREAM STAT OVERLAY"),
                this.width / 2 - 85, 14, 0xFFFFFFFF, true);
        graphics.text(this.font, Component.literal("Press O in-game to open this menu"),
                this.width / 2 - 100, this.height - 60, 0xFFBBBBBB, false);

        if (tab == 0) {
            graphics.text(this.font, Component.literal("Choose a label, block ID and what to count."),
                    this.width / 2 - 205, 75, 0xFFDDDDDD, false);
            graphics.text(this.font, Component.literal("Counter " + (selected + 1) + " of " + StreamStatConfig.DATA.entries.size()),
                    this.width / 2 - 205, 85, 0xFFBBBBBB, false);
            graphics.text(this.font, Component.literal("Overlay name"), this.width / 2 - 205, 171, 0xFFFFFFFF, false);
            graphics.text(this.font, Component.literal("Block ID"), this.width / 2 + 10, 171, 0xFFFFFFFF, false);
        } else if (tab == 1) {
            StreamStatConfig.Entry entry = currentEntry();
            graphics.text(this.font, Component.literal("Position for: " + entry.label),
                    this.width / 2 - 170, 75, 0xFFFFFFFF, false);
            graphics.text(this.font, Component.literal("Each counter can use a different corner."),
                    this.width / 2 - 170, 85, 0xFFBBBBBB, false);
            graphics.text(this.font, Component.literal("Selected position: " + entry.anchor.replace('_', ' ')),
                    this.width / 2 - 170, 280, 0xFFBBBBBB, false);
        } else {
            graphics.text(this.font, Component.literal("Text Colour"), this.width / 2 - 195, 106, 0xFFFFFFFF, false);
            graphics.text(this.font, Component.literal("Text Size (pixels, 6-36)"),
                    this.width / 2 + 10, 106, 0xFFFFFFFF, false);
            graphics.text(this.font, Component.literal("Background mode"), this.width / 2 - 195, 176, 0xFFFFFFFF, false);
            graphics.text(this.font, Component.literal("Solid background colour"), this.width / 2 + 10, 176,
                    0xFFFFFFFF, false);
            graphics.text(this.font, Component.literal("Use #RRGGBB. The colour box is used in Solid mode."),
                    this.width / 2 - 195, 235, 0xFFBBBBBB, false);
        }
    }
}
