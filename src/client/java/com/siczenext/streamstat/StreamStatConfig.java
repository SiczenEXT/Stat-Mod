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
        public String mobId = "minecraft:zombie";
        public String itemId = "minecraft:diamond";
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
                        if (entry.mobId == null || entry.mobId.isBlank()) entry.mobId = "minecraft:zombie";
                        if (entry.itemId == null || entry.itemId.isBlank()) entry.itemId = "minecraft:diamond";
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
     * Increments only counters whose selected registry ID matches the event.
     * Item pickup passes the number of items taken from the dropped stack.
     */
    public static void incrementTracked(String mode, String registryId, int amount) {
        if (!DATA.enabled || DATA.entries == null || amount <= 0 || registryId == null) return;
        String actualId = registryId.trim().toLowerCase();
        boolean changed = false;

        for (Entry entry : DATA.entries) {
            if (entry == null || !mode.equalsIgnoreCase(entry.mode)) continue;

            String configuredId;
            if ("MOB_KILL".equalsIgnoreCase(mode)) {
                configuredId = entry.mobId;
            } else if ("ITEM_PICKUP".equalsIgnoreCase(mode)) {
                configuredId = entry.itemId;
            } else {
                configuredId = entry.blockId;
            }

            if (configuredId != null && actualId.equals(configuredId.trim().toLowerCase())) {
                entry.count += amount;
                changed = true;
            }
        }

        if (changed) save();
    }
}
