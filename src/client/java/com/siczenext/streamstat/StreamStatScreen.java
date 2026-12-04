package com.siczenext.streamstat;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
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

        addButton("Counters", center - 125, 40, 120, () -> changeTab(0));
        addButton("Position", center + 5, 40, 120, () -> changeTab(1));

        if (tab == 0) initCounters(center);
        else initPosition(center);

        addButton("Done", center - 50, this.height - 38, 100, () -> {
            saveFields();
            StreamStatConfig.save();
            this.minecraft.gui.setScreen(null);
        });
    }

    private void initCounters(int center) {
        StreamStatConfig.Entry entry = currentEntry();

        addButton("Previous", center - 205, 100, 88, () -> switchEntry(-1));
        addButton("Next", center - 110, 100, 88, () -> switchEntry(1));
        addButton("Add Counter", center + 5, 100, 100, this::addCounter);
        addButton("Remove", center + 112, 100, 88, this::removeCounter);

        labelBox = addEditBox(entry.label, center - 205, 170, 195, "Deepslate");
        blockBox = addEditBox(entry.blockId, center + 10, 170, 195, "minecraft:deepslate");

        addButton("Tracking: " + modeName(entry.mode), center - 205, 225, 195, () -> {
            saveFields();
            StreamStatConfig.Entry active = currentEntry();
            active.mode = "MINED".equalsIgnoreCase(active.mode) ? "PLACED" : "MINED";
            openSame();
        });
    }

    private void initPosition(int center) {
        addButton("Reset Position", center - 85, 100, 170, () -> {
            StreamStatConfig.DATA.x = 24;
            StreamStatConfig.DATA.y = 24;
            StreamStatConfig.save();
            openSame();
        });

        ScreenMouseEvents.afterMouseClick(this).register((screen, event, consumed) -> {
            if (consumed || event.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;

            StreamStatConfig.Data cfg = StreamStatConfig.DATA;
            int previewWidth = Math.max(70, this.font.width(currentPreviewText()) + 8);
            int previewHeight = 12;
            double mouseX = event.x();
            double mouseY = event.y();

            if (mouseX >= cfg.x && mouseX <= cfg.x + previewWidth
                    && mouseY >= cfg.y && mouseY <= cfg.y + previewHeight) {
                dragging = true;
                return true;
            }
            return false;
        });

        ScreenMouseEvents.afterMouseDrag(this).register((screen, event, deltaX, deltaY, consumed) -> {
            if (!dragging) return false;

            StreamStatConfig.Data cfg = StreamStatConfig.DATA;
            cfg.x = Math.max(0, Math.min(this.width - 40, cfg.x + (int) Math.round(deltaX)));
            cfg.y = Math.max(0, Math.min(this.height - 20, cfg.y + (int) Math.round(deltaY)));
            StreamStatConfig.save();
            return true;
        });

        ScreenMouseEvents.afterMouseRelease(this).register((screen, event, consumed) -> {
            dragging = false;
            return false;
        });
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

    private String currentPreviewText() {
        StreamStatConfig.Entry entry = currentEntry();
        String label = (entry.label == null || entry.label.isBlank()) ? "Stat" : entry.label;
        return label + " : " + entry.count;
    }

    private void saveFields() {
        StreamStatConfig.Entry entry = currentEntry();
        if (labelBox != null) entry.label = labelBox.getValue().trim();

        if (blockBox != null) {
            String block = blockBox.getValue().trim().toLowerCase();
            entry.blockId = block.contains(":") ? block : "minecraft:" + block;
        }

        StreamStatConfig.save();
    }

    private static String modeName(String mode) {
        return "PLACED".equalsIgnoreCase(mode) ? "Block Placed" : "Block Mined";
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

        graphics.text(this.font, Component.literal("STREAM STAT OVERLAY"), this.width / 2 - 85, 14, 0xFFFFFFFF, true);
        graphics.text(this.font, Component.literal("Press O in-game to open this menu"), this.width / 2 - 100,
                this.height - 60, 0xFFBBBBBB, false);

        if (tab == 0) {
            graphics.text(this.font, Component.literal("Choose a label, block ID and what to count."),
                    this.width / 2 - 205, 75, 0xFFDDDDDD, false);
            graphics.text(this.font, Component.literal("Counters: " + (selected + 1) + "/" + StreamStatConfig.DATA.entries.size()),
                    this.width / 2 - 205, 85, 0xFFBBBBBB, false);
            graphics.text(this.font, Component.literal("Overlay name"), this.width / 2 - 205, 151, 0xFFFFFFFF, false);
            graphics.text(this.font, Component.literal("Block ID"), this.width / 2 + 10, 151, 0xFFFFFFFF, false);
        } else {
            graphics.text(this.font, Component.literal("Drag the HUD text below to move it."),
                    this.width / 2 - 205, 75, 0xFFFFFFFF, false);
            graphics.text(this.font, Component.literal("Current position: X " + StreamStatConfig.DATA.x
                    + " / Y " + StreamStatConfig.DATA.y), this.width / 2 - 205, 130, 0xFFBBBBBB, false);
            graphics.text(this.font, Component.literal(currentPreviewText()),
                    StreamStatConfig.DATA.x, StreamStatConfig.DATA.y, 0xFFFFFFFF, true);
        }

        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }
}
