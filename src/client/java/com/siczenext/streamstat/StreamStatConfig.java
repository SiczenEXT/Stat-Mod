package com.siczenext.streamstat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

public final class StreamStatConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("stream-stat-overlay.json");
    public static Data DATA = load();

    private StreamStatConfig() { }

    public static final class Data {
        public List<Entry> entries = new ArrayList<>();
        public boolean enabled = true;

        // Shared appearance settings.
        public int textColor = 0xFFFFFFFF;
        public int textSize = 9;
        public boolean solidBackground = false;
        public int backgroundColor = 0xFF202020;
    }

    public static final class Entry {
        public String label = "Deepslate";
        public String blockId = "minecraft:deepslate";
        public String mode = "MINED";
        public int count = 0;

        // Exact top-left position in scaled GUI pixels.
        public int x = 0;
        public int y = 0;
        public boolean positionSet = false;
    }

    private static Data load() {
        try {
            if (Files.exists(FILE)) {
                Data loaded = GSON.fromJson(Files.readString(FILE), Data.class);
                if (loaded != null) {
                    if (loaded.entries == null) loaded.entries = new ArrayList<>();
                    if (loaded.entries.isEmpty()) loaded.entries.add(new Entry());

                    loaded.textSize = Math.max(6, Math.min(36, loaded.textSize));
                    for (Entry entry : loaded.entries) {
                        if (entry == null) continue;
                        entry.x = Math.max(0, entry.x);
                        entry.y = Math.max(0, entry.y);
                    }
                    return loaded;
                }
            }
        } catch (Exception e) {
            System.err.println("[Stream Stat Overlay] Could not load config: " + e.getMessage());
        }

        Data fresh = new Data();
        fresh.entries.add(new Entry());
        return fresh;
    }

    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(DATA));
        } catch (IOException e) {
            System.err.println("[Stream Stat Overlay] Could not save config: " + e.getMessage());
        }
    }

    public static void increment(String blockId, String mode) {
        if (!DATA.enabled || DATA.entries == null) return;
        boolean changed = false;
        for (Entry entry : DATA.entries) {
            if (entry != null && mode.equalsIgnoreCase(entry.mode)
                    && blockId.equalsIgnoreCase(entry.blockId == null ? "" : entry.blockId.trim())) {
                entry.count++;
                changed = true;
            }
        }
        if (changed) save();
    }

    /**
     * Adds to every counter using a non-block tracking mode.
     * Amount is used by Item Pickup so a stack of 12 adds 12, not 1.
     */
    public static void incrementMode(String mode, int amount) {
        if (!DATA.enabled || DATA.entries == null || amount <= 0) return;
        boolean changed = false;
        for (Entry entry : DATA.entries) {
            if (entry != null && mode.equalsIgnoreCase(entry.mode)) {
                entry.count += amount;
                changed = true;
            }
        }
        if (changed) save();
    }
}
