package net.sugarysmp;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

public final class WarpStore {
    private final Path file;
    private final Map<String, HomeStore.Home> warps = new HashMap<>();

    public WarpStore(Path file) {
        this.file = file;
        load();
    }

    public Map<String, HomeStore.Home> warps() {
        return new HashMap<>(warps);
    }

    public HomeStore.Home get(String name) {
        return warps.get(normalize(name));
    }

    public void set(String name, HomeStore.Home location) {
        warps.put(normalize(name), location);
        save();
    }

    public boolean remove(String name) {
        boolean removed = warps.remove(normalize(name)) != null;
        if (removed) save();
        return removed;
    }

    public void save() {
        try {
            Files.createDirectories(file.getParent());
            Properties properties = new Properties();
            warps.forEach((name, home) -> properties.setProperty(name, home.serialize()));
            try (OutputStream out = Files.newOutputStream(file)) {
                properties.store(out, "SugarySMP warp data");
            }
        } catch (IOException ignored) {
        }
    }

    private void load() {
        if (!Files.exists(file)) return;
        Properties properties = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            properties.load(in);
            for (String key : properties.stringPropertyNames()) {
                HomeStore.Home home = HomeStore.Home.parse(properties.getProperty(key));
                if (home != null) warps.put(normalize(key), home);
            }
        } catch (IOException | IllegalArgumentException ignored) {
        }
    }

    public static String normalize(String name) {
        String normalized = name == null || name.isBlank() ? "spawn" : name.toLowerCase(Locale.ROOT);
        return normalized.replaceAll("[^a-z0-9_-]", "");
    }
}
