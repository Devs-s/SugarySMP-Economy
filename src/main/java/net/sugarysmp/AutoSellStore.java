package net.sugarysmp;

import net.minecraft.world.item.Item;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;

public final class AutoSellStore {
    private final Path file;
    private final Set<UUID> enabled = new LinkedHashSet<>();
    private final Properties entries = new Properties();

    public AutoSellStore(Path file) {
        this.file = file;
        load();
    }

    public boolean enabled(UUID uuid) {
        return enabled.contains(uuid);
    }

    public void setEnabled(UUID uuid, boolean value) {
        if (value) {
            enabled.add(uuid);
        } else {
            enabled.remove(uuid);
        }
        save();
    }

    public boolean add(UUID uuid, Item item) {
        Set<String> items = items(uuid);
        boolean added = items.add(InventoryUtil.itemId(item));
        writeItems(uuid, items);
        if (added) save();
        return added;
    }

    public boolean remove(UUID uuid, Item item) {
        Set<String> items = items(uuid);
        boolean removed = items.remove(InventoryUtil.itemId(item));
        writeItems(uuid, items);
        if (removed) save();
        return removed;
    }

    public void clear(UUID uuid) {
        entries.remove(key(uuid));
        save();
    }

    public boolean contains(UUID uuid, Item item) {
        return items(uuid).contains(InventoryUtil.itemId(item));
    }

    public List<String> list(UUID uuid) {
        return new ArrayList<>(items(uuid));
    }

    public void save() {
        try {
            Files.createDirectories(file.getParent());
            Properties out = new Properties();
            for (String name : entries.stringPropertyNames()) {
                out.setProperty(name, entries.getProperty(name));
            }
            out.setProperty("enabled", join(enabled.stream().map(UUID::toString).toList()));
            try (OutputStream stream = Files.newOutputStream(file)) {
                out.store(stream, "SugarySMP autosell data");
            }
        } catch (IOException ignored) {
        }
    }

    private void load() {
        if (!Files.exists(file)) return;
        try (InputStream stream = Files.newInputStream(file)) {
            Properties loaded = new Properties();
            loaded.load(stream);
            String enabledValue = loaded.getProperty("enabled", "");
            for (String uuid : split(enabledValue)) {
                try {
                    enabled.add(UUID.fromString(uuid));
                } catch (IllegalArgumentException ignored) {
                }
            }
            for (String name : loaded.stringPropertyNames()) {
                if (!name.startsWith("player.")) continue;
                entries.setProperty(name, loaded.getProperty(name, ""));
            }
        } catch (IOException ignored) {
        }
    }

    private Set<String> items(UUID uuid) {
        return new LinkedHashSet<>(split(entries.getProperty(key(uuid), "")));
    }

    private void writeItems(UUID uuid, Set<String> items) {
        if (items.isEmpty()) {
            entries.remove(key(uuid));
        } else {
            entries.setProperty(key(uuid), join(items));
        }
    }

    private static String key(UUID uuid) {
        return "player." + uuid;
    }

    private static List<String> split(String value) {
        List<String> result = new ArrayList<>();
        if (value == null || value.isBlank()) return result;
        for (String part : value.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) result.add(trimmed);
        }
        return result;
    }

    private static String join(Iterable<String> values) {
        StringBuilder builder = new StringBuilder();
        for (String value : values) {
            if (!builder.isEmpty()) builder.append(',');
            builder.append(value);
        }
        return builder.toString();
    }
}
