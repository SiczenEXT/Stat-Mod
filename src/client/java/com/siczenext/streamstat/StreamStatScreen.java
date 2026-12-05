package com.siczenext.streamstat;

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
    private EditBox targetIdBox;
    private EditBox textColorBox;
    private EditBox textSizeBox;
    private EditBox backgroundColorBox;

    private boolean draggingPosition;
    private double dragOffsetX;
    private double dragOffsetY;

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

        labelBox = addEditBox(entry.label, center - 205, 190, 195, "Counter name");
        targetIdBox = addEditBox(getTargetId(entry), center + 10, 190, 195, idHint(entry.mode));

        addButton("Tracking: " + modeName(entry.mode), center - 205, 240, 195, () -> {
            saveFields();
            StreamStatConfig.Entry active = currentEntry();
            active.mode = nextMode(active.mode);
            // Rebuild directly: do not save the old ID text into the new mode.
            this.minecraft.gui.setScreen(new StreamStatScreen(tab, selected));
        });
    }

    private void initPosition(int center) {
        StatHudRenderer.ensurePositions(StreamStatConfig.DATA, this.font);

        addButton("Previous Counter", center - 200, 96, 120, () -> switchEntry(-1));
        addButton("Next Counter", center - 60, 96, 120, () -> switchEntry(1));
        addButton("Reset Position", center + 80, 96, 120, () -> {
            StreamStatConfig.Entry active = currentEntry();
            active.x = 0;
            active.y = 0;
            active.positionSet = true;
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
        if (!entry.positionSet) StatHudRenderer.ensurePositions(StreamStatConfig.DATA, this.font);
        return entry;
    }


    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();

        // Minecraft 26.3 uses SDL-style mouse button numbers: 1 is left click.
        if (tab == 1 && event.button() == 1) {
            PreviewBounds preview = previewBounds();
            if (mouseX >= preview.x && mouseX <= preview.x + preview.screenWidth
                    && mouseY >= preview.y && mouseY <= preview.y + preview.screenHeight) {
                StreamStatConfig.Data cfg = StreamStatConfig.DATA;
                int panelWidth = StatHudRenderer.getScaledPanelWidth(this.font, cfg);
                int panelHeight = StatHudRenderer.getScaledPanelHeight(cfg);

                for (int i = cfg.entries.size() - 1; i >= 0; i--) {
                    StreamStatConfig.Entry entry = cfg.entries.get(i);
                    if (entry == null) continue;

                    int x = clamp(entry.x, 0, Math.max(0, this.width - panelWidth));
                    int y = clamp(entry.y, 0, Math.max(0, this.height - panelHeight));
                    double left = preview.x + x * preview.scale;
                    double top = preview.y + y * preview.scale;
                    double right = left + panelWidth * preview.scale;
                    double bottom = top + panelHeight * preview.scale;

                    if (mouseX >= left && mouseX <= right && mouseY >= top && mouseY <= bottom) {
                        selected = i;
                        draggingPosition = true;
                        dragOffsetX = (mouseX - left) / preview.scale;
                        dragOffsetY = (mouseY - top) / preview.scale;
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (tab == 1 && draggingPosition && event.button() == 1) {
            PreviewBounds preview = previewBounds();
            StreamStatConfig.Data cfg = StreamStatConfig.DATA;
            StreamStatConfig.Entry entry = currentEntry();
            int panelWidth = StatHudRenderer.getScaledPanelWidth(this.font, cfg);
            int panelHeight = StatHudRenderer.getScaledPanelHeight(cfg);

            int x = (int) Math.round((event.x() - preview.x) / preview.scale - dragOffsetX);
            int y = (int) Math.round((event.y() - preview.y) / preview.scale - dragOffsetY);
            entry.x = clamp(x, 0, Math.max(0, this.width - panelWidth));
            entry.y = clamp(y, 0, Math.max(0, this.height - panelHeight));
            entry.positionSet = true;
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (tab == 1 && draggingPosition && event.button() == 1) {
            draggingPosition = false;
            StreamStatConfig.save();
            return true;
        }
        return super.mouseReleased(event);
    }

    private PreviewBounds previewBounds() {
        int areaWidth = Math.max(80, Math.min(460, this.width - 32));
        int areaHeight = Math.max(60, Math.min(235, this.height - 245));
        int areaY = 145;
        float scale = Math.min(areaWidth / (float) this.width, areaHeight / (float) this.height);
        float screenWidth = this.width * scale;
        float screenHeight = this.height * scale;
        float x = (this.width - screenWidth) / 2.0f;
        float y = areaY + (areaHeight - screenHeight) / 2.0f;
        return new PreviewBounds(x, y, scale, screenWidth, screenHeight);
    }

    private record PreviewBounds(float x, float y, float scale, float screenWidth, float screenHeight) { }

    private void saveFields() {
        StreamStatConfig.Entry entry = currentEntry();
        if (labelBox != null) entry.label = labelBox.getValue().trim();

        if (targetIdBox != null) {
            String id = targetIdBox.getValue().trim().toLowerCase();
            if (!id.isBlank()) {
                if ("MOB_KILL".equalsIgnoreCase(entry.mode)) {
                    entry.mobId = normalizeId(id);
                } else if ("ITEM_PICKUP".equalsIgnoreCase(entry.mode)) {
                    entry.itemId = normalizeId(id);
                } else {
                    entry.blockId = normalizeId(id);
                }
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
        if ("PLACED".equalsIgnoreCase(mode)) return "Block Placed";
        if ("MOB_KILL".equalsIgnoreCase(mode)) return "Mob Kill";
        if ("ITEM_PICKUP".equalsIgnoreCase(mode)) return "Item Pickup";
        return "Block Mined";
    }

    private static String nextMode(String mode) {
        if ("MINED".equalsIgnoreCase(mode)) return "PLACED";
        if ("PLACED".equalsIgnoreCase(mode)) return "MOB_KILL";
        if ("MOB_KILL".equalsIgnoreCase(mode)) return "ITEM_PICKUP";
        return "MINED";
    }

    private static boolean isBlockMode(String mode) {
        return "MINED".equalsIgnoreCase(mode) || "PLACED".equalsIgnoreCase(mode);
    }

    private static String getTargetId(StreamStatConfig.Entry entry) {
        if ("MOB_KILL".equalsIgnoreCase(entry.mode)) return entry.mobId;
        if ("ITEM_PICKUP".equalsIgnoreCase(entry.mode)) return entry.itemId;
        return entry.blockId;
    }

    private static String idHint(String mode) {
        if ("MOB_KILL".equalsIgnoreCase(mode)) return "minecraft:zombie";
        if ("ITEM_PICKUP".equalsIgnoreCase(mode)) return "minecraft:diamond";
        return "minecraft:deepslate";
    }

    private static String idLabel(String mode) {
        if ("MOB_KILL".equalsIgnoreCase(mode)) return "Mob ID";
        if ("ITEM_PICKUP".equalsIgnoreCase(mode)) return "Item ID";
        return "Block ID";
    }

    private static String normalizeId(String id) {
        return id.contains(":") ? id : "minecraft:" + id;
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
        draggingPosition = false;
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
            graphics.text(this.font, Component.literal(idLabel(currentEntry().mode)),
                    this.width / 2 + 10, 171, 0xFFFFFFFF, false);
        } else if (tab == 1) {
            renderPositionPreview(graphics);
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

    private void renderPositionPreview(GuiGraphicsExtractor graphics) {
        StreamStatConfig.Data cfg = StreamStatConfig.DATA;
        StatHudRenderer.ensurePositions(cfg, this.font);
        PreviewBounds preview = previewBounds();

        graphics.text(this.font, Component.literal("Drag a counter in the preview to move it anywhere."),
                this.width / 2 - 170, 126, 0xFFDDDDDD, false);

        int left = (int) Math.floor(preview.x);
        int top = (int) Math.floor(preview.y);
        int right = (int) Math.ceil(preview.x + preview.screenWidth);
        int bottom = (int) Math.ceil(preview.y + preview.screenHeight);

        graphics.fill(left, top, right, bottom, 0xFF080808);
        graphics.fill(left, top, right, top + 1, 0xFF777777);
        graphics.fill(left, bottom - 1, right, bottom, 0xFF777777);
        graphics.fill(left, top, left + 1, bottom, 0xFF777777);
        graphics.fill(right - 1, top, right, bottom, 0xFF777777);

        int panelWidth = StatHudRenderer.getScaledPanelWidth(this.font, cfg);
        int panelHeight = StatHudRenderer.getScaledPanelHeight(cfg);
        float drawScale = StatHudRenderer.getTextScale(cfg) * preview.scale;

        for (int i = 0; i < cfg.entries.size(); i++) {
            StreamStatConfig.Entry entry = cfg.entries.get(i);
            if (entry == null) continue;

            int x = clamp(entry.x, 0, Math.max(0, this.width - panelWidth));
            int y = clamp(entry.y, 0, Math.max(0, this.height - panelHeight));
            float drawX = preview.x + x * preview.scale;
            float drawY = preview.y + y * preview.scale;
            int boxWidth = Math.max(1, (int) Math.ceil(panelWidth * preview.scale));
            int boxHeight = Math.max(1, (int) Math.ceil(panelHeight * preview.scale));

            if (i == selected) {
                int outlineLeft = (int) Math.floor(drawX) - 2;
                int outlineTop = (int) Math.floor(drawY) - 2;
                int outlineRight = (int) Math.ceil(drawX + boxWidth) + 2;
                int outlineBottom = (int) Math.ceil(drawY + boxHeight) + 2;
                graphics.fill(outlineLeft, outlineTop, outlineRight, outlineTop + 1, 0xFFFFFF55);
                graphics.fill(outlineLeft, outlineBottom - 1, outlineRight, outlineBottom, 0xFFFFFF55);
                graphics.fill(outlineLeft, outlineTop, outlineLeft + 1, outlineBottom, 0xFFFFFF55);
                graphics.fill(outlineRight - 1, outlineTop, outlineRight, outlineBottom, 0xFFFFFF55);
            }

            StatHudRenderer.renderCounter(graphics, this.font, cfg, entry,
                    drawX, drawY, drawScale);
        }

        StreamStatConfig.Entry entry = currentEntry();
        graphics.text(this.font, Component.literal("Selected: " + entry.label + "  |  X: " + entry.x + "  Y: " + entry.y),
                this.width / 2 - 170, this.height - 88, 0xFFBBBBBB, false);
    }


}
